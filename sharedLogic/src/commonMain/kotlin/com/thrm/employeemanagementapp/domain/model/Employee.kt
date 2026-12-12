package com.thrm.employeemanagementapp.domain.model

data class Employee(
    val id: Long = 0L,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val normalizedPhone: String,
    val address: String,
    val gender: Gender,
    val department: Department,
    val skills: List<Skill>,
    val employmentType: EmploymentType,
    val isActive: Boolean = true,
    val joiningDateMillis: Long,
    val salary: Double,
    val profileImagePath: String? = null,
    val resumePath: String? = null,
    val resumeName: String? = null,
    val resumeSizeBytes: Long? = null,
    val resumeMimeType: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    val initials: String
        get() = fullName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
}

enum class ActiveFilter(val displayName: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive"),
}

data class FilterState(
    val departments: Set<Department> = emptySet(),
    val activeFilter: ActiveFilter = ActiveFilter.ALL,
    val employmentType: EmploymentType? = null,
) {
    val activeCount: Int
        get() = departments.size +
            (if (activeFilter != ActiveFilter.ALL) 1 else 0) +
            (if (employmentType != null) 1 else 0)

    val hasActiveFilters: Boolean get() = activeCount > 0

    fun matches(employee: Employee): Boolean {
        val matchesDept = departments.isEmpty() || employee.department in departments
        val matchesActive = when (activeFilter) {
            ActiveFilter.ALL -> true
            ActiveFilter.ACTIVE -> employee.isActive
            ActiveFilter.INACTIVE -> !employee.isActive
        }
        val matchesType = employmentType == null || employee.employmentType == employmentType
        return matchesDept && matchesActive && matchesType
    }
}

data class DepartmentSummary(
    val department: Department,
    val totalCount: Int,
    val activeCount: Int,
    val inactiveCount: Int,
    val totalPayroll: Double,
    val averageSalary: Double,
)
