package com.thrm.employeemanagementapp.data.repository

import com.thrm.employeemanagementapp.data.db.EmployeeDao
import com.thrm.employeemanagementapp.data.db.toDomain
import com.thrm.employeemanagementapp.data.db.toEntity
import com.thrm.employeemanagementapp.data.prefs.AppPreferencesRepository
import com.thrm.employeemanagementapp.domain.model.ActiveFilter
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.FilterState
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill
import com.thrm.employeemanagementapp.domain.model.SortOption
import com.thrm.employeemanagementapp.domain.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class EmployeeCursorPage(
    val items: List<Employee>,
    val totalFilteredCount: Int,
    val hasMore: Boolean,
)

interface EmployeeRepository {
    fun observeAllEmployees(): Flow<List<Employee>>
    fun observeEmployeeById(id: Long): Flow<Employee?>
    suspend fun getAllEmployeesOnce(): List<Employee>
    suspend fun getEmployeesPage(limit: Int, offset: Int): List<Employee>
    suspend fun getEmployeesPageByCursor(
        query: String,
        filterState: FilterState,
        sortOption: SortOption,
        cursorEmployee: Employee?,
        limit: Int,
    ): EmployeeCursorPage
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

    override suspend fun getEmployeesPageByCursor(
        query: String,
        filterState: FilterState,
        sortOption: SortOption,
        cursorEmployee: Employee?,
        limit: Int,
    ): EmployeeCursorPage = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        val activeInt = when (filterState.activeFilter) {
            ActiveFilter.ALL -> -1
            ActiveFilter.ACTIVE -> 1
            ActiveFilter.INACTIVE -> 0
        }
        val empTypeName = filterState.employmentType?.name
        val hasDepts = if (filterState.departments.isEmpty()) 0 else 1
        val deptNames = if (filterState.departments.isEmpty()) {
            listOf("")
        } else {
            filterState.departments.map { it.name }
        }

        val totalCount = dao.countFilteredEmployees(
            query = trimmedQuery,
            activeFilter = activeInt,
            employmentType = empTypeName,
            hasDeptFilter = hasDepts,
            departments = deptNames,
        )

        val isFirstPage = if (cursorEmployee == null) 1 else 0
        val cursorId = cursorEmployee?.id ?: 0L
        val fetchLimit = limit + 1

        val rawPage = when (sortOption) {
            SortOption.NAME_ASC -> dao.getPageCursorNameAsc(
                query = trimmedQuery,
                activeFilter = activeInt,
                employmentType = empTypeName,
                hasDeptFilter = hasDepts,
                departments = deptNames,
                isFirstPage = isFirstPage,
                cursorName = cursorEmployee?.fullName ?: "",
                cursorId = cursorId,
                limit = fetchLimit,
            )
            SortOption.NAME_DESC -> dao.getPageCursorNameDesc(
                query = trimmedQuery,
                activeFilter = activeInt,
                employmentType = empTypeName,
                hasDeptFilter = hasDepts,
                departments = deptNames,
                isFirstPage = isFirstPage,
                cursorName = cursorEmployee?.fullName ?: "",
                cursorId = cursorId,
                limit = fetchLimit,
            )
            SortOption.JOINING_DATE_NEWEST -> dao.getPageCursorDateDesc(
                query = trimmedQuery,
                activeFilter = activeInt,
                employmentType = empTypeName,
                hasDeptFilter = hasDepts,
                departments = deptNames,
                isFirstPage = isFirstPage,
                cursorDate = cursorEmployee?.joiningDateMillis ?: 0L,
                cursorId = cursorId,
                limit = fetchLimit,
            )
            SortOption.JOINING_DATE_OLDEST -> dao.getPageCursorDateAsc(
                query = trimmedQuery,
                activeFilter = activeInt,
                employmentType = empTypeName,
                hasDeptFilter = hasDepts,
                departments = deptNames,
                isFirstPage = isFirstPage,
                cursorDate = cursorEmployee?.joiningDateMillis ?: 0L,
                cursorId = cursorId,
                limit = fetchLimit,
            )
            SortOption.SALARY_HIGH_LOW -> dao.getPageCursorSalaryDesc(
                query = trimmedQuery,
                activeFilter = activeInt,
                employmentType = empTypeName,
                hasDeptFilter = hasDepts,
                departments = deptNames,
                isFirstPage = isFirstPage,
                cursorSalary = cursorEmployee?.salary ?: 0.0,
                cursorId = cursorId,
                limit = fetchLimit,
            )
            SortOption.SALARY_LOW_HIGH -> dao.getPageCursorSalaryAsc(
                query = trimmedQuery,
                activeFilter = activeInt,
                employmentType = empTypeName,
                hasDeptFilter = hasDepts,
                departments = deptNames,
                isFirstPage = isFirstPage,
                cursorSalary = cursorEmployee?.salary ?: 0.0,
                cursorId = cursorId,
                limit = fetchLimit,
            )
        }

