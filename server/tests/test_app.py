import copy
import hashlib
import http.client
import json
import tempfile
import threading
import unittest
from pathlib import Path
from server.app import ApiError, Store, make_server, now_ms

PASSWORD = 'sample-test-password-2026'


class PilotTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.store = Store(Path(self.tmp.name)/'pilot.sqlite3')
        self.store.seed_demo('one')
        self.store.seed_demo('two')
        for tenant, email, role, partner in [('one','supervisor@example.test','supervisor',None),
            ('one','mitra@example.test','partner',1),('one','other@example.test','partner',2),
            ('two','tenant2@example.test','supervisor',None)]:
            self.store.create_user(tenant,email,PASSWORD,role,partner)
        self.supervisor = self.user('supervisor@example.test')
        self.partner = self.user('mitra@example.test')
        self.other = self.user('other@example.test')
        self.tenant2 = self.user('tenant2@example.test')

    def tearDown(self):
        self.tmp.cleanup()

    def reopen_store(self):
        return Store(self.store.path)

    def user(self,email):
        token=self.store.login(email,PASSWORD)['token']
        return self.store.authenticate(token)

    def visit(self, did=1, id=10001):
        now=now_ms()
        return dict(id=id,debtorId=did,partnerId=1,visitedAt=now,lat=-6.2,lng=106.8,
                    verified=True,createdAt=now,updatedAt=now,note='Kunjungan demo',photoPath='/local/photo.jpg')

    def test_partner_only_sees_assigned_borrowers_and_no_other_tenant(self):
        snapshot=self.store.snapshot(self.partner)
        self.assertEqual({1,2,3,4},{d['id'] for d in snapshot['debtors']})
        self.assertEqual([1],[p['id'] for p in snapshot['partners']])
        self.store.settings(self.supervisor,dict(programName='Nama rahasia lembaga satu',baseMonthlyPrice=100,includedPartners=2,extraPartnerPrice=1))
        self.assertNotEqual(self.store.snapshot(self.tenant2)['settings']['programName'],'Nama rahasia lembaga satu')

    def test_sync_atomic_when_batch_contains_unassigned_borrower(self):
        with self.assertRaises(ApiError):
            self.store.sync(self.partner,{'visits':[self.visit(),self.visit(did=5,id=10002)]})
        self.assertEqual([],self.store.snapshot(self.supervisor)['visits'])

    def test_partner_cannot_use_supervisor_endpoint(self):
        with self.assertRaises(ApiError) as error:
            self.store.decision(self.partner,dict(kind='visit',id=1,approved=True,note='Tidak boleh'))
        self.assertEqual(403,error.exception.status)

    def test_gps_and_client_verified_flag_do_not_approve_visit(self):
        self.store.sync(self.partner,{'visits':[self.visit()]})
        self.assertFalse(self.store.snapshot(self.supervisor)['visits'][0]['verified'])
        self.assertEqual(0,self.store.dashboard(self.supervisor)['report']['visitFee'])

    def test_retry_does_not_duplicate_or_revoke_supervisor_approval(self):
        batch={'visits':[self.visit()]}
        self.store.sync(self.partner,batch)
        self.store.decision(self.supervisor,dict(kind='visit',id=10001,approved=True,note='Dikonfirmasi di lapangan'))
        self.store.sync(self.partner,batch)
        snapshot=self.store.snapshot(self.supervisor)
        self.assertEqual(1,len(snapshot['visits']))
        self.assertTrue(snapshot['visits'][0]['verified'])

    def test_visit_fee_cap_and_revoke(self):
        self.store.sync(self.partner,{'visits':[self.visit(id=i) for i in (11001,11002,11003)]})
        for id in (11001,11002,11003):
            self.store.decision(self.supervisor,dict(kind='visit',id=id,approved=True,note='Validasi supervisor'))
        self.assertEqual(50000,self.store.dashboard(self.supervisor)['report']['visitFee'])
        for id in (11001,11002):
            self.store.decision(self.supervisor,dict(kind='visit',id=id,approved=False,note='Persetujuan dicabut'))
        self.assertEqual(25000,self.store.dashboard(self.supervisor)['report']['visitFee'])

    def test_recommendation_is_not_graduation_and_transitions_cannot_skip(self):
        self.store.sync(self.partner,{'recommendations':[{'debtorId':2}]})
        report=self.store.dashboard(self.supervisor)['report']
        self.assertEqual(0,report['graduated'])
        with self.assertRaises(ApiError):
            self.store.decision(self.supervisor,dict(kind='graduation',id=2,stage='GRADUATED',note='Tidak boleh melewati tahap'))
        for stage in ('REVIEWED','APPROVED','GRADUATED'):
            result=self.store.decision(self.supervisor,dict(kind='graduation',id=2,stage=stage,note='Hasil lembaga telah diverifikasi'))
        self.assertEqual(1,result['report']['graduated'])
        self.store.sync(self.partner,{'recommendations':[{'debtorId':2}]})
        self.assertEqual('GRADUATED',self.store.snapshot(self.partner)['debtors'][1]['graduationStage'])

    def test_low_score_recommendation_rejected(self):
        with self.assertRaises(ApiError):
            self.store.sync(self.partner,{'recommendations':[{'debtorId':1}]})

    def test_healthy_business_does_not_confirm_payment(self):
        self.assertEqual(0,self.store.dashboard(self.supervisor)['report']['paymentConfirmed'])
        period=self.store.dashboard(self.supervisor)['report']['period']
        result=self.store.decision(self.supervisor,dict(kind='payment',id=1,period=period,confirmed=True,note='Data pembayaran lembaga'))
        self.assertEqual(1,result['report']['paymentConfirmed'])
        self.store.decision(self.supervisor,dict(kind='payment',id=1,period=period,confirmed=True,note='Pengulangan tidak menggandakan'))
        self.assertEqual(1,self.store.dashboard(self.supervisor)['report']['paymentConfirmed'])

    def test_followup_requires_result_to_complete_and_survives_restart(self):
        now=now_ms()
        follow=dict(debtorId=1,action='Kunjungan pendampingan',partnerId=999,dueAt=now+86400000,
                    updatedAt=now,outcome='',completedAt=now)
        with self.assertRaises(ApiError):
            self.store.sync(self.partner,{'followUps':[follow]})
        follow['outcome']='Pencatatan usaha mulai dilakukan'
        self.store.sync(self.partner,{'followUps':[follow]})
        reopened=self.reopen_store()
        saved=reopened.snapshot(self.partner)['followUps'][0]
        self.assertEqual(1,saved['partnerId'])
        self.assertEqual(follow['outcome'],saved['outcome'])
        stale=dict(follow,updatedAt=now-1)
        with self.assertRaises(ApiError) as error:
            self.store.sync(self.partner,{'followUps':[stale]})
        self.assertEqual(409,error.exception.status)

    def test_record_identity_cannot_move_to_another_borrower(self):
        update=copy.deepcopy(self.store.snapshot(self.partner)['updates'][0])
        update.update(debtorId=2,updatedAt=update['updatedAt']+1,periodMonth='2020-01')
        with self.assertRaises(ApiError) as error:
            self.store.sync(self.partner,{'updates':[update]})
        self.assertEqual(403,error.exception.status)

    def test_invalid_coordinates_and_future_timestamps_rejected(self):
        for changes in [{'lat':95},{'visitedAt':now_ms()+1000000},{'lat':float('nan')}]:
            with self.assertRaises(ApiError):
                self.store.sync(self.partner,{'visits':[dict(self.visit(),**changes)]})

    def test_assignment_changes_partner_scope(self):
        self.store.decision(self.supervisor,dict(kind='assignment',id=1,partnerId=2,note='Alih penugasan wilayah'))
        self.assertNotIn(1,[d['id'] for d in self.store.snapshot(self.partner)['debtors']])
        self.assertIn(1,[d['id'] for d in self.store.snapshot(self.other)['debtors']])
        with self.assertRaises(ApiError):
            self.store.sync(self.partner,{'visits':[self.visit()]})

    def test_retries_with_same_version_different_content_rejected(self):
        visit=self.visit()
        self.store.sync(self.partner,{'visits':[visit]})
        with self.assertRaises(ApiError) as error:
            self.store.sync(self.partner,{'visits':[dict(visit,note='Diganti diam-diam')]})
        self.assertEqual(409,error.exception.status)

    def test_password_is_hashed_and_logout_revokes_session(self):
        auth=self.store.login('mitra@example.test',PASSWORD)
        with self.store.db() as db:
            row=db.execute("SELECT password FROM users WHERE email='mitra@example.test'").fetchone()
            self.assertNotIn(PASSWORD,row['password'])
            db.execute('DELETE FROM sessions WHERE token=?',(hashlib.sha256(auth['token'].encode()).hexdigest(),))
        with self.assertRaises(ApiError):
            self.store.authenticate(auth['token'])

    def test_failed_login_attempts_are_throttled(self):
        for _ in range(8):
            self.assertIsNone(self.store.login('unknown@example.test','wrong','test-client'))
        with self.assertRaises(ApiError) as error:
            self.store.login('unknown@example.test','wrong','test-client')
        self.assertEqual(429,error.exception.status)

    def test_http_session_csrf_and_csv(self):
        server=make_server(self.store,port=0,secure_cookie=False)
        thread=threading.Thread(target=server.serve_forever,daemon=True);thread.start()
        connection=http.client.HTTPConnection('127.0.0.1',server.server_port,timeout=5)
        try:
            connection.request('POST','/api/login',json.dumps({'email':'supervisor@example.test','password':PASSWORD}),{'Content-Type':'application/json','X-Mitra-Client':'1'})
            response=connection.getresponse();body=json.loads(response.read());cookie=response.getheader('Set-Cookie')
            self.assertEqual(200,response.status);self.assertNotIn('token',body);self.assertIn('HttpOnly',cookie)
            connection.request('GET','/api/report.csv',headers={'Cookie':cookie.split(';')[0]})
            response=connection.getresponse();self.assertEqual(200,response.status);self.assertIn('Periode',response.read().decode('utf-8-sig'))
            connection.request('POST','/api/settings','{}',{'Content-Type':'application/json','Cookie':cookie.split(';')[0]})
            response=connection.getresponse();response.read();self.assertEqual(403,response.status)
            connection.request('POST','/api/settings','{}',{'Content-Type':'application/json','X-Mitra-Client':'1','Origin':'https://evil.example','Cookie':cookie.split(';')[0]})
            response=connection.getresponse();response.read();self.assertEqual(403,response.status)
            connection.request('GET','/app.js')
            response=connection.getresponse();response.read();self.assertIn("script-src 'self'",response.getheader('Content-Security-Policy'))
        finally:
            connection.close();server.shutdown();server.server_close();thread.join()


if __name__=='__main__':
    unittest.main()
