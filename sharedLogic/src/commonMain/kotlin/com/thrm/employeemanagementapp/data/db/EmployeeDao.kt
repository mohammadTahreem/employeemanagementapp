package com.thrm.employeemanagementapp.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY createdAt DESC")
    fun observeAllEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees ORDER BY createdAt DESC")
    suspend fun getAllEmployeesOnce(): List<EmployeeEntity>

    @Query("SELECT * FROM employees ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getEmployeesPage(limit: Int, offset: Int): List<EmployeeEntity>

    @Query(
        """
        SELECT COUNT(*) FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
        """
    )
    suspend fun countFilteredEmployees(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
    ): Int

    @Query(
        """
        SELECT * FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
          AND (:isFirstPage = 1 OR LOWER(fullName) > LOWER(:cursorName) OR (LOWER(fullName) = LOWER(:cursorName) AND id > :cursorId))
        ORDER BY LOWER(fullName) ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getPageCursorNameAsc(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
        isFirstPage: Int,
        cursorName: String,
        cursorId: Long,
        limit: Int,
    ): List<EmployeeEntity>

    @Query(
        """
        SELECT * FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
          AND (:isFirstPage = 1 OR LOWER(fullName) < LOWER(:cursorName) OR (LOWER(fullName) = LOWER(:cursorName) AND id < :cursorId))
        ORDER BY LOWER(fullName) DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun getPageCursorNameDesc(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
        isFirstPage: Int,
        cursorName: String,
        cursorId: Long,
        limit: Int,
    ): List<EmployeeEntity>

    @Query(
        """
        SELECT * FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
          AND (:isFirstPage = 1 OR joiningDateMillis < :cursorDate OR (joiningDateMillis = :cursorDate AND id < :cursorId))
        ORDER BY joiningDateMillis DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun getPageCursorDateDesc(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
        isFirstPage: Int,
        cursorDate: Long,
        cursorId: Long,
        limit: Int,
    ): List<EmployeeEntity>

    @Query(
        """
        SELECT * FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
          AND (:isFirstPage = 1 OR joiningDateMillis > :cursorDate OR (joiningDateMillis = :cursorDate AND id > :cursorId))
        ORDER BY joiningDateMillis ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getPageCursorDateAsc(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
        isFirstPage: Int,
        cursorDate: Long,
        cursorId: Long,
        limit: Int,
    ): List<EmployeeEntity>

    @Query(
        """
        SELECT * FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
          AND (:isFirstPage = 1 OR salary < :cursorSalary OR (salary = :cursorSalary AND id < :cursorId))
        ORDER BY salary DESC, id DESC
        LIMIT :limit
        """
    )
    suspend fun getPageCursorSalaryDesc(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
        isFirstPage: Int,
        cursorSalary: Double,
        cursorId: Long,
        limit: Int,
    ): List<EmployeeEntity>

    @Query(
        """
        SELECT * FROM employees
        WHERE (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR department LIKE '%' || :query || '%')
          AND (:activeFilter = -1 OR isActive = :activeFilter)
          AND (:employmentType IS NULL OR employmentType = :employmentType)
          AND (:hasDeptFilter = 0 OR department IN (:departments))
          AND (:isFirstPage = 1 OR salary > :cursorSalary OR (salary = :cursorSalary AND id > :cursorId))
        ORDER BY salary ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getPageCursorSalaryAsc(
        query: String,
        activeFilter: Int,
        employmentType: String?,
        hasDeptFilter: Int,
        departments: List<String>,
        isFirstPage: Int,
        cursorSalary: Double,
        cursorId: Long,
        limit: Int,
    ): List<EmployeeEntity>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    fun observeEmployeeById(id: Long): Flow<EmployeeEntity?>

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeByIdOnce(id: Long): EmployeeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(entity: EmployeeEntity): Long

    @Update
    suspend fun updateEmployee(entity: EmployeeEntity)

    @Query("DELETE FROM employees WHERE id = :id")
    suspend fun deleteEmployeeById(id: Long)

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun countEmployees(): Int
}
