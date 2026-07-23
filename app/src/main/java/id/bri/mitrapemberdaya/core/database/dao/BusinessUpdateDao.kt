package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessUpdateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(update: BusinessUpdateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(updates: List<BusinessUpdateEntity>): List<Long>

    /** Terbaru dulu — dipakai grafik & perhitungan tren (PRD §5). */
    @Query("SELECT * FROM business_update WHERE debtorId = :debtorId ORDER BY periodMonth DESC")
    fun observeByDebtor(debtorId: Long): Flow<List<BusinessUpdateEntity>>

    @Query("SELECT * FROM business_update WHERE debtorId = :debtorId ORDER BY periodMonth DESC")
    suspend fun getByDebtor(debtorId: Long): List<BusinessUpdateEntity>

    @Query("SELECT COUNT(*) FROM business_update WHERE syncStatus = 'LOCAL'")
    fun observeLocalCount(): Flow<Int>

    @Query("UPDATE business_update SET syncStatus = 'SYNCED' WHERE syncStatus = 'LOCAL'")
    suspend fun markAllSynced(): Int
}
