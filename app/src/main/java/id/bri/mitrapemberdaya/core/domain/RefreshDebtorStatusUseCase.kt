package id.bri.mitrapemberdaya.core.domain

import id.bri.mitrapemberdaya.core.database.dao.BusinessUpdateDao
import id.bri.mitrapemberdaya.core.database.dao.CoachingDao
import id.bri.mitrapemberdaya.core.database.dao.DebtorDao
import id.bri.mitrapemberdaya.core.database.dao.VisitDao
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import javax.inject.Inject

/**
 * Menghitung ulang [StatusDebitur] & skor graduasi dari data lokal (PRD §5 / docs/03 §4).
 * Dipanggil setelah insert visit, insert business_update, toggle progress modul, dan app start.
 */
class RefreshDebtorStatusUseCase @Inject constructor(
    private val debtorDao: DebtorDao,
    private val visitDao: VisitDao,
    private val businessUpdateDao: BusinessUpdateDao,
    private val coachingDao: CoachingDao,
) {
    suspend operator fun invoke(debtorId: Long) {
        val debtor = debtorDao.getById(debtorId) ?: return
        val now = System.currentTimeMillis()

        val updates = businessUpdateDao.getByDebtor(debtorId) // periodMonth DESC → newest first
        val visits = visitDao.getByDebtor(debtorId)
        val progress = coachingDao.getProgressByDebtor(debtorId)

        // Debitur tanpa data lapangan (mis. kohort mock leaderboard) — pertahankan status seed,
        // jangan timpa dengan skor 0. Derivasi hanya untuk debitur yang punya aktivitas.
        if (updates.isEmpty() && visits.isEmpty() && progress.isEmpty()) return

        val totalSteps = coachingDao.getAllSteps().size
        val completedSteps = progress.count { it.completedAt != null }

        val derived = computeDerived(
            completedSteps = completedSteps,
            totalSteps = totalSteps,
            updatesNewestFirst = updates.map { it.revenue to it.condition },
            visitTimestamps = visits.map { it.visitedAt },
            now = now,
        )

        debtorDao.update(
            debtor.copy(
                status = derived.status,
                graduationScore = derived.score,
                updatedAt = now,
            ),
        )
    }

    companion object {
        /** Bagian murni (tanpa DB) agar mudah diunit-test. */
        fun computeDerived(
            completedSteps: Int,
            totalSteps: Int,
            updatesNewestFirst: List<Pair<Long, BusinessCondition>>,
            visitTimestamps: List<Long>,
            now: Long,
        ): DerivedStatus {
            val conditions = updatesNewestFirst.map { it.second }
            val revenues = updatesNewestFirst.map { it.first }
            val visits90 = visitTimestamps.count { it <= now && now - it <= 90 * DomainRules.DAY_MS }
            val lastVisitAt = visitTimestamps.maxOrNull()
            val daysSince = DomainRules.daysSince(lastVisitAt, now)

            val score = DomainRules.graduationScore(
                completedSteps = completedSteps,
                totalSteps = totalSteps,
                recentConditions = conditions,
                visitsLast90Days = visits90,
                businessUpdateCount = updatesNewestFirst.size,
            )
            val hasSignal = DomainRules.hasEarlySignal(revenues, conditions, daysSince)
            val status = DomainRules.computeStatus(score, daysSince, hasSignal)
            return DerivedStatus(status = status, score = score)
        }
    }
}

data class DerivedStatus(val status: StatusDebitur, val score: Int)
