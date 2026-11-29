"""Google Sheets is the sole durable store. SQL is used only in ephemeral RAM.

Pilot deployment: exactly one server instance; do not edit database tabs while running.
One atomic Sheets batch commits all changed tabs, including sessions and audit rows.
"""
from contextlib import contextmanager
import hashlib
import json
import os
import re
import sqlite3
import tempfile
import threading

from server.app import Store, SCHEMA, ApiError

TABLES = {
    'tenants': ('id', 'settings'),
    'users': ('id', 'tenant', 'email', 'salt', 'password', 'role', 'partner_id'),
    'sessions': ('token', 'user_id', 'expires'),
    'audit': ('id', 'tenant', 'user_id', 'at', 'event', 'ref', 'detail'),
    'login_attempts': ('key', 'count', 'reset_at'),
}
RECORD_KINDS = ('partners', 'debtors', 'modules', 'steps', 'visits', 'updates',
                'progress', 'followUps', 'payments')
TABS = {**TABLES, **{kind: ('tenant', 'key', 'data') for kind in RECORD_KINDS}}


class GoogleSheetsClient:
    def __init__(self, spreadsheet_id):
        if not re.fullmatch(r'[A-Za-z0-9_-]+', spreadsheet_id):
            raise ValueError('MITRA_SPREADSHEET_ID tidak valid.')
        import google.auth
        from google.auth.transport.requests import AuthorizedSession
        credentials, _ = google.auth.default(scopes=['https://www.googleapis.com/auth/spreadsheets'])
        self.http = AuthorizedSession(credentials)
        self.url = 'https://sheets.googleapis.com/v4/spreadsheets/' + spreadsheet_id
        self.identity = spreadsheet_id

    def load(self):
        # Read effective literal values only. Formula cells are rejected, not executed as data.
        params = [('ranges', name) for name in TABS]
        params += [('includeGridData', 'true'), ('fields', 'sheets(properties,data(rowData(values(userEnteredValue,effectiveValue))))')]
        response = self.http.get(self.url, params=params, timeout=45)
        response.raise_for_status()
        result, properties = {}, {}
        for sheet in response.json()['sheets']:
            prop = sheet['properties']
            name = prop['title']
            properties[name] = prop
            rows = []
            for row in sheet.get('data', [{}])[0].get('rowData', []):
                values = []
                for cell in row.get('values', []):
                    if 'formulaValue' in cell.get('userEnteredValue', {}):
                        raise ValueError('Formula tidak diizinkan pada tab database.')
                    value = cell.get('effectiveValue', {})
                    values.append(next(iter(value.values()), None))
                rows.append(values)
            result[name] = rows
        return result, properties

    def commit(self, changed, properties):
        requests = []
        for name, rows in changed.items():
            prop = properties[name]
            row_count = max(prop['gridProperties']['rowCount'], len(rows))
            col_count = len(TABS[name])
            if row_count > prop['gridProperties']['rowCount']:
                requests.append({'appendDimension': {'sheetId':prop['sheetId'], 'dimension':'ROWS',
                    'length':row_count-prop['gridProperties']['rowCount']}})
            cells = [{'values':[{'userEnteredValue': {} if value is None else
                        {'numberValue':value} if type(value) in (float,int) else
                        {'stringValue':str(value)}} for value in row]} for row in rows]
            # Bounded range clears deleted trailing rows too; formatting remains intact.
            requests.append({'updateCells': {'range': {'sheetId':prop['sheetId'],
                'startRowIndex':0, 'endRowIndex':row_count, 'startColumnIndex':0,
                'endColumnIndex':col_count}, 'rows':cells, 'fields':'userEnteredValue'}})
        body = {'requests':requests}
        if len(json.dumps(body).encode()) > 1_900_000:
            raise ApiError('Database pilot terlalu besar. Arsipkan data sebelum melanjutkan.', 503)
        # Never blindly retry a timed-out write: it may already have committed remotely.
        response = self.http.post(self.url + ':batchUpdate', json=body, timeout=45)
        response.raise_for_status()


class SheetsStore(Store):
    def __init__(self, client):
        self.client = client
        self.lock = threading.RLock()
        # Prevent a second process on this host from writing the same workbook.
        # Multi-host deployments are unsupported and must remain scaled to one instance.
        import fcntl
        key = hashlib.sha256(client.identity.encode()).hexdigest()
        self.lease = open(os.path.join(tempfile.gettempdir(), 'mitra-sheets-'+key+'.lock'), 'a')
        try:
            fcntl.flock(self.lease, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            self.lease.close()
            raise RuntimeError('Workbook ini sudah digunakan server lain.') from None

    def close(self):
        self.lease.close()

    @contextmanager
    def db(self):
        with self.lock:
            rows, properties = self.client.load()
            db = sqlite3.connect(':memory:')
            db.row_factory = sqlite3.Row
            try:
                db.executescript(SCHEMA)
                for name, headers in TABS.items():
                    values = rows.get(name)
                    if not values or tuple(values[0]) != headers:
                        raise ValueError('Skema tab database tidak sesuai: '+name)
                    for row in values[1:]:
                        if not any(value is not None and value != '' for value in row):
                            continue
                        if len(row) > len(headers):
                            raise ValueError('Kolom berlebih pada tab '+name)
                        record = list(row) + [None] * (len(headers)-len(row))
                        if name in RECORD_KINDS:
                            db.execute('INSERT INTO records VALUES(?,?,?,?)', (record[0],name,*record[1:]))
                        else:
                            db.execute('INSERT INTO '+name+' VALUES('+','.join('?' for _ in headers)+')',record)
                db.commit()
                before = self.dump(db)
                yield db
                after = self.dump(db)
                changed = {name:value for name,value in after.items() if value != before[name]}
                if changed:
                    self.client.commit(changed, properties)
            finally:
                db.close()  # Exceptions discard the whole in-memory transaction, with no remote write.

    @staticmethod
    def dump(db):
        result = {name: [list(headers)] + [list(row) for row in
            db.execute('SELECT * FROM '+name+' ORDER BY 1')] for name,headers in TABLES.items()}
        for kind in RECORD_KINDS:
            result[kind] = [list(TABS[kind])] + [list(row) for row in db.execute(
                'SELECT tenant,key,data FROM records WHERE kind=? ORDER BY tenant,key',(kind,))]
        unknown = db.execute('SELECT DISTINCT kind FROM records').fetchall()
        if any(row[0] not in RECORD_KINDS for row in unknown):
            raise ValueError('Jenis data belum didukung oleh skema Sheets.')
        return result
