package com.thrm.employeemanagementapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thrm.employeemanagementapp.domain.model.ActiveFilter
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.FilterState
import com.thrm.employeemanagementapp.domain.model.Formatters
import com.thrm.employeemanagementapp.domain.model.SortOption
import com.thrm.employeemanagementapp.domain.model.ThemeMode
import com.thrm.employeemanagementapp.ui.components.EmployeeAvatar
import com.thrm.employeemanagementapp.ui.components.highlightMatch
import com.thrm.employeemanagementapp.ui.theme.StatusColors
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeListUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun EmployeeListScreen(
    uiState: EmployeeListUiState,
    searchQuery: String,
    currency: AppCurrency,
    themeMode: ThemeMode,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSearchQueryChange: (String) -> Unit,
    onApplyFilters: (FilterState) -> Unit,
    previewMatchCount: (FilterState) -> Int,
    onClearSearchAndFilters: () -> Unit,
    onSortOptionSelected: (SortOption) -> Unit,
    onLoadNextPage: () -> Unit,
    onEmployeeClick: (Long) -> Unit,
    onEditEmployee: (Long) -> Unit,
    onDeleteEmployee: (Employee) -> Unit,
    onAddEmployeeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var pendingDeleteEmployee by remember { mutableStateOf<Employee?>(null) }

    val listState = rememberLazyListState()

    // Reset scroll position to the top whenever sort, filter, or search changes
    // so LazyColumn does not stay anchored to an item that moved toward the bottom.
    LaunchedEffect(uiState.sortOption, uiState.filterState, uiState.debouncedQuery) {
        if (uiState.employees.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= totalItems - 1
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.hasMorePages) {
        if (shouldLoadMore && uiState.hasMorePages && !uiState.isLoadingNextPage) {
            onLoadNextPage()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Always-visible single-line search bar + Filter & Sort buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search name, email, dept",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                maxLines = 1,
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )

            // Filter button with active badge count
            IconButton(onClick = { showFilterSheet = true }) {
                BadgedBox(
                    badge = {
                        if (uiState.filterState.hasActiveFilters) {
                            Badge {
                                Text(uiState.filterState.activeCount.toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = "Filter employees",
                    )
                }
            }

            // Modern anchored sort popup directly below sort button
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = "Sort employees",
                    )
                }
                SortPopupMenu(
                    expanded = showSortMenu,
                    selectedSort = uiState.sortOption,
                    onSortSelected = { option ->
                        onSortOptionSelected(option)
                        showSortMenu = false
                    },
                    onDismiss = { showSortMenu = false },
                )
            }
        }

        // Trie autocomplete suggestions strip while typing
        AnimatedVisibility(
            visible = uiState.searchQuery.isNotBlank() && uiState.searchSuggestions.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                items(uiState.searchSuggestions) { suggestion ->
                    AssistChip(
                        onClick = { onSearchQueryChange(suggestion) },
                        label = { Text(suggestion, maxLines = 1) },
                    )
                }
            }
        }

        // Recently Viewed horizontal queue strip
        AnimatedVisibility(visible = uiState.recentlyViewedEmployees.isNotEmpty() && uiState.searchQuery.isBlank()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Recently Viewed",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.recentlyViewedEmployees, key = { "recent_${it.id}" }) { emp ->
                        AssistChip(
                            onClick = { onEmployeeClick(emp.id) },
                            leadingIcon = {
                                EmployeeAvatar(
                                    fullName = emp.fullName,
                                    profileImagePath = emp.profileImagePath,
                                    size = 22.dp,
                                )
                            },
                            label = { Text(emp.fullName, maxLines = 1) },
                        )
                    }
                }
            }
        }

        // Result summary bar
        if (uiState.totalEmployeeCount > 0) {
            Text(
                text = "Showing ${uiState.employees.size} of ${uiState.totalFilteredCount} employees • ${uiState.sortOption.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (uiState.isInitialLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.employees.isEmpty()) {
            EmptyEmployeesState(
                hasAnyEmployees = uiState.totalEmployeeCount > 0,
                onClear = onClearSearchAndFilters,
                onAdd = onAddEmployeeClick,
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = uiState.employees,
                    key = { it.id },
                ) { employee ->
                    val visibleState = remember(employee.id) {
                        MutableTransitionState(false).apply { targetState = true }
                    }
                    AnimatedVisibility(
                        visibleState = visibleState,
                        enter = fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 6 },
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
                        modifier = Modifier.animateItem(),
                    ) {
                        EmployeeListCard(
                            employee = employee,
                            searchQuery = uiState.debouncedQuery,
                            currency = currency,
                            themeMode = themeMode,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onClick = { onEmployeeClick(employee.id) },
                            onEdit = { onEditEmployee(employee.id) },
                            onDelete = { pendingDeleteEmployee = employee },
                        )
                    }
                }

                if (uiState.isLoadingNextPage || uiState.hasMorePages) {
                    item(key = "pagination_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (uiState.isLoadingNextPage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Loading more employees...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                OutlinedButton(onClick = onLoadNextPage) {
                                    Text("Load More")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            initialFilter = uiState.filterState,
            debouncedQuery = uiState.debouncedQuery,
            totalEmployeeCount = uiState.totalEmployeeCount,
            previewMatchCount = previewMatchCount,
            onApply = { committed ->
                onApplyFilters(committed)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    pendingDeleteEmployee?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEmployee = null },
            title = { Text("Delete Employee") },
            text = {
                Text("Are you sure you want to remove ${target.fullName}? You can undo this within 5 seconds.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteEmployee = null
                        onDeleteEmployee(target)
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEmployee = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun EmployeeListCard(
    employee: Employee,
    searchQuery: String,
    currency: AppCurrency,
    themeMode: ThemeMode,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showContextMenu by remember { mutableStateOf(false) }
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
    val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer

    Box(modifier = modifier) {
        Card(
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showContextMenu = true },
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                with(sharedTransitionScope) {
                    EmployeeAvatar(
                        fullName = employee.fullName,
                        profileImagePath = employee.profileImagePath,
                        size = 52.dp,
                        modifier = Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState(key = "avatar_${employee.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                        ),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        with(sharedTransitionScope) {
                            Text(
                                text = highlightMatch(
                                    text = employee.fullName,
                                    query = searchQuery,
                                    highlightBackground = highlightBg,
                                    highlightContent = highlightFg,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "name_${employee.id}"),
                                        animatedVisibilityScope = animatedVisibilityScope,
                                    ),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ActiveStatusPill(isActive = employee.isActive, isDark = isDark)
                    }

                    Text(
                        text = highlightMatch(
                            text = employee.email,
                            query = searchQuery,
                            highlightBackground = highlightBg,
                            highlightContent = highlightFg,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = highlightMatch(
                                    text = employee.department.displayName,
                                    query = searchQuery,
                                    highlightBackground = highlightBg,
                                    highlightContent = highlightFg,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = employee.employmentType.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currency.format(employee.salary),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Joined ${Formatters.formatDateDdMmmYyyy(employee.joiningDateMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
        ) {
            DropdownMenuItem(
                text = { Text("View Details") },
                leadingIcon = { Icon(Icons.Outlined.Visibility, contentDescription = null) },
                onClick = {
                    showContextMenu = false
                    onClick()
                },
            )
            DropdownMenuItem(
                text = { Text("Edit") },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    showContextMenu = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    showContextMenu = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
fun ActiveStatusPill(isActive: Boolean, isDark: Boolean) {
    val bg = when {
        isActive && isDark -> StatusColors.activeContainerDark
        isActive -> StatusColors.activeContainerLight
        isDark -> StatusColors.inactiveContainerDark
        else -> StatusColors.inactiveContainerLight
    }
    val fg = when {
        isActive && isDark -> StatusColors.activeContentDark
        isActive -> StatusColors.activeContentLight
        isDark -> StatusColors.inactiveContentDark
        else -> StatusColors.inactiveContentLight
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isActive) "Active" else "Inactive",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SortPopupMenu(
    expanded: Boolean,
    selectedSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.width(248.dp),
    ) {
        Text(
            text = "SORT BY",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
        HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

        SortOption.entries.forEach { option ->
            val isSelected = option == selectedSort
            val leadingIcon = when (option) {
                SortOption.NAME_ASC, SortOption.NAME_DESC -> Icons.Outlined.SortByAlpha
                SortOption.JOINING_DATE_NEWEST, SortOption.JOINING_DATE_OLDEST -> Icons.Outlined.CalendarToday
                SortOption.SALARY_HIGH_LOW, SortOption.SALARY_LOW_HIGH -> Icons.Outlined.Paid
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSortSelected(option) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterBottomSheet(
    initialFilter: FilterState,
    debouncedQuery: String,
    totalEmployeeCount: Int,
    previewMatchCount: (FilterState) -> Int,
    onApply: (FilterState) -> Unit,
    onDismiss: () -> Unit,
) {
    var draftFilter by remember { mutableStateOf(initialFilter) }
    val matchCount = remember(draftFilter, debouncedQuery, totalEmployeeCount) {
        previewMatchCount(draftFilter)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Filter Employees",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = { draftFilter = FilterState() },
                    enabled = draftFilter.hasActiveFilters,
                ) {
                    Text("Clear All Filters")
                }
            }

            HorizontalDivider()

            Text(
                text = "Department",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Department.entries.forEach { dept ->
                    FilterChip(
                        selected = dept in draftFilter.departments,
                        onClick = {
                            val updated = if (dept in draftFilter.departments) {
                                draftFilter.departments - dept
                            } else {
                                draftFilter.departments + dept
                            }
                            draftFilter = draftFilter.copy(departments = updated)
                        },
                        label = { Text(dept.displayName) },
                    )
                }
            }

            Text(
                text = "Status",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActiveFilter.entries.forEach { activeOption ->
                    FilterChip(
                        selected = draftFilter.activeFilter == activeOption,
                        onClick = { draftFilter = draftFilter.copy(activeFilter = activeOption) },
                        label = { Text(activeOption.displayName) },
                    )
                }
            }

            Text(
                text = "Employment Type",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = draftFilter.employmentType == null,
                    onClick = { draftFilter = draftFilter.copy(employmentType = null) },
                    label = { Text("All") },
                )
                EmploymentType.entries.forEach { type ->
                    FilterChip(
                        selected = draftFilter.employmentType == type,
                        onClick = { draftFilter = draftFilter.copy(employmentType = type) },
                        label = { Text(type.displayName) },
                    )
                }
            }

            Button(
                onClick = { onApply(draftFilter) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Apply ($matchCount matches)")
            }
        }
    }
}

@Composable
private fun EmptyEmployeesState(
    hasAnyEmployees: Boolean,
    onClear: () -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.PeopleOutline,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (hasAnyEmployees) "No matching employees" else "No employees yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasAnyEmployees) {
                "Try adjusting your search query or active filters."
            } else {
                "Tap the + button to add your first employee profile."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (hasAnyEmployees) {
            OutlinedButton(onClick = onClear) {
                Text("Clear Search & Filters")
            }
        } else {
            Button(onClick = onAdd) {
                Text("Add Employee")
            }
        }
    }
}
