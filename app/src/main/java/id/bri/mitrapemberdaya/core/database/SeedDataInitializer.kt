package id.bri.mitrapemberdaya.core.database

import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.database.dao.BusinessUpdateDao
import id.bri.mitrapemberdaya.core.database.dao.CoachingDao
import id.bri.mitrapemberdaya.core.database.dao.DebtorDao
import id.bri.mitrapemberdaya.core.database.dao.IncentiveDao
import id.bri.mitrapemberdaya.core.database.dao.PartnerDao
import id.bri.mitrapemberdaya.core.database.dao.VisitDao
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingModuleEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingProgressEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingStepEntity
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.database.entity.IncentiveLedgerEntity
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.BusinessType
import id.bri.mitrapemberdaya.core.model.IncentiveType
import id.bri.mitrapemberdaya.core.model.PartnerType
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mengisi data demo sekali saat first-launch (docs/03-data-model.md §3, docs/02-arsitektur.md §3).
 * Status & skor debitur dihitung dari data seed via [DomainRules] agar konsisten dengan PRD §5.
 */
@Singleton
class SeedDataInitializer @Inject constructor(
    private val partnerDao: PartnerDao,
    private val debtorDao: DebtorDao,
    private val visitDao: VisitDao,
    private val businessUpdateDao: BusinessUpdateDao,
    private val coachingDao: CoachingDao,
    private val incentiveDao: IncentiveDao,
    private val prefs: AppPreferences,
) {
    private val now = System.currentTimeMillis()
    private val periods = listOf("2026-05", "2026-06", "2026-07") // oldest → newest
    private val quarter = "2026-Q3"

    suspend fun seedIfNeeded() {
        if (prefs.isSeedDone() && partnerDao.count() > 0) return
        if (partnerDao.count() > 0) {
            prefs.setSeedDone(true)
            return
        }
        seedPartners()
        seedCoachingCurriculum()
        seedPrimaryCohort()
        seedLeaderboardCohorts()
        seedIncentives()
        prefs.setSeedDone(true)
    }

    // ---- Partners ----
    private suspend fun seedPartners() {
        partnerDao.insertAll(
            listOf(
                PartnerEntity(
                    id = 1, name = "Pak Harto — Alumni Kupedes 2019",
                    type = PartnerType.ALUMNI_MENTOR, region = "Jakarta Timur",
                    phone = "0812-0000-0001", email = "pak.harto@demo.mitra", certifiedAt = daysAgo(400),
                ),
                PartnerEntity(
                    id = 2, name = "Bu Lastri — Agen Pemberdaya",
                    type = PartnerType.AGEN_PEMBERDAYA, region = "Jakarta Timur",
                    phone = "0812-0000-0002", email = "bu.lastri@demo.mitra", certifiedAt = daysAgo(300),
                ),
                PartnerEntity(
                    id = 3, name = "Koperasi Maju Bersama",
                    type = PartnerType.LEMBAGA, region = "Jakarta Timur",
                    phone = "0812-0000-0003", email = "koperasi@demo.mitra", certifiedAt = daysAgo(600),
                ),
            ),
        )
    }

    // ---- Kurikulum modul (4 modul × 3 langkah = 12 langkah) ----
    private suspend fun seedCoachingCurriculum() {
        coachingDao.insertModules(
            listOf(
                CoachingModuleEntity(id = 1, title = "Pencatatan Usaha", orderIndex = 1),
                CoachingModuleEntity(id = 2, title = "Pemisahan Keuangan Usaha–Rumah Tangga", orderIndex = 2),
                CoachingModuleEntity(id = 3, title = "Legalitas & NIB", orderIndex = 3),
                CoachingModuleEntity(id = 4, title = "Akses Pasar & Digital", orderIndex = 4),
            ),
        )
        val steps = mutableListOf<CoachingStepEntity>()
        val stepTitles = mapOf(
            1L to listOf("Mengenal buku kas harian", "Mencatat pemasukan", "Mencatat pengeluaran"),
            2L to listOf("Membuat dompet usaha terpisah", "Menentukan gaji pemilik", "Evaluasi bulanan"),
            3L to listOf("Memahami manfaat NIB", "Menyiapkan dokumen", "Mendaftar NIB via OSS"),
            4L to listOf("Foto produk & katalog", "Buka lapak marketplace", "Promosi via media sosial"),
        )
        var stepId = 1L
        for (moduleId in 1L..4L) {
            stepTitles.getValue(moduleId).forEachIndexed { i, title ->
                steps += CoachingStepEntity(id = stepId++, moduleId = moduleId, title = title, orderIndex = i + 1)
            }
        }
        coachingDao.insertSteps(steps)
    }

    // ---- Kohort utama Pak Harto: 12 debitur (7 SEHAT, 3 PERHATIAN, 2 SINYAL) ----
    private suspend fun seedPrimaryCohort() {
        val seeds = primaryDebtorSeeds()
        for (s in seeds) insertDebtorWithHistory(partnerId = 1, seed = s)
    }

    private suspend fun insertDebtorWithHistory(partnerId: Long, seed: DebtorSeed) {
        val newestFirst = seed.updates.asReversed()
        val conditions = newestFirst.map { it.condition }
        val revenues = newestFirst.map { it.revenue }
        val visits90 = seed.visitDaysAgo.count { it <= 90 }
        val lastVisitDaysAgo = seed.visitDaysAgo.minOrNull()?.toLong()

        val score = DomainRules.graduationScore(
            completedSteps = seed.completedSteps,
            totalSteps = 12,
            recentConditions = conditions,
            visitsLast90Days = visits90,
            businessUpdateCount = seed.updates.size,
        )
        val hasSignal = DomainRules.hasEarlySignal(revenues, conditions, lastVisitDaysAgo)
        val status = DomainRules.computeStatus(score, lastVisitDaysAgo, hasSignal)

        debtorDao.insert(
            DebtorEntity(
                id = seed.id,
                partnerId = partnerId,
                name = seed.name,
                businessName = seed.businessName,
                businessType = seed.businessType,
                loanProduct = seed.loanProduct,
                plafon = seed.plafon,
                disbursedAt = monthsAgo(seed.disbursedMonthsAgo),
                address = seed.address,
                lat = seed.lat,
                lng = seed.lng,
                status = status,
                graduationScore = score,
            ),
        )

        visitDao.insertAll(
            seed.visitDaysAgo.map { d ->
                VisitEntity(
                    debtorId = seed.id, partnerId = partnerId, visitedAt = daysAgo(d),
                    lat = seed.lat, lng = seed.lng, verified = seed.lat != null,
                    note = "Kunjungan pembinaan rutin",
                )
            },
        )

        businessUpdateDao.insertAll(
            seed.updates.mapIndexed { i, u ->
                BusinessUpdateEntity(
                    debtorId = seed.id, periodMonth = periods[i], revenue = u.revenue,
                    cost = u.cost, employees = u.employees, condition = u.condition,
                )
            },
        )

        if (seed.completedSteps > 0) {
            coachingDao.insertProgress(
                (1L..seed.completedSteps.toLong()).map { stepId ->
                    CoachingProgressEntity(
                        debtorId = seed.id, stepId = stepId, completedAt = daysAgo(20),
                    )
                },
            )
        }
    }

    // ---- Kohort partner lain untuk leaderboard (mock ringkas, status/skor langsung) ----
    private suspend fun seedLeaderboardCohorts() {
        val extra = listOf(
            // partnerId, name, businessName, type, plafon, status, score
            LeaderSeed(2, "Sujat", "Warung Sujat", BusinessType.WARUNG, 15_000_000, StatusDebitur.SEHAT, 68),
            LeaderSeed(2, "Marni", "Kios Sayur Marni", BusinessType.DAGANG, 20_000_000, StatusDebitur.SEHAT, 72),
            LeaderSeed(2, "Bakri", "Bengkel Bakri", BusinessType.JASA, 30_000_000, StatusDebitur.PERHATIAN, 38),
            LeaderSeed(2, "Yuli", "Konveksi Yuli", BusinessType.PRODUKSI, 40_000_000, StatusDebitur.SEHAT, 61),
            LeaderSeed(2, "Darto", "Tani Darto", BusinessType.PERTANIAN, 12_000_000, StatusDebitur.SINYAL, 33),
            LeaderSeed(3, "Ratih", "Toko Ratih", BusinessType.DAGANG, 25_000_000, StatusDebitur.SEHAT, 55),
            LeaderSeed(3, "Hadi", "Warung Hadi", BusinessType.WARUNG, 10_000_000, StatusDebitur.PERHATIAN, 41),
            LeaderSeed(3, "Nur", "Katering Nur", BusinessType.JASA, 35_000_000, StatusDebitur.SEHAT, 64),
            LeaderSeed(3, "Bejo", "Ternak Bejo", BusinessType.PRODUKSI, 45_000_000, StatusDebitur.SEHAT, 58),
        )
        var id = 100L
        for (e in extra) {
            debtorDao.insert(
                DebtorEntity(
                    id = id++, partnerId = e.partnerId, name = e.name, businessName = e.businessName,
                    businessType = e.businessType, loanProduct = "KUR Mikro", plafon = e.plafon,
                    disbursedAt = monthsAgo(4), address = "Jakarta Timur",
                    status = e.status, graduationScore = e.score,
                ),
            )
        }
    }

    // ---- Buku insentif kuartal berjalan (agar dashboard tidak kosong) ----
    private suspend fun seedIncentives() {
        val entries = mutableListOf<IncentiveLedgerEntity>()
        // Fee kunjungan terverifikasi (Rp25.000 masing-masing)
        repeat(8) {
            entries += IncentiveLedgerEntity(
                partnerId = 1, type = IncentiveType.FEE_KUNJUNGAN,
                amount = DomainRules.FEE_KUNJUNGAN, period = quarter,
            )
        }
        // Success fee — debitur tetap lancar
        repeat(2) {
            entries += IncentiveLedgerEntity(
                partnerId = 1, type = IncentiveType.SUCCESS_LANCAR,
                amount = DomainRules.SUCCESS_LANCAR, period = quarter,
            )
        }
        incentiveDao.insertAll(entries)
    }

    // ---- Helpers waktu ----
    private fun daysAgo(days: Int): Long = now - days * DomainRules.DAY_MS
    private fun monthsAgo(months: Int): Long = now - months * 30L * DomainRules.DAY_MS

    // ---- Data seed kohort utama ----
    private fun primaryDebtorSeeds(): List<DebtorSeed> {
        val jakLat = -6.2250
        val jakLng = 106.9004
        var latOffset = 0.0
        fun coord(): Pair<Double, Double> {
            latOffset += 0.004
            return (jakLat + latOffset) to (jakLng + latOffset)
        }
        return listOf(
            // 2 SINYAL
            DebtorSeed(
                1, "Sari Wulandari", "Warung Bu Sari", BusinessType.WARUNG, "KUR Mikro",
                15_000_000, disbursedMonthsAgo = 5, "Jl. Melati No. 3, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(12_000_000, 8_000_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(11_000_000, 7_800_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(7_000_000, 6_500_000, 1, BusinessCondition.TURUN), // turun 36% → SINYAL
                ),
                visitDaysAgo = listOf(12, 45), completedSteps = 5,
            ),
            DebtorSeed(
                2, "Umar Santoso", "Tani Pak Umar", BusinessType.PERTANIAN, "KUR Mikro",
                18_000_000, disbursedMonthsAgo = 6, "Jl. Padi No. 7, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(9_000_000, 6_000_000, 2, BusinessCondition.STABIL),
                    UpdateSeed(9_000_000, 6_500_000, 2, BusinessCondition.TURUN),
                    UpdateSeed(9_000_000, 7_000_000, 2, BusinessCondition.TURUN), // 2x turun + >30 hari → SINYAL
                ),
                visitDaysAgo = listOf(35), completedSteps = 3,
            ),
            // 3 kandidat graduasi (SEHAT skor tinggi)
            DebtorSeed(
                3, "Rina Marlina", "Konveksi Bu Rina", BusinessType.PRODUKSI, "KUR Kecil",
                50_000_000, disbursedMonthsAgo = 8, "Jl. Benang No. 2, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(15_000_000, 9_000_000, 3, BusinessCondition.NAIK),
                    UpdateSeed(18_000_000, 10_000_000, 3, BusinessCondition.NAIK),
                    UpdateSeed(22_000_000, 11_000_000, 4, BusinessCondition.NAIK),
                ),
                visitDaysAgo = listOf(5, 25, 50), completedSteps = 12,
            ),
            DebtorSeed(
                4, "Joko Prasetyo", "Bengkel Pak Joko", BusinessType.JASA, "KUR Kecil",
                40_000_000, disbursedMonthsAgo = 7, "Jl. Mesin No. 5, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(10_000_000, 6_000_000, 2, BusinessCondition.NAIK),
                    UpdateSeed(13_000_000, 7_000_000, 2, BusinessCondition.NAIK),
                    UpdateSeed(16_000_000, 8_000_000, 2, BusinessCondition.STABIL),
                ),
                visitDaysAgo = listOf(6, 30, 60), completedSteps = 11,
            ),
            DebtorSeed(
                5, "Wati Susanti", "Toko Kelontong Bu Wati", BusinessType.DAGANG, "KUR Mikro",
                25_000_000, disbursedMonthsAgo = 6, "Jl. Sembako No. 9, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(9_000_000, 6_000_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(9_500_000, 6_200_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(10_000_000, 6_500_000, 1, BusinessCondition.STABIL),
                ),
                visitDaysAgo = listOf(8, 40), completedSteps = 10, // skor ≈ 74 (kandidat demo)
            ),
            // 4 SEHAT lain
            DebtorSeed(
                6, "Adi Nugroho", "Warung Kopi Mas Adi", BusinessType.WARUNG, "KUR Mikro",
                12_000_000, disbursedMonthsAgo = 3, "Jl. Kopi No. 1, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(8_000_000, 5_000_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(8_000_000, 5_000_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(9_000_000, 5_200_000, 1, BusinessCondition.NAIK),
                ),
                visitDaysAgo = listOf(10, 40), completedSteps = 6,
            ),
            DebtorSeed(
                7, "Nina Oktaviani", "Salon Bu Nina", BusinessType.JASA, "KUR Mikro",
                20_000_000, disbursedMonthsAgo = 4, "Jl. Cantik No. 8, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(7_000_000, 4_000_000, 2, BusinessCondition.NAIK),
                    UpdateSeed(7_500_000, 4_200_000, 2, BusinessCondition.NAIK),
                    UpdateSeed(8_000_000, 4_300_000, 2, BusinessCondition.NAIK),
                ),
                visitDaysAgo = listOf(5, 35), completedSteps = 7,
            ),
            DebtorSeed(
                8, "Slamet Riyadi", "Ternak Ayam Pak Slamet", BusinessType.PRODUKSI, "KUR Kecil",
                45_000_000, disbursedMonthsAgo = 7, "Jl. Kandang No. 4, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(20_000_000, 14_000_000, 3, BusinessCondition.NAIK),
                    UpdateSeed(21_000_000, 14_500_000, 3, BusinessCondition.NAIK),
                    UpdateSeed(22_000_000, 15_000_000, 3, BusinessCondition.NAIK),
                ),
                visitDaysAgo = listOf(12, 40, 70), completedSteps = 5,
            ),
            DebtorSeed(
                9, "Endang Kusuma", "Katering Bu Endang", BusinessType.DAGANG, "KUR Mikro",
                22_000_000, disbursedMonthsAgo = 5, "Jl. Rasa No. 6, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(6_000_000, 4_000_000, 2, BusinessCondition.STABIL),
                    UpdateSeed(6_000_000, 4_000_000, 2, BusinessCondition.STABIL),
                    UpdateSeed(7_000_000, 4_500_000, 2, BusinessCondition.NAIK),
                ),
                visitDaysAgo = listOf(9, 45), completedSteps = 4,
            ),
            // 3 PERHATIAN
            DebtorSeed(
                10, "Tini Handayani", "Warung Sayur Bu Tini", BusinessType.WARUNG, "KUR Mikro",
                10_000_000, disbursedMonthsAgo = 2, "Jl. Bayam No. 2, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(5_000_000, 3_500_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(5_000_000, 3_500_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(5_000_000, 3_500_000, 1, BusinessCondition.STABIL),
                ),
                visitDaysAgo = listOf(20), completedSteps = 3, // 15–30 hari → PERHATIAN
            ),
            DebtorSeed(
                11, "Sri Rahayu", "Jahit Bu Sri", BusinessType.JASA, "KUR Mikro",
                12_000_000, disbursedMonthsAgo = 1, "Jl. Benang No. 10, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(4_000_000, 2_800_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(4_000_000, 2_800_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(4_000_000, 2_800_000, 1, BusinessCondition.STABIL),
                ),
                visitDaysAgo = listOf(25), completedSteps = 1, // skor <40 → PERHATIAN
            ),
            DebtorSeed(
                12, "Karto Wijaya", "Tani Pak Karto", BusinessType.PERTANIAN, "KUR Mikro",
                14_000_000, disbursedMonthsAgo = 3, "Jl. Sawah No. 12, Jaktim",
                coord().first, coord().second,
                updates = listOf(
                    UpdateSeed(5_000_000, 3_500_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(5_000_000, 3_500_000, 1, BusinessCondition.STABIL),
                    UpdateSeed(4_500_000, 3_400_000, 1, BusinessCondition.TURUN),
                ),
                visitDaysAgo = listOf(28), completedSteps = 2, // skor <40 → PERHATIAN
            ),
        )
    }

    private data class DebtorSeed(
        val id: Long,
        val name: String,
        val businessName: String,
        val businessType: BusinessType,
        val loanProduct: String,
        val plafon: Long,
        val disbursedMonthsAgo: Int,
        val address: String,
        val lat: Double?,
        val lng: Double?,
        val updates: List<UpdateSeed>, // oldest → newest
        val visitDaysAgo: List<Int>,
        val completedSteps: Int,
    )

    private data class UpdateSeed(
        val revenue: Long,
        val cost: Long,
        val employees: Int,
        val condition: BusinessCondition,
    )

    private data class LeaderSeed(
        val partnerId: Long,
        val name: String,
        val businessName: String,
        val businessType: BusinessType,
        val plafon: Long,
        val status: StatusDebitur,
        val score: Int,
    )
}
