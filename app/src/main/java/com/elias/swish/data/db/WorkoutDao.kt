package com.elias.swish.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.elias.swish.data.ProgramStatus
import com.elias.swish.data.SavedProgram
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.WorkoutLog
import kotlinx.coroutines.flow.Flow

/**
 * As consultas da musculação: os programas, os planos importados e os treinos feitos.
 * O que precisa mexer em mais de uma tabela de uma vez fica no LiftingViewModel, dentro de
 * um withTransaction.
 */
@Dao
interface WorkoutDao {

    // ---------- Programas ----------

    /** Programas, o criado por último primeiro. */
    @Query("SELECT * FROM programs ORDER BY createdAt DESC, id DESC")
    fun observePrograms(): Flow<List<SavedProgram>>

    @Query("SELECT * FROM programs WHERE status = 'Active' ORDER BY id LIMIT 1")
    suspend fun activeProgram(): SavedProgram?

    @Insert
    suspend fun insertProgram(program: SavedProgram): Long

    @Query("UPDATE programs SET status = :status WHERE id = :id")
    suspend fun setProgramStatus(id: Long, status: ProgramStatus)

    /** Tira o "ativo" de quem tiver, para outro programa assumir. */
    @Query("UPDATE programs SET status = 'Inactive' WHERE status = 'Active'")
    suspend fun deactivatePrograms()

    @Query("UPDATE programs SET name = :name WHERE id = :id")
    suspend fun renameProgram(id: Long, name: String)

    @Query("DELETE FROM programs WHERE id = :id")
    suspend fun deleteProgram(id: Long)

    @Query("DELETE FROM workouts WHERE programId = :programId")
    suspend fun deleteWorkoutsOf(programId: Long)

    /** Os treinos feitos continuam; só perdem o vínculo com o programa excluído (o nome da época fica). */
    @Query("UPDATE workout_logs SET programId = NULL WHERE programId = :programId")
    suspend fun detachLogsFrom(programId: Long)

    /** Põe num programa os treinos sem programa (de antes dos programas existirem). */
    @Query("UPDATE workouts SET programId = :programId WHERE programId IS NULL")
    suspend fun adoptOrphanWorkouts(programId: Long)

    // ---------- Planos ----------

    /** Planos de todos os programas, o importado por último primeiro. */
    @Query("SELECT * FROM workouts ORDER BY importedAt DESC, id DESC")
    fun observeWorkouts(): Flow<List<SavedWorkout>>

    @Insert
    suspend fun insertWorkout(workout: SavedWorkout): Long

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    /** Grava um plano editado. A data de importação fica a mesma, então ele não muda de lugar na lista. */
    @Query("UPDATE workouts SET name = :name, json = :json WHERE id = :id")
    suspend fun updateWorkout(id: Long, name: String, json: String)

    // ---------- Treinos feitos ----------

    /** Treinos feitos, o mais recente primeiro. */
    @Query("SELECT * FROM workout_logs ORDER BY performedAt DESC, id DESC")
    fun observeLogs(): Flow<List<WorkoutLog>>

    @Insert
    suspend fun insertLog(log: WorkoutLog): Long

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteLog(id: Long)
}
