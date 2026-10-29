package com.elias.swish.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.WorkoutLog
import kotlinx.coroutines.flow.Flow

/** As consultas dos treinos de musculação: os planos importados e os treinos feitos. */
@Dao
interface WorkoutDao {

    /** Planos, o importado por último primeiro. */
    @Query("SELECT * FROM workouts ORDER BY importedAt DESC, id DESC")
    fun observeWorkouts(): Flow<List<SavedWorkout>>

    @Insert
    suspend fun insertWorkout(workout: SavedWorkout): Long

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    /** Treinos feitos, o mais recente primeiro. */
    @Query("SELECT * FROM workout_logs ORDER BY performedAt DESC, id DESC")
    fun observeLogs(): Flow<List<WorkoutLog>>

    @Insert
    suspend fun insertLog(log: WorkoutLog): Long
}
