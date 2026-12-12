package com.thrm.employeemanagementapp.data.db

import androidx.room.TypeConverter

class EmployeeConverters {
    @TypeConverter
    fun fromStringList(skills: List<String>): String = skills.joinToString(separator = ",")

    @TypeConverter
    fun toStringList(raw: String): List<String> =
        if (raw.isBlank()) {
            emptyList()
        } else {
            raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
}
