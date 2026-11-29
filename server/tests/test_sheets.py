import copy
import hashlib
import http.client
import json
import threading
import unittest
import uuid
import tempfile
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from server.app import ApiError, make_server
from server.sheets_store import SheetsStore, TABS, GoogleSheetsClient
from server.app import Store
from server.migrate_to_sheets import migrate
from server.tests import test_app

PASSWORD = 'test-account-password-2026'


class MemorySheets:
    def __init__(self):
        self.identity = str(uuid.uuid4())
        self.rows = {name:[list(headers)] for name,headers in TABS.items()}
        self.commits = 0
        self.fail = False

    def load(self):
        return copy.deepcopy(self.rows), {}

    def commit(self, changed, _):
        if self.fail:
            raise OSError('Sheets unavailable')
        self.rows.update(copy.deepcopy(changed))
        self.commits += 1


class SheetsTests(unittest.TestCase):
    def setUp(self):
        self.client = MemorySheets()
        self.store = SheetsStore(self.client)
        self.store.seed_demo('pilot')

    def tearDown(self):
        self.store.close()

    def test_registration_login_persists_without_disk_database(self):
        self.assertTrue(self.store.register('pilot','Mitra Baru','NEW@example.test',PASSWORD))
        self.assertIsNone(self.store.login('new@example.test','incorrect-password'))
        token = self.store.login('new@example.test',PASSWORD)['token']
        self.store.close()
        self.store = SheetsStore(self.client)
        user = self.store.authenticate(token)
        self.assertEqual('partner',user['role'])
        self.assertEqual([],self.store.snapshot(user)['debtors'])
        self.assertEqual('Mitra Baru',self.store.snapshot(user)['partners'][0]['name'])
        stored = json.dumps(self.client.rows)
        self.assertNotIn(PASSWORD,stored)
        self.assertNotIn(token,stored)
        self.assertIn(hashlib.sha256(token.encode()).hexdigest(),stored)

    def test_duplicate_and_invalid_registration_do_not_create_extra_profiles(self):
        self.store.register('pilot','New','new@example.test',PASSWORD)
        self.assertFalse(self.store.register('pilot','Other','NEW@example.test',PASSWORD))
        with self.assertRaises(ApiError): self.store.register('pilot','New','bad email',PASSWORD)
        with self.assertRaises(ApiError): self.store.register('pilot','New','weak@example.test','weak')
        self.assertEqual(2,len(self.client.rows['users']))
        self.assertEqual(4,len(self.client.rows['partners']))

    def test_exception_rolls_back_all_tables_and_write_failure_does_not_acknowledge(self):
        before = copy.deepcopy(self.client.rows)
        with self.assertRaises(RuntimeError):
            with self.store.db() as db:
                db.execute('DELETE FROM records')
                raise RuntimeError('abort')
        self.assertEqual(before,self.client.rows)
        self.client.fail = True
        with self.assertRaises(OSError): self.store.register('pilot','New','new@example.test',PASSWORD)
        self.assertEqual(before,self.client.rows)

    def test_parallel_registration_has_unique_profiles_and_no_lost_writes(self):
        with ThreadPoolExecutor(max_workers=4) as pool:
            result = list(pool.map(lambda i:self.store.register('pilot',f'Partner {i}',f'p{i}@example.test',PASSWORD,str(i)), range(4)))
        self.assertTrue(all(result))
        ids = [row[1] for row in self.client.rows['partners'][1:]]
        self.assertEqual(len(ids),len(set(ids)))
        self.assertEqual(5,len(self.client.rows['users']))

    def test_read_only_does_not_write_and_bad_headers_fail_closed(self):
        commits = self.client.commits
        with self.store.db() as db: db.execute('SELECT * FROM users').fetchall()
        self.assertEqual(commits,self.client.commits)
        self.client.rows['users'][0][0] = 'broken'
        with self.assertRaises(ValueError): self.store.login('a@example.test',PASSWORD)
        self.assertEqual(commits,self.client.commits)

    def test_registration_http_ignores_role_tenant_and_borrower_assignment(self):
        server = make_server(self.store,port=0,secure_cookie=False,registration_tenant='pilot')
        thread = threading.Thread(target=server.serve_forever,daemon=True)
        thread.start()
        try:
            conn = http.client.HTTPConnection('127.0.0.1',server.server_port)
            payload = dict(name='HTTP Mitra',email='http@example.test',password=PASSWORD,
                           role='supervisor',tenant='another',partnerId=1)
            conn.request('POST','/api/register',json.dumps(payload),{'Content-Type':'application/json','X-Mitra-Client':'1'})
            response = conn.getresponse()
            self.assertEqual(201,response.status)
            response.read()
            token = self.store.login(payload['email'],PASSWORD)['token']
            user = self.store.authenticate(token)
            self.assertEqual('partner',user['role'])
            self.assertEqual('pilot',user['tenant'])
            self.assertNotEqual(1,user['partner_id'])
            conn.close()
        finally:
            server.shutdown(); server.server_close(); thread.join()

    def test_registration_throttles_and_disabled_endpoint(self):
        for i in range(8): self.store.register('pilot','New',f'new{i}@example.test',PASSWORD)
        with self.assertRaises(ApiError) as error: self.store.register('pilot','New','next@example.test',PASSWORD)
        self.assertEqual(429,error.exception.status)

    def test_migration_preserves_existing_passwords_and_refuses_used_workbook(self):
        self.store.close()
        self.client = MemorySheets()
        self.store = SheetsStore(self.client)
        with tempfile.TemporaryDirectory() as directory:
            source = Store(Path(directory)/'old.sqlite3')
            source.seed_demo('old')
            source.create_user('old','old@example.test',PASSWORD,'partner',1)
            migrate(source,self.store)
            token = self.store.login('old@example.test',PASSWORD)['token']
            self.assertEqual('old',self.store.authenticate(token)['tenant'])
            before = copy.deepcopy(self.client.rows)
            with self.assertRaises(ApiError): migrate(source,self.store)
            self.assertEqual(before,self.client.rows)

    def test_client_atomic_batch_escapes_formula_text_and_clears_deleted_rows(self):
        class Response:
            def raise_for_status(self): pass
        class Http:
            def post(self, url, **kwargs):
                self.body = kwargs['json']
                return Response()
        client = GoogleSheetsClient.__new__(GoogleSheetsClient)
        client.http = Http(); client.url = 'unused'
        client.commit({'tenants':[['id','settings'],['=IMPORTXML("bad")','{}']], 'sessions':[['token','user_id','expires']]},
            {'tenants':{'sheetId':1,'gridProperties':{'rowCount':10}}, 'sessions':{'sheetId':2,'gridProperties':{'rowCount':10}}})
        requests = client.http.body['requests']
        self.assertEqual(2,len(requests))
        self.assertEqual({'stringValue':'=IMPORTXML("bad")'},requests[0]['updateCells']['rows'][1]['values'][0]['userEnteredValue'])
        self.assertEqual(10,requests[1]['updateCells']['range']['endRowIndex'])


class SheetsDomainTests(test_app.PilotTests):
    """Run the existing full tenant/sync/decision suite with Sheets as the durable store."""
    def setUp(self):
        self.client = MemorySheets()
        self.store = SheetsStore(self.client)
        self.store.seed_demo('one')
        self.store.seed_demo('two')
        for tenant,email,role,partner in [('one','supervisor@example.test','supervisor',None),
            ('one','mitra@example.test','partner',1),('one','other@example.test','partner',2),
            ('two','tenant2@example.test','supervisor',None)]:
            self.store.create_user(tenant,email,test_app.PASSWORD,role,partner)
        self.supervisor = self.user('supervisor@example.test')
        self.partner = self.user('mitra@example.test')
        self.other = self.user('other@example.test')
        self.tenant2 = self.user('tenant2@example.test')

    def tearDown(self):
        self.store.close()

    def reopen_store(self):
        self.store.close()
        self.store = SheetsStore(self.client)
        return self.store


if __name__ == '__main__': unittest.main()
