package com.thrm.employeemanagementapp.data.repository

import com.thrm.employeemanagementapp.data.db.EmployeeDao
import com.thrm.employeemanagementapp.data.db.toDomain
import com.thrm.employeemanagementapp.data.db.toEntity
import com.thrm.employeemanagementapp.data.prefs.AppPreferencesRepository
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill
import com.thrm.employeemanagementapp.domain.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface EmployeeRepository {
    fun observeAllEmployees(): Flow<List<Employee>>
    fun observeEmployeeById(id: Long): Flow<Employee?>
    suspend fun getAllEmployeesOnce(): List<Employee>
    suspend fun getEmployeesPage(limit: Int, offset: Int): List<Employee>
    suspend fun getEmployeeByIdOnce(id: Long): Employee?
    suspend fun insertEmployee(employee: Employee): Long
    suspend fun updateEmployee(employee: Employee)
    suspend fun deleteEmployeeById(id: Long)
    suspend fun seedInitialEmployeesIfNeeded()
}

class EmployeeRepositoryImpl(
    private val dao: EmployeeDao,
    private val prefs: AppPreferencesRepository,
    private val timeProvider: TimeProvider,
) : EmployeeRepository {

    override fun observeAllEmployees(): Flow<List<Employee>> =
        dao.observeAllEmployees()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.IO)

    override fun observeEmployeeById(id: Long): Flow<Employee?> =
        dao.observeEmployeeById(id)
            .map { it?.toDomain() }
            .flowOn(Dispatchers.IO)

    override suspend fun getAllEmployeesOnce(): List<Employee> = withContext(Dispatchers.IO) {
        dao.getAllEmployeesOnce().map { it.toDomain() }
    }

    override suspend fun getEmployeesPage(limit: Int, offset: Int): List<Employee> =
        withContext(Dispatchers.IO) {
            dao.getEmployeesPage(limit, offset).map { it.toDomain() }
        }

    override suspend fun getEmployeeByIdOnce(id: Long): Employee? = withContext(Dispatchers.IO) {
        dao.getEmployeeByIdOnce(id)?.toDomain()
    }

    override suspend fun insertEmployee(employee: Employee): Long = withContext(Dispatchers.IO) {
        val now = timeProvider.nowMillis()
        val stamped = employee.copy(
            createdAt = if (employee.createdAt > 0L) employee.createdAt else now,
            updatedAt = now,
        )
        dao.insertEmployee(stamped.toEntity())
    }

    override suspend fun updateEmployee(employee: Employee) = withContext(Dispatchers.IO) {
        val now = timeProvider.nowMillis()
        dao.updateEmployee(employee.copy(updatedAt = now).toEntity())
    }

    override suspend fun deleteEmployeeById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteEmployeeById(id)
    }

    override suspend fun seedInitialEmployeesIfNeeded() = withContext(Dispatchers.IO) {
        if (prefs.isInitialSeedDone()) return@withContext
        if (dao.countEmployees() == 0) {
            val now = timeProvider.nowMillis()
            val day = 86_400_000L
            val samples = listOf(
                Employee(
                    fullName = "Aarav Mehta",
                    email = "aarav.mehta@acme.io",
                    phoneNumber = "9876543210",
                    normalizedPhone = "9876543210",
                    address = "420 Tech Park Avenue, Bengaluru",
                    gender = Gender.MALE,
                    department = Department.ENGINEERING,
                    skills = listOf(Skill.KOTLIN, Skill.COMPOSE, Skill.ARCHITECTURE),
                    employmentType = EmploymentType.FULL_TIME,
                    isActive = true,
                    joiningDateMillis = now - 420 * day,
                    salary = 148_000.0,
                    createdAt = now - 420 * day,
                    updatedAt = now,
                ),
                Employee(
                    fullName = "Sophia Chen",
                    email = "sophia.chen@acme.io",
                    phoneNumber = "9820112233",
                    normalizedPhone = "9820112233",
                    address = "88 Harbor Boulevard, Seattle",
                    gender = Gender.FEMALE,
                    department = Department.DESIGN,
                    skills = listOf(Skill.UI_UX, Skill.COMPOSE),
                    employmentType = EmploymentType.FULL_TIME,
                    isActive = true,
                    joiningDateMillis = now - 310 * day,
                    salary = 122_000.0,
                    createdAt = now - 310 * day,
                    updatedAt = now,
                ),
                Employee(
                    fullName = "Liam O'Connor",
                    email = "liam.oconnor@acme.io",
                    phoneNumber = "9811223344",
                    normalizedPhone = "9811223344",
                    address = "15 Riverfront Lane, Austin",
                    gender = Gender.MALE,
                    department = Department.ENGINEERING,
                    skills = listOf(Skill.SWIFT, Skill.IOS, Skill.CI_CD),
                    employmentType = EmploymentType.FULL_TIME,
                    isActive = true,
                    joiningDateMillis = now - 250 * day,
                    salary = 136_000.0,
                    createdAt = now - 250 * day,
                    updatedAt = now,
                ),
                Employee(
                    fullName = "Priya Nair",
                    email = "priya.nair@acme.io",
                    phoneNumber = "9845098450",
                    normalizedPhone = "9845098450",
                    address = "29 MG Road, Kochi",
                    gender = Gender.FEMALE,
                    department = Department.HR,
                    skills = listOf(Skill.ARCHITECTURE, Skill.TESTING),
                    employmentType = EmploymentType.FULL_TIME,
                    isActive = true,
                    joiningDateMillis = now - 190 * day,
                    salary = 88_000.0,
                    createdAt = now - 190 * day,
                    updatedAt = now,
                ),
                Employee(
                    fullName = "Marcus Vance",
                    email = "marcus.vance@acme.io",
                    phoneNumber = "9765432109",
                    normalizedPhone = "9765432109",
                    address = "742 Evergreen Terrace, Chicago",
                    gender = Gender.MALE,
                    department = Department.FINANCE,
                    skills = listOf(Skill.SQL, Skill.ARCHITECTURE),
                    employmentType = EmploymentType.FULL_TIME,
                    isActive = true,
                    joiningDateMillis = now - 540 * day,
                    salary = 155_000.0,
                    createdAt = now - 540 * day,
                    updatedAt = now,
                ),
                Employee(
                    fullName = "Elena Rostova",
                    email = "elena.rostova@acme.io",
                    phoneNumber = "9712345678",
                    normalizedPhone = "9712345678",
                    address = "612 Sunset Blvd, San Diego",
                    gender = Gender.FEMALE,
                    department = Department.SALES,
                    skills = listOf(Skill.UI_UX, Skill.TESTING),
                    employmentType = EmploymentType.PART_TIME,
                    isActive = false,
                    joiningDateMillis = now - 95 * day,
                    salary = 64_000.0,
                    createdAt = now - 95 * day,
                    updatedAt = now,
                ),
                Employee(
                    fullName = "Noah Kim",
                    email = "noah.kim@acme.io",
                    phoneNumber = "9654321987",
                    normalizedPhone = "9654321987",
                    address = "901 Pine Street, Portland",
                    gender = Gender.PREFER_NOT_TO_SAY,
                    department = Department.OPS,
                    skills = listOf(Skill.CI_CD, Skill.SQL, Skill.ANDROID),
                    employmentType = EmploymentType.CONTRACT,
                    isActive = true,
                    joiningDateMillis = now - 45 * day,
                    salary = 112_000.0,
                    createdAt = now - 45 * day,
                    updatedAt = now,
                ),
            )
            samples.forEach { dao.insertEmployee(it.toEntity()) }
        }
        prefs.markInitialSeedDone()
    }
}
