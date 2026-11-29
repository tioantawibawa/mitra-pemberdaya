package id.bri.mitrapemberdaya.core.model

import kotlinx.serialization.Serializable

/** Jenis mitra pembina — docs/03-data-model.md (partner.type). */
@Serializable
enum class PartnerType { ALUMNI_MENTOR, AGEN_PEMBERDAYA, LEMBAGA }

/** Jenis usaha debitur — docs/03-data-model.md (debtor.businessType). */
@Serializable
enum class BusinessType { WARUNG, PERTANIAN, DAGANG, JASA, PRODUKSI }

/**
 * Status debitur (derived) — PRD §5.
 * Urutan enum juga menjadi prioritas tampilan: SINYAL → PERHATIAN → SEHAT.
 */
@Serializable
enum class StatusDebitur { SINYAL, PERHATIAN, SEHAT }

/** Kondisi usaha pada satu update — docs/03-data-model.md (business_update.condition). */
@Serializable
enum class BusinessCondition { NAIK, STABIL, TURUN }

/** Tipe entri buku insentif — docs/03-data-model.md (incentive_ledger.type). */
@Serializable
enum class IncentiveType { FEE_KUNJUNGAN, SUCCESS_GRADUASI, SUCCESS_LANCAR, PENALTI }

/** Status sinkronisasi record lokal. Tidak pernah ditampilkan ke pengguna. */
@Serializable
enum class SyncStatus { LOCAL, SYNCED }
