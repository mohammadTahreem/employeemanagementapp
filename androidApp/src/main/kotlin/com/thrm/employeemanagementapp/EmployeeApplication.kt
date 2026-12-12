package com.thrm.employeemanagementapp

import android.app.Application
import com.thrm.employeemanagementapp.di.initKoinIfNeeded
import org.koin.android.ext.koin.androidContext

class EmployeeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoinIfNeeded {
            androidContext(this@EmployeeApplication)
        }
    }
}
