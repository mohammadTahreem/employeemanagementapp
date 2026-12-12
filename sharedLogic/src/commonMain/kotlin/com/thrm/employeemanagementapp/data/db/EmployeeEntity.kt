package com.thrm.employeemanagementapp.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill

@Entity(
    tableName = "employees",
    indices = [
        Index(value = ["normalizedPhone"]),
        Index(value = ["email"]),
    ],
)
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val normalizedPhone: String,
    val address: String,
    val gender: String,
    val department: String,
    val skills: List<String>,
    val employmentType: String,
    val isActive: Boolean,
    val joiningDateMillis: Long,
    val salary: Double,
    val profileImagePath: String?,
    val resumePath: String?,
    val resumeName: String?,
    val resumeSizeBytes: Long?,
    val resumeMimeType: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

fun EmployeeEntity.toDomain(): Employee = Employee(
    id = id,
    fullName = fullName,
    email = email,
    phoneNumber = phoneNumber,
    normalizedPhone = normalizedPhone,
    address = address,
    gender = Gender.fromName(gender) ?: Gender.PREFER_NOT_TO_SAY,
    department = Department.fromName(department) ?: Department.ENGINEERING,
    skills = skills.mapNotNull { Skill.fromName(it) },
    employmentType = EmploymentType.fromName(employmentType) ?: EmploymentType.FULL_TIME,
    isActive = isActive,
    joiningDateMillis = joiningDateMillis,
    salary = salary,
    profileImagePath = profileImagePath,
    resumePath = resumePath,
    resumeName = resumeName,
    resumeSizeBytes = resumeSizeBytes,
    resumeMimeType = resumeMimeType,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Employee.toEntity(): EmployeeEntity = EmployeeEntity(
    id = id,
    fullName = fullName.trim(),
    email = email.trim().lowercase(),
    phoneNumber = phoneNumber.trim(),
    normalizedPhone = normalizedPhone,
    address = address.trim(),
    gender = gender.name,
    department = department.name,
    skills = skills.map { it.name },
    employmentType = employmentType.name,
    isActive = isActive,
    joiningDateMillis = joiningDateMillis,
    salary = salary,
    profileImagePath = profileImagePath,
    resumePath = resumePath,
    resumeName = resumeName,
    resumeSizeBytes = resumeSizeBytes,
    resumeMimeType = resumeMimeType,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
