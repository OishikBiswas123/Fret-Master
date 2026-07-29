package com.fretmaster

import android.app.Application
import com.fretmaster.data.db.DatabaseHelper

class FretMasterApp : Application() {
    lateinit var dbHelper: DatabaseHelper
        private set

    override fun onCreate() {
        super.onCreate()
        dbHelper = DatabaseHelper(this)
    }
}
