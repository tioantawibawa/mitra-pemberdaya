package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PartnerDao {
    @androidx.room.Upsert suspend fun merge(item: PartnerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(partner: PartnerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(partners: List<PartnerEntity>): List<Long>

    @Update
    suspend fun update(partner: PartnerEntity)

    @Query("SELECT * FROM partner ORDER BY name")
    fun observeAll(): Flow<List<PartnerEntity>>

    @Query("SELECT * FROM partner WHERE id = :id")
    fun observeById(id: Long): Flow<PartnerEntity?>

    @Query("SELECT * FROM partner WHERE id = :id")
    suspend fun getById(id: Long): PartnerEntity?

    @Query("SELECT COUNT(*) FROM partner")
    suspend fun count(): Int
}
