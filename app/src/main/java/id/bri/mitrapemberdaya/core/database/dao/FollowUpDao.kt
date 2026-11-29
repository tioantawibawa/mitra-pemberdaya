package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import id.bri.mitrapemberdaya.core.database.entity.FollowUpEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowUpDao {
    @Upsert suspend fun upsert(item: FollowUpEntity)
    @Query("SELECT * FROM follow_up WHERE partnerId = :partnerId ORDER BY dueAt")
    fun observeByPartner(partnerId: Long): Flow<List<FollowUpEntity>>
    @Query("SELECT * FROM follow_up WHERE debtorId = :debtorId")
    fun observeByDebtor(debtorId: Long): Flow<FollowUpEntity?>
    @Query("SELECT * FROM follow_up WHERE debtorId = :debtorId")
    suspend fun get(debtorId: Long): FollowUpEntity?
    @Query("SELECT * FROM follow_up WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND partnerId = :partnerId AND syncStatus = 'LOCAL'")
    suspend fun pending(partnerId: Long): List<FollowUpEntity>
    @Query("UPDATE follow_up SET syncStatus = 'SYNCED' WHERE debtorId = :id AND updatedAt = :version")
    suspend fun acknowledge(id: Long, version: Long)
    @Query("SELECT COUNT(*) FROM follow_up WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    fun observeLocalCount(): Flow<Int>
}
