package com.thrm.employeemanagementapp.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thrm.employeemanagementapp.domain.model.AppCurrency
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Formatters
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill
import com.thrm.employeemanagementapp.domain.validation.FormField
import com.thrm.employeemanagementapp.ui.components.EmployeeAvatar
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeFormUiState
import com.thrm.employeemanagementapp.ui.viewmodel.EmployeeFormViewModel
import com.thrm.employeemanagementapp.ui.viewmodel.FormEvent
import kotlinx.coroutines.launch
import kotlin.time.Clock

@Composable
private fun Modifier.onBlur(onLostFocus: () -> Unit): Modifier {
    var wasFocused by remember { mutableStateOf(false) }
    return this.onFocusChanged { state ->
        if (state.isFocused) {
            wasFocused = true
        } else if (wasFocused) {
            wasFocused = false
            onLostFocus()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeFormScreen(
    employeeId: Long?,
    viewModel: EmployeeFormViewModel,
    currency: AppCurrency,
    onBack: () -> Unit,
    onSaved: (Long, Boolean) -> Unit,
    onTakePhotoClick: () -> Unit,
    onChooseGalleryClick: () -> Unit,
    onPickResumeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var showPhotoSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(employeeId) {
        viewModel.loadEmployee(employeeId)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is FormEvent.Saved -> onSaved(event.employeeId, event.isEdit)
                is FormEvent.ShowMessage -> {
                    scope.launch { snackbarHostState.showSnackbar(event.message) }
                }
                is FormEvent.DuplicateDetected -> {
                    scope.launch { scrollState.animateScrollTo(0) }
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(event.message)
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(if (uiState.isEditMode) "Edit Employee" else "Add Employee")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            EmployeeFormContent(
                uiState = uiState,
                currency = currency,
                viewModel = viewModel,
                scrollState = scrollState,
                onAvatarClick = { showPhotoSheet = true },
                onDateClick = { showDatePicker = true },
                onPickResumeClick = onPickResumeClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            )
        }
    }

    if (showPhotoSheet) {
        ModalBottomSheet(onDismissRequest = { showPhotoSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Profile Photo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                ListItem(
                    headlineContent = { Text("Take Photo (Camera)") },
                    leadingContent = {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        showPhotoSheet = false
                        onTakePhotoClick()
                    },
                )
                ListItem(
                    headlineContent = { Text("Choose from Gallery") },
                    leadingContent = {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        showPhotoSheet = false
                        onChooseGalleryClick()
                    },
                )
            }
        }
    }

    if (showDatePicker) {
        val nowMillis = remember { Clock.System.now().toEpochMilliseconds() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.joiningDateMillis ?: nowMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= nowMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
                viewModel.onFieldBlurred(FormField.JOINING_DATE)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selected ->
                            viewModel.onJoiningDateSelected(selected)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                        viewModel.onFieldBlurred(FormField.JOINING_DATE)
                    },
                ) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeFormContent(
    uiState: EmployeeFormUiState,
    currency: AppCurrency,
    viewModel: EmployeeFormViewModel,
    scrollState: ScrollState,
    onAvatarClick: () -> Unit,
    onDateClick: () -> Unit,
    onPickResumeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: 80.dp circular avatar with camera icon overlay
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clickable(onClick = onAvatarClick),
                contentAlignment = Alignment.Center,
            ) {
                EmployeeAvatar(
                    fullName = uiState.fullName,
                    profileImagePath = uiState.profileImagePath,
                    size = 80.dp,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "Change Photo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // 1. Full Name
        OutlinedTextField(
            value = uiState.fullName,
            onValueChange = viewModel::onFullNameChange,
            label = { Text("Full Name *") },
            singleLine = true,
            isError = uiState.visibleErrors.fullName != null,
            supportingText = uiState.visibleErrors.fullName?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onBlur { viewModel.onFieldBlurred(FormField.FULL_NAME) },
        )

        // 2. Email
        OutlinedTextField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text("Email *") },
            singleLine = true,
            isError = uiState.visibleErrors.email != null,
            supportingText = uiState.visibleErrors.email?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onBlur { viewModel.onFieldBlurred(FormField.EMAIL) },
        )

        // 3. Phone Number
        OutlinedTextField(
            value = uiState.phoneNumber,
            onValueChange = viewModel::onPhoneChange,
            label = { Text("Phone Number *") },
            placeholder = { Text("10-digit mobile number") },
            singleLine = true,
            isError = uiState.visibleErrors.phoneNumber != null,
            supportingText = uiState.visibleErrors.phoneNumber?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onBlur { viewModel.onFieldBlurred(FormField.PHONE) },
        )

        // 4. Address (multi-line, 4 visible lines)
        OutlinedTextField(
            value = uiState.address,
            onValueChange = viewModel::onAddressChange,
            label = { Text("Address *") },
            minLines = 4,
            maxLines = 4,
            isError = uiState.visibleErrors.address != null,
            supportingText = uiState.visibleErrors.address?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onBlur { viewModel.onFieldBlurred(FormField.ADDRESS) },
        )

        // 5. Gender (Radio Button Group)
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Gender *",
                style = MaterialTheme.typography.labelLarge,
                color = if (uiState.visibleErrors.gender != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Column {
                Gender.entries.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onGenderSelected(option) }
                            .padding(vertical = 2.dp),
                    ) {
                        RadioButton(
                            selected = uiState.gender == option,
                            onClick = { viewModel.onGenderSelected(option) },
                        )
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            uiState.visibleErrors.gender?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                )
            }
        }

        // 6. Department (ExposedDropdownMenuBox)
        EnumDropdownField(
            label = "Department *",
            selectedLabel = uiState.department?.displayName ?: "",
            options = Department.entries,
            optionLabel = { it.displayName },
            error = uiState.visibleErrors.department,
            onSelected = viewModel::onDepartmentSelected,
            onDismissedWithoutSelection = { viewModel.onFieldBlurred(FormField.DEPARTMENT) },
        )

        // 7. Skills (Scrollable Chip Group + Multi-select Checkboxes)
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Skills *",
                style = MaterialTheme.typography.labelLarge,
                color = if (uiState.visibleErrors.skills != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (uiState.skills.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(uiState.skills.toList(), key = { it.name }) { skill ->
                        InputChip(
                            selected = true,
                            onClick = { viewModel.onSkillToggled(skill) },
                            label = { Text(skill.displayName) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove ${skill.displayName}",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Skill.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { skill ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.onSkillToggled(skill) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                ) {
                                    Checkbox(
                                        checked = skill in uiState.skills,
                                        onCheckedChange = { viewModel.onSkillToggled(skill) },
                                    )
                                    Text(
                                        text = skill.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            uiState.visibleErrors.skills?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                )
            }
        }

        // 8. Employment Type (ExposedDropdownMenuBox)
        EnumDropdownField(
            label = "Employment Type *",
            selectedLabel = uiState.employmentType?.displayName ?: "",
            options = EmploymentType.entries,
            optionLabel = { it.displayName },
            error = uiState.visibleErrors.employmentType,
            onSelected = viewModel::onEmploymentTypeSelected,
            onDismissedWithoutSelection = { viewModel.onFieldBlurred(FormField.EMPLOYMENT_TYPE) },
        )

        // 9. Is Active (Switch, Default: ON)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Active Employee",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (uiState.isActive) "Currently active on payroll" else "Marked inactive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.isActive,
                onCheckedChange = viewModel::onIsActiveChanged,
            )
        }

        // 10. Joining Date (Date Picker Dialog, DD MMM YYYY)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = uiState.joiningDateMillis?.let { Formatters.formatDateDdMmmYyyy(it) } ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Joining Date *") },
                placeholder = { Text("DD MMM YYYY") },
                trailingIcon = {
                    IconButton(onClick = onDateClick) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = "Select Joining Date")
                    }
                },
                isError = uiState.visibleErrors.joiningDate != null,
                supportingText = uiState.visibleErrors.joiningDate?.let { err -> { Text(err) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(onClick = onDateClick),
            )
        }

        // 11. Salary (Numeric with dynamic currency prefix)
        OutlinedTextField(
            value = uiState.salary,
            onValueChange = viewModel::onSalaryChange,
            label = { Text("Salary *") },
            singleLine = true,
            prefix = { Text("${currency.symbol} ") },
            isError = uiState.visibleErrors.salary != null,
            supportingText = uiState.visibleErrors.salary?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onBlur { viewModel.onFieldBlurred(FormField.SALARY) },
        )

        // Section 2B: Resume Document Upload (PDF / DOC / DOCX, <= 5 MB)
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Resume (PDF / DOC / DOCX, max 5 MB)",
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val resume = uiState.resume
            if (resume == null) {
                OutlinedButton(
                    onClick = onPickResumeClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload Resume")
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val isPdf = resume.mimeType.contains("pdf", ignoreCase = true) ||
                            resume.name.endsWith(".pdf", ignoreCase = true)
                        Icon(
                            imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resume.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                            Text(
                                text = Formatters.formatFileSize(resume.sizeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = viewModel::onRemoveResume) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remove Resume",
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = viewModel::submit,
            enabled = uiState.isFormValid && !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(if (uiState.isEditMode) "Update Employee" else "Save Employee")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> EnumDropdownField(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    error: String?,
    onSelected: (T) -> Unit,
    onDismissedWithoutSelection: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { next ->
            if (expanded && !next) {
                onDismissedWithoutSelection()
            }
            expanded = next
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = error != null,
            supportingText = error?.let { err -> { Text(err) } },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                onDismissedWithoutSelection()
            },
            modifier = Modifier.exposedDropdownSize(),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}
