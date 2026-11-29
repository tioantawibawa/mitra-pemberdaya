package id.bri.mitrapemberdaya.core.repository

import id.bri.mitrapemberdaya.core.database.dao.BusinessUpdateDao
import id.bri.mitrapemberdaya.core.database.dao.CoachingDao
import id.bri.mitrapemberdaya.core.database.dao.DebtorDao
import id.bri.mitrapemberdaya.core.database.dao.IncentiveDao
import id.bri.mitrapemberdaya.core.database.dao.DebtorLastVisit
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import id.bri.mitrapemberdaya.core.database.dao.FollowUpDao
import id.bri.mitrapemberdaya.core.database.entity.FollowUpEntity
import id.bri.mitrapemberdaya.core.domain.PilotRules
import id.bri.mitrapemberdaya.core.model.SyncStatus
import javax.inject.Singleton

/** Implementasi default (Room = source of truth). */
@Singleton
class RoomRepository @Inject constructor(
    private val sync: id.bri.mitrapemberdaya.core.network.PilotSync,
    private val followUpDao: FollowUpDao,
    private val partnerDao: PartnerDao,
    private val debtorDao: DebtorDao,
    private val visitDao: VisitDao,
    private val businessUpdateDao: BusinessUpdateDao,
    private val coachingDao: CoachingDao,
    private val incentiveDao: IncentiveDao,
) : MitraRepository {

    override fun observeSuspendedPendingCount() = debtorDao.observeSuspendedPendingCount()
    override fun observeFollowUps(partnerId: Long) = followUpDao.observeByPartner(partnerId)
    override fun observeFollowUp(debtorId: Long) = followUpDao.observeByDebtor(debtorId)
    override suspend fun saveFollowUp(debtorId: Long, action: String, dueAt: Long, outcome: String, completed: Boolean) {
        PilotRules.validateFollowUp(action, outcome, completed)
        val debtor = requireNotNull(debtorDao.getById(debtorId))
        val now = maxOf(System.currentTimeMillis(), (followUpDao.get(debtorId)?.updatedAt ?: 0) + 1)
        followUpDao.upsert(FollowUpEntity(debtorId, debtor.partnerId, action.trim(), dueAt,
            outcome.trim(), if (completed) now else null, now))
    }

    override fun observePartners(): Flow<List<PartnerEntity>> = partnerDao.observeAll()
    override fun observePartner(id: Long): Flow<PartnerEntity?> = partnerDao.observeById(id)
    override suspend fun getPartner(id: Long): PartnerEntity? = partnerDao.getById(id)

    override fun observeDebtors(partnerId: Long): Flow<List<DebtorEntity>> =
        debtorDao.observeByPartner(partnerId)

    override fun observeAllDebtors(): Flow<List<DebtorEntity>> = debtorDao.observeAll()

    override fun observeDebtor(id: Long): Flow<DebtorEntity?> = debtorDao.observeById(id)
    override suspend fun getDebtor(id: Long): DebtorEntity? = debtorDao.getById(id)

    override fun observeVisits(debtorId: Long): Flow<List<VisitEntity>> =
        visitDao.observeByDebtor(debtorId)

    override fun observeVisitsByPartner(partnerId: Long): Flow<List<VisitEntity>> =
        visitDao.observeByPartner(partnerId)

    override fun observeBusinessUpdates(debtorId: Long): Flow<List<BusinessUpdateEntity>> =
        businessUpdateDao.observeByDebtor(debtorId)

    override suspend fun getBusinessUpdates(debtorId: Long): List<BusinessUpdateEntity> =
        businessUpdateDao.getByDebtor(debtorId)

    override fun observeVisitCountSince(partnerId: Long, since: Long): Flow<Int> =
        visitDao.observeCountByPartnerSince(partnerId, since)

    override fun observeLastVisitPerDebtor(): Flow<List<DebtorLastVisit>> =
        visitDao.observeLastVisitPerDebtor()

    override suspend fun addVisit(visit: VisitEntity): Long = visitDao.insert(visit.copy(id = newRecordId(), verified = false))

    override suspend fun addBusinessUpdate(update: BusinessUpdateEntity): Long {
        val previous = businessUpdateDao.getByDebtor(update.debtorId).firstOrNull { it.periodMonth == update.periodMonth }
        val record = update.copy(id = previous?.id ?: newRecordId(), createdAt = previous?.createdAt ?: update.createdAt,
            updatedAt = maxOf(System.currentTimeMillis(), (previous?.updatedAt ?: 0) + 1))
        businessUpdateDao.merge(record)
        return record.id
    }

    override suspend fun setStepCompleted(debtorId: Long, stepId: Long, completed: Boolean) {
        val previous = coachingDao.getProgressByDebtor(debtorId).firstOrNull { it.stepId == stepId }
        coachingDao.merge(
            CoachingProgressEntity(
                id = previous?.id ?: newRecordId(),
                createdAt = previous?.createdAt ?: System.currentTimeMillis(),
                updatedAt = maxOf(System.currentTimeMillis(), (previous?.updatedAt ?: 0) + 1),
                debtorId = debtorId,
                stepId = stepId,
                completedAt = if (completed) System.currentTimeMillis() else null,
            ),
        )
    }

    override suspend fun recommendDebtor(debtorId: Long) {
        val debtor = debtorDao.getById(debtorId) ?: return
        require(debtor.graduationScore >= 70 && debtor.graduationStage == "NONE")
        val now = System.currentTimeMillis()
        debtorDao.update(debtor.copy(recommendedAt = now, graduationStage = "RECOMMENDED", updatedAt = now, syncStatus = SyncStatus.LOCAL))
    }

    override fun observeModules(): Flow<List<CoachingModuleEntity>> = coachingDao.observeModules()
    override fun observeSteps(): Flow<List<CoachingStepEntity>> = coachingDao.observeSteps()
    override fun observeProgress(debtorId: Long): Flow<List<CoachingProgressEntity>> =
        coachingDao.observeProgressByDebtor(debtorId)

    override fun observeIncentives(partnerId: Long, period: String): Flow<List<IncentiveLedgerEntity>> =
        incentiveDao.observeByPartnerAndPeriod(partnerId, period)

    override fun observePendingSyncCount(): Flow<Int> = combine(
        visitDao.observeLocalCount(),
        businessUpdateDao.observeLocalCount(),
        coachingDao.observeLocalProgressCount(),
        followUpDao.observeLocalCount(),
        debtorDao.observePendingRecommendationCount(),
    ) { a, b, c, d, e -> a + b + c + d + e }

    override suspend fun syncLocalRecords(): SyncSummary = sync.sync()

    // Cukup besar untuk perangkat offline; tetap tepat saat dibaca JavaScript (53 bit).
    private fun newRecordId(): Long = (java.util.UUID.randomUUID().mostSignificantBits and ((1L shl 52) - 1)) + 1
}
