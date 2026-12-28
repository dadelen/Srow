package com.dalean.everthing

import android.app.Application
import com.dalean.everthing.data.db.EverthingDatabase
import com.dalean.everthing.data.preferences.SettingsStore
import com.dalean.everthing.data.repository.EverthingRepository
import com.dalean.everthing.data.storage.BackupManager
import com.dalean.everthing.data.storage.ImageStorage
import com.dalean.everthing.widget.WidgetUpdater

class EverthingApplication : Application() {

    lateinit var database: EverthingDatabase
        private set
    lateinit var repository: EverthingRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = EverthingDatabase.build(this)
        settingsStore = SettingsStore(this)
        val imageStorage = ImageStorage(this)
        val backupManager = BackupManager(this, database.dao(), imageStorage, settingsStore)
        repository = EverthingRepository(this, database.dao(), imageStorage, backupManager)
        com.dalean.everthing.reminder.ReminderNotifier.ensureChannel(this)
        WidgetUpdater.scheduleDailyRefresh(this)
    }
}
