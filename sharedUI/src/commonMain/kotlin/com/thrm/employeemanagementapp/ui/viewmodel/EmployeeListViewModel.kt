package com.thrm.employeemanagementapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thrm.employeemanagementapp.data.repository.EmployeeRepository
import com.thrm.employeemanagementapp.domain.dsa.DuplicateIndex
import com.thrm.employeemanagementapp.domain.dsa.EmployeeSearchTrie
import com.thrm.employeemanagementapp.domain.dsa.RecentlyViewedQueue
import com.thrm.employeemanagementapp.domain.dsa.TopEarnersConfig
import com.thrm.employeemanagementapp.domain.dsa.UndoDeleteStack
import com.thrm.employeemanagementapp.domain.dsa.topNBySalary
import com.thrm.employeemanagementapp.domain.model.ActiveFilter
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.DepartmentSummary
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.FilterState
import com.thrm.employeemanagementapp.domain.model.SortOption
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmployeeListUiState(
    val isInitialLoading: Boolean = true,
    val employees: List<Employee> = emptyList(),
    val totalFilteredCount: Int = 0,
    val totalEmployeeCount: Int = 0,
    val searchQuery: String = "",
    val debouncedQuery: String = "",
    val searchSuggestions: List<String> = emptyList(),
    val filterState: FilterState = FilterState(),
    val sortOption: SortOption = SortOption.NAME_ASC,
    val hasMorePages: Boolean = false,
    val isLoadingNextPage: Boolean = false,
    val recentlyViewedEmployees: List<Employee> = emptyList(),
)

data class TopEarnersUiState(
    val topN: Int = TopEarnersConfig.DEFAULT_TOP_N,
    val topEarners: List<Employee> = emptyList(),
    val totalEmployeeCount: Int = 0,
)

data class DepartmentSummaryUiState(
    val summaries: List<DepartmentSummary> = emptyList(),
    val totalEmployees: Int = 0,
    val totalActiveEmployees: Int = 0,
    val totalPayroll: Double = 0.0,
)

sealed interface ListEvent {
    data class ShowUndoDelete(val deletedEmployeeName: String) : ListEvent
    data class ShowMessage(val message: String) : ListEvent
}

