# Roadmap MVP & Skrip Demo — Mitra Pemberdaya

## 1. Scope Ringkas
| Termasuk MVP | Tidak Termasuk (roadmap) |
|---|---|
| App mitra offline-first, seed data | Backend & sync nyata (kontrak sudah ada) |
| Loop: kunjungan → data usaha → modul → skor → rekomendasi | Aplikasi debitur, admin web |
| Sinyal dini rule-based | Scoring ML seleksi kohort |
| Dashboard insentif (formula transparan) | Pembayaran fee otomatis, SSO, enkripsi at-rest |
| 1 layar leaderboard (P1) | Notifikasi push, WorkManager sync |

## 2. Estimasi Fase (bersama Claude Code)
| Fase | Isi | Perkiraan |
|---|---|---|
| 0 | Skeleton, tema, Room, seed | 0,5–1 hari |
| 1 | Login → Beranda → Detail → Check-in → Update usaha | 1–2 hari |
| 2 | Modul + skor graduasi + rekomendasi | 1 hari |
| 3 | Sinyal + insentif | 0,5–1 hari |
| 4 | Polish + leaderboard + skrip demo | 0,5 hari |

## 3. Skrip Demo Hackathon (5 menit)
1. **Login sebagai "Pak Harto — Alumni Kupedes"** → tunjukkan konsep Alumni Mentor:
   debitur lulusan menjadi pembina, bukan pegawai bank.
2. **Beranda** → sorot 2 debitur ber-badge SINYAL di urutan atas: "platform memberi tahu
   mitra siapa yang harus didatangi hari ini — sebelum menunggak."
3. Buka debitur sinyal → **Check-in kunjungan** (GPS terverifikasi) → **Catat perkembangan
   usaha** dengan kondisi membaik → tunjukkan skor & status berubah real-time:
   "setiap kunjungan tercatat, terverifikasi, dan langsung menjadi sinyal bagi bank."
4. Buka debitur kandidat graduasi (skor 74) → centang langkah modul terakhir → tekan
   **Rekomendasikan Pre-Assessment Naik Kelas**: "inilah jembatan graduasi — pembinaan
   tersambung langsung ke pipeline komersial."
5. **Dashboard Insentif** → tunjukkan formula transparan fee dasar + success fee:
   "mitra dibayar mengikuti outcome — koreksi atas kegagalan BIMAS dan P4K."
6. (P1) **Leaderboard**: "mitra terbaik naik, yang buruk tereliminasi — sistem yang
   mengoreksi dirinya sendiri."

## 4. Checklist Kualitas Sebelum Demo
- [ ] Fresh install → seed jalan → semua layar berisi data.
- [ ] Mode pesawat: seluruh alur demo tetap berfungsi.
- [ ] Kill app di tengah alur → data tetap ada.
- [ ] Unit test skor/rule/fee hijau (`./gradlew test`).
- [ ] Tidak ada teks Inggris bocor di UI.
