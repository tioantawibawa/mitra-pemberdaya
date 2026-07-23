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
        SELECT * FROM debtor WHERE partnerId = :partnerId
        ORDER BY CASE status
            WHEN 'SINYAL' THEN 0
            WHEN 'PERHATIAN' THEN 1
            ELSE 2 END,
            graduationScore ASC
        """,
    )
    fun observeByPartner(partnerId: Long): Flow<List<DebtorEntity>>

    @Query("SELECT * FROM debtor WHERE id = :id")
    fun observeById(id: Long): Flow<DebtorEntity?>

    @Query("SELECT * FROM debtor WHERE id = :id")
    suspend fun getById(id: Long): DebtorEntity?

    @Query("SELECT * FROM debtor WHERE partnerId = :partnerId")
    suspend fun getByPartner(partnerId: Long): List<DebtorEntity>

    @Query("SELECT id FROM debtor")
    suspend fun getAllIds(): List<Long>

    /** Semua debitur lintas mitra (untuk leaderboard supervisor). */
    @Query("SELECT * FROM debtor")
    fun observeAll(): Flow<List<DebtorEntity>>

    @Query("SELECT COUNT(*) FROM debtor")
    suspend fun count(): Int
}
