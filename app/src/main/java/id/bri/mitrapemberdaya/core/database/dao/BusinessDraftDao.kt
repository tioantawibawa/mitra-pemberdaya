package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import id.bri.mitrapemberdaya.core.database.entity.BusinessDraftEntity

@Dao
interface BusinessDraftDao {
    @Upsert suspend fun save(item: BusinessDraftEntity)
    @Query("SELECT * FROM business_draft WHERE debtorId = :debtorId")
    suspend fun get(debtorId: Long): BusinessDraftEntity?
    @Query("DELETE FROM business_draft WHERE debtorId = :debtorId")
    suspend fun delete(debtorId: Long)
}
