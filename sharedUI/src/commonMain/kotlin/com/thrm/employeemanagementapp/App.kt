package com.thrm.employeemanagementapp

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import employeemanagementapp.sharedui.generated.resources.Res
import employeemanagementapp.sharedui.generated.resources.app_logo
import org.jetbrains.compose.resources.painterResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.thrm.employeemanagementapp.di.initKoinIfNeeded
import com.thrm.employeemanagementapp.domain.dsa.UndoDeleteStack
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.ThemeMode
import com.thrm.employeemanagementapp.platform.rememberMediaPickerLauncher
import com.thrm.employeemanagementapp.ui.screens.DepartmentSummaryScreen
import com.thrm.employeemanagementapp.ui.screens.EmployeeDetailScreen
import com.thrm.employeemanagementapp.ui.screens.EmployeeFormScreen
import com.thrm.employeemanagementapp.ui.screens.EmployeeListScreen
import com.thrm.employeemanagementapp.ui.screens.TopEarnersScreen
import com.thrm.employeemanagementapp.ui.theme.AppTheme
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeFormViewModel
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeListViewModel
import com.thrm.employeemanagementapp.ui.viewmodel.ListEvent
import com.thrm.employeemanagementapp.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
private data object MainRoute

@Serializable
private data class EmployeeFormRoute(val employeeId: Long? = null)

@Serializable
private data class EmployeeDetailRoute(val employeeId: Long)

private enum class HomeTab(val label: String) {
    EMPLOYEES("Employees"),
    TOP_EARNERS("Top Earners"),
    DEPARTMENTS("Departments"),
}

