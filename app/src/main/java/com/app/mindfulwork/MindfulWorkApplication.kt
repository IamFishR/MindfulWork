package com.app.mindfulwork

import android.app.Application
import com.app.mindfulwork.data.AppRepository
import com.app.mindfulwork.data.SettingsRepository
import com.app.mindfulwork.data.UsageRepository
import com.app.mindfulwork.db.MindfulWorkDatabase

class MindfulWorkApplication : Application() {
    lateinit var database: MindfulWorkDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var usageRepository: UsageRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = MindfulWorkDatabase.create(this)
        settingsRepository = SettingsRepository(this, database)
        appRepository = AppRepository(this)
        usageRepository = UsageRepository(this, database)
        appRepository.startWatching()
    }
}
