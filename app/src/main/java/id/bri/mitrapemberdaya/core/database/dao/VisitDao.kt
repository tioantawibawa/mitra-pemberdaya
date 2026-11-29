package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @androidx.room.Upsert suspend fun merge(item: VisitEntity)
    @Query("SELECT * FROM visit WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    suspend fun pending(): List<VisitEntity>
    @Query("UPDATE visit SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :version")
    suspend fun acknowledge(id: Long, version: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(visit: VisitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(visits: List<VisitEntity>): List<Long>

    @Query("SELECT * FROM visit WHERE debtorId = :debtorId ORDER BY visitedAt DESC")
    fun observeByDebtor(debtorId: Long): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visit WHERE debtorId = :debtorId ORDER BY visitedAt DESC")
    suspend fun getByDebtor(debtorId: Long): List<VisitEntity>

    @Query("SELECT MAX(visitedAt) FROM visit WHERE debtorId = :debtorId")
    suspend fun lastVisitAt(debtorId: Long): Long?

    @Query("SELECT COUNT(*) FROM visit WHERE partnerId = :partnerId AND verified = 1")
    suspend fun countVerifiedByPartner(partnerId: Long): Int

    /** Jumlah kunjungan mitra sejak [since] (untuk StatCard "Kunjungan Bulan Ini"). */
    @Query("SELECT COUNT(*) FROM visit WHERE partnerId = :partnerId AND visitedAt >= :since")
    fun observeCountByPartnerSince(partnerId: Long, since: Long): Flow<Int>

    /** Kunjungan terakhir per debitur (untuk teks "Terakhir dikunjungi ..." di Beranda). */
    @Query("SELECT debtorId, MAX(visitedAt) AS lastVisitAt FROM visit GROUP BY debtorId")
    fun observeLastVisitPerDebtor(): Flow<List<DebtorLastVisit>>

    /** Seluruh kunjungan satu mitra (untuk perhitungan fee dasar insentif). */
    @Query("SELECT * FROM visit WHERE partnerId = :partnerId ORDER BY visitedAt DESC")
    fun observeByPartner(partnerId: Long): Flow<List<VisitEntity>>

    @Query("SELECT COUNT(*) FROM visit WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    fun observeLocalCount(): Flow<Int>

    @Query("UPDATE visit SET syncStatus = 'SYNCED' WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    suspend fun markAllSynced(): Int
}
