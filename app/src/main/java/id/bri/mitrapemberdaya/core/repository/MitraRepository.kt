package id.bri.mitrapemberdaya.core.repository

import id.bri.mitrapemberdaya.core.database.dao.DebtorLastVisit
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingModuleEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingProgressEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingStepEntity
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.database.entity.IncentiveLedgerEntity
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import kotlinx.coroutines.flow.Flow

/**
 * Source of truth aplikasi. MVP: diimplementasi oleh [RoomRepository] (Room + seed).
 * Jalur production akan menambah impl berbasis Retrofit (docs/02-arsitektur.md §4).
 */
interface MitraRepository {
    fun observePartners(): Flow<List<PartnerEntity>>
    fun observePartner(id: Long): Flow<PartnerEntity?>
    suspend fun getPartner(id: Long): PartnerEntity?

    fun observeDebtors(partnerId: Long): Flow<List<DebtorEntity>>
    fun observeAllDebtors(): Flow<List<DebtorEntity>>
    fun observeDebtor(id: Long): Flow<DebtorEntity?>

    suspend fun getDebtor(id: Long): DebtorEntity?

    fun observeVisits(debtorId: Long): Flow<List<VisitEntity>>
    fun observeVisitsByPartner(partnerId: Long): Flow<List<VisitEntity>>
    fun observeBusinessUpdates(debtorId: Long): Flow<List<BusinessUpdateEntity>>
    suspend fun getBusinessUpdates(debtorId: Long): List<BusinessUpdateEntity>
    fun observeVisitCountSince(partnerId: Long, since: Long): Flow<Int>
    fun observeLastVisitPerDebtor(): Flow<List<DebtorLastVisit>>

    /** Tulis kunjungan baru; kembalikan id. Pemanggil wajib refresh status debitur. */
    suspend fun addVisit(visit: VisitEntity): Long

    /** Tulis update usaha baru; kembalikan id. Pemanggil wajib refresh status debitur. */
    suspend fun addBusinessUpdate(update: BusinessUpdateEntity): Long

    /** Set/hapus tanda selesai satu langkah modul. Pemanggil wajib refresh status debitur. */
    suspend fun setStepCompleted(debtorId: Long, stepId: Long, completed: Boolean)

    /** Tandai debitur direkomendasikan pre-assessment graduasi (simulasi kirim). */
    suspend fun recommendDebtor(debtorId: Long)

    fun observeModules(): Flow<List<CoachingModuleEntity>>
    fun observeSteps(): Flow<List<CoachingStepEntity>>
    fun observeProgress(debtorId: Long): Flow<List<CoachingProgressEntity>>

    fun observeIncentives(partnerId: Long, period: String): Flow<List<IncentiveLedgerEntity>>

    /** Jumlah record lokal yang belum tersinkron (P1 "Sinkronkan"). */
    fun observePendingSyncCount(): Flow<Int>

    /** Simulasi sync: ubah record LOCAL → SYNCED, kembalikan ringkasan yang "terkirim". */
    suspend fun syncLocalRecords(): SyncSummary
}

/** Ringkasan hasil sinkronisasi (P1). */
data class SyncSummary(
    val kunjungan: Int,
    val updateUsaha: Int,
    val progresModul: Int,
) {
    val total: Int get() = kunjungan + updateUsaha + progresModul
}
