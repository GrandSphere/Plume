package com.grandsphere.plume.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Profile::class, DayLog::class, Entry::class, AppSettings::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun weightDao(): WeightDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN targetBmi REAL")
                db.execSQL("ALTER TABLE profile ADD COLUMN exercisePerWeek REAL")
                db.execSQL("ALTER TABLE profile ADD COLUMN cheatsPerWeek REAL")
                db.execSQL("ALTER TABLE entries ADD COLUMN note TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE settings ADD COLUMN showBodyFat INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN showLogTabs INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "Plume.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
