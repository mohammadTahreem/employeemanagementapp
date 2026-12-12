package com.thrm.employeemanagementapp.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<EmployeeDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(EmployeeDatabase.DB_NAME)
    return Room.databaseBuilder<EmployeeDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
}
