package com.thrm.employeemanagementapp.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

fun createDataStore(context: Context): DataStore<Preferences> =
    createPreferencesDataStore {
        context.applicationContext.filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath
    }
