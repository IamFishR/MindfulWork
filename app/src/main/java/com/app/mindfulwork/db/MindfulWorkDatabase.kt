package com.app.mindfulwork.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SettingsEntity::class,
        HomeAppEntity::class,
        AppLimitEntity::class,
        QuickSlotEntity::class,
        UsageDayEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MindfulWorkDatabase : RoomDatabase() {
    abstract fun dao(): MindfulWorkDao

    companion object {
        const val NAME = "mindfulwork.db"

        fun create(context: Context): MindfulWorkDatabase =
            Room.databaseBuilder(context, MindfulWorkDatabase::class.java, NAME)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()
    }
}