@OptIn(FlowPreview::class)
class EmployeeListViewModel(
    private val repository: EmployeeRepository,
    private val duplicateIndex: DuplicateIndex,
    private val undoDeleteStack: UndoDeleteStack,
    private val searchTrie: EmployeeSearchTrie,
    private val recentlyViewedQueue: RecentlyViewedQueue,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterState = MutableStateFlow(FilterState())
    private val _sortOption = MutableStateFlow(SortOption.NAME_ASC)
    private val _pageLimit = MutableStateFlow(PAGE_SIZE)
    private val _isLoadingNextPage = MutableStateFlow(false)
    private val _recentlyViewedIds = MutableStateFlow<List<Long>>(emptyList())
    private val _topN = MutableStateFlow(TopEarnersConfig.DEFAULT_TOP_N)

    private val _events = Channel<ListEvent>(Channel.BUFFERED)
    val events: Flow<ListEvent> = _events.receiveAsFlow()

    private val allEmployeesFlow = repository.observeAllEmployees()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            repository.seedInitialEmployeesIfNeeded()
        }
        viewModelScope.launch {
            allEmployeesFlow.collect { list ->
                duplicateIndex.populate(list)
                searchTrie.rebuild(list)
            }
        }
    }

    private val debouncedQueryFlow = _searchQuery
        .debounce(SEARCH_DEBOUNCE_MS)
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    private val queryAndFilterFlow = combine(
        _searchQuery,
        debouncedQueryFlow,
        _filterState,
        _sortOption,
    ) { rawQuery, debouncedQuery, filter, sort ->
        QueryParams(rawQuery, debouncedQuery, filter, sort)
    }

    val uiState: StateFlow<EmployeeListUiState> = combine(
        allEmployeesFlow,
        queryAndFilterFlow,
        _pageLimit,
        _isLoadingNextPage,
        _recentlyViewedIds,
    ) { allEmployees, params, pageLimit, loadingMore, recentIds ->
        val trimmedQuery = params.debouncedQuery.trim()
        val trieSuggestions = if (params.rawQuery.trim().isNotEmpty()) {
            searchTrie.suggestTerms(params.rawQuery, limit = 6)
        } else {
            emptyList()
        }

        val filtered = allEmployees.filter { emp ->
            val matchesSearch = if (trimmedQuery.isEmpty()) {
                true
            } else {
                emp.fullName.contains(trimmedQuery, ignoreCase = true) ||
                    emp.email.contains(trimmedQuery, ignoreCase = true) ||
                    emp.department.displayName.contains(trimmedQuery, ignoreCase = true)
            }
            matchesSearch && params.filter.matches(emp)
        }

        val sorted = when (params.sort) {
            SortOption.NAME_ASC -> filtered.sortedBy { it.fullName.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.fullName.lowercase() }
            SortOption.JOINING_DATE_NEWEST -> filtered.sortedByDescending { it.joiningDateMillis }
            SortOption.JOINING_DATE_OLDEST -> filtered.sortedBy { it.joiningDateMillis }
            SortOption.SALARY_HIGH_LOW -> filtered.sortedByDescending { it.salary }
            SortOption.SALARY_LOW_HIGH -> filtered.sortedBy { it.salary }
        }

        val paged = sorted.take(pageLimit)
        val byId = allEmployees.associateBy { it.id }
        val recentEmployees = recentIds.mapNotNull { byId[it] }

        EmployeeListUiState(
            isInitialLoading = false,
            employees = paged,
            totalFilteredCount = sorted.size,
            totalEmployeeCount = allEmployees.size,
            searchQuery = params.rawQuery,
            debouncedQuery = trimmedQuery,
            searchSuggestions = trieSuggestions,
            filterState = params.filter,
            sortOption = params.sort,
            hasMorePages = sorted.size > paged.size,
            isLoadingNextPage = loadingMore,
            recentlyViewedEmployees = recentEmployees,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EmployeeListUiState(),
    )

    val topEarnersState: StateFlow<TopEarnersUiState> = combine(
        allEmployeesFlow,
        _topN,
    ) { employees, n ->
        TopEarnersUiState(
            topN = n,
            topEarners = topNBySalary(employees, n),
            totalEmployeeCount = employees.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TopEarnersUiState(),
    )

    val departmentSummaryState: StateFlow<DepartmentSummaryUiState> = combine(
        allEmployeesFlow,
        _searchQuery,
    ) { employees, _ ->
        val grouped = employees.groupBy { it.department }
        val summaries = Department.entries.map { dept ->
            val members = grouped[dept].orEmpty()
            val totalPayroll = members.sumOf { it.salary }
            val active = members.count { it.isActive }
            DepartmentSummary(
                department = dept,
                totalCount = members.size,
                activeCount = active,
                inactiveCount = members.size - active,
                totalPayroll = totalPayroll,
                averageSalary = if (members.isNotEmpty()) totalPayroll / members.size else 0.0,
            )
        }
        DepartmentSummaryUiState(
            summaries = summaries,
            totalEmployees = employees.size,
            totalActiveEmployees = employees.count { it.isActive },
            totalPayroll = employees.sumOf { it.salary },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DepartmentSummaryUiState(),
    )

    fun observeEmployee(id: Long) = repository.observeEmployeeById(id)

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        _pageLimit.value = PAGE_SIZE
    }

    fun applyFilters(filterState: FilterState) {
        _filterState.value = filterState
        _pageLimit.value = PAGE_SIZE
    }

    fun previewMatchCount(candidateFilter: FilterState): Int {
        val trimmedQuery = debouncedQueryFlow.value.trim()
        return allEmployeesFlow.value.count { emp ->
            val matchesSearch = if (trimmedQuery.isEmpty()) {
                true
            } else {
                emp.fullName.contains(trimmedQuery, ignoreCase = true) ||
                    emp.email.contains(trimmedQuery, ignoreCase = true) ||
                    emp.department.displayName.contains(trimmedQuery, ignoreCase = true)
            }
            matchesSearch && candidateFilter.matches(emp)
        }
    }

    fun clearAllFilters() {
        _filterState.value = FilterState()
        _pageLimit.value = PAGE_SIZE
    }

    fun clearSearchAndFilters() {
        _searchQuery.value = ""
        _filterState.value = FilterState()
        _pageLimit.value = PAGE_SIZE
    }

    fun onSortOptionSelected(sortOption: SortOption) {
        _sortOption.value = sortOption
    }

    fun loadNextPage() {
        val currentState = uiState.value
        if (_isLoadingNextPage.value || !currentState.hasMorePages) return
        viewModelScope.launch {
            _isLoadingNextPage.value = true
            delay(180)
            _pageLimit.update { it + PAGE_SIZE }
            _isLoadingNextPage.value = false
        }
    }

    fun recordEmployeeViewed(employeeId: Long) {
        recentlyViewedQueue.recordView(employeeId)
        _recentlyViewedIds.value = recentlyViewedQueue.items()
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            repository.deleteEmployeeById(employee.id)
            duplicateIndex.onDelete(employee)
            recentlyViewedQueue.remove(employee.id)
            _recentlyViewedIds.value = recentlyViewedQueue.items()
            undoDeleteStack.push(employee)
            _events.send(ListEvent.ShowUndoDelete(employee.fullName))
        }
    }

    fun undoLastDelete() {
        val employee = undoDeleteStack.pop() ?: return
        viewModelScope.launch {
            val restoredId = repository.insertEmployee(employee)
            duplicateIndex.onInsert(employee.copy(id = restoredId))
            _events.send(ListEvent.ShowMessage("Restored ${employee.fullName}"))
        }
    }

    fun incrementTopN() {
        _topN.update { (it + 1).coerceAtMost(TopEarnersConfig.MAX_TOP_N) }
    }

    fun decrementTopN() {
        _topN.update { (it - 1).coerceAtLeast(TopEarnersConfig.MIN_TOP_N) }
    }

    private data class QueryParams(
        val rawQuery: String,
        val debouncedQuery: String,
        val filter: FilterState,
        val sort: SortOption,
    )

    companion object {
        const val PAGE_SIZE = 20
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
