package id.bri.mitrapemberdaya.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.SyncStatus
import kotlinx.serialization.Serializable

/** Satu rencana aktif per debitur; penyelesaian memerlukan hasil tindakan. */
@Serializable
@Entity(
    tableName = "follow_up",
    foreignKeys = [ForeignKey(entity = DebtorEntity::class, parentColumns = ["id"],
        childColumns = ["debtorId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["debtorId"], unique = true), Index("partnerId")],
)
data class FollowUpEntity(
    @PrimaryKey val debtorId: Long,
    val partnerId: Long,
    val action: String,
    val dueAt: Long,
    val outcome: String = "",
    val completedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
