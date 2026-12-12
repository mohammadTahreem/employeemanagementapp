package com.thrm.employeemanagementapp

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import kotlinx.coroutines.Job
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
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeManagementRoot(
    themeMode: ThemeMode,
    currency: AppCurrency,
    onThemeModeSelected: (ThemeMode) -> Unit,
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
                var showAppearanceSheet by remember { mutableStateOf(false) }

                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                LaunchedEffect(listViewModel) {
                    var activeSnackbarJob: Job? = null
                    listViewModel.events.collect { event ->
                        activeSnackbarJob?.cancel()
                        snackbarHostState.currentSnackbarData?.dismiss()
                        activeSnackbarJob = scope.launch {
                            when (event) {
                                is ListEvent.ShowUndoDelete -> {
                                    val dismissJob = launch {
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
                                FilledTonalIconButton(
                                    onClick = { showAppearanceSheet = true },
                                    modifier = Modifier.padding(end = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = when (themeMode) {
                                            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                                        },
                                        contentDescription = "Appearance",
                                    )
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
                                onApplyFilters = listViewModel::applyFilters,
                                previewMatchCount = listViewModel::previewMatchCount,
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

                if (showAppearanceSheet) {
                    ModalBottomSheet(onDismissRequest = { showAppearanceSheet = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 28.dp),
                        ) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose how the app looks on this device",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ThemeMode.entries.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = mode == themeMode,
                                        onClick = { onThemeModeSelected(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = ThemeMode.entries.size,
                                        ),
                                        icon = {
                                            SegmentedButtonDefaults.Icon(active = mode == themeMode) {
                                                Icon(
                                                    imageVector = when (mode) {
                                                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        },
                                    ) {
                                        Text(mode.displayName)
                                    }
                                }
                            }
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
