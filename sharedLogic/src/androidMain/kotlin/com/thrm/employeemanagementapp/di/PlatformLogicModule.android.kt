package com.thrm.employeemanagementapp.di

import com.thrm.employeemanagementapp.data.db.EmployeeDatabase
import com.thrm.employeemanagementapp.data.db.buildEmployeeDatabase
import com.thrm.employeemanagementapp.data.db.getDatabaseBuilder
import com.thrm.employeemanagementapp.data.prefs.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformLogicModule(): Module = module {
    single<EmployeeDatabase> { buildEmployeeDatabase(getDatabaseBuilder(androidContext())) }
    single { createDataStore(androidContext()) }
}
