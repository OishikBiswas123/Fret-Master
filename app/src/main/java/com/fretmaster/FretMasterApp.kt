package com.fretmaster

import android.app.Application
import com.fretmaster.data.db.DatabaseHelper
import com.fretmaster.data.repository.SettingsStore

class FretMasterApp : Application() {
    lateinit var dbHelper: DatabaseHelper
        private set

    val settingsStore: SettingsStore by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        dbHelper = DatabaseHelper(this)
    }
}
