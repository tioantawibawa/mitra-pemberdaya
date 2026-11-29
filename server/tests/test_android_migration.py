"""Verify the shipped migration SQL against Room's exported schemas using SQLite."""
import json
import re
import sqlite3
import unittest
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
SCHEMAS=ROOT/'app/schemas/id.bri.mitrapemberdaya.core.database.AppDatabase'


def schema(version):
    return json.loads((SCHEMAS/f'{version}.json').read_text())['database']['entities']


def create(db, entities):
    for entity in entities:
        db.execute(entity['createSql'].replace('${TABLE_NAME}',entity['tableName']))
        for index in entity['indices']:
            db.execute(index['createSql'].replace('${TABLE_NAME}',entity['tableName']))


class AndroidMigrationTests(unittest.TestCase):
    def test_migration_preserves_work_and_matches_room_schema(self):
        db=sqlite3.connect(':memory:')
        db.execute('PRAGMA foreign_keys=ON')
        old=schema(1)
        create(db,old)
        for table in ('partner','debtor','visit'):
            entity=next(e for e in old if e['tableName']==table)
            values={f['columnName']: (1 if f['affinity']=='INTEGER' else 'simulasi')
                    for f in entity['fields'] if f['notNull']}
            values.update(id=1)
            if table=='debtor':values['recommendedAt']=100
            db.execute(f"INSERT INTO {table} ({','.join(values)}) VALUES ({','.join('?' for _ in values)})",list(values.values()))
        source=(ROOT/'app/src/main/java/id/bri/mitrapemberdaya/core/database/PilotMigration.kt').read_text()
        statements=re.findall(r'db\.execSQL\((?:"""(.*?)"""|"([^"\n]*)")\)',source,re.S)
        self.assertGreater(len(statements),8)
        for multiline,single in statements:
            db.execute(multiline or single)
        self.assertEqual((1,'RECOMMENDED',None,None),db.execute('SELECT activeAssignment,graduationStage,graduatedAt,paymentConfirmedPeriod FROM debtor').fetchone())
        self.assertEqual(0,db.execute('SELECT verified FROM visit').fetchone()[0])
        self.assertEqual(1,db.execute('SELECT COUNT(*) FROM visit').fetchone()[0])
        fresh=sqlite3.connect(':memory:');create(fresh,schema(2))
        for entity in schema(2):
            table=entity['tableName']
            # ALTER TABLE appends columns; compare by name rather than ordinal position.
            def columns(connection):
                return {r[1]:(r[2],r[3],r[5]) for r in connection.execute(f'PRAGMA table_info({table})')}
            self.assertEqual(columns(fresh),columns(db),table)
            def indices(connection):
                return {r[1]:(r[2],tuple(i[2] for i in connection.execute(f'PRAGMA index_info({r[1]})')))
                        for r in connection.execute(f'PRAGMA index_list({table})') if not r[1].startswith('sqlite_')}
            self.assertEqual(indices(fresh),indices(db),table)
            self.assertEqual(list(fresh.execute(f'PRAGMA foreign_key_list({table})')),list(db.execute(f'PRAGMA foreign_key_list({table})')),table)
        db.execute("INSERT INTO follow_up VALUES(1,1,'Pendampingan',1000,'',NULL,100,'LOCAL')")
        db.execute("INSERT INTO business_draft VALUES(1,'2026-11','0','0','1','STABIL','Catatan draf')")
        self.assertEqual('Catatan draf',db.execute('SELECT note FROM business_draft').fetchone()[0])
        self.assertEqual([],list(db.execute('PRAGMA foreign_key_check')))
        db.close();fresh.close()


if __name__=='__main__':unittest.main()
