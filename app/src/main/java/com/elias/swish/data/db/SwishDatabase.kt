package com.elias.swish.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.elias.swish.data.SavedProgram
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
 * 3. Programas (programs): cada plano ganha o programId; cada treino feito, o programa da época.
 */
@Database(
    entities = [TrainingSession::class, SavedWorkout::class, WorkoutLog::class, SavedProgram::class],
    version = 3,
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

        /**
         * Cria a tabela de programas sem perder nada. Se já havia treinos, eles viram o programa
         * "Meu programa", ativo, e os treinos feitos até aqui ficam marcados como desse programa.
         * Sem treinos, não cria programa nenhum: o primeiro nasce na primeira importação.
         * As colunas novas são todas opcionais, então nenhuma linha antiga precisa ser reescrita.
         */
        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_2_3_SQL.forEach(db::execSQL)
            }
        }

        /** O SQL da migração 2 → 3, separado para dar para conferir fora do Android. */
        internal val MIGRATION_2_3_SQL = listOf(
            "CREATE TABLE IF NOT EXISTS `programs` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT, " +
                "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `weeks` INTEGER)",
            "ALTER TABLE `workouts` ADD COLUMN `programId` INTEGER",
            "ALTER TABLE `workout_logs` ADD COLUMN `programId` INTEGER",
            "ALTER TABLE `workout_logs` ADD COLUMN `programName` TEXT",
            // Sem agregação no SELECT de fora: com a tabela vazia, nenhuma linha é inserida.
            "INSERT INTO `programs` (`name`, `notes`, `status`, `createdAt`) " +
                "SELECT 'Meu programa', NULL, 'Active', (SELECT MIN(`importedAt`) FROM `workouts`) " +
                "WHERE EXISTS (SELECT 1 FROM `workouts`)",
            "UPDATE `workouts` SET `programId` = (SELECT MIN(`id`) FROM `programs`)",
            "UPDATE `workout_logs` SET `programId` = (SELECT MIN(`id`) FROM `programs`), " +
                "`programName` = (SELECT `name` FROM `programs` ORDER BY `id` LIMIT 1) " +
                "WHERE EXISTS (SELECT 1 FROM `programs`)",
        )

        /** Uma única conexão para o app inteiro. */
        fun get(context: Context): SwishDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, SwishDatabase::class.java, "swish.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
