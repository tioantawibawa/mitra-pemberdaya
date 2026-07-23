# Layar & Alur — Mitra Pemberdaya

## 1. Identitas Visual
- Primary: `#00437A` (navy) · Secondary: `#0060A9` (biru) · Accent: `#F37021` (oranye)
- Latar: putih / `#F4F8FC` untuk kartu · Sukses `#1E8A5A` · Bahaya `#C0392B`
- Status badge: SEHAT hijau, PERHATIAN oranye, SINYAL merah (chip berisi teks)
- Font: default Material (Roboto). Angka rupiah format `Rp25.000.000` (NumberFormat id-ID).
- Nada bahasa UI: hangat & operasional ("Kunjungi", "Catat Perkembangan", "Rekomendasikan").

## 2. Peta Navigasi
```
Login ─▶ Home (bottom nav: Beranda · Sinyal · Insentif · Profil)
              │
              ├─▶ DebtorDetail (tab: Ringkasan · Kunjungan · Modul · Usaha)
              │        ├─▶ VisitCheckIn (sheet/layar)
              │        ├─▶ BusinessUpdateForm
              │        └─▶ ModuleChecklist
              ├─▶ SignalList ─▶ DebtorDetail
              ├─▶ IncentiveDashboard
              └─▶ Profil ─▶ SupervisorLeaderboard (P1, entri dari menu)
```

## 3. Spesifikasi Layar

### S1 Login (mock)
Logo + judul + dropdown pilih mitra (dari seed) + tombol Masuk.
Footer kecil: "Prototipe hackathon — seluruh data adalah simulasi."

### S2 Beranda
- Header: sapaan nama mitra + region.
- 3 StatCard: `Debitur Binaan`, `Kunjungan Bulan Ini`, `Proyeksi Insentif` (Rp).
- Daftar debitur (LazyColumn): avatar inisial, nama usaha, chip status, skor graduasi
  (progress kecil), teks "Terakhir dikunjungi X hari lalu". Urut: SINYAL → PERHATIAN → SEHAT.
- FAB tidak perlu; aksi ada di detail.

### S3 Detail Debitur — tab Ringkasan
- Kartu profil: nama, usaha, jenis, plafon, tanggal cair, alamat.
- Kartu skor: angka besar 0–100 + label + progress bar; breakdown 4 komponen skor
  (modul/tren/kunjungan/data) sebagai bar mini — *ini momen demo untuk direksi*.
- Tombol utama: `Check-in Kunjungan` · `Catat Perkembangan Usaha`.
- Jika skor ≥70 dan belum direkomendasikan: tombol oranye
  `Rekomendasikan Pre-Assessment Naik Kelas` → dialog konfirmasi → status berubah,
  snackbar "Rekomendasi terkirim (simulasi)".

### S3a tab Kunjungan
Timeline kunjungan (tanggal, verified icon jika ber-GPS, catatan, thumbnail foto).

### S3b tab Modul
4 modul expandable; tiap langkah checkbox + tanggal selesai otomatis. Progress bar per modul.

### S3c tab Usaha
Grafik garis omzet vs biaya (3–6 titik, Canvas sederhana) + daftar update per bulan
dengan chip kondisi (NAIK/STABIL/TURUN).

### S4 Check-in Kunjungan
Menampilkan nama debitur, jam sekarang, status GPS (mengambil / didapat / tanpa lokasi),
tombol ambil foto (opsional), field catatan, tombol `Simpan Kunjungan`.
Setelah simpan → kembali ke detail + snackbar; skor & status di-refresh.

### S5 Form Update Usaha
Field: bulan (default bulan berjalan), omzet, biaya, karyawan, kondisi (segmented button),
catatan. Validasi: omzet & biaya > 0. Simpan → refresh skor/status/sinyal.

### S6 Sinyal Dini
Daftar kartu merah/oranye: nama debitur, jenis sinyal ("Omzet turun 34%",
"31 hari tanpa kunjungan"), tombol `Tindak Lanjuti` → DebtorDetail.
Empty state positif: "Tidak ada sinyal — kohort binaan Anda sehat 🎉".

### S7 Dashboard Insentif
- Total kuartal berjalan (angka besar) + breakdown per tipe (fee kunjungan, success
  graduasi, success lancar, penalti) sebagai list.
- Kartu penjelasan formula singkat (transparansi = fitur, sesuai narasi outcome-based).

### S8 Leaderboard (P1)
Tabel ranking mitra region: nama, binaan, % lancar, graduasi, "outcome per Rp fee".

## 4. Komponen Bersama
`StatusBadge(status)`, `StatCard(title, value, icon)`, `ScoreRing/Bar(score)`,
`SectionHeader(text)`, `EmptyState(icon, text)`, `RupiahText(amount)`.

## 5. Aturan UX
- Semua aksi tulis memberi umpan balik snackbar dan bekerja offline.
- Jangan pernah menampilkan istilah teknis (syncStatus, dll.) ke pengguna.
- Maks 2 tap dari Beranda ke aksi inti (check-in / catat usaha).