        val hasMore = rawPage.size > limit
        val items = rawPage.take(limit).map { it.toDomain() }
        EmployeeCursorPage(
            items = items,
            totalFilteredCount = totalCount,
            hasMore = hasMore,
        )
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
        if (prefs.getSeedVersion() >= TARGET_SEED_VERSION) return@withContext

        val now = timeProvider.nowMillis()
        val day = 86_400_000L
        val samples = buildDefaultEmployees(now, day)
        val existing = dao.getAllEmployeesOnce()
        val existingEmails = existing.map { it.email.trim().lowercase() }.toHashSet()
        val existingPhones = existing.map { it.normalizedPhone }.toHashSet()
        val existingNames = existing.map { it.fullName.trim().lowercase() }.toHashSet()

        for (sample in samples) {
            val emailKey = sample.email.trim().lowercase()
            val nameKey = sample.fullName.trim().lowercase()
            if (emailKey !in existingEmails &&
                sample.normalizedPhone !in existingPhones &&
                nameKey !in existingNames
            ) {
                dao.insertEmployee(sample.toEntity())
                existingEmails.add(emailKey)
                existingPhones.add(sample.normalizedPhone)
                existingNames.add(nameKey)
            }
        }
        prefs.setSeedVersion(TARGET_SEED_VERSION)
        prefs.markInitialSeedDone()
    }

    private fun buildDefaultEmployees(now: Long, day: Long): List<Employee> = listOf(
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
        Employee(
            fullName = "Mohammad Tahreem Qadiri",
            email = "tahreem@example.com",
            phoneNumber = "9999888888",
            normalizedPhone = "9654326667",
            address = "901 Sunset Blvd, Chicago",
            gender = Gender.MALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.CI_CD, Skill.SQL, Skill.ANDROID),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 1 * day,
            salary = 512_000.0,
            createdAt = now - 44 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Amelia Brooks",
            email = "amelia.brooks@acme.io",
            phoneNumber = "9810000109",
            normalizedPhone = "9810000109",
            address = "101 Beacon Street, Boston",
            gender = Gender.FEMALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.KOTLIN, Skill.ANDROID, Skill.TESTING),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 380 * day,
            salary = 142_000.0,
            createdAt = now - 380 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Lucas Morales",
            email = "lucas.morales@acme.io",
            phoneNumber = "9810000110",
            normalizedPhone = "9810000110",
            address = "245 Brickell Ave, Miami",
            gender = Gender.MALE,
            department = Department.SALES,
            skills = listOf(Skill.UI_UX, Skill.SQL),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 290 * day,
            salary = 98_000.0,
            createdAt = now - 290 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Zoe Patel",
            email = "zoe.patel@acme.io",
            phoneNumber = "9810000111",
            normalizedPhone = "9810000111",
            address = "55 Koramangala 4th Block, Bengaluru",
            gender = Gender.FEMALE,
            department = Department.DESIGN,
            skills = listOf(Skill.UI_UX, Skill.COMPOSE, Skill.IOS),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 215 * day,
            salary = 118_500.0,
            createdAt = now - 215 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Ethan Wright",
            email = "ethan.wright@acme.io",
            phoneNumber = "9810000112",
            normalizedPhone = "9810000112",
            address = "318 Madison Ave, New York",
            gender = Gender.MALE,
            department = Department.FINANCE,
            skills = listOf(Skill.SQL, Skill.TESTING),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 475 * day,
            salary = 161_000.0,
            createdAt = now - 475 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Hannah Lindqvist",
            email = "hannah.lindqvist@acme.io",
            phoneNumber = "9810000113",
            normalizedPhone = "9810000113",
            address = "77 Northlake Way, Seattle",
            gender = Gender.FEMALE,
            department = Department.OPS,
            skills = listOf(Skill.CI_CD, Skill.ARCHITECTURE),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 160 * day,
            salary = 127_000.0,
            createdAt = now - 160 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Devon Carter",
            email = "devon.carter@acme.io",
            phoneNumber = "9810000114",
            normalizedPhone = "9810000114",
            address = "812 Congress Ave, Austin",
            gender = Gender.PREFER_NOT_TO_SAY,
            department = Department.HR,
            skills = listOf(Skill.UI_UX, Skill.TESTING),
            employmentType = EmploymentType.PART_TIME,
            isActive = true,
            joiningDateMillis = now - 130 * day,
            salary = 74_000.0,
            createdAt = now - 130 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Isabella Rossi",
            email = "isabella.rossi@acme.io",
            phoneNumber = "9810000115",
            normalizedPhone = "9810000115",
            address = "194 Market Street, San Francisco",
            gender = Gender.FEMALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.SWIFT, Skill.IOS, Skill.ARCHITECTURE),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 340 * day,
            salary = 168_000.0,
            createdAt = now - 340 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Caleb Foster",
            email = "caleb.foster@acme.io",
            phoneNumber = "9810000116",
            normalizedPhone = "9810000116",
            address = "405 Peachtree Street, Atlanta",
            gender = Gender.MALE,
            department = Department.SALES,
            skills = listOf(Skill.SQL, Skill.CI_CD),
            employmentType = EmploymentType.CONTRACT,
            isActive = false,
            joiningDateMillis = now - 260 * day,
            salary = 82_000.0,
            createdAt = now - 260 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Maya Deshmukh",
            email = "maya.deshmukh@acme.io",
            phoneNumber = "9810000117",
            normalizedPhone = "9810000117",
            address = "12 Baner Road, Pune",
            gender = Gender.FEMALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.KOTLIN, Skill.COMPOSE, Skill.TESTING),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 110 * day,
            salary = 131_000.0,
            createdAt = now - 110 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Owen Gallagher",
            email = "owen.gallagher@acme.io",
            phoneNumber = "9810000118",
            normalizedPhone = "9810000118",
            address = "640 Blake Street, Denver",
            gender = Gender.MALE,
            department = Department.OPS,
            skills = listOf(Skill.CI_CD, Skill.SQL),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 500 * day,
            salary = 139_000.0,
            createdAt = now - 500 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Nadia Al-Mansoor",
            email = "nadia.almansoor@acme.io",
            phoneNumber = "9810000119",
            normalizedPhone = "9810000119",
            address = "2310 Gulf Freeway, Houston",
            gender = Gender.FEMALE,
            department = Department.FINANCE,
            skills = listOf(Skill.SQL, Skill.ARCHITECTURE),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 85 * day,
            salary = 144_000.0,
            createdAt = now - 85 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Julian Park",
            email = "julian.park@acme.io",
            phoneNumber = "9810000120",
            normalizedPhone = "9810000120",
            address = "52 University Ave, Palo Alto",
            gender = Gender.MALE,
            department = Department.DESIGN,
            skills = listOf(Skill.UI_UX, Skill.ANDROID),
            employmentType = EmploymentType.CONTRACT,
            isActive = true,
            joiningDateMillis = now - 70 * day,
            salary = 109_000.0,
            createdAt = now - 70 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Chloe Bennett",
            email = "chloe.bennett@acme.io",
            phoneNumber = "9810000121",
            normalizedPhone = "9810000121",
            address = "315 Broadway, Nashville",
            gender = Gender.FEMALE,
            department = Department.HR,
            skills = listOf(Skill.TESTING, Skill.UI_UX),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 365 * day,
            salary = 92_000.0,
            createdAt = now - 365 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Ryan Takahashi",
            email = "ryan.takahashi@acme.io",
            phoneNumber = "9810000122",
            normalizedPhone = "9810000122",
            address = "880 Wilshire Blvd, Los Angeles",
            gender = Gender.MALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.KOTLIN, Skill.ANDROID, Skill.CI_CD),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 230 * day,
            salary = 152_000.0,
            createdAt = now - 230 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Sienna Alvarez",
            email = "sienna.alvarez@acme.io",
            phoneNumber = "9810000123",
            normalizedPhone = "9810000123",
            address = "1400 Camelback Rd, Phoenix",
            gender = Gender.FEMALE,
            department = Department.SALES,
            skills = listOf(Skill.SQL, Skill.UI_UX),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 150 * day,
            salary = 104_000.0,
            createdAt = now - 150 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Victor Petrov",
            email = "victor.petrov@acme.io",
            phoneNumber = "9810000124",
            normalizedPhone = "9810000124",
            address = "490 Nicollet Mall, Minneapolis",
            gender = Gender.MALE,
            department = Department.OPS,
            skills = listOf(Skill.CI_CD, Skill.TESTING, Skill.SQL),
            employmentType = EmploymentType.PART_TIME,
            isActive = false,
            joiningDateMillis = now - 410 * day,
            salary = 79_000.0,
            createdAt = now - 410 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Grace Okafor",
            email = "grace.okafor@acme.io",
            phoneNumber = "9810000125",
            normalizedPhone = "9810000125",
            address = "210 South Tryon St, Charlotte",
            gender = Gender.FEMALE,
            department = Department.FINANCE,
            skills = listOf(Skill.SQL, Skill.TESTING),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 275 * day,
            salary = 133_000.0,
            createdAt = now - 275 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Benjamin Hayes",
            email = "benjamin.hayes@acme.io",
            phoneNumber = "9810000126",
            normalizedPhone = "9810000126",
            address = "725 West Loop, Dallas",
            gender = Gender.MALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.KOTLIN, Skill.SWIFT, Skill.ARCHITECTURE),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 600 * day,
            salary = 179_000.0,
            createdAt = now - 600 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Aria Watanabe",
            email = "aria.watanabe@acme.io",
            phoneNumber = "9810000127",
            normalizedPhone = "9810000127",
            address = "1122 Pearl Street, Boulder",
            gender = Gender.FEMALE,
            department = Department.DESIGN,
            skills = listOf(Skill.UI_UX, Skill.COMPOSE),
            employmentType = EmploymentType.PART_TIME,
            isActive = true,
            joiningDateMillis = now - 60 * day,
            salary = 86_000.0,
            createdAt = now - 60 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Sebastian Novak",
            email = "sebastian.novak@acme.io",
            phoneNumber = "9810000128",
            normalizedPhone = "9810000128",
            address = "300 Woodward Ave, Detroit",
            gender = Gender.MALE,
            department = Department.HR,
            skills = listOf(Skill.ARCHITECTURE, Skill.SQL),
            employmentType = EmploymentType.CONTRACT,
            isActive = true,
            joiningDateMillis = now - 35 * day,
            salary = 95_000.0,
            createdAt = now - 35 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Layla Haddad",
            email = "layla.haddad@acme.io",
            phoneNumber = "9810000129",
            normalizedPhone = "9810000129",
            address = "510 King Street, Charleston",
            gender = Gender.FEMALE,
            department = Department.SALES,
            skills = listOf(Skill.UI_UX, Skill.TESTING),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 175 * day,
            salary = 107_500.0,
            createdAt = now - 175 * day,
            updatedAt = now,
        ),
        Employee(
            fullName = "Mateo Silva",
            email = "mateo.silva@acme.io",
            phoneNumber = "9810000130",
            normalizedPhone = "9810000130",
            address = "950 Brickell Bay Dr, Miami",
            gender = Gender.MALE,
            department = Department.ENGINEERING,
            skills = listOf(Skill.COMPOSE, Skill.ANDROID, Skill.IOS),
            employmentType = EmploymentType.FULL_TIME,
            isActive = true,
            joiningDateMillis = now - 20 * day,
            salary = 146_000.0,
            createdAt = now - 20 * day,
            updatedAt = now,
        ),
    )

    private companion object {
        const val TARGET_SEED_VERSION = 2
    }
}
