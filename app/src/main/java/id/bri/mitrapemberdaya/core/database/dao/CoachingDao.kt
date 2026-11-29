package id.bri.mitrapemberdaya.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import id.bri.mitrapemberdaya.core.database.entity.CoachingModuleEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingProgressEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachingDao {
    @androidx.room.Upsert suspend fun mergeModule(item: CoachingModuleEntity)
    @androidx.room.Upsert suspend fun mergeStep(item: CoachingStepEntity)

    @androidx.room.Upsert suspend fun merge(item: CoachingProgressEntity)
    @Query("SELECT * FROM coaching_progress WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    suspend fun pending(): List<CoachingProgressEntity>
    @Query("UPDATE coaching_progress SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :version")
    suspend fun acknowledge(id: Long, version: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModules(modules: List<CoachingModuleEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<CoachingStepEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: List<CoachingProgressEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: CoachingProgressEntity): Long

    @Update
    suspend fun updateProgress(progress: CoachingProgressEntity)

    @Query("SELECT * FROM coaching_module ORDER BY orderIndex")
    fun observeModules(): Flow<List<CoachingModuleEntity>>

    @Query("SELECT * FROM coaching_step ORDER BY moduleId, orderIndex")
    fun observeSteps(): Flow<List<CoachingStepEntity>>

    @Query("SELECT * FROM coaching_step ORDER BY moduleId, orderIndex")
    suspend fun getAllSteps(): List<CoachingStepEntity>

    @Query("SELECT * FROM coaching_progress WHERE debtorId = :debtorId")
    fun observeProgressByDebtor(debtorId: Long): Flow<List<CoachingProgressEntity>>

    @Query("SELECT * FROM coaching_progress WHERE debtorId = :debtorId")
    suspend fun getProgressByDebtor(debtorId: Long): List<CoachingProgressEntity>

    @Query("SELECT COUNT(*) FROM coaching_module")
    suspend fun moduleCount(): Int

    @Query("SELECT COUNT(*) FROM coaching_progress WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    fun observeLocalProgressCount(): Flow<Int>

    @Query("UPDATE coaching_progress SET syncStatus = 'SYNCED' WHERE debtorId IN (SELECT id FROM debtor WHERE activeAssignment = 1) AND syncStatus = 'LOCAL'")
    suspend fun markProgressSynced(): Int
}
