package com.fretmaster.data.db

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

class DatabaseHelper(private val context: Context) {

    private val driver: SqlDriver by lazy {
        AndroidSqliteDriver(FretMasterDatabase.Schema, context, "fretmaster.db")
    }

    val database: FretMasterDatabase by lazy {
        FretMasterDatabase(driver)
    }
}
