package com.thrm.employeemanagementapp.data.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(entities = [EmployeeEntity::class], version = 1)
@TypeConverters(EmployeeConverters::class)
@ConstructedBy(EmployeeDatabaseConstructor::class)
abstract class EmployeeDatabase : RoomDatabase() {
    abstract fun employeeDao(): EmployeeDao

    companion object {
        const val DB_NAME = "employees.db"
    }
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object EmployeeDatabaseConstructor : RoomDatabaseConstructor<EmployeeDatabase> {
    override fun initialize(): EmployeeDatabase
}

fun buildEmployeeDatabase(
    builder: RoomDatabase.Builder<EmployeeDatabase>,
): EmployeeDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
