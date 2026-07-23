# PRD — Mitra Pemberdaya (Android)

## 1. Latar Belakang
Fase pasca-pencairan kredit mikro adalah ruang kosong: petugas bank (mantri) fokus pada
akuisisi dan penagihan (±456 debitur/petugas), sehingga usaha debitur yang mulai goyah tidak
terdeteksi sampai menunggak, dan potensi suplesi/naik kelas tidak tergarap. Solusi: platform
yang mengorkestrasi **mitra eksternal** untuk membina debitur, dengan dua mekanisme kunci:
1. **Kompensasi berbasis outcome** — fee dasar + success fee mengikuti kolektibilitas dan
   graduasi kohort binaan.
2. **Jembatan graduasi eksplisit** — debitur yang menuntaskan jalur pembinaan mendapat
   reward (rebate bunga / fast-track pre-assessment suplesi).

Aplikasi Android ini adalah alat kerja utama si mitra di lapangan.

## 2. Tujuan Produk (MVP Hackathon)
- Mendemonstrasikan loop lengkap: penugasan → kunjungan terverifikasi → update data usaha →
  progres modul pembinaan → skor kesiapan graduasi → sinyal dini → insentif mitra.
- Semua berjalan offline dengan data seed; sinkronisasi disimulasikan.

## 3. Peran Pengguna
| Peran | Deskripsi | Scope MVP |
|---|---|---|
| **Mitra Pembina** | Alumni Mentor / Agen Pemberdaya / petugas lembaga mitra. Pengguna utama aplikasi. | Penuh |
| **Supervisor Mitra** | Koordinator wilayah yang memantau leaderboard & kohort. | 1 layar ringkasan (read-only) |
| Debitur | Penerima pembinaan. | Tidak ada akses aplikasi di MVP (data saja) |
| Admin Bank | Konfigurasi program, pembayaran fee. | Di luar MVP (web, nanti) |

## 4. Fitur & Prioritas
### P0 — wajib untuk demo
- **F1 Login mock** — pilih profil mitra dari seed (tanpa password sungguhan).
- **F2 Beranda Mitra** — daftar debitur binaan dengan badge status (SEHAT/PERHATIAN/SINYAL),
  ringkasan: jumlah binaan, kunjungan bulan ini, proyeksi insentif.
- **F3 Detail Debitur** — profil usaha, riwayat kunjungan, progres modul, skor graduasi,
  grafik sederhana omzet dari update terakhir.
- **F4 Check-in Kunjungan** — tombol check-in menyimpan timestamp + koordinat GPS
  (foto opsional via kamera). Kunjungan tersimpan lokal, berstatus "belum tersinkron".
- **F5 Form Update Usaha** — input cepat "neraca sederhana": omzet bulanan, HPP/biaya,
  jumlah karyawan, kondisi usaha (naik/stabil/turun), catatan. Riwayat tersimpan per debitur.
- **F6 Modul Pembinaan** — checklist kurikulum per debitur: (1) pencatatan usaha,
  (2) pemisahan keuangan usaha–rumah tangga, (3) legalitas/NIB, (4) akses pasar/digital.
  Tiap modul punya sub-langkah yang bisa dicentang dengan tanggal.
- **F7 Skor Kesiapan Graduasi** — angka 0–100 dihitung lokal (formula di §5), dengan label:
  <40 Pembinaan Awal, 40–69 Berkembang, ≥70 Siap Direkomendasikan. Tombol
  "Rekomendasikan untuk Pre-Assessment" aktif saat ≥70 (mengubah status, simulasi kirim).
- **F8 Sinyal Dini** — daftar debitur yang memicu rule: omzet turun ≥30% dari update
  sebelumnya, tidak dikunjungi >30 hari, atau kondisi usaha "turun" 2x berturut-turut.
- **F9 Dashboard Insentif** — fee dasar berjalan, estimasi success fee (formula di §5),
  riwayat kunjungan terverifikasi sebagai basis fee.

### P1 — jika waktu tersisa
- **F10 Leaderboard Mitra** (layar Supervisor) — ranking mitra: outcome per rupiah fee (mock).
- **F11 Tombol "Sinkronkan"** — simulasi sync: ubah status record lokal menjadi tersinkron,
  tampilkan ringkasan yang "terkirim".
- **F12 Mode gelap**.

### Di luar MVP (dokumentasikan sebagai roadmap, jangan dibangun)
- Integrasi data kredit/tabungan riil, scoring ML seleksi kohort, pembayaran fee otomatis,
  aplikasi debitur, admin web, notifikasi push.

## 5. Logika Bisnis Kunci
### Skor Kesiapan Graduasi (0–100)
```
skor = 40 * (modul_selesai / total_modul)
     + 30 * skor_tren_usaha        // 1.0 naik, 0.6 stabil, 0.0 turun (rata-rata 3 update terakhir)
     + 20 * skor_kunjungan         // min(1, kunjungan_90_hari / 3)
     + 10 * skor_kelengkapan_data  // min(1, jumlah_update_usaha / 3)
```
### Estimasi Success Fee Mitra (per kuartal, mock)
```
fee_dasar    = Rp25.000 x kunjungan_terverifikasi (maks 2/debitur/bulan)
success_fee  = Rp100.000 x debitur_graduasi + Rp50.000 x debitur_tetap_lancar_per_kuartal
penalti      = success_fee dipotong 50% jika >10% kohort masuk status SINYAL tanpa kunjungan tindak lanjut
```
### Rule Status Debitur
```
SINYAL     : memicu salah satu rule F8
PERHATIAN  : skor <40 ATAU belum dikunjungi 15–30 hari
SEHAT      : selain itu
```

## 6. Non-Fungsional
- Offline-first; semua fitur P0 berfungsi tanpa internet.
- Data dummy realistis Indonesia (nama, jenis usaha warung/tani/dagang, nominal rupiah).
- Aksesibilitas dasar: ukuran teks mengikuti sistem, kontras memadai.
- Tidak menyimpan PII nyata; disclaimer "data simulasi" di layar login.
