package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessUpdateDao {
    @androidx.room.Upsert suspend fun merge(item: BusinessUpdateEntity)
    @Query("SELECT * FROM business_update WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    suspend fun pending(): List<BusinessUpdateEntity>
    @Query("UPDATE business_update SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :version")
    suspend fun acknowledge(id: Long, version: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(update: BusinessUpdateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(updates: List<BusinessUpdateEntity>): List<Long>

    /** Terbaru dulu — dipakai grafik & perhitungan tren (PRD §5). */
    @Query("SELECT * FROM business_update WHERE debtorId = :debtorId ORDER BY periodMonth DESC")
    fun observeByDebtor(debtorId: Long): Flow<List<BusinessUpdateEntity>>

    @Query("SELECT * FROM business_update WHERE debtorId = :debtorId ORDER BY periodMonth DESC")
    suspend fun getByDebtor(debtorId: Long): List<BusinessUpdateEntity>

    @Query("SELECT COUNT(*) FROM business_update WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    fun observeLocalCount(): Flow<Int>

    @Query("UPDATE business_update SET syncStatus = 'SYNCED' WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    suspend fun markAllSynced(): Int
}
