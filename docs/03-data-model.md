# Data Model (Room) — Mitra Pemberdaya

Semua tabel punya kolom audit: `createdAt: Long`, `updatedAt: Long`,
`syncStatus: String` (LOCAL|SYNCED). PK `id: Long` autoGenerate kecuali disebut lain.

## 1. Entitas

### partner (Mitra Pembina)
| Kolom | Tipe | Catatan |
|---|---|---|
| id | Long PK | |
| name | String | |
| type | String enum | ALUMNI_MENTOR, AGEN_PEMBERDAYA, LEMBAGA |
| region | String | mis. "Jakarta Timur" |
| phone | String | dummy |
| certifiedAt | Long? | tanggal sertifikasi |

### debtor (Debitur Binaan)
| Kolom | Tipe | Catatan |
|---|---|---|
| id | Long PK | |
| partnerId | Long FK→partner | mitra yang membina |
| name | String | dummy |
| businessName | String | "Warung Bu Sari" |
| businessType | String enum | WARUNG, PERTANIAN, DAGANG, JASA, PRODUKSI |
| loanProduct | String | mis. "KUR Mikro" (label saja) |
| plafon | Long | rupiah |
| disbursedAt | Long | tanggal cair |
| address | String | dummy singkat |
| lat, lng | Double? | lokasi usaha (untuk jarak, opsional) |
| status | String enum | SEHAT, PERHATIAN, SINYAL — *derived, di-refresh use case* |
| graduationScore | Int | 0–100 — *derived, di-refresh use case* |
| recommendedAt | Long? | terisi saat direkomendasikan pre-assessment |

### visit (Kunjungan)
| Kolom | Tipe | Catatan |
|---|---|---|
| id | Long PK | |
| debtorId | Long FK | |
| partnerId | Long FK | |
| visitedAt | Long | |
| lat, lng | Double? | dari GPS saat check-in |
| photoPath | String? | file lokal |
| note | String? | |
| verified | Boolean | MVP: true jika ada koordinat |

### business_update (Update Usaha / "neraca sederhana")
| Kolom | Tipe | Catatan |
|---|---|---|
| id | Long PK | |
| debtorId | Long FK | |
| periodMonth | String | "2026-07" |
| revenue | Long | omzet bulanan (Rp) |
| cost | Long | HPP + biaya (Rp) |
| employees | Int | |
| condition | String enum | NAIK, STABIL, TURUN |
| note | String? | |

### coaching_module (Master Modul) — seed statis
| Kolom | Tipe |
|---|---|
| id | Long PK |
| title | String |
| orderIndex | Int |

Seed: 1 Pencatatan Usaha · 2 Pemisahan Keuangan · 3 Legalitas & NIB · 4 Akses Pasar & Digital.
Tiap modul punya 3 langkah di `coaching_step` (id, moduleId, title, orderIndex).

### coaching_progress (Progres per Debitur)
| Kolom | Tipe | Catatan |
|---|---|---|
| id | Long PK | |
| debtorId | Long FK | |
| stepId | Long FK→coaching_step | |
| completedAt | Long? | null = belum |

### incentive_ledger (Buku Insentif Mitra)
| Kolom | Tipe | Catatan |
|---|---|---|
| id | Long PK | |
| partnerId | Long FK | |
| type | String enum | FEE_KUNJUNGAN, SUCCESS_GRADUASI, SUCCESS_LANCAR, PENALTI |
| amount | Long | rupiah, penalti negatif |
| refId | Long? | id kunjungan/debitur terkait |
| period | String | "2026-Q3" |

## 2. Relasi
partner 1—N debtor 1—N visit / business_update / coaching_progress;
coaching_module 1—N coaching_step 1—N coaching_progress;
partner 1—N incentive_ledger.

## 3. Ketentuan Seed (SeedDataInitializer)
- 1 partner default (Alumni Mentor, "Pak Harto — Alumni Kupedes 2019") + 2 partner lain
  untuk leaderboard.
- 12 debtor variatif: 7 SEHAT, 3 PERHATIAN, 2 SINYAL; plafon Rp10–50 jt; disbursedAt
  tersebar 1–8 bulan lalu.
- business_update 3 bulan terakhir per debitur; buat 2 debitur dengan omzet turun ≥30%
  (pemicu sinyal) dan 3 debitur tren naik (kandidat graduasi, skor ≥70 setelah modul).
- visit historis 0–5 per debitur; pastikan ada yang >30 hari tak dikunjungi.
- coaching_progress: kandidat graduasi selesai ≥10 dari 12 langkah.
- incentive_ledger terisi contoh kuartal berjalan supaya dashboard tidak kosong.

## 4. Catatan Derivasi
`status` dan `graduationScore` dihitung `RefreshDebtorStatusUseCase` dan dipanggil setelah:
insert visit, insert business_update, toggle coaching_progress, dan saat app start.
Formula mengikuti PRD §5 — jadikan konstanta di satu file `DomainRules.kt` agar mudah dikutip.
