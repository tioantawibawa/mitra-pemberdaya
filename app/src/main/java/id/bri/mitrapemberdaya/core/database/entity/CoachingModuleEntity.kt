package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Master Modul Pembinaan (seed statis) — docs/03-data-model.md §1 (coaching_module). */
@Serializable
@Entity(tableName = "coaching_module")
data class CoachingModuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val orderIndex: Int,
)
