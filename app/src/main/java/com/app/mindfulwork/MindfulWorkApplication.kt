package com.app.mindfulwork

import android.app.Application
import com.app.mindfulwork.data.AppRepository
import com.app.mindfulwork.data.SettingsRepository
import com.app.mindfulwork.data.UsageRepository
import com.app.mindfulwork.db.MindfulWorkDatabase
import com.app.mindfulwork.parental.ChildMonitoringNotifier
import com.app.mindfulwork.parental.ParentalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MindfulWorkApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var database: MindfulWorkDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var usageRepository: UsageRepository
        private set
    lateinit var parentalRepository: ParentalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = MindfulWorkDatabase.create(this)
        settingsRepository = SettingsRepository(this, database)
        appRepository = AppRepository(this)
        usageRepository = UsageRepository(this, database)
        parentalRepository = ParentalRepository(this, settingsRepository)
        appRepository.startWatching()
        applicationScope.launch {
            settingsRepository.settings.collect { settings ->
                ChildMonitoringNotifier.sync(this@MindfulWorkApplication, settings)
            }
        }
    }
}
