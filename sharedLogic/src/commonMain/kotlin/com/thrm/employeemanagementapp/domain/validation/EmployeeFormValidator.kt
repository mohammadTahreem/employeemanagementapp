package com.thrm.employeemanagementapp.domain.validation

import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill

enum class FormField {
    FULL_NAME,
    EMAIL,
    PHONE,
    ADDRESS,
    GENDER,
    DEPARTMENT,
    SKILLS,
    EMPLOYMENT_TYPE,
    JOINING_DATE,
    SALARY,
}

data class EmployeeFormInput(
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val gender: Gender? = null,
    val department: Department? = null,
    val skills: Set<Skill> = emptySet(),
    val employmentType: EmploymentType? = null,
    val isActive: Boolean = true,
    val joiningDateMillis: Long? = null,
    val salary: String = "",
)

data class EmployeeFormErrors(
    val fullName: String? = null,
    val email: String? = null,
    val phoneNumber: String? = null,
    val address: String? = null,
    val gender: String? = null,
    val department: String? = null,
    val skills: String? = null,
    val employmentType: String? = null,
    val joiningDate: String? = null,
    val salary: String? = null,
) {
    val isValid: Boolean
        get() = fullName == null &&
            email == null &&
            phoneNumber == null &&
            address == null &&
            gender == null &&
            department == null &&
            skills == null &&
            employmentType == null &&
            joiningDate == null &&
            salary == null
}

/**
 * Pure Kotlin Multiplatform form validator for all employee profile fields.
 */
object EmployeeFormValidator {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MAX_RESUME_BYTES: Long = 5L * 1024L * 1024L

    fun validateFullName(raw: String): String? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "Full name is required"
            trimmed.length < 3 -> "Full name must be at least 3 characters"
            else -> null
        }
    }

    fun validateEmail(raw: String): String? {
        val trimmed = raw.trim().lowercase()
        return when {
            trimmed.isEmpty() -> "Email is required"
            !emailRegex.matches(trimmed) -> "Enter a valid email address"
            else -> null
        }
    }

    fun validatePhone(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Phone number is required"
        val normalized = PhoneNormalizer.normalize(trimmed)
        return when {
            !normalized.all { it.isDigit() } -> "Phone number must contain digits only"
            normalized.length != 10 -> "Phone number must be exactly 10 digits"
            else -> null
        }
    }

    fun validateAddress(raw: String): String? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "Address is required"
            trimmed.length < 6 -> "Address must be at least 6 characters"
            else -> null
        }
    }

    fun validateGender(gender: Gender?): String? =
        if (gender == null) "Please select a gender" else null

    fun validateDepartment(department: Department?): String? =
        if (department == null) "Please select a department" else null

    fun validateSkills(skills: Set<Skill>): String? =
        if (skills.isEmpty()) "Select at least one skill" else null

    fun validateEmploymentType(employmentType: EmploymentType?): String? =
        if (employmentType == null) "Please select an employment type" else null

    fun validateJoiningDate(joiningDateMillis: Long?, todayEndMillis: Long): String? =
        when {
            joiningDateMillis == null -> "Joining date is required"
            joiningDateMillis > todayEndMillis -> "Joining date cannot be in the future"
            else -> null
        }

    fun validateSalary(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Salary is required"
        val parsed = trimmed.toDoubleOrNull()
        return when {
            parsed == null -> "Enter a valid number"
            parsed <= 0.0 -> "Salary must be a positive number"
            else -> null
        }
    }

    fun validateAll(input: EmployeeFormInput, todayEndMillis: Long): EmployeeFormErrors =
        EmployeeFormErrors(
            fullName = validateFullName(input.fullName),
            email = validateEmail(input.email),
            phoneNumber = validatePhone(input.phoneNumber),
            address = validateAddress(input.address),
            gender = validateGender(input.gender),
            department = validateDepartment(input.department),
            skills = validateSkills(input.skills),
            employmentType = validateEmploymentType(input.employmentType),
            joiningDate = validateJoiningDate(input.joiningDateMillis, todayEndMillis),
            salary = validateSalary(input.salary),
        )
}
