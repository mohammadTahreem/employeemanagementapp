package com.thrm.employeemanagementapp.domain.dsa

import com.thrm.employeemanagementapp.domain.model.Employee

data class DuplicateCheckResult(
    val duplicateEmail: Boolean = false,
    val duplicatePhone: Boolean = false,
    val duplicateName: Boolean = false,
) {
    val hasAnyDuplicate: Boolean
        get() = duplicateEmail || duplicatePhone || duplicateName
}

/**
 * In-memory HashMap/HashSet-backed duplicate detector for O(1) employee uniqueness checks.
 *
 * Maintains normalized email, normalized phone, and lowercase trimmed name indices mapped to
 * the owning employee ID so edits can exclude the record currently being updated without
 * sacrificing O(1) lookup performance.
 *
 * Time complexity:
 * - [populate]: O(n) where n = number of employees
 * - [checkDuplicate], [isDuplicate], [onInsert], [onDelete]: O(1) average
 *
 * Space complexity: O(n) where n = number of employees
 */
class DuplicateIndex {
    private val emailIndex = HashMap<String, Long>()
    private val phoneIndex = HashMap<String, Long>()
    private val nameIndex = HashMap<String, Long>()

    val indexedEmailCount: Int get() = emailIndex.size
    val indexedPhoneCount: Int get() = phoneIndex.size

    /**
     * Rebuilds all lookup maps from [employees].
     * Time complexity: O(n), Space complexity: O(n).
     */
    fun populate(employees: List<Employee>) {
        emailIndex.clear()
        phoneIndex.clear()
        nameIndex.clear()
        for (employee in employees) {
            onInsert(employee)
        }
    }

    /**
     * Checks for duplicate email or normalized phone before persist.
     * Time complexity: O(1) average — HashMap/HashSet key lookup.
     * Space complexity: O(1) auxiliary (index itself is O(n)).
     */
    fun isDuplicate(email: String, normalizedPhone: String): Boolean {
        val emailOwner = emailIndex[email.trim().lowercase()]
        val phoneOwner = phoneIndex[normalizedPhone]
        return emailOwner != null || phoneOwner != null
    }

    /**
     * Detailed duplicate check supporting edit-mode self-exclusion via [excludeEmployeeId].
     * Time complexity: O(1) average.
     * Space complexity: O(1) auxiliary.
     */
    fun checkDuplicate(
        email: String,
        normalizedPhone: String,
        fullName: String = "",
        excludeEmployeeId: Long? = null,
    ): DuplicateCheckResult {
        val normEmail = email.trim().lowercase()
        val normName = fullName.trim().lowercase()

        val emailOwner = emailIndex[normEmail]
        val phoneOwner = phoneIndex[normalizedPhone]
        val nameOwner = if (normName.isNotEmpty()) nameIndex[normName] else null

        return DuplicateCheckResult(
            duplicateEmail = emailOwner != null && emailOwner != excludeEmployeeId,
            duplicatePhone = phoneOwner != null && phoneOwner != excludeEmployeeId,
            duplicateName = nameOwner != null && nameOwner != excludeEmployeeId,
        )
    }

    /**
     * Inserts or updates [employee] keys in O(1) average time.
     */
    fun onInsert(employee: Employee) {
        emailIndex[employee.email.trim().lowercase()] = employee.id
        phoneIndex[employee.normalizedPhone] = employee.id
        nameIndex[employee.fullName.trim().lowercase()] = employee.id
    }

    /**
     * Updates keys after an edit in O(1) average time, removing stale keys from [previous].
     */
    fun onUpdate(previous: Employee?, updated: Employee) {
        if (previous != null) {
            onDelete(previous)
        }
        onInsert(updated)
    }

    /**
     * Removes [employee] keys in O(1) average time if they still belong to this employee ID.
     */
    fun onDelete(employee: Employee) {
        val emailKey = employee.email.trim().lowercase()
        if (emailIndex[emailKey] == employee.id) {
            emailIndex.remove(emailKey)
        }
        if (phoneIndex[employee.normalizedPhone] == employee.id) {
            phoneIndex.remove(employee.normalizedPhone)
        }
        val nameKey = employee.fullName.trim().lowercase()
        if (nameIndex[nameKey] == employee.id) {
            nameIndex.remove(nameKey)
        }
    }
}
