package com.elias.swish.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.WorkoutLog

/**
 * O banco do app, um arquivo swish.db na área privada do app no celular.
 * Ao mudar a estrutura de uma tabela, a version sobe e é preciso escrever uma migração.
 *
 * Versões:
 * 1. Treinos de arremesso.
 * 2. Musculação: planos importados (workouts) e treinos feitos (workout_logs).
 */
@Database(
    entities = [TrainingSession::class, SavedWorkout::class, WorkoutLog::class],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class SwishDatabase : RoomDatabase() {

    abstract fun trainingDao(): TrainingDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var instance: SwishDatabase? = null

        /**
         * Cria as tabelas da musculação sem tocar nos treinos de arremesso já salvos.
         * O SQL precisa bater com as entidades: o Room confere ao abrir o banco.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workouts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `json` TEXT NOT NULL, `importedAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `performedAt` INTEGER NOT NULL, `json` TEXT NOT NULL)",
                )
            }
        }

        /** Uma única conexão para o app inteiro. */
        fun get(context: Context): SwishDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, SwishDatabase::class.java, "swish.db")
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
