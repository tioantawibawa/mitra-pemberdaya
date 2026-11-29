package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtorDao {
    @Query("SELECT * FROM debtor WHERE id = :id")
    suspend fun getCachedById(id: Long): DebtorEntity?

    @Query("UPDATE debtor SET activeAssignment = 0 WHERE id NOT IN (:ids)")
    suspend fun suspendUnassigned(ids: List<Long>)
    @Query("SELECT COUNT(*) FROM debtor d WHERE activeAssignment = 0 AND ((d.recommendedAt IS NOT NULL AND d.syncStatus='LOCAL') OR EXISTS (SELECT 1 FROM visit v WHERE v.debtorId=d.id AND v.syncStatus='LOCAL') OR EXISTS (SELECT 1 FROM business_update b WHERE b.debtorId=d.id AND b.syncStatus='LOCAL') OR EXISTS (SELECT 1 FROM coaching_progress p WHERE p.debtorId=d.id AND p.syncStatus='LOCAL') OR EXISTS (SELECT 1 FROM follow_up f WHERE f.debtorId=d.id AND f.syncStatus='LOCAL'))")
    fun observeSuspendedPendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM debtor WHERE activeAssignment = 1 AND syncStatus = 'LOCAL' AND recommendedAt IS NOT NULL")
    fun observePendingRecommendationCount(): Flow<Int>
    @androidx.room.Upsert suspend fun merge(item: DebtorEntity)
    @Query("SELECT * FROM debtor WHERE activeAssignment = 1 AND partnerId = :partnerId AND syncStatus = 'LOCAL' AND recommendedAt IS NOT NULL")
    suspend fun pendingRecommendations(partnerId: Long): List<DebtorEntity>
    @Query("UPDATE debtor SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :version")
    suspend fun acknowledge(id: Long, version: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(debtor: DebtorEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(debtors: List<DebtorEntity>): List<Long>

    @Update
    suspend fun update(debtor: DebtorEntity)

    /**
     * Urut prioritas status SINYAL → PERHATIAN → SEHAT (docs/05 S2), lalu skor terendah dulu.
     */
    @Query(
        """
        SELECT * FROM debtor WHERE activeAssignment = 1 AND partnerId = :partnerId
        ORDER BY CASE status
            WHEN 'SINYAL' THEN 0
            WHEN 'PERHATIAN' THEN 1
            ELSE 2 END,
            graduationScore ASC
        """,
    )
    fun observeByPartner(partnerId: Long): Flow<List<DebtorEntity>>

    @Query("SELECT * FROM debtor WHERE activeAssignment = 1 AND id = :id")
    fun observeById(id: Long): Flow<DebtorEntity?>

    @Query("SELECT * FROM debtor WHERE activeAssignment = 1 AND id = :id")
    suspend fun getById(id: Long): DebtorEntity?

    @Query("SELECT * FROM debtor WHERE activeAssignment = 1 AND partnerId = :partnerId")
    suspend fun getByPartner(partnerId: Long): List<DebtorEntity>

    @Query("SELECT id FROM debtor WHERE activeAssignment = 1")
    suspend fun getAllIds(): List<Long>

    /** Semua debitur lintas mitra (untuk leaderboard supervisor). */
    @Query("SELECT * FROM debtor WHERE activeAssignment = 1")
    fun observeAll(): Flow<List<DebtorEntity>>

    @Query("SELECT COUNT(*) FROM debtor")
    suspend fun count(): Int
}
