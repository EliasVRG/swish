package com.elias.swish.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.elias.swish.data.TrainingSession

/**
 * O banco do app, um arquivo swish.db na área privada do app no celular.
 * Ao mudar a estrutura de uma tabela, a version sobe e é preciso escrever uma migração.
 */
@Database(entities = [TrainingSession::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class SwishDatabase : RoomDatabase() {

    abstract fun trainingDao(): TrainingDao

    companion object {
        @Volatile
        private var instance: SwishDatabase? = null

        /** Uma única conexão para o app inteiro. */
        fun get(context: Context): SwishDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, SwishDatabase::class.java, "swish.db")
                    .build()
                    .also { instance = it }
            }
    }
}
