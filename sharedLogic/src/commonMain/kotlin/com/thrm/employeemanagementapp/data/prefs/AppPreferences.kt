package com.thrm.employeemanagementapp.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

const val DATA_STORE_FILE_NAME = "employee_app_prefs.preferences_pb"

fun createPreferencesDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() },
    )

interface AppPreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val currency: Flow<AppCurrency>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setCurrency(currency: AppCurrency)
    suspend fun isInitialSeedDone(): Boolean
    suspend fun markInitialSeedDone()
    suspend fun getSeedVersion(): Int
    suspend fun setSeedVersion(version: Int)
}

class AppPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : AppPreferencesRepository {

    override val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        ThemeMode.fromName(prefs[KEY_THEME_MODE])
    }

    override val currency: Flow<AppCurrency> = dataStore.data.map { prefs ->
        AppCurrency.fromCode(prefs[KEY_CURRENCY_CODE])
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    override suspend fun setCurrency(currency: AppCurrency) {
        dataStore.edit { prefs ->
            prefs[KEY_CURRENCY_CODE] = currency.code
        }
    }

    override suspend fun isInitialSeedDone(): Boolean =
        dataStore.data.first()[KEY_INITIAL_SEED_DONE] ?: false

    override suspend fun markInitialSeedDone() {
        dataStore.edit { prefs ->
            prefs[KEY_INITIAL_SEED_DONE] = true
        }
    }

    override suspend fun getSeedVersion(): Int =
        dataStore.data.first()[KEY_SEED_VERSION] ?: 0

    override suspend fun setSeedVersion(version: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_SEED_VERSION] = version
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_CURRENCY_CODE = stringPreferencesKey("currency_code")
        val KEY_INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
        val KEY_SEED_VERSION = intPreferencesKey("seed_version")
    }
}
