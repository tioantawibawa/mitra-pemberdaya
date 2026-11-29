"""Pilot API with Google Sheets storage; SQLite is an explicit local test option."""
from __future__ import annotations
import argparse
import csv
import hashlib
import hmac
import io
import json
import math
import os
import re
import secrets
import sqlite3
import time
from contextlib import contextmanager
from datetime import datetime, timezone
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).parent
KINDS = ('partners', 'debtors', 'modules', 'steps', 'visits', 'updates', 'progress', 'followUps')
WRITABLE = ('visits', 'updates', 'progress', 'followUps', 'recommendations')
DAY = 86_400_000


def now_ms():
    return int(time.time() * 1000)


class ApiError(Exception):
    def __init__(self, message, status=400):
        super().__init__(message)
        self.status = status


def require(ok, message, status=400):
    if not ok:
        raise ApiError(message, status)


def integer(value, low=0, high=2**63-1):
    require(type(value) is int and low <= value <= high, 'Angka di luar batas.')
    return value


def text(value, low=0, high=1000):
    require(isinstance(value, str) and low <= len(value.strip()) <= high, 'Teks tidak valid.')
    return value.strip()


def password_hash(password, salt):
    return hashlib.scrypt(password.encode(), salt=bytes.fromhex(salt), n=16384, r=8, p=1).hex()


SCHEMA = '''
                PRAGMA journal_mode=WAL;
                CREATE TABLE IF NOT EXISTS tenants(id TEXT PRIMARY KEY, settings TEXT NOT NULL);
                CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY, tenant TEXT NOT NULL,
                  email TEXT UNIQUE NOT NULL, salt TEXT NOT NULL, password TEXT NOT NULL,
                  role TEXT NOT NULL CHECK(role IN ('supervisor','partner')), partner_id INTEGER);
                CREATE TABLE IF NOT EXISTS sessions(token TEXT PRIMARY KEY, user_id INTEGER NOT NULL,
                  expires INTEGER NOT NULL);
                CREATE TABLE IF NOT EXISTS records(tenant TEXT NOT NULL, kind TEXT NOT NULL,
                  key TEXT NOT NULL, data TEXT NOT NULL, PRIMARY KEY(tenant,kind,key));
                CREATE TABLE IF NOT EXISTS audit(id INTEGER PRIMARY KEY, tenant TEXT NOT NULL,
                  user_id INTEGER NOT NULL, at INTEGER NOT NULL, event TEXT NOT NULL,
                  ref TEXT NOT NULL, detail TEXT NOT NULL);
                CREATE TABLE IF NOT EXISTS login_attempts(key TEXT PRIMARY KEY, count INTEGER NOT NULL,
                  reset_at INTEGER NOT NULL);
            '''


