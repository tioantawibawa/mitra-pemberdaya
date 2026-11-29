"""One-time, explicit migration. Stop all application writers before invoking."""
import argparse
import os
from server.app import Store, require
from server.sheets_store import SheetsStore, GoogleSheetsClient, TABLES


def migrate(source, destination):
    with source.db() as old:
        data = {table:[tuple(row) for row in old.execute('SELECT * FROM '+table)]
                for table in (*TABLES, 'records')}
    with destination.db() as new:
        for table in (*TABLES, 'records'):
            if table != 'tenants':
                require(not new.execute('SELECT 1 FROM '+table+' LIMIT 1').fetchone(),
                        'Tujuan harus kosong. Migrasi dibatalkan.')
        new.execute('DELETE FROM tenants')
        for table,rows in data.items():
            if rows:
                new.executemany('INSERT INTO '+table+' VALUES('+','.join('?' for _ in rows[0])+')',rows)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--db',required=True)
    args = parser.parse_args()
    require(os.path.isfile(args.db),'Database sumber tidak ditemukan.')
    target = SheetsStore(GoogleSheetsClient(os.environ['MITRA_SPREADSHEET_ID']))
    try:
        migrate(Store(args.db),target)
        print('Migrasi berhasil. Verifikasi login dan jumlah catatan sebelum menjalankan server.')
    finally:
        target.close()


if __name__ == '__main__': main()
