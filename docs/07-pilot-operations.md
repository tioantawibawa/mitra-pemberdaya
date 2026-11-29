# Pilot operasional dan monetisasi

Sejak 0.3.0, gunakan [panduan Google Sheets dan registrasi](09-google-sheets-auth.md) untuk penyimpanan online. Contoh SQLite di bawah khusus pengembangan lokal. Pemilihan akun demo pada Android telah diganti formulir Masuk/Daftar.

Implementasi ini menambah perangkat untuk menjalankan dan mengevaluasi pilot berbayar. Harga masih dikonfigurasi manual; belum ada penagihan otomatis atau integrasi sistem bank. Gunakan data simulasi sampai pekerjaan keamanan dan operasional di bagian akhir selesai.

## Yang tersedia

- Android: Tugas Hari Ini, tenggat dan hasil tindak lanjut yang persisten, draf perkembangan usaha, pencatatan periode yang sama tanpa duplikasi, alur kunjungan langsung ke pencatatan usaha.
- Android: autentikasi email/password dan registrasi; token dienkripsi dengan Android Keystore; data Room tetap dapat dikerjakan offline setelah login pertama.
- Sinkronisasi jaringan nyata: antrean LOCAL baru diakui setelah API berhasil; pengakuan memperhatikan versi agar edit saat pengiriman tidak tertimpa. Batch dibatasi 900 catatan. Kirim otomatis saat aplikasi aktif atau jaringan kembali tersedia; tombol kirim ulang ada di Profil.
- Penugasan: server membatasi akses berdasarkan lembaga, peran, dan mitra. Cache binaan yang telah dialihkan disembunyikan saat koneksi berikutnya; catatan belum terkirim dipertahankan dan diberi pemberitahuan di Profil. Supervisor dapat memulihkan penugasan untuk mengirimnya.
- Supervisor web: penugasan, pemeriksaan kunjungan, tahap graduasi, konfirmasi pembayaran lembaga, indikator hasil, ekspor CSV, log perubahan, dan pengaturan harga langganan pilot.
- Server Python/Google Sheets (SQLite khusus pengembangan): password dengan scrypt, sesi kedaluwarsa 8 jam, pencabutan sesi, pembatasan percobaan masuk, transaksi batch atomik, pemeriksaan versi, cookie HttpOnly dan SameSite, pemeriksaan asal permintaan, tanpa log payload pribadi.
- Binaan yang belum pernah dikunjungi masuk sinyal awal, konsisten antara server dan Android.
- Migrasi Room versi 1 → 2 mempertahankan data; koordinat lama tidak lagi dianggap persetujuan fee.

## Jalankan server dan dashboard

Contoh pengembangan lokal memakai Python 3.11 atau lebih baru tanpa dependency tambahan. Mode Sheets memerlukan `server/requirements.txt`. Dari root repository:

```bash
python -m server.app seed-demo --storage sqlite --db mitra-pilot.sqlite3 --tenant demo
python -m server.app create-user --storage sqlite --db mitra-pilot.sqlite3 --tenant demo --email supervisor@example.test --role supervisor
python -m server.app create-user --storage sqlite --db mitra-pilot.sqlite3 --tenant demo --email mitra@example.test --role partner --partner-id 1
MITRA_DEV_HTTP=1 python -m server.app serve --storage sqlite --db mitra-pilot.sqlite3 --port 8080
```

Password ditanyakan interaktif, minimal 12 karakter; tidak ada password bawaan. `seed-demo` harus dipanggil secara eksplisit, hanya sekali untuk tenant baru. Tenant lain dapat dibuat dengan identifier berbeda; data demo masing-masing terpisah. Dashboard lokal: `http://127.0.0.1:8080`. Masuk dengan akun supervisor. Akun mitra dipakai di Android.

`MITRA_DEV_HTTP=1` hanya untuk loopback atau lingkungan uji terisolasi. Untuk reverse proxy HTTPS, pertahankan cookie Secure (default), bind server ke loopback, dan set `MITRA_ORIGIN=https://domain-pilot-anda`. Python HTTP server ini bukan server publik yang sudah diperkuat. Database dan backup perlu volume terenkripsi serta pembatasan akses.

## Jalankan Android

Butuh JDK 17, Android SDK platform 36 dan build-tools 36.0.0. Isi `local.properties` sesuai lokasi SDK lokal.

```bash
# Tanpa URL, halaman akun tampil tetapi layanan login/daftar belum aktif.
./gradlew testDebugUnitTest assembleDebug

# Emulator Android → server di komputer yang sama.
./gradlew assembleDebug -PmitraApiUrl=http://10.0.2.2:8080/

# Pilot pada perangkat sungguhan, setelah host HTTPS tersedia.
./gradlew assembleDebug -PmitraApiUrl=https://domain-pilot-anda/
```

Build debug mengizinkan HTTP untuk pengujian lokal; build release menolak cleartext. Login pertama membutuhkan koneksi. Setelah login pertama, gunakan **Lanjutkan pekerjaan tersimpan** untuk bekerja tanpa internet. Token kedaluwarsa perlu login ulang sebelum mengirim; password tidak disimpan. Perubahan akun dengan catatan belum terkirim ditolak untuk mencegah penghapusan pekerjaan lama.

