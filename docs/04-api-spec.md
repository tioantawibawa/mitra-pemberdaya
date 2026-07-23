# Spesifikasi API — Mitra Pemberdaya

> **Mode Mock (MVP hackathon):** aplikasi TIDAK memanggil jaringan. Interface Retrofit di
> bawah tetap dibuat (`core/network/MitraApi.kt`) tapi implementasi repository default =
> Room + seed. Ini memudahkan swap ke backend nyata nanti tanpa mengubah ViewModel.

Base URL (nanti): `https://api.mitrapemberdaya.internal/v1`
Auth (nanti): Bearer JWT dari SSO; MVP: header diabaikan.
Format: JSON, snake_case, timestamp epoch millis. Error: `{ "code": string, "message": string }`.

## Endpoints

### Auth & Profil
| Method | Path | Deskripsi |
|---|---|---|
| POST | /auth/login | body `{username, password}` → `{token, partner}` |
| GET | /partners/me | profil mitra + ringkasan (jumlah binaan, insentif berjalan) |

### Penugasan & Debitur
| Method | Path | Deskripsi |
|---|---|---|
| GET | /partners/me/debtors | daftar debitur binaan (+status, skor) |
| GET | /debtors/{id} | detail debitur + agregat |
| POST | /debtors/{id}/recommendation | rekomendasi pre-assessment graduasi; body `{score, note}` |

### Kunjungan
| Method | Path | Deskripsi |
|---|---|---|
| POST | /debtors/{id}/visits | `{visited_at, lat, lng, note, photo_base64?}` → visit tercatat |
| GET | /debtors/{id}/visits | riwayat |

### Update Usaha & Modul
| Method | Path | Deskripsi |
|---|---|---|
| POST | /debtors/{id}/business-updates | `{period_month, revenue, cost, employees, condition, note}` |
| GET | /debtors/{id}/business-updates | riwayat (untuk grafik) |
| GET | /coaching/modules | master modul + langkah |
| PUT | /debtors/{id}/coaching-steps/{stepId} | `{completed: bool}` |

### Sinyal & Insentif
| Method | Path | Deskripsi |
|---|---|---|
| GET | /partners/me/signals | daftar sinyal dini kohort binaan |
| GET | /partners/me/incentives?period=2026-Q3 | ledger + total per tipe |
| GET | /leaderboard?region=... | ranking mitra (Supervisor) |

### Sinkronisasi (desain untuk production)
| Method | Path | Deskripsi |
|---|---|---|
| POST | /sync/batch | kirim array mutasi lokal `{entity, op, payload, client_id}`; balasan mapping client_id→server_id |
| GET | /sync/delta?since={ts} | tarik perubahan server |

## Kontrak Objek Utama (ringkas)
```json
Debtor {
  "id": 1, "name": "...", "business_name": "...", "business_type": "WARUNG",
  "plafon": 25000000, "disbursed_at": 0, "status": "SEHAT",
  "graduation_score": 72, "last_visit_at": 0, "recommended_at": null
}
Visit { "id":1, "debtor_id":1, "visited_at":0, "lat":-6.2, "lng":106.8, "verified":true, "note":"..." }
BusinessUpdate { "id":1, "debtor_id":1, "period_month":"2026-07", "revenue":9000000,
  "cost":6500000, "employees":1, "condition":"NAIK", "note":"..." }
IncentiveEntry { "type":"FEE_KUNJUNGAN", "amount":25000, "period":"2026-Q3", "ref_id":10 }
```

## Aturan Server-side yang Direplikasi Lokal di MVP
Status debitur, skor graduasi, rule sinyal, dan kalkulasi fee mengikuti PRD §5 — di production
dihitung server; di MVP dihitung `DomainRules.kt` agar demo konsisten.
