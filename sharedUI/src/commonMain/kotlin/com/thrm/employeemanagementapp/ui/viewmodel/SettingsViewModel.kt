package com.thrm.employeemanagementapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thrm.employeemanagementapp.data.prefs.AppPreferencesRepository
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val prefs: AppPreferencesRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM,
    )

    val currency: StateFlow<AppCurrency> = prefs.currency.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppCurrency.DEFAULT,
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefs.setThemeMode(mode)
        }
    }

    fun setCurrency(currency: AppCurrency) {
        viewModelScope.launch {
            prefs.setCurrency(currency)
        }
    }
}