Sinkronisasi berjalan selama proses aplikasi aktif, bukan scheduler background yang dijamin berjalan setelah aplikasi dimatikan. Foto tetap lokal dan tidak diunggah; supervisor memeriksa koordinat, catatan, dan konfirmasi lapangan. Konflik versi ditolak (HTTP 409), catatan lokal tetap tersimpan. Penyelesaian konflik lintas perangkat belum mempunyai layar khusus; gunakan satu perangkat aktif per mitra dalam pilot dan investigasi dengan supervisor sebelum mengganti data.

## Arti angka dan persetujuan

| Konsep | Bukti/aturan |
| --- | --- |
| GPS tercatat | Ada koordinat; belum berhak fee |
| Kunjungan disetujui | Supervisor memeriksa bukti dan memberi alasan; baru masuk estimasi fee |
| Direkomendasikan | Skor kesiapan minimal 70; bukan hasil graduasi |
| Graduasi terkonfirmasi | Tahap berurutan RECOMMENDED → REVIEWED → APPROVED → GRADUATED, dengan alasan keputusan |
| Pembayaran lancar | Konfirmasi terpisah dari lembaga untuk periode YYYY-Qn; tidak diturunkan dari status usaha SEHAT |
| Pendapatan aplikasi | Biaya dasar langganan + kelebihan mitra aktif bulanan; terpisah dari insentif pembina |

Fee pilot: Rp25.000/kunjungan disetujui (maksimal 2/binaan/bulan); Rp100.000/graduasi terkonfirmasi pada kuartal berjalan; Rp50.000/konfirmasi pembayaran lancar per kuartal. Success fee dipotong 50% bila >10% binaan memiliki sinyal tanpa tindak lanjut selesai. Angka masih estimasi; belum settlement, invoice, pajak, atau pencairan. Batas periode perhitungan server dan Android menggunakan Asia/Jakarta.

Harga langganan default nol, bukan harga pasar yang tervalidasi. Supervisor dapat menetapkan harga dasar, jumlah mitra termasuk, dan harga kelebihan mitra. Mitra aktif = setidaknya satu kunjungan pada bulan berjalan. Tindak lanjut disimpan sebagai rencana terbaru per binaan; perubahan terdahulu tercatat di audit server setelah sinkronisasi. Jumlah tindak lanjut selesai menggambarkan rencana terbaru, bukan seluruh riwayat tindakan.

## Uji penerimaan pilot

1. Buat akun supervisor dan mitra, lalu masuk di web dan Android mode server.
2. Matikan koneksi Android; simpan kunjungan, ubah perkembangan usaha, simpan rencana tindak lanjut. Keluar-masuk layar perkembangan: draf yang belum disimpan dipulihkan.
3. Nyalakan koneksi; pastikan catatan terkirim. Coba kirim ulang: tidak menambah kunjungan duplikat.
4. Periksa kunjungan di dashboard. GPS saja tidak menambah fee; persetujuan supervisor menambahnya dengan batas per bulan.
5. Lengkapi pembinaan debitur demo #2 dan rekomendasikan. Pastikan belum ada fee graduasi sampai supervisor mengonfirmasi tahap terakhir.
6. Catat hasil tindak lanjut, lalu selesai. Pastikan supervisor melihat hasilnya setelah pengiriman.
7. Ubah penugasan. Saat perangkat lama terhubung, binaan hilang dari daftar aktif; catatan tertunda tetap dipertahankan.
8. Ekspor CSV. Cocokkan periode, total binaan, sinyal, graduasi, dan estimasi fee terhadap data sumber.

## Pemeriksaan otomatis

```bash
python -m unittest discover -s server/tests -v
node --check server/static/app.js
./gradlew testDebugUnitTest assembleDebug
```

GitHub Actions menjalankan pemeriksaan server dan Android serta menyiapkan APK demo dan APK untuk emulator. Itu baru akan berjalan setelah perubahan diunggah ke GitHub.

## Sebelum memakai data nyata dan menagih pelanggan

- Enkripsi database Room (termasuk draf/foto) dan server/backup; uji pemulihan, retensi dan penghapusan data.
- Tinjauan izin data dan prosedur persetujuan lembaga/debitur; penetapan tanggung jawab pengelola data.
- Deployment HTTPS, monitoring, pemulihan bencana, pencabutan akses perangkat, pengelolaan akun dan reset password; SSO/MFA sesuai kebutuhan lembaga.
- Integrasi sumber pembayaran/graduasi resmi; konfirmasi supervisor sekarang masih manual dengan jejak audit.
- Pengujian Android di perangkat nyata: mode pesawat, force-stop, migrasi instalasi lama, perpindahan penugasan, kamera/GPS, aksesibilitas, dan konflik beberapa perangkat.
- Perhitungan insentif final, pembekuan periode, proses sanggah, penagihan/invoice dan pembayaran, serta aturan atribusi ketika binaan berpindah mitra.
- Impor data lembaga, konfigurasi kurikulum lewat UI, dan alur pengelolaan banyak program per lembaga belum disediakan. Saat ini satu tenant adalah satu program.

Langkah komersial setelah penerimaan teknis: jalankan pilot terbatas dengan satu lembaga, harga dan cakupan disepakati, ukur penggunaan mingguan, waktu administrasi dan penyelesaian sinyal. Klaim dampak pada tunggakan memerlukan data pembayaran dan rancangan evaluasi yang memadai; jumlah kunjungan saja bukan bukti penurunan risiko kredit.
