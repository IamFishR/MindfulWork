package com.app.mindfulwork

import android.app.Application
import com.app.mindfulwork.data.AppRepository
import com.app.mindfulwork.data.SettingsRepository
import com.app.mindfulwork.data.UsageRepository

class MindfulWorkApplication : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var usageRepository: UsageRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        appRepository = AppRepository(this)
        usageRepository = UsageRepository(this)
        appRepository.startWatching()
    }
}
