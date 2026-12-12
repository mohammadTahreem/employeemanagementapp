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
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.DepartmentSummary
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.FilterState
import com.thrm.employeemanagementapp.domain.model.SortOption
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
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

private data class PagedSlice(
    val isInitialLoading: Boolean = true,
    val items: List<Employee> = emptyList(),
    val totalFilteredCount: Int = 0,
    val hasMore: Boolean = false,
    val isLoadingNextPage: Boolean = false,
)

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
    private val _pagedSlice = MutableStateFlow(PagedSlice())
    private val _recentlyViewedIds = MutableStateFlow<List<Long>>(emptyList())
    private val _topN = MutableStateFlow(TopEarnersConfig.DEFAULT_TOP_N)

    private val _events = Channel<ListEvent>(Channel.BUFFERED)
    val events: Flow<ListEvent> = _events.receiveAsFlow()

    private var pageLoadJob: Job? = null

    private val allEmployeesFlow = repository.observeAllEmployees()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val debouncedQueryFlow = _searchQuery
        .debounce(SEARCH_DEBOUNCE_MS)
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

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
        viewModelScope.launch {
            combine(
                allEmployeesFlow,
                debouncedQueryFlow,
                _filterState,
                _sortOption,
            ) { _, query, filter, sort ->
                Triple(query, filter, sort)
            }.collect { (query, filter, sort) ->
                loadFirstPage(query, filter, sort)
            }
        }
    }

    val uiState: StateFlow<EmployeeListUiState> = combine(
        allEmployeesFlow,
        _pagedSlice,
        _searchQuery,
        debouncedQueryFlow,
        _recentlyViewedIds,
    ) { allEmployees, paged, rawQuery, debouncedQuery, recentIds ->
        val trieSuggestions = if (rawQuery.trim().isNotEmpty()) {
            searchTrie.suggestTerms(rawQuery, limit = 6)
        } else {
            emptyList()
        }
        val byId = allEmployees.associateBy { it.id }
        val recentEmployees = recentIds.mapNotNull { byId[it] }

        EmployeeListUiState(
            isInitialLoading = paged.isInitialLoading,
            employees = paged.items,
            totalFilteredCount = paged.totalFilteredCount,
            totalEmployeeCount = allEmployees.size,
            searchQuery = rawQuery,
            debouncedQuery = debouncedQuery.trim(),
            searchSuggestions = trieSuggestions,
            filterState = _filterState.value,
            sortOption = _sortOption.value,
            hasMorePages = paged.hasMore,
            isLoadingNextPage = paged.isLoadingNextPage,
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
    }

    fun applyFilters(filterState: FilterState) {
        _filterState.value = filterState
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

    fun clearSearchAndFilters() {
        _searchQuery.value = ""
        _filterState.value = FilterState()
    }

    fun onSortOptionSelected(sortOption: SortOption) {
        _sortOption.value = sortOption
    }

    fun loadNextPage() {
        val current = _pagedSlice.value
        if (current.isLoadingNextPage || !current.hasMore) return
        val cursor = current.items.lastOrNull() ?: return

        pageLoadJob?.cancel()
        pageLoadJob = viewModelScope.launch {
            _pagedSlice.update { it.copy(isLoadingNextPage = true) }
            delay(PAGE_LOAD_INDICATOR_DELAY_MS)
            val page = repository.getEmployeesPageByCursor(
                query = debouncedQueryFlow.value,
                filterState = _filterState.value,
                sortOption = _sortOption.value,
                cursorEmployee = cursor,
                limit = PAGE_SIZE,
            )
            _pagedSlice.update { latest ->
                val existingIds = latest.items.mapTo(HashSet()) { it.id }
                val merged = latest.items + page.items.filter { it.id !in existingIds }
                latest.copy(
                    items = merged,
                    totalFilteredCount = page.totalFilteredCount,
                    hasMore = page.hasMore,
                    isLoadingNextPage = false,
                )
            }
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

    private fun loadFirstPage(
        query: String,
        filterState: FilterState,
        sortOption: SortOption,
    ) {
        pageLoadJob?.cancel()
        pageLoadJob = viewModelScope.launch {
            val page = repository.getEmployeesPageByCursor(
                query = query,
                filterState = filterState,
                sortOption = sortOption,
                cursorEmployee = null,
                limit = PAGE_SIZE,
            )
            _pagedSlice.value = PagedSlice(
                isInitialLoading = false,
                items = page.items,
                totalFilteredCount = page.totalFilteredCount,
                hasMore = page.hasMore,
                isLoadingNextPage = false,
            )
        }
    }

    companion object {
        const val PAGE_SIZE = 20
        const val SEARCH_DEBOUNCE_MS = 250L
        const val PAGE_LOAD_INDICATOR_DELAY_MS = 450L
    }
}
