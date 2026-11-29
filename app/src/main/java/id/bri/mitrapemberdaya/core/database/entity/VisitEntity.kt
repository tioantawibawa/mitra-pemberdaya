package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.SyncStatus

/** Kunjungan — docs/03-data-model.md §1 (visit). MVP: [verified] = true bila ada koordinat. */
@Serializable
@Entity(
    tableName = "visit",
    foreignKeys = [
        ForeignKey(
            entity = DebtorEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtorId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("debtorId"), Index("partnerId")],
)
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtorId: Long,
    val partnerId: Long,
    val visitedAt: Long,
    val lat: Double? = null,
    val lng: Double? = null,
    val photoPath: String? = null,
    val note: String? = null,
    val verified: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
