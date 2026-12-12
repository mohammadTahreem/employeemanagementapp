package com.thrm.employeemanagementapp.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.Formatters
import com.thrm.employeemanagementapp.domain.model.ThemeMode
import com.thrm.employeemanagementapp.platform.rememberPdfExporter
import com.thrm.employeemanagementapp.ui.components.EmployeeAvatar
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeListViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)
@Composable
fun EmployeeDetailScreen(
    employeeId: Long,
    viewModel: EmployeeListViewModel,
    currency: AppCurrency,
    themeMode: ThemeMode,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDeleted: () -> Unit,
) {
    val employee by remember(employeeId) { viewModel.observeEmployee(employeeId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val snackbarHostState = remember { SnackbarHostState() }
    val pdfExporter = rememberPdfExporter()
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(employeeId) {
        viewModel.recordEmployeeViewed(employeeId)
    }

    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Employee Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    employee?.let { emp ->
                        IconButton(onClick = { onEdit(emp.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val emp = employee
        if (emp == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Header Card with shared element avatar & name
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                    ) {
                        with(sharedTransitionScope) {
                            EmployeeAvatar(
                                fullName = emp.fullName,
                                profileImagePath = emp.profileImagePath,
                                size = 96.dp,
                                modifier = Modifier.sharedElement(
                                    sharedContentState = rememberSharedContentState(key = "avatar_${emp.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        with(sharedTransitionScope) {
                            Text(
                                text = emp.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "name_${emp.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${emp.department.displayName} • ${emp.employmentType.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ActiveStatusPill(isActive = emp.isActive, isDark = isDark)
                    }
                }

                // Compensation & Employment Card
                DetailSectionCard(title = "Employment & Compensation") {
                    DetailRow("Salary", currency.format(emp.salary))
                    DetailRow("Joining Date", Formatters.formatDateDdMmmYyyy(emp.joiningDateMillis))
                    DetailRow("Department", emp.department.displayName)
                    DetailRow("Employment Type", emp.employmentType.displayName)
                    DetailRow("Gender", emp.gender.displayName)
                }

                // Contact Card
                DetailSectionCard(title = "Contact Information") {
                    DetailRow("Email", emp.email)
                    DetailRow("Phone", emp.phoneNumber)
                    DetailRow("Address", emp.address)
                }

                // Skills Card
                DetailSectionCard(title = "Skills") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        emp.skills.forEach { skill ->
                            AssistChip(
                                onClick = {},
                                label = { Text(skill.displayName) },
                            )
                        }
                    }
                }

                // Resume Card
                DetailSectionCard(title = "Resume Document") {
                    val resumeName = emp.resumeName
                    if (resumeName == null) {
                        Text(
                            text = "No resume uploaded",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val isPdf = emp.resumeMimeType?.contains("pdf", ignoreCase = true) == true
                            Icon(
                                imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(resumeName, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${Formatters.formatFileSize(emp.resumeSizeBytes)} • ${emp.resumeMimeType ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Actions: Export PDF + Edit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = pdfExporter.exportEmployeeProfile(emp, currency)
                                res.onSuccess { msg ->
                                    if (msg.isNotBlank() && msg.startsWith("Saved ")) {
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(err.message ?: "PDF export failed")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PDF")
                    }
                    Button(
                        onClick = { onEdit(emp.id) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Profile")
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        employee?.let { emp ->
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Employee") },
                text = { Text("Delete ${emp.fullName}? You can undo from the list screen within 5 seconds.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteDialog = false
                            viewModel.deleteEmployee(emp)
                            onDeleted()
                        },
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.62f),
        )
    }
}
