package com.app.mindfulwork.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SettingsEntity::class,
        HomeAppEntity::class,
        AppLimitEntity::class,
        QuickSlotEntity::class,
        UsageDayEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MindfulWorkDatabase : RoomDatabase() {
    abstract fun dao(): MindfulWorkDao

    companion object {
        const val NAME = "mindfulwork.db"

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalMode TEXT NOT NULL DEFAULT 'Personal'")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalChoiceDone INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalPinSet INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalRecoveryShown INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalPaired INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalDeviceId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalPeerId TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalRulesJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalEmergencyUntil INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalCodeFails INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN parentalCodeLockUntil INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): MindfulWorkDatabase =
            Room.databaseBuilder(context, MindfulWorkDatabase::class.java, NAME)
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()
    }
}
