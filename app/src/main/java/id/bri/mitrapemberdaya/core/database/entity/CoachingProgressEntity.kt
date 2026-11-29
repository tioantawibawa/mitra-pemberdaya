package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.SyncStatus

/**
 * Progres modul per debitur — docs/03-data-model.md §1 (coaching_progress).
 * [completedAt] null = belum diselesaikan.
 */
@Serializable
@Entity(
    tableName = "coaching_progress",
    foreignKeys = [
        ForeignKey(
            entity = DebtorEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtorId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CoachingStepEntity::class,
            parentColumns = ["id"],
            childColumns = ["stepId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("debtorId"), Index("stepId"), Index(value = ["debtorId", "stepId"], unique = true)],
)
data class CoachingProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtorId: Long,
    val stepId: Long,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
