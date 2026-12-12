package com.thrm.employeemanagementapp.di

import com.thrm.employeemanagementapp.data.db.EmployeeDatabase
import com.thrm.employeemanagementapp.data.prefs.AppPreferencesRepository
import com.thrm.employeemanagementapp.data.prefs.AppPreferencesRepositoryImpl
import com.thrm.employeemanagementapp.data.repository.EmployeeRepository
import com.thrm.employeemanagementapp.data.repository.EmployeeRepositoryImpl
import com.thrm.employeemanagementapp.domain.dsa.DuplicateIndex
import com.thrm.employeemanagementapp.domain.dsa.EmployeeSearchTrie
import com.thrm.employeemanagementapp.domain.dsa.RecentlyViewedQueue
import com.thrm.employeemanagementapp.domain.dsa.UndoDeleteStack
import com.thrm.employeemanagementapp.domain.time.SystemTimeProvider
import com.thrm.employeemanagementapp.domain.time.TimeProvider
import org.koin.core.module.Module
import org.koin.dsl.module

expect fun platformLogicModule(): Module

val sharedLogicModule: Module = module {
    single<TimeProvider> { SystemTimeProvider() }
    single { get<EmployeeDatabase>().employeeDao() }
    single<AppPreferencesRepository> { AppPreferencesRepositoryImpl(get()) }
    single<EmployeeRepository> { EmployeeRepositoryImpl(get(), get(), get()) }
    single { DuplicateIndex() }
    single { UndoDeleteStack() }
    single { EmployeeSearchTrie() }
    single { RecentlyViewedQueue() }
}