@Composable
@Preview
fun App() {
    initKoinIfNeeded()

    val settingsViewModel: SettingsViewModel = koinViewModel()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val currency by settingsViewModel.currency.collectAsStateWithLifecycle()

    AppTheme(themeMode = themeMode) {
        EmployeeManagementRoot(
            themeMode = themeMode,
            currency = currency,
            onThemeModeSelected = settingsViewModel::setThemeMode,
            onCurrencySelected = settingsViewModel::setCurrency,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeManagementRoot(
    themeMode: ThemeMode,
    currency: AppCurrency,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onCurrencySelected: (AppCurrency) -> Unit,
) {
    val navController = rememberNavController()
    val listViewModel: EmployeeListViewModel = koinViewModel()

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = MainRoute,
        ) {
            composable<MainRoute> {
                val listState by listViewModel.uiState.collectAsStateWithLifecycle()
                val searchQuery by listViewModel.searchQuery.collectAsStateWithLifecycle()
                val topEarnersState by listViewModel.topEarnersState.collectAsStateWithLifecycle()
                val deptSummaryState by listViewModel.departmentSummaryState.collectAsStateWithLifecycle()

                var selectedTab by rememberSaveable { mutableStateOf(HomeTab.EMPLOYEES) }
                var showCurrencyMenu by remember { mutableStateOf(false) }
                var showThemeMenu by remember { mutableStateOf(false) }

                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                LaunchedEffect(listViewModel) {
                    listViewModel.events.collect { event ->
                        when (event) {
                            is ListEvent.ShowUndoDelete -> {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val dismissJob = scope.launch {
                                    delay(UndoDeleteStack.UNDO_SNACKBAR_DURATION_MS)
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                }
                                val result = snackbarHostState.showSnackbar(
                                    message = "Deleted ${event.deletedEmployeeName}",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Indefinite,
                                )
                                dismissJob.cancel()
                                if (result == SnackbarResult.ActionPerformed) {
                                    listViewModel.undoLastDelete()
                                }
                            }
                            is ListEvent.ShowMessage -> {
                                snackbarHostState.showSnackbar(event.message)
                            }
                        }
                    }
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Image(
                                        painter = painterResource(Res.drawable.app_logo),
                                        contentDescription = "App Logo",
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(7.dp)),
                                    )
                                    Text(
                                        text = when (selectedTab) {
                                            HomeTab.EMPLOYEES -> "Employees"
                                            HomeTab.TOP_EARNERS -> "Top Earners"
                                            HomeTab.DEPARTMENTS -> "Departments"
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            },
                            actions = {
                                // Dynamic Currency Switcher (updates whole app)
                                Box {
                                    IconButton(onClick = { showCurrencyMenu = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.AttachMoney,
                                            contentDescription = "Change currency",
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showCurrencyMenu,
                                        onDismissRequest = { showCurrencyMenu = false },
                                    ) {
                                        AppCurrency.entries.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option.displayName) },
                                                leadingIcon = {
                                                    if (option == currency) {
                                                        Icon(Icons.Outlined.Check, contentDescription = null)
                                                    }
                                                },
                                                onClick = {
                                                    onCurrencySelected(option)
                                                    showCurrencyMenu = false
                                                },
                                            )
                                        }
                                    }
                                }

                                // Dark Mode / Theme Switcher
                                Box {
                                    IconButton(onClick = { showThemeMenu = true }) {
                                        Icon(
                                            imageVector = if (themeMode == ThemeMode.DARK) {
                                                Icons.Outlined.DarkMode
                                            } else {
                                                Icons.Outlined.LightMode
                                            },
                                            contentDescription = "Theme mode",
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showThemeMenu,
                                        onDismissRequest = { showThemeMenu = false },
                                    ) {
                                        ThemeMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = { Text("Theme: ${mode.displayName}") },
                                                leadingIcon = {
                                                    if (mode == themeMode) {
                                                        Icon(Icons.Outlined.Check, contentDescription = null)
                                                    }
                                                },
                                                onClick = {
                                                    onThemeModeSelected(mode)
                                                    showThemeMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == HomeTab.EMPLOYEES,
                                onClick = { selectedTab = HomeTab.EMPLOYEES },
                                icon = { Icon(Icons.Outlined.Groups, contentDescription = null) },
                                label = { Text(HomeTab.EMPLOYEES.label) },
                            )
                            NavigationBarItem(
                                selected = selectedTab == HomeTab.TOP_EARNERS,
                                onClick = { selectedTab = HomeTab.TOP_EARNERS },
                                icon = { Icon(Icons.Outlined.EmojiEvents, contentDescription = null) },
                                label = { Text(HomeTab.TOP_EARNERS.label) },
                            )
                            NavigationBarItem(
                                selected = selectedTab == HomeTab.DEPARTMENTS,
                                onClick = { selectedTab = HomeTab.DEPARTMENTS },
                                icon = { Icon(Icons.Outlined.Business, contentDescription = null) },
                                label = { Text(HomeTab.DEPARTMENTS.label) },
                            )
                        }
                    },
                    floatingActionButton = {
                        if (selectedTab == HomeTab.EMPLOYEES) {
                            FloatingActionButton(
                                onClick = { navController.navigate(EmployeeFormRoute(employeeId = null)) },
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add Employee")
                            }
                        }
                    },
                ) { innerPadding ->
                    when (selectedTab) {
                        HomeTab.EMPLOYEES -> {
                            EmployeeListScreen(
                                uiState = listState,
                                searchQuery = searchQuery,
                                currency = currency,
                                themeMode = themeMode,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@composable,
                                onSearchQueryChange = listViewModel::onSearchQueryChange,
                                onToggleDepartmentFilter = listViewModel::onToggleDepartmentFilter,
                                onActiveFilterChange = listViewModel::onActiveFilterChange,
                                onEmploymentTypeFilterChange = listViewModel::onEmploymentTypeFilterChange,
                                onClearAllFilters = listViewModel::clearAllFilters,
                                onClearSearchAndFilters = listViewModel::clearSearchAndFilters,
                                onSortOptionSelected = listViewModel::onSortOptionSelected,
                                onLoadNextPage = listViewModel::loadNextPage,
                                onEmployeeClick = { id ->
                                    navController.navigate(EmployeeDetailRoute(employeeId = id))
                                },
                                onEditEmployee = { id ->
                                    navController.navigate(EmployeeFormRoute(employeeId = id))
                                },
                                onDeleteEmployee = listViewModel::deleteEmployee,
                                onAddEmployeeClick = {
                                    navController.navigate(EmployeeFormRoute(employeeId = null))
                                },
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                        HomeTab.TOP_EARNERS -> {
                            TopEarnersScreen(
                                uiState = topEarnersState,
                                currency = currency,
                                onIncrementN = listViewModel::incrementTopN,
                                onDecrementN = listViewModel::decrementTopN,
                                onEmployeeClick = { id ->
                                    navController.navigate(EmployeeDetailRoute(employeeId = id))
                                },
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                        HomeTab.DEPARTMENTS -> {
                            DepartmentSummaryScreen(
                                uiState = deptSummaryState,
                                currency = currency,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                    }
                }
            }

            composable<EmployeeFormRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<EmployeeFormRoute>()
                val formViewModel: EmployeeFormViewModel = koinViewModel()
                val mediaPicker = rememberMediaPickerLauncher(
                    onImagePicked = formViewModel::onProfileImageSelected,
                    onDocumentPicked = formViewModel::onResumePicked,
                    onError = formViewModel::onMediaError,
                )

                EmployeeFormScreen(
                    employeeId = route.employeeId,
                    viewModel = formViewModel,
                    currency = currency,
                    onBack = { navController.popBackStack() },
                    onSaved = { _, _ -> navController.popBackStack() },
                    onTakePhotoClick = mediaPicker::launchCamera,
                    onChooseGalleryClick = mediaPicker::launchGallery,
                    onPickResumeClick = mediaPicker::launchDocumentPicker,
                )
            }

            composable<EmployeeDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<EmployeeDetailRoute>()
                EmployeeDetailScreen(
                    employeeId = route.employeeId,
                    viewModel = listViewModel,
                    currency = currency,
                    themeMode = themeMode,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(EmployeeFormRoute(employeeId = id)) },
                    onDeleted = { navController.popBackStack() },
                )
            }
        }
    }
}
