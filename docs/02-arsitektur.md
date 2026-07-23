# Arsitektur — Mitra Pemberdaya (Android)

## 1. Stack
| Lapisan | Pilihan | Catatan |
|---|---|---|
| Bahasa | Kotlin 2.x | |
| UI | Jetpack Compose + Material 3 | Satu activity, Navigation Compose |
| Arsitektur | MVVM + Repository | ViewModel per layar; UiState via StateFlow |
| DI | Hilt | |
| Database lokal | Room (source of truth) | Skema di `03-data-model.md` |
| Network | Retrofit + kotlinx.serialization | MVP: implementasi FakeRepository, Retrofit interface disiapkan |
| Async | Coroutines + Flow | |
| Lokasi | Google Play Services FusedLocationProvider | Runtime permission ACCESS_FINE_LOCATION |
| Kamera/foto | ActivityResultContracts.TakePicture | Simpan ke filesDir, path di Room |
| Chart | Compose Canvas sederhana (garis omzet) | Jangan tambah lib chart berat |
| Test | JUnit + kotlinx-coroutines-test | Fokus: skor graduasi, rule sinyal, kalkulasi fee |

Versi: minSdk 26, targetSdk 35, JDK 17, AGP terbaru stabil, Gradle Kotlin DSL + version catalog.

## 2. Struktur Modul (single-module, package by feature)
```
app/src/main/java/id/bri/mitrapemberdaya/
├── MainActivity.kt
├── MitraApp.kt                     // @HiltAndroidApp
├── core/
│   ├── database/                   // AppDatabase, DAO, converters, SeedDataInitializer
│   ├── model/                      // domain models + enums (StatusDebitur, dll.)
│   ├── network/                    // Retrofit api interface (belum dipakai di MVP), DTO
│   ├── repository/                 // interfaces + impl (RoomRepository = default)
│   ├── di/                         // Hilt modules
│   └── ui/                         // theme, warna, komponen bersama (StatusBadge, StatCard)
├── feature/
│   ├── login/                      // LoginScreen, LoginViewModel
│   ├── home/                       // beranda mitra
│   ├── debtor/                     // detail debitur (tab: Profil, Kunjungan, Modul, Usaha)
│   ├── visit/                      // check-in kunjungan
│   ├── business/                   // form & riwayat update usaha
│   ├── module/                     // checklist modul pembinaan
│   ├── signal/                     // daftar sinyal dini
│   ├── incentive/                  // dashboard insentif
│   └── supervisor/                 // leaderboard (P1)
└── navigation/                     // NavHost, routes sealed class
```

## 3. Keputusan Teknis
1. **Room = source of truth.** UI hanya membaca Flow dari DAO. Semua tulis → Room dengan
   kolom `syncStatus` (LOCAL / SYNCED). Tombol "Sinkronkan" (P1) meng-update kolom ini.
2. **Skor & rule dihitung di layer domain** (use case murni, tanpa dependensi Android) agar
   mudah diunit-test dan formulanya bisa dikutip saat presentasi.
3. **Seed data dijalankan sekali** saat first-launch (DataStore flag): 1 mitra login default,
   ±12 debitur dengan variasi status, riwayat kunjungan & update usaha 3 bulan ke belakang
   supaya grafik, sinyal, dan skor langsung hidup saat demo.
4. **Lokasi**: jika permission ditolak, check-in tetap boleh dengan koordinat null + label
   "tanpa lokasi" (jangan blokir demo).
5. **Navigasi**: routes typed sealed class; argumen cukup `debtorId: Long`.
6. **Tema**: warna di `05-screens-flows.md`; dukung dynamic type; dark mode P1.

## 4. Jalur ke Production (dokumentasi, bukan MVP)
- Ganti FakeAuth dengan SSO internal; Repository Retrofit → backend (kontrak `04-api-spec.md`).
- WorkManager untuk sync periodik + konflik resolution (server-wins utk master, client-wins utk draft).
- SQLCipher/EncryptedRoom, certificate pinning, obfuscation R8.
- Modularisasi per feature bila tim membesar.
