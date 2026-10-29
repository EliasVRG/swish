package com.elias.swish.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.elias.swish.data.TrainingSession
import kotlinx.coroutines.flow.Flow

/** As consultas da tabela de treinos. O Room escreve a implementação no build. */
@Dao
interface TrainingDao {

    /** Todos os treinos, mais recente primeiro. O Flow emite de novo sempre que a tabela muda. */
    @Query("SELECT * FROM training_sessions ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<TrainingSession>>

    @Insert
    suspend fun insert(session: TrainingSession)
}
