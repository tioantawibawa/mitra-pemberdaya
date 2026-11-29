# Mitra Pemberdaya — Pilot Operasional

**Perubahan 0.3.0:** halaman Masuk/Daftar dengan email dan password, akun mitra baru tanpa akses binaan otomatis, dan Google Sheets sebagai penyimpanan server utama. Room di tablet tetap menjadi cache pekerjaan offline. Akun demo tidak lagi dibuat otomatis. Aktivasi memerlukan endpoint HTTPS dan identitas server yang diberi akses ke Sheet. Panduan: [Google Sheets dan registrasi](docs/09-google-sheets-auth.md).

Versi ini menambah Tugas Hari Ini, tindak lanjut persisten, draf usaha, autentikasi dan sinkronisasi server, serta dashboard supervisor. Rekomendasi graduasi dan kondisi usaha kini dipisahkan dari hasil graduasi dan pembayaran yang dikonfirmasi lembaga.

**Panduan menjalankan, konfigurasi server/Android, skenario uji, dan batas kesiapan komersial: [docs/07-pilot-operations.md](docs/07-pilot-operations.md).**

```bash
python -m unittest discover -s server/tests -v
node --check server/static/app.js
./gradlew testDebugUnitTest assembleDebug
```

Implementasi ini untuk validasi pilot dengan data simulasi. Enkripsi database, deployment produksi, integrasi sumber data lembaga dan penagihan otomatis masih perlu diselesaikan sebelum operasional dengan data nyata.

---

## Riwayat spesifikasi prototipe

Bagian berikut mendokumentasikan baseline hackathon; status fitur terbaru mengikuti panduan pilot di atas.

### Paket Spesifikasi Aplikasi Android

Paket ini berisi seluruh kebutuhan untuk membangun prototipe aplikasi **Mitra Pemberdaya**
(platform pembinaan debitur mikro pasca-pencairan oleh mitra eksternal) bersama Claude Code.

## Cara Pakai dengan Claude Code
1. Buat folder proyek baru, salin seluruh isi paket ini ke dalamnya
   (pastikan `CLAUDE.md` ada di root — Claude Code membacanya otomatis).
2. Jalankan Claude Code di folder tersebut, lalu mulai dengan prompt:
   > "Baca CLAUDE.md dan seluruh docs/, lalu kerjakan Fase 0 sesuai urutan pengerjaan."
3. Lanjutkan fase demi fase; minta Claude Code menjalankan `./gradlew assembleDebug`
   dan test di akhir tiap fase.

## Isi Paket
- `CLAUDE.md` — instruksi kerja untuk Claude Code (aturan, urutan fase, definisi selesai)
- `docs/01-prd.md` — produk, peran, fitur, logika bisnis (skor graduasi, sinyal, fee)
- `docs/02-arsitektur.md` — stack Kotlin/Compose, struktur folder, keputusan teknis
- `docs/03-data-model.md` — skema Room + ketentuan seed data demo
- `docs/04-api-spec.md` — kontrak REST untuk backend nanti + mode mock MVP
- `docs/05-screens-flows.md` — 8 layar, alur navigasi, palet, aturan UX
- `docs/06-roadmap-mvp.md` — scope, estimasi, skrip demo 5 menit, checklist kualitas

## Status Pembangunan
- **Fase 0 — Skeleton: SELESAI.** Project Gradle (Kotlin DSL + version catalog),
  tema Material 3 (palet navy/oranye), Hilt, Room (8 entitas + DAO), seed data demo
  (3 mitra, 12 debitur binaan Pak Harto dengan riwayat 3 bulan, kurikulum 4 modul),
  navigasi antar 8 layar kosong, dan `DomainRules` (skor graduasi/sinyal/fee) beserta
  unit test. `./gradlew assembleDebug` dan `./gradlew testDebugUnitTest` hijau.
- **Fase 1 — Core loop mitra: SELESAI.** Login pilih mitra (mock) → Beranda (sapaan, 3
  StatCard, daftar debitur urut status) → Detail Debitur (tab Ringkasan/Kunjungan/Usaha +
  grafik omzet) → Check-in Kunjungan (GPS FusedLocation + foto opsional) → Form Update Usaha
  (validasi omzet/biaya). Skor & status debitur di-refresh otomatis tiap kunjungan/update
  (`RefreshDebtorStatusUseCase`). 15 unit test hijau.
- **Fase 2 — Pembinaan & graduasi: SELESAI.** Modul pembinaan (4 modul expandable, checklist
  langkah + tanggal selesai + progress bar) di tab Modul & layar standalone; rincian 4 komponen
  skor graduasi (modul/tren/kunjungan/data) sebagai bar mini di tab Ringkasan; tombol
  "Rekomendasikan Pre-Assessment Naik Kelas" (aktif skor ≥70) → dialog konfirmasi → status
  terekomendasi + snackbar simulasi. 16 unit test hijau.
- **Fase 3 — Insentif & sinyal: SELESAI.** Sinyal Dini (kartu debitur pemicu rule F8 dengan
  teks alasan "Omzet turun X%"/"N hari tanpa kunjungan"/"kondisi menurun 2x", empty state
  positif); Dashboard Insentif (total kuartal + rincian fee/success/penalti dihitung live dari
  data kohort + kartu formula transparan); Leaderboard Supervisor (ranking mitra by outcome/fee
  mock). 21 unit test hijau.
- **Fase 4 — Polish demo: SELESAI.** Mode gelap (F12, ikut sistem), loading state di semua
  layar data, empty state, tombol **Sinkronkan** (F11, simulasi LOCAL→SYNCED + ringkasan
  snackbar) di tab Profil, kartu profil mitra, audit teks UI (100% Bahasa Indonesia).
  Seluruh fase P0 + P1 selesai; 21 unit test hijau, `assembleDebug` bersih.

### Menjalankan
Butuh JDK 17 dan Android SDK (platform android-36 terpasang). Dari folder proyek:
```
./gradlew assembleDebug        # rakit APK debug
./gradlew testDebugUnitTest    # unit test logika bisnis
```
APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

## TODO Production (di luar MVP hackathon)
- **Enkripsi database at-rest** (SQLCipher / EncryptedRoom) — MVP menyimpan data
  simulasi tanpa enkripsi. Wajib sebelum menyentuh data debitur nyata.
- Ganti login mock dengan SSO internal; aktifkan `MitraApi` (Retrofit) + `POST /sync/batch`.
- WorkManager untuk sync periodik + resolusi konflik; certificate pinning; R8/obfuscation.
- Lihat `docs/02-arsitektur.md §4` untuk jalur lengkap ke production.
