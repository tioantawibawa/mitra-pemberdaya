# Lingkup terkini

Pengguna telah mengizinkan pengembangan menuju pilot komersial. Implementasi server, autentikasi, dashboard supervisor web, dan sinkronisasi nyata kini termasuk lingkup. Gunakan `docs/07-pilot-operations.md` dan README untuk status terkini. Batas MVP di bagian historis di bawah tidak melarang pekerjaan pilot ini. Jangan memakai data pribadi nyata atau mengklaim siap produksi sebelum pekerjaan keamanan dan penerimaan selesai.

# CLAUDE.md — Instruksi Proyek: Mitra Pemberdaya (Android)

## Konteks Proyek
Aplikasi Android untuk **mitra eksternal** (bukan pegawai bank) yang membina debitur mikro
setelah pencairan pinjaman. Konsep lengkap ada di `docs/01-prd.md`. Ini prototipe hackathon
internal BRI — prioritaskan demo yang meyakinkan dan alur end-to-end yang berjalan, bukan
kesempurnaan production.

## Aturan Umum
- Bahasa UI: **Bahasa Indonesia**. Nama variabel/kode: English.
- Target: Android (minSdk 26, targetSdk 35), portrait-first.
- Stack: **Kotlin + Jetpack Compose + Material 3**, arsitektur MVVM sederhana.
- **Offline-first wajib** (mitra bekerja di area sinyal buruk): Room sebagai source of truth,
  sinkronisasi backend saat online. Untuk MVP hackathon, backend boleh berupa **fake repository
  dengan data seed** (lihat `docs/04-api-spec.md` bagian "Mode Mock").
- Dependency injection: Hilt. Async: Coroutines + Flow. Navigasi: Navigation Compose.
- Jangan menambahkan library di luar daftar pada `docs/02-arsitektur.md` tanpa alasan kuat.
- Data debitur adalah data sensitif: jangan hardcode data pribadi nyata; gunakan data dummy
  dari seed. Jangan log PII.

## Urutan Pengerjaan (ikuti bertahap, satu fase selesai & bisa di-run sebelum lanjut)
1. **Fase 0 — Skeleton**: project setup, tema (palet warna di `docs/05-screens-flows.md`),
   navigasi antar layar kosong, Hilt, Room schema dari `docs/03-data-model.md`, seed data.
2. **Fase 1 — Core loop mitra**: Login (mock) → Beranda (daftar debitur binaan + status) →
   Detail Debitur → Check-in Kunjungan (geo-tag + foto opsional) → Form Update Usaha.
3. **Fase 2 — Pembinaan & graduasi**: Modul pembinaan (checklist progres per debitur),
   Skor Kesiapan Graduasi (perhitungan lokal dari data usaha + progres modul), badge status.
4. **Fase 3 — Insentif & sinyal**: Dashboard insentif mitra (fee dasar + proyeksi success fee),
   daftar "Sinyal Dini" (rule-based dari data lokal), layar Leaderboard mitra (data mock).
5. **Fase 4 — Polish demo**: empty state, loading, ikon, dan skrip demo di `docs/06-roadmap-mvp.md`.

## Definisi Selesai per Fitur
- Bisa dibuka dari navigasi, tidak crash, state bertahan setelah kill app (Room).
- Ada minimal 1 unit test untuk logika non-UI (skor graduasi, rule sinyal dini).
- `./gradlew assembleDebug` hijau.

## Referensi Dokumen
| File | Isi |
|---|---|
| `docs/01-prd.md` | Produk, peran pengguna, fitur, prioritas MVP |
| `docs/02-arsitektur.md` | Stack, struktur modul/folder, keputusan teknis |
| `docs/03-data-model.md` | Entitas Room + relasi + seed data |
| `docs/04-api-spec.md` | Kontrak REST (untuk backend nanti) + mode mock |
| `docs/05-screens-flows.md` | Daftar layar, alur, komponen UI, palet |
| `docs/06-roadmap-mvp.md` | Scope MVP vs nanti, skrip demo hackathon |

## Hal yang JANGAN dikerjakan di MVP
- Autentikasi sungguhan / integrasi sistem internal bank (mock saja).
- Push notification, background sync scheduler (cukup tombol "Sinkronkan").
- Peran Debitur & Admin web (fokus 100% ke aplikasi Mitra; Supervisor cukup 1 layar ringkasan).
- Enkripsi database (catat sebagai TODO production di README).
