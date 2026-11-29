package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Langkah dalam modul — docs/03-data-model.md §1 (coaching_step). 3 langkah per modul. */
@Serializable
@Entity(
    tableName = "coaching_step",
    foreignKeys = [
        ForeignKey(
            entity = CoachingModuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["moduleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("moduleId")],
)
data class CoachingStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleId: Long,
    val title: String,
    val orderIndex: Int,
)
