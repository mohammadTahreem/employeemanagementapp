package com.thrm.employeemanagementapp

import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill

internal fun testEmployee(
    id: Long = 1L,
    fullName: String = "Alice Johnson",
    email: String = "alice@company.com",
    phone: String = "9876543210",
    department: Department = Department.ENGINEERING,
    employmentType: EmploymentType = EmploymentType.FULL_TIME,
    isActive: Boolean = true,
    joiningDateMillis: Long = 1_700_000_000_000L,
    salary: Double = 90_000.0,
): Employee = Employee(
    id = id,
    fullName = fullName,
    email = email,
    phoneNumber = phone,
    normalizedPhone = phone,
    address = "123 Market Street",
    gender = Gender.FEMALE,
    department = department,
    skills = listOf(Skill.KOTLIN, Skill.COMPOSE),
    employmentType = employmentType,
    isActive = isActive,
    joiningDateMillis = joiningDateMillis,
    salary = salary,
    createdAt = 1_700_000_000_000L,
    updatedAt = 1_700_000_000_000L,
)
