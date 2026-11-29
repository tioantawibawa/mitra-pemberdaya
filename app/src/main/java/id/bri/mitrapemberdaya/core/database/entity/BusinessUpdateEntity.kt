package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.SyncStatus

/** Update Usaha / "neraca sederhana" — docs/03-data-model.md §1 (business_update). */
@Serializable
@Entity(
    tableName = "business_update",
    foreignKeys = [
        ForeignKey(
            entity = DebtorEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtorId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("debtorId")],
)
data class BusinessUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtorId: Long,
    val periodMonth: String,
    val revenue: Long,
    val cost: Long,
    val employees: Int,
    val condition: BusinessCondition,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
