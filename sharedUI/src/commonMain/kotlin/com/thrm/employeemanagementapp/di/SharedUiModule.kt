package com.thrm.employeemanagementapp.di

import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeFormViewModel
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeListViewModel
import com.thrm.employeemanagementapp.ui.viewmodel.SettingsViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val sharedUiModule = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::EmployeeListViewModel)
    viewModelOf(::EmployeeFormViewModel)
}

fun initKoinIfNeeded(appDeclaration: KoinAppDeclaration = {}) {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin {
            appDeclaration()
            modules(platformLogicModule(), sharedLogicModule, sharedUiModule)
        }
    }
}
