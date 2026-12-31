package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FormExportEntity::class, QuizAttemptEntity::class, HostedDeviceEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun formExportDao(): FormExportDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hosted_devices` (
                        `deviceKey` TEXT NOT NULL,
                        `deviceId` TEXT NOT NULL,
                        `examId` INTEGER NOT NULL,
                        `examTitle` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `isRenamedByHost` INTEGER NOT NULL,
                        `deviceInfo` TEXT NOT NULL,
                        `ipAddress` TEXT NOT NULL,
                        `currentQuestion` INTEGER NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `answeredCount` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `wrongCount` INTEGER NOT NULL,
                        `totalGradable` INTEGER NOT NULL,
                        `scorePct` INTEGER NOT NULL,
                        `isFinished` INTEGER NOT NULL,
                        `startedAtEpochMs` INTEGER NOT NULL,
                        `lastSeenEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`deviceKey`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "form2json_local.db",
                ).addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