class Store:
    def __init__(self, path):
        self.path = str(path)
        with self.db() as db:
            db.executescript(SCHEMA)

    @contextmanager
    def db(self):
        db = sqlite3.connect(self.path, timeout=15)
        db.row_factory = sqlite3.Row
        try:
            with db:
                yield db
        finally:
            db.close()

    def create_user(self, tenant, email, password, role, partner_id=None):
        require(len(password) >= 12, 'Password minimal 12 karakter.')
        require(role in ('partner', 'supervisor'), 'Peran tidak valid.')
        require(role != 'partner' or partner_id is not None, 'Mitra wajib ditetapkan.')
        salt = secrets.token_hex(16)
        with self.db() as db:
            require(db.execute('SELECT 1 FROM tenants WHERE id=?', (tenant,)).fetchone(), 'Lembaga tidak ditemukan.')
            if role == 'partner':
                require(self.get(db, tenant, 'partners', partner_id), 'Profil mitra tidak ditemukan.')
            db.execute('INSERT INTO users(tenant,email,salt,password,role,partner_id) VALUES(?,?,?,?,?,?)',
                       (tenant, email.lower().strip(), salt, password_hash(password, salt), role, partner_id))

    def register(self, tenant, name, email, password, client='local'):
        """Public signup creates an unassigned partner, never a supervisor or borrower access."""
        name = text(name, 2, 100)
        email = text(email, 3, 254).lower()
        require(re.fullmatch(r'[^\s@]+@[^\s@]+\.[^\s@]+', email), 'Alamat email tidak valid.')
        require(isinstance(password, str) and 12 <= len(password) <= 1024,
                'Password harus terdiri dari 12–1024 karakter.')
        key = hashlib.sha256(('register:' + client).encode()).hexdigest()
        salt = secrets.token_hex(16)
        with self.db() as db:
            db.execute('BEGIN IMMEDIATE')
            attempt = db.execute('SELECT * FROM login_attempts WHERE key=?', (key,)).fetchone()
            require(not attempt or attempt['reset_at'] <= now_ms() or attempt['count'] < 8,
                    'Terlalu banyak pendaftaran. Coba lagi dalam 15 menit.', 429)
            require(db.execute('SELECT 1 FROM tenants WHERE id=?', (tenant,)).fetchone(),
                    'Pendaftaran belum tersedia.', 503)
            # Commit the limiter even for duplicates; do not roll it back with an ApiError.
            count = attempt['count'] + 1 if attempt and attempt['reset_at'] > now_ms() else 1
            db.execute('INSERT OR REPLACE INTO login_attempts VALUES(?,?,?)',
                       (key, count, attempt['reset_at'] if count > 1 else now_ms()+900_000))
            if db.execute('SELECT 1 FROM users WHERE email=?', (email,)).fetchone():
                return False
            digest = password_hash(password, salt)
            ids = [int(r['key']) for r in db.execute(
                "SELECT key FROM records WHERE tenant=? AND kind='partners'", (tenant,))]
            pid = max(ids, default=0) + 1
            now = now_ms()
            self.put(db, tenant, 'partners', pid, dict(id=pid, name=name, type='AGEN_PEMBERDAYA',
                region='', phone='', createdAt=now, updatedAt=now, syncStatus='SYNCED'))
            cursor = db.execute('INSERT INTO users(tenant,email,salt,password,role,partner_id) VALUES(?,?,?,?,?,?)',
                               (tenant, email, salt, digest, 'partner', pid))
            self.audit(db, {'tenant':tenant, 'id':cursor.lastrowid}, 'register', pid, {})
        return True

    def login(self, email, password, client='local'):
        require(isinstance(email, str) and isinstance(password, str), 'Isi email dan password.')
        require(len(email) <= 254 and len(password) <= 1024, 'Kredensial tidak valid.')
        key = hashlib.sha256((client + ':' + email.lower()).encode()).hexdigest()
        with self.db() as db:
            db.execute('BEGIN IMMEDIATE')
            attempt = db.execute('SELECT * FROM login_attempts WHERE key=?', (key,)).fetchone()
            blocked = attempt and attempt['reset_at'] > now_ms() and attempt['count'] >= 8
            require(not blocked, 'Terlalu banyak percobaan. Coba lagi dalam 15 menit.', 429)
            db.execute('INSERT INTO login_attempts VALUES(?,1,?) ON CONFLICT(key) DO UPDATE SET '
                       'count=CASE WHEN reset_at < ? THEN 1 ELSE count+1 END, '
                       'reset_at=CASE WHEN reset_at < ? THEN excluded.reset_at ELSE reset_at END',
                       (key, now_ms()+15*60_000, now_ms(), now_ms()))
            user = db.execute('SELECT * FROM users WHERE email=?', (email.lower().strip(),)).fetchone()
            expected = password_hash(password, user['salt'] if user else '00'*16)
            valid = user and hmac.compare_digest(expected, user['password'])
            # Commit failed attempts too; never roll back throttling on invalid credentials.
            if not valid:
                return None
            db.execute('DELETE FROM login_attempts WHERE key=?', (key,))
            raw = secrets.token_urlsafe(32)
            db.execute('DELETE FROM sessions WHERE expires < ?', (now_ms(),))
            db.execute('INSERT INTO sessions VALUES(?,?,?)',
                       (hashlib.sha256(raw.encode()).hexdigest(), user['id'], now_ms()+8*60*60_000))
            return {'token': raw, 'partnerId': user['partner_id'], 'role': user['role']}

    def authenticate(self, raw):
        with self.db() as db:
            user = db.execute('SELECT u.* FROM sessions s JOIN users u ON u.id=s.user_id '
                              'WHERE s.token=? AND s.expires>?',
                              (hashlib.sha256(raw.encode()).hexdigest(), now_ms())).fetchone()
            require(user, 'Sesi berakhir. Silakan masuk lagi.', 401)
            return dict(user)

    @staticmethod
    def get(db, tenant, kind, key):
        row = db.execute('SELECT data FROM records WHERE tenant=? AND kind=? AND key=?',
                         (tenant, kind, str(key))).fetchone()
        return json.loads(row['data']) if row else None

    @staticmethod
    def put(db, tenant, kind, key, value):
        db.execute('INSERT INTO records VALUES(?,?,?,?) ON CONFLICT(tenant,kind,key) '
                   'DO UPDATE SET data=excluded.data',
                   (tenant, kind, str(key), json.dumps(value, ensure_ascii=False)))

    @staticmethod
    def audit(db, user, event, ref, detail):
        db.execute('INSERT INTO audit(tenant,user_id,at,event,ref,detail) VALUES(?,?,?,?,?,?)',
                   (user['tenant'], user['id'], now_ms(), event, str(ref), json.dumps(detail)))

    def snapshot(self, user, db=None):
        if db is None:
            with self.db() as connection:
                return self.snapshot(user, connection)
        tenant = user['tenant']
        result = {kind: [] for kind in KINDS}
        for row in db.execute('SELECT kind,data FROM records WHERE tenant=?', (tenant,)):
            if row['kind'] in result:
                result[row['kind']].append(json.loads(row['data']))
        if user['role'] == 'partner':
            pid = user['partner_id']
            result['partners'] = [x for x in result['partners'] if x['id'] == pid]
            result['debtors'] = [x for x in result['debtors'] if x['partnerId'] == pid]
            allowed = {x['id'] for x in result['debtors']}
            for kind in ('visits', 'updates', 'progress', 'followUps'):
                result[kind] = [x for x in result[kind] if x['debtorId'] in allowed]
        result['settings'] = json.loads(db.execute('SELECT settings FROM tenants WHERE id=?', (tenant,)).fetchone()[0])
        result['role'] = user['role']
        result['serverTime'] = now_ms()
        return result

    def sync(self, user, payload):
        require(user['role'] == 'partner', 'Hanya mitra dapat mengirim aktivitas.', 403)
        require(isinstance(payload, dict), 'Batch tidak valid.')
        require(all(k in WRITABLE for k in payload), 'Jenis batch tidak dikenal.')
        require(all(isinstance(v, list) for v in payload.values()), 'Batch harus berupa daftar.')
        require(sum(map(len, payload.values())) <= 1000, 'Maksimal 1.000 catatan per batch.')
        tenant = user['tenant']
        with self.db() as db:
            db.execute('BEGIN IMMEDIATE')
            for kind in WRITABLE:
                for item in payload.get(kind, []):
                    require(isinstance(item, dict), 'Catatan tidak valid.')
                    did = integer(item.get('debtorId'), 1)
                    debtor = self.get(db, tenant, 'debtors', did)
                    require(debtor and debtor['partnerId'] == user['partner_id'], 'Binaan di luar penugasan.', 403)
                    if kind == 'recommendations':
                        if debtor['graduationStage'] == 'NONE':
                            self.refresh(db, tenant, did)
                            debtor = self.get(db, tenant, 'debtors', did)
                            require(debtor['graduationScore'] >= 70, 'Skor belum memenuhi syarat rekomendasi.')
                            debtor.update(graduationStage='RECOMMENDED', recommendedAt=now_ms(), updatedAt=now_ms())
                            self.put(db, tenant, 'debtors', did, debtor)
                            self.audit(db, user, 'recommendation', did, {})
                        continue
                    version = integer(item.get('updatedAt'), 1, now_ms()+300_000)
                    value = self.clean_record(db, tenant, kind, item, debtor, user)
                    key = f"{did}:{value['stepId']}" if kind == 'progress' else did if kind == 'followUps' else value['id']
                    previous = self.get(db, tenant, kind, key)
                    if previous:
                        require(previous['debtorId'] == did, 'Identitas catatan tidak dapat dipindahkan.', 403)
                    if previous and previous['updatedAt'] > version:
                        raise ApiError('Catatan telah berubah di perangkat lain. Muat ulang sebelum mengirim.', 409)
                    if previous and previous['updatedAt'] == version:
                        # A retry must contain the same editable content, not silently discard changes.
                        old = {k: previous.get(k) for k in value if k not in ('verified', 'reviewNote', 'photoPath')}
                        new = {k: v for k, v in value.items() if k not in ('verified', 'reviewNote', 'photoPath')}
                        require(old == new, 'Konflik versi catatan.', 409)
                        continue
                    if kind == 'visits' and previous:
                        raise ApiError('Kunjungan yang sudah terkirim tidak dapat diubah.', 409)
                    if kind == 'progress' and previous:
                        value['id'] = previous['id']
                    self.put(db, tenant, kind, key, value)
                    self.audit(db, user, 'sync.'+kind, key, {'version': version, 'before': previous, 'after': value})
            for debtor in self.snapshot(user, db)['debtors']:
                self.refresh(db, tenant, debtor['id'])
            return self.snapshot(user, db)

    def clean_record(self, db, tenant, kind, item, debtor, user):
        did = debtor['id']
        common = {'debtorId': did, 'updatedAt': integer(item.get('updatedAt'), 1, now_ms()+300_000), 'syncStatus': 'SYNCED'}
        if kind == 'followUps':
            completed = item.get('completedAt')
            if completed is not None:
                integer(completed, 1, now_ms()+300_000)
            return dict(common, partnerId=user['partner_id'], action=text(item.get('action'), 3, 500),
                        dueAt=integer(item.get('dueAt'), 1), outcome=text(item.get('outcome', ''), 3 if completed else 0),
                        completedAt=completed)
        common.update(id=integer(item.get('id'), 1), createdAt=integer(item.get('createdAt'), 1, now_ms()+300_000))
        if kind == 'visits':
            lat, lng = item.get('lat'), item.get('lng')
            require((lat is None) == (lng is None), 'Koordinat harus lengkap.')
            if lat is not None:
                require(type(lat) in (float, int) and type(lng) in (float, int) and
                        math.isfinite(lat) and math.isfinite(lng) and -90 <= lat <= 90 and -180 <= lng <= 180, 'Koordinat tidak valid.')
            return dict(common, partnerId=user['partner_id'], visitedAt=integer(item.get('visitedAt'), 1, now_ms()+300_000),
                        lat=lat, lng=lng, note=text(item.get('note') or ''), photoPath=None, verified=False)
        if kind == 'updates':
            period = text(item.get('periodMonth'), 7, 7)
            require(re.fullmatch(r'\d{4}-(0[1-9]|1[0-2])', period), 'Periode tidak valid.')
            condition = item.get('condition')
            require(condition in ('NAIK', 'STABIL', 'TURUN'), 'Kondisi usaha tidak valid.')
            # One observation per debtor/month avoids fabricated consecutive declines.
            for row in db.execute("SELECT data FROM records WHERE tenant=? AND kind='updates'", (tenant,)):
                old = json.loads(row[0])
                require(not (old['debtorId'] == did and old['periodMonth'] == period and old['id'] != common['id']),
                        'Periode sudah tercatat. Perbarui catatan periode yang sama.', 409)
            return dict(common, periodMonth=period, revenue=integer(item.get('revenue'), 0, 10**15),
                        cost=integer(item.get('cost'), 0, 10**15), employees=integer(item.get('employees'), 0, 100000),
                        condition=condition, note=text(item.get('note') or ''))
        step = integer(item.get('stepId'), 1)
        require(self.get(db, tenant, 'steps', step), 'Langkah pembinaan tidak ditemukan.')
        completed = item.get('completedAt')
        if completed is not None:
            integer(completed, 1, now_ms()+300_000)
        return dict(common, stepId=step, completedAt=completed)

    def refresh(self, db, tenant, did):
        debtor = self.get(db, tenant, 'debtors', did)
        def rows(kind):
            return [json.loads(r[0]) for r in db.execute('SELECT data FROM records WHERE tenant=? AND kind=?', (tenant, kind))]
        updates = sorted([x for x in rows('updates') if x['debtorId'] == did], key=lambda x: x['periodMonth'], reverse=True)
        visits = [x for x in rows('visits') if x['debtorId'] == did]
        progress = [x for x in rows('progress') if x['debtorId'] == did and x['completedAt'] is not None]
        steps = len(rows('steps'))
        trend = sum({'NAIK': 1, 'STABIL': .6, 'TURUN': 0}[x['condition']] for x in updates[:3]) / max(1, len(updates[:3]))
        score = int(40*len(progress)/max(1, steps) + 30*trend +
                    20*min(1, sum(now_ms()-90*DAY <= v['visitedAt'] <= now_ms() for v in visits)/3) + 10*min(1,len(updates)/3))
        days = (now_ms()-max(x['visitedAt'] for x in visits))//DAY if visits else None
        reasons = []
        if len(updates)>1 and updates[1]['revenue']>0 and updates[0]['revenue'] <= .7*updates[1]['revenue']:
            reasons.append('Omzet turun minimal 30%')
        if days is None or days > 30:
            reasons.append('Belum dikunjungi' if days is None else f'{days} hari tanpa kunjungan')
        if len(updates)>1 and all(x['condition']=='TURUN' for x in updates[:2]):
            reasons.append('Usaha menurun dua periode berturut-turut')
        debtor.update(graduationScore=min(100, score), status='SINYAL' if reasons else 'PERHATIAN' if score<40 or (days is not None and days>=15) else 'SEHAT')
        self.put(db, tenant, 'debtors', did, debtor)
        return reasons

    def decision(self, user, item):
        require(user['role'] == 'supervisor', 'Akses supervisor diperlukan.', 403)
        kind = item.get('kind')
        require(kind in ('visit', 'graduation', 'payment', 'assignment'), 'Keputusan tidak dikenal.')
        note = text(item.get('note'), 5, 1000)
        tenant = user['tenant']
        with self.db() as db:
            db.execute('BEGIN IMMEDIATE')
            if kind == 'visit':
                key = integer(item.get('id'), 1)
                record = self.get(db, tenant, 'visits', key)
                require(record, 'Kunjungan tidak ditemukan.', 404)
                require(type(item.get('approved')) is bool, 'Pilih persetujuan.')
                record.update(verified=item['approved'], reviewNote=note)
                self.put(db, tenant, 'visits', key, record)
            else:
                key = integer(item.get('id'), 1)
                record = self.get(db, tenant, 'debtors', key)
                require(record, 'Binaan tidak ditemukan.', 404)
                if kind == 'graduation':
                    next_stage = {'RECOMMENDED':'REVIEWED','REVIEWED':'APPROVED','APPROVED':'GRADUATED'}
                    require(item.get('stage') == next_stage.get(record['graduationStage']), 'Tahap graduasi harus berurutan.')
                    record['graduationStage'] = item['stage']
                    if item['stage'] == 'GRADUATED':
                        record['graduatedAt'] = now_ms()
                elif kind == 'payment':
                    period = text(item.get('period'), 7, 7)
                    require(re.fullmatch(r'\d{4}-Q[1-4]', period), 'Periode harus YYYY-Q1 sampai Q4.')
                    require(type(item.get('confirmed')) is bool, 'Pilih konfirmasi pembayaran.')
                    # Only one paid outcome per debtor/quarter; explicit institution confirmation.
                    self.put(db, tenant, 'payments', f'{key}:{period}',
                             {'debtorId':key,'period':period,'confirmed':item['confirmed'],'at':now_ms()})
                    record['paymentConfirmedPeriod'] = period if item['confirmed'] else None
                else:
                    pid = integer(item.get('partnerId'), 1)
                    require(self.get(db, tenant, 'partners', pid), 'Mitra tidak ditemukan.')
                    record['partnerId'] = pid
                    follow = self.get(db, tenant, 'followUps', key)
                    if follow:
                        follow.update(partnerId=pid, updatedAt=now_ms())
                        self.put(db, tenant, 'followUps', key, follow)
                record['updatedAt'] = now_ms()
                self.put(db, tenant, 'debtors', key, record)
            self.audit(db, user, 'decision.'+kind, key, dict(item, note=note))
        return self.dashboard(user)

    def dashboard(self, user):
        require(user['role'] == 'supervisor', 'Akses supervisor diperlukan.', 403)
        with self.db() as db:
            for d in self.snapshot(user, db)['debtors']:
                self.refresh(db, user['tenant'], d['id'])
            result = self.snapshot(user, db)
            reasons = {d['id']: self.refresh(db, user['tenant'], d['id']) for d in result['debtors']}
            for d in result['debtors']:
                d['signalReasons'] = reasons[d['id']]
            # Scope ledger and counts to the current calendar quarter (Asia/Jakarta).
            from zoneinfo import ZoneInfo
            current = datetime.now(ZoneInfo('Asia/Jakarta'))
            qmonth = ((current.month-1)//3)*3+1
            start = int(datetime(current.year, qmonth, 1, tzinfo=current.tzinfo).timestamp()*1000)
            period = f'{current.year}-Q{(current.month-1)//3+1}'
            visits = [v for v in result['visits'] if start <= v['visitedAt'] <= now_ms() and v['verified']]
            capped = {}
            for v in visits:
                month = datetime.fromtimestamp(v['visitedAt']/1000, current.tzinfo).strftime('%Y-%m')
                key = (v['debtorId'], month)
                capped[key] = min(2, capped.get(key, 0)+1)
            graduated = sum(d['graduationStage']=='GRADUATED' and start <= (d.get('graduatedAt') or 0) <= now_ms() for d in result['debtors'])
            payments = [json.loads(r[0]) for r in db.execute("SELECT data FROM records WHERE tenant=? AND kind='payments'", (user['tenant'],))]
            paid = sum(p['period']==period and p['confirmed'] for p in payments)
            follow = {x['debtorId']:x for x in result['followUps']}
            unresolved = sum(d['status']=='SINYAL' and (d['id'] not in follow or follow[d['id']]['completedAt'] is None) for d in result['debtors'])
            gross = 100000*graduated+50000*paid
            penalty = gross//2 if result['debtors'] and unresolved/len(result['debtors'])>.1 else 0
            result['report'] = {'period':period, 'debtors':len(result['debtors']), 'visits':len(result['visits']),
                                'pendingVisits':sum(not v['verified'] and not v.get('reviewNote') for v in result['visits']),
                                'unresolvedSignals':unresolved, 'graduated':graduated, 'paymentConfirmed':paid,
                                'visitFee':25000*sum(capped.values()), 'successFee':gross, 'penalty':penalty,
                                'estimatedIncentive':25000*sum(capped.values())+gross-penalty,
                                'activePartners':len({v['partnerId'] for v in result['visits'] if int(datetime(current.year,current.month,1,tzinfo=current.tzinfo).timestamp()*1000)<=v['visitedAt']<=now_ms()}),
                                'completedFollowUps':sum(x['completedAt'] is not None for x in result['followUps'])}
            result['audit'] = [dict(x) for x in db.execute('SELECT at,event,ref FROM audit WHERE tenant=? ORDER BY id DESC LIMIT 50', (user['tenant'],))]
            return result

    def settings(self, user, item):
        require(user['role']=='supervisor', 'Akses supervisor diperlukan.', 403)
        value = {'programName':text(item.get('programName'),3,120),
                 'baseMonthlyPrice':integer(item.get('baseMonthlyPrice'),0,10**12),
                 'includedPartners':integer(item.get('includedPartners'),0,100000),
                 'extraPartnerPrice':integer(item.get('extraPartnerPrice'),0,10**9)}
        with self.db() as db:
            db.execute('UPDATE tenants SET settings=? WHERE id=?', (json.dumps(value),user['tenant']))
            self.audit(db,user,'settings','program',value)
        return value

    def seed_demo(self, tenant):
        """Explicit opt-in sample data, never runs during ordinary server startup."""
        now = now_ms()
        with self.db() as db:
            require(not db.execute('SELECT 1 FROM tenants WHERE id=?',(tenant,)).fetchone(), 'Lembaga sudah ada.')
            db.execute('INSERT INTO tenants VALUES(?,?)',(tenant,json.dumps({'programName':'Pilot Pemberdayaan Usaha', 'baseMonthlyPrice':0,'includedPartners':10,'extraPartnerPrice':0})))
            for pid, name in [(1,'Mitra Demo Satu'),(2,'Mitra Demo Dua')]:
                self.put(db,tenant,'partners',pid,dict(id=pid,name=name,type='AGEN_PEMBERDAYA',region='Wilayah Demo',phone='',createdAt=now,updatedAt=now,syncStatus='SYNCED'))
            titles = ['Pencatatan usaha','Pemisahan keuangan','Legalitas usaha','Akses pasar']
            for mid, title in enumerate(titles,1):
                self.put(db,tenant,'modules',mid,dict(id=mid,title=title,orderIndex=mid))
                for offset in range(3):
                    sid = (mid-1)*3+offset+1
                    self.put(db,tenant,'steps',sid,dict(id=sid,moduleId=mid,title=['Kenali kebutuhan','Lakukan pendampingan','Periksa hasil'][offset],orderIndex=offset+1))
            for did in range(1,7):
                self.put(db,tenant,'debtors',did,dict(id=did,partnerId=1 if did<5 else 2,name=f'Pemilik Demo {did}',
                    businessName=f'Usaha Demo {did}',businessType='WARUNG',loanProduct='Program Demo',plafon=10000000,disbursedAt=now-120*DAY,
                    address='Alamat simulasi',lat=-6.2,lng=106.8,status='PERHATIAN',graduationScore=0,graduationStage='NONE',
                    recommendedAt=None,graduatedAt=None,paymentConfirmedPeriod=None,createdAt=now,updatedAt=now,syncStatus='SYNCED'))
                for offset in (2,1,0):
                    dt=datetime.fromtimestamp(now/1000,timezone.utc)
                    month_index=dt.year*12+dt.month-1-offset
                    period=f'{month_index//12}-{month_index%12+1:02d}'
                    uid=did*100+offset+1
                    self.put(db,tenant,'updates',uid,dict(id=uid,debtorId=did,periodMonth=period,revenue=4000000 if did==1 and offset==0 else 8000000,
                        cost=3000000,employees=1,condition='TURUN' if did==1 else 'NAIK',note='',createdAt=now,updatedAt=now,syncStatus='SYNCED'))
                for sid in range(1,13):
                    self.put(db,tenant,'progress',f'{did}:{sid}',dict(id=did*100+sid,debtorId=did,stepId=sid,completedAt=now if did==2 else None,createdAt=now,updatedAt=now,syncStatus='SYNCED'))
                self.refresh(db,tenant,did)


class Handler(BaseHTTPRequestHandler):
    server_version = 'MitraPilot'

    def log_message(self, *_):
        pass  # No URLs, credentials, borrower names, or payloads in request logs.

    def send(self, status, data, mime='application/json; charset=utf-8', cookie=None):
        body = json.dumps(data,ensure_ascii=False).encode() if mime.startswith('application/json') else data
        self.send_response(status)
        self.send_header('Content-Type',mime)
        self.send_header('Content-Length',str(len(body)))
        self.send_header('Cache-Control','no-store')
        self.send_header('X-Content-Type-Options','nosniff')
        self.send_header('Content-Security-Policy',"default-src 'self'; script-src 'self'; style-src 'self'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'")
        self.send_header('Referrer-Policy','no-referrer')
        if cookie:
            self.send_header('Set-Cookie',cookie)
        self.end_headers()
        self.wfile.write(body)

    def dispatch(self):
        path=urlsplit(self.path).path
        store=self.server.store
        if self.command=='GET' and path in ('/','/app.js','/style.css'):
            file=ROOT/'static'/({'/':'index.html','/app.js':'app.js','/style.css':'style.css'}[path])
            mime={'/':'text/html; charset=utf-8','/app.js':'text/javascript; charset=utf-8','/style.css':'text/css; charset=utf-8'}[path]
            return self.send(200,file.read_bytes(),mime)
        payload={}
        if self.command=='POST':
            require(self.headers.get('X-Mitra-Client')=='1', 'Header aplikasi diperlukan.',403)
            origin=self.headers.get('Origin')
            if origin:
                require(origin == self.server.origin, 'Asal permintaan tidak diizinkan.',403)
            require(self.headers.get('Content-Type','').split(';')[0]=='application/json','Gunakan JSON.',415)
            size=int(self.headers.get('Content-Length','0'))
            require(0<size<=2_000_000,'Ukuran permintaan tidak valid.',413)
            payload=json.loads(self.rfile.read(size))
            require(isinstance(payload,dict),'Objek JSON diperlukan.')
        if self.command=='POST' and path=='/api/register':
            tenant = self.server.registration_tenant
            require(tenant, 'Pendaftaran belum tersedia. Hubungi pengelola.', 503)
            created = store.register(tenant, payload.get('name'), payload.get('email'),
                                     payload.get('password'), self.client_address[0])
            require(created, 'Pendaftaran tidak dapat diselesaikan. Jika sudah memiliki akun, silakan masuk.', 409)
            return self.send(201, {'message':'Akun berhasil dibuat. Silakan masuk.'})
        if self.command=='POST' and path=='/api/login':
            result=store.login(payload.get('email'),payload.get('password'),self.client_address[0])
            require(result,'Email atau password salah.',401)
            cookie=f"mitra_session={result['token']}; HttpOnly; SameSite=Strict; Path=/; Max-Age=28800"
            if self.server.secure_cookie:
                cookie+='; Secure'
            # Browser gets HttpOnly cookie; Android explicitly requests a bearer token.
            body=result if payload.get('mobile') is True else {'role':result['role']}
            return self.send(200,body,cookie=cookie)
        auth=self.headers.get('Authorization','')
        raw=auth.removeprefix('Bearer ') if auth.startswith('Bearer ') else ''
        if not raw:
            from http.cookies import SimpleCookie
            cookie=SimpleCookie(self.headers.get('Cookie',''))
            raw=cookie['mitra_session'].value if 'mitra_session' in cookie else ''
        user=store.authenticate(raw)
        if self.command=='POST' and path=='/api/logout':
            with store.db() as db:
                db.execute('DELETE FROM sessions WHERE token=?',(hashlib.sha256(raw.encode()).hexdigest(),))
            return self.send(200,{},cookie='mitra_session=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0')
        if self.command=='GET' and path=='/api/bootstrap':
            return self.send(200,store.snapshot(user))
        if self.command=='POST' and path=='/api/sync':
            return self.send(200,store.sync(user,payload))
        if self.command=='GET' and path=='/api/dashboard':
            return self.send(200,store.dashboard(user))
        if self.command=='POST' and path=='/api/decision':
            return self.send(200,store.decision(user,payload))
        if self.command=='POST' and path=='/api/settings':
            return self.send(200,store.settings(user,payload))
        if self.command=='GET' and path=='/api/report.csv':
            data=store.dashboard(user)
            output=io.StringIO(newline='')
            writer=csv.writer(output)
            writer.writerow(['Periode','Binaan','Sinyal belum selesai','Graduasi terkonfirmasi','Kunjungan menunggu','Estimasi insentif'])
            r=data['report']
            writer.writerow([r['period'],r['debtors'],r['unresolvedSignals'],r['graduated'],r['pendingVisits'],r['estimatedIncentive']])
            return self.send(200,output.getvalue().encode('utf-8-sig'),'text/csv; charset=utf-8')
        raise ApiError('Halaman tidak ditemukan.',404)

    def handle_request(self):
        try:
            self.dispatch()
        except ApiError as exc:
            self.send(exc.status,{'message':str(exc)})
        except (ValueError, TypeError, KeyError):
            self.send(400,{'message':'Format permintaan tidak valid.'})
        except Exception:
            self.send(500,{'message':'Permintaan gagal diproses. Data belum dikonfirmasi.'})
    do_GET=handle_request
    do_POST=handle_request


def make_server(store, host='127.0.0.1', port=8080, origin=None, secure_cookie=True, registration_tenant=None):
    server=ThreadingHTTPServer((host,port),Handler)
    server.store=store
    server.origin=origin or f'http://{host}:{server.server_port}'
    server.secure_cookie=secure_cookie
    server.registration_tenant=registration_tenant
    return server


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('command',choices=['serve','seed-demo','create-user','init-program'])
    parser.add_argument('--storage',choices=['sheets','sqlite'],default=os.getenv('MITRA_STORAGE','sheets'))
    parser.add_argument('--db',default=os.getenv('MITRA_DB','mitra-pilot.sqlite3'))
    parser.add_argument('--tenant',default='demo')
    parser.add_argument('--email')
    parser.add_argument('--role',choices=['supervisor','partner'],default='supervisor')
    parser.add_argument('--partner-id',type=int)
    parser.add_argument('--host',default='127.0.0.1')
    parser.add_argument('--port',type=int,default=8080)
    args=parser.parse_args()
    if args.storage == 'sheets':
        from server.sheets_store import SheetsStore, GoogleSheetsClient
        store=SheetsStore(GoogleSheetsClient(os.environ['MITRA_SPREADSHEET_ID']))
    else:
        store=Store(args.db)  # Explicit local development/test option only.
    if args.command=='init-program':
        with store.db() as db:
            require(not db.execute('SELECT 1 FROM tenants WHERE id=?',(args.tenant,)).fetchone(), 'Program sudah ada.')
            db.execute('INSERT INTO tenants VALUES(?,?)',(args.tenant,json.dumps(dict(programName='Mitra Pemberdaya',baseMonthlyPrice=0,includedPartners=10,extraPartnerPrice=0))))
    elif args.command=='seed-demo':
        store.seed_demo(args.tenant)
    elif args.command=='create-user':
        import getpass
        store.create_user(args.tenant,text(args.email,3,254),getpass.getpass('Password (minimal 12 karakter): '),args.role,args.partner_id)
    else:
        server=make_server(store,args.host,args.port,os.getenv('MITRA_ORIGIN'),os.getenv('MITRA_DEV_HTTP')!='1',os.getenv('MITRA_REGISTRATION_TENANT'))
        print(f'Dashboard siap pada http://{args.host}:{args.port}; data hanya simulasi bila memakai seed-demo.',flush=True)
        server.serve_forever()


if __name__=='__main__':
    # SheetsStore imports this module. Keep one ApiError/Store identity under -m too.
    import sys
    sys.modules['server.app'] = sys.modules[__name__]
    main()
