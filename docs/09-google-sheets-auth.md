# Registrasi email dan database Google Sheets

Versi Android 0.3.0 (versionCode 4) mengganti pemilihan akun demo dengan formulir Masuk dan Daftar. Daftar memakai nama, email, password minimal 12 karakter, dan konfirmasi password. Pendaftaran sukses kembali ke Masuk. Akun lama tetap bisa masuk dengan email/password yang dibuat pengelola. Pendaftaran tidak memberikan peran supervisor atau akses otomatis ke debitur.

## Penyimpanan

Google Sheets menjadi satu-satunya penyimpanan persisten server pada mode `sheets`, yang kini menjadi default CLI. Semua tab harus ada sebelum server dijalankan. Tiap operasi memuat data ke SQL **di RAM**, memeriksa izin dan aturan yang sama dengan API sebelumnya, lalu mengirim seluruh perubahan dalam satu `spreadsheets.batchUpdate` atomik. Tidak ada file SQLite server pada mode ini. Mode SQLite hanya dapat diaktifkan dengan `--storage sqlite` untuk pengembangan atau sumber migrasi.

Room pada Android tetap menjadi cache akun serta antrean catatan offline. Google Sheets tetap database pusat. Foto lokal bukan isi database dan belum diunggah oleh API ini. Kredensial Google tidak dimasukkan ke APK. Password di tab `users` berupa hash scrypt dengan salt acak, token sesi berupa hash SHA-256.

| Tab | Isi |
| --- | --- |
| tenants | Program dan pengaturan |
| users | Akun, salt, hash password, peran, hubungan mitra |
| sessions | Hash token dan masa berlaku sesi |
| audit | Riwayat perubahan |
| login_attempts | Batas percobaan login dan registrasi |
| partners, debtors | Profil mitra dan binaan |
| modules, steps | Materi pembinaan |
| visits, updates, progress, followUps, payments | Kegiatan dan konfirmasi |

Tab kegiatan memakai kolom `tenant`, `key`, `data` (JSON sesuai kontrak Android). Hindari mengubah header/tab. Pengelola dapat membaca data di Sheets. Perubahan operasional melalui API agar validasi, akses lembaga, dan audit tetap berlaku.

## Aktivasi server

1. Gunakan workbook pribadi yang telah dibuat. Workbook sudah memuat program `mitra-pemberdaya`, tetapi belum berisi akun atau data debitur. Tidak ada pembuatan akun otomatis.
2. Siapkan satu server/container dengan HTTPS. Aktifkan Google Sheets API di proyek Google Cloud yang menjalankan identitas server. Berikan akses Editor workbook hanya kepada identitas layanan itu. Utamakan identitas layanan terpasang atau Workload Identity. Jika memakai JSON service account, pasang sebagai secret server di luar repositori, jangan mengirimnya lewat chat atau memasukkannya ke APK.
3. Instal dependensi: `pip install -r server/requirements.txt`. Salin variabel dari `server/.env.example` ke pengaturan hosting. Isi `MITRA_SPREADSHEET_ID`, `MITRA_REGISTRATION_TENANT=mitra-pemberdaya`, serta `MITRA_ORIGIN=https://alamat-server`. Aplikasi tidak membaca `.env` otomatis.
4. Jalankan `python -m server.app serve --host 0.0.0.0 --port 8080` di balik proxy HTTPS. Build container dari root: `docker build -f server/Dockerfile -t mitra-api .`.
5. Buat supervisor dengan `python -m server.app create-user --tenant mitra-pemberdaya --email alamat-pengelola@example.com --role supervisor`. Password diminta secara tersembunyi di terminal. Jangan menjadikan akun pendaftar sebagai supervisor otomatis.
6. Untuk workbook lain yang benar-benar kosong, buat program dahulu dengan `python -m server.app init-program --tenant mitra-pemberdaya`. Tidak perlu menjalankan ini pada workbook yang sudah memuat program tersebut.
7. Rakit Android dengan `./gradlew testDebugUnitTest assembleDebug -PmitraApiUrl=https://alamat-server/`. Untuk rilis, gunakan `bundleRelease` dengan upload key yang sama seperti versi 3. URL server bukan credential.
8. Uji di tablet: daftar → masuk → daftar binaan kosong → tetapkan binaan melalui pengelola → sinkronkan catatan → lihat baris di Sheets → keluar → login ulang. Catatan yang belum dikirim harus tetap tersimpan saat koneksi putus.

Untuk uji lokal saja: `MITRA_DEV_HTTP=1 python -m server.app serve --storage sqlite` dengan tenant registrasi yang telah dibuat melalui `seed-demo --storage sqlite`. Mode ini tidak dipakai untuk database online.

## Migrasi akun/data sebelumnya

Belum ada endpoint produksi atau database server lama yang dikonfirmasi tersedia pada sesi implementasi ini. Data demo perangkat tidak otomatis dianggap data akun terdaftar. Jika sudah ada SQLite server yang dipakai, gunakan `python -m server.migrate_to_sheets --db /path/lama.sqlite3` setelah server lama dihentikan. Migrasi menolak workbook yang sudah berisi akun/kegiatan dan memvalidasi data sebelum satu commit atomik. Salt, hash password, sesi, dan audit ikut dipindahkan sehingga password akun lama tidak berubah. Cadangkan sumber sebelum migrasi, lalu verifikasi login dan jumlah catatan. Jangan menjalankan seed-demo pada workbook operasional.

## Batas operasional pilot

Jalankan **tepat satu instance** server. Lock antar-thread dan lock proses pada host yang sama mencegah tab saling menimpa; keduanya tidak mengunci host lain atau editor manual Sheets. Hentikan server sebelum pemeliharaan manual workbook. Jangan menambahkan worker/replica atau membuat beberapa server menulis workbook yang sama. Google Sheets tidak menyediakan transaksi database lintas-request/penulis.

Setiap transaksi membaca tab database dan hanya menulis tab yang berubah. Sheets memiliki kuota per menit; mode ini ditujukan untuk pilot kecil. API yang gagal/timeout tidak diakui berhasil kepada aplikasi. Penulisan yang timeout bisa sudah diterapkan di Google; sinkronisasi kegiatan tetap memakai ID dan versi untuk deduplikasi, registrasi ulang tidak membuat email ganda. Jangan melakukan retry buta pada mutasi Google.

Pemulihan password melalui email dan verifikasi kepemilikan email belum disediakan. Registrasi masih untuk uji internal; email baru tidak membuka akses ke binaan. Lengkapi keduanya serta alur penghapusan akun dan deklarasi Data Safety sebelum memperluas distribusi publik.

## Validasi

`python -m unittest discover -s server/tests -v` menguji aturan domain, isolasi lembaga, otorisasi, registrasi, hash kredensial, pemuatan ulang sesi dari Sheets, rollback, kegagalan penulisan, request atomik, dan registrasi paralel melalui adapter transport uji. Uji Google API dengan identitas hosting dan uji perangkat end-to-end baru bisa dilakukan setelah server HTTPS diaktifkan.

Referensi API: https://developers.google.com/workspace/sheets/api/guides/batch dan https://developers.google.com/workspace/sheets/api/limits .
