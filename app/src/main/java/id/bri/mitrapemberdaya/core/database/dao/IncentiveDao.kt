package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import id.bri.mitrapemberdaya.core.database.entity.IncentiveLedgerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncentiveDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<IncentiveLedgerEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: IncentiveLedgerEntity): Long

    @Query("SELECT * FROM incentive_ledger WHERE partnerId = :partnerId AND period = :period")
    fun observeByPartnerAndPeriod(partnerId: Long, period: String): Flow<List<IncentiveLedgerEntity>>

    @Query("SELECT * FROM incentive_ledger WHERE partnerId = :partnerId AND period = :period")
    suspend fun getByPartnerAndPeriod(partnerId: Long, period: String): List<IncentiveLedgerEntity>
}
