package com.thrm.employeemanagementapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thrm.employeemanagementapp.data.repository.EmployeeRepository
import com.thrm.employeemanagementapp.domain.dsa.DuplicateIndex
import com.thrm.employeemanagementapp.domain.model.Department
import com.thrm.employeemanagementapp.domain.model.Employee
import com.thrm.employeemanagementapp.domain.model.EmploymentType
import com.thrm.employeemanagementapp.domain.model.Gender
import com.thrm.employeemanagementapp.domain.model.Skill
import com.thrm.employeemanagementapp.domain.time.TimeProvider
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormErrors
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormInput
import com.thrm.employeemanagementapp.domain.validation.EmployeeFormValidator
import com.thrm.employeemanagementapp.domain.validation.FormField
import com.thrm.employeemanagementapp.domain.validation.PhoneNormalizer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResumeAttachment(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
)

data class EmployeeFormUiState(
    val editingEmployeeId: Long? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val gender: Gender? = null,
    val department: Department? = null,
    val skills: Set<Skill> = emptySet(),
    val employmentType: EmploymentType? = null,
    val isActive: Boolean = true,
    val joiningDateMillis: Long? = null,
    val salary: String = "",
    val profileImagePath: String? = null,
    val resume: ResumeAttachment? = null,
    val touchedFields: Set<FormField> = emptySet(),
    val visibleErrors: EmployeeFormErrors = EmployeeFormErrors(),
    val isFormValid: Boolean = false,
) {
    val isEditMode: Boolean get() = editingEmployeeId != null

    fun toFormInput(): EmployeeFormInput = EmployeeFormInput(
        fullName = fullName,
        email = email,
        phoneNumber = phoneNumber,
        address = address,
        gender = gender,
        department = department,
        skills = skills,
        employmentType = employmentType,
        isActive = isActive,
        joiningDateMillis = joiningDateMillis,
        salary = salary,
    )
}

sealed interface FormEvent {
    data class Saved(val employeeId: Long, val isEdit: Boolean) : FormEvent
    data class ShowMessage(val message: String) : FormEvent
    data class DuplicateDetected(val message: String) : FormEvent
}

class EmployeeFormViewModel(
    private val repository: EmployeeRepository,
    private val duplicateIndex: DuplicateIndex,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmployeeFormUiState())
    val uiState: StateFlow<EmployeeFormUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FormEvent>()
    val events: SharedFlow<FormEvent> = _events.asSharedFlow()

    private var originalEmployee: Employee? = null

    fun loadEmployee(employeeId: Long?) {
        if (employeeId == null) {
            originalEmployee = null
            _uiState.value = EmployeeFormUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(editingEmployeeId = employeeId, isLoading = true) }
            if (duplicateIndex.indexedEmailCount == 0) {
                duplicateIndex.populate(repository.getAllEmployeesOnce())
            }
            val emp = repository.getEmployeeByIdOnce(employeeId)
            originalEmployee = emp
            if (emp == null) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(FormEvent.ShowMessage("Employee not found"))
                return@launch
            }
            val resumePath = emp.resumePath
            val resumeName = emp.resumeName
            val loaded = EmployeeFormUiState(
                editingEmployeeId = emp.id,
                isLoading = false,
                fullName = emp.fullName,
                email = emp.email,
                phoneNumber = emp.phoneNumber,
                address = emp.address,
                gender = emp.gender,
                department = emp.department,
                skills = emp.skills.toSet(),
                employmentType = emp.employmentType,
                isActive = emp.isActive,
                joiningDateMillis = emp.joiningDateMillis,
                salary = if (emp.salary % 1.0 == 0.0) emp.salary.toLong().toString() else emp.salary.toString(),
                profileImagePath = emp.profileImagePath,
                resume = if (resumePath != null && resumeName != null) {
                    ResumeAttachment(
                        path = resumePath,
                        name = resumeName,
                        sizeBytes = emp.resumeSizeBytes ?: 0L,
                        mimeType = emp.resumeMimeType ?: "application/pdf",
                    )
                } else {
                    null
                },
            )
            _uiState.value = recomputeValidation(loaded)
        }
    }

    fun onFullNameChange(value: String) = updateAndValidate { it.copy(fullName = value) }
    fun onEmailChange(value: String) = updateAndValidate { it.copy(email = value) }
    fun onPhoneChange(value: String) = updateAndValidate { it.copy(phoneNumber = value) }
    fun onAddressChange(value: String) = updateAndValidate { it.copy(address = value) }
    fun onSalaryChange(value: String) = updateAndValidate { it.copy(salary = value) }

    fun onGenderSelected(gender: Gender) = updateAndValidate(markTouched = FormField.GENDER) {
        it.copy(gender = gender)
    }

    fun onDepartmentSelected(department: Department) =
        updateAndValidate(markTouched = FormField.DEPARTMENT) {
            it.copy(department = department)
        }

    fun onSkillToggled(skill: Skill) = updateAndValidate(markTouched = FormField.SKILLS) { state ->
        val updated = if (skill in state.skills) state.skills - skill else state.skills + skill
        state.copy(skills = updated)
    }

    fun onEmploymentTypeSelected(type: EmploymentType) =
        updateAndValidate(markTouched = FormField.EMPLOYMENT_TYPE) {
            it.copy(employmentType = type)
        }

    fun onIsActiveChanged(active: Boolean) {
        _uiState.update { it.copy(isActive = active) }
    }

    fun onJoiningDateSelected(millis: Long) =
        updateAndValidate(markTouched = FormField.JOINING_DATE) {
            it.copy(joiningDateMillis = millis)
        }

    fun onProfileImageSelected(path: String) {
        _uiState.update { it.copy(profileImagePath = path) }
    }

    fun onResumePicked(attachment: ResumeAttachment?, errorMessage: String? = null) {
        if (errorMessage != null) {
            viewModelScope.launch {
                _events.emit(FormEvent.ShowMessage(errorMessage))
            }
            return
        }
        if (attachment != null && attachment.sizeBytes > EmployeeFormValidator.MAX_RESUME_BYTES) {
            viewModelScope.launch {
                _events.emit(FormEvent.ShowMessage("Resume must be 5 MB or smaller"))
            }
            return
        }
        _uiState.update { it.copy(resume = attachment) }
    }

    fun onRemoveResume() {
        _uiState.update { it.copy(resume = null) }
    }

    fun onMediaError(message: String) {
        viewModelScope.launch {
            _events.emit(FormEvent.ShowMessage(message))
        }
    }

    fun onFieldBlurred(field: FormField) {
        updateAndValidate(markTouched = field) { it }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSaving) return

        val allTouched = FormField.entries.toSet()
        val validatedState = recomputeValidation(current.copy(touchedFields = allTouched))
        _uiState.value = validatedState
        if (!validatedState.isFormValid) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            // Ensure DuplicateIndex is hydrated if user navigated straight here
            if (duplicateIndex.indexedEmailCount == 0) {
                duplicateIndex.populate(repository.getAllEmployeesOnce())
            }

            val normalizedEmail = validatedState.email.trim().lowercase()
            val normalizedPhone = PhoneNormalizer.normalize(validatedState.phoneNumber)
            val trimmedName = validatedState.fullName.trim()
            val duplicate = duplicateIndex.checkDuplicate(
                email = normalizedEmail,
                normalizedPhone = normalizedPhone,
                fullName = trimmedName,
                excludeEmployeeId = validatedState.editingEmployeeId,
            )

            if (duplicate.hasAnyDuplicate) {
                _uiState.update { state ->
                    state.copy(
                        isSaving = false,
                        visibleErrors = state.visibleErrors.copy(
                            fullName = if (duplicate.duplicateName) {
                                "An employee with this name already exists"
                            } else {
                                state.visibleErrors.fullName
                            },
                            email = if (duplicate.duplicateEmail) {
                                "An employee with this email already exists"
                            } else {
                                state.visibleErrors.email
                            },
                            phoneNumber = if (duplicate.duplicatePhone) {
                                "An employee with this phone number already exists"
                            } else {
                                state.visibleErrors.phoneNumber
                            },
                        ),
                    )
                }
                val fields = buildList {
                    if (duplicate.duplicateName) add("name")
                    if (duplicate.duplicateEmail) add("email")
                    if (duplicate.duplicatePhone) add("phone number")
                }.joinToString(", ")
                _events.emit(FormEvent.DuplicateDetected("Duplicate employee: $fields already exists"))
                return@launch
            }

            val existing = originalEmployee
            val employee = Employee(
                id = validatedState.editingEmployeeId ?: 0L,
                fullName = trimmedName,
                email = normalizedEmail,
                phoneNumber = validatedState.phoneNumber.trim(),
                normalizedPhone = normalizedPhone,
                address = validatedState.address.trim(),
                gender = validatedState.gender!!,
                department = validatedState.department!!,
                skills = validatedState.skills.toList(),
                employmentType = validatedState.employmentType!!,
                isActive = validatedState.isActive,
                joiningDateMillis = validatedState.joiningDateMillis!!,
                salary = validatedState.salary.trim().toDouble(),
                profileImagePath = validatedState.profileImagePath,
                resumePath = validatedState.resume?.path,
                resumeName = validatedState.resume?.name,
                resumeSizeBytes = validatedState.resume?.sizeBytes,
                resumeMimeType = validatedState.resume?.mimeType,
                createdAt = existing?.createdAt ?: 0L,
                updatedAt = existing?.updatedAt ?: 0L,
            )

            val savedId = if (validatedState.isEditMode) {
                repository.updateEmployee(employee)
                duplicateIndex.onUpdate(existing, employee)
                employee.id
            } else {
                val newId = repository.insertEmployee(employee)
                duplicateIndex.onInsert(employee.copy(id = newId))
                newId
            }

            _uiState.update { it.copy(isSaving = false) }
            _events.emit(FormEvent.Saved(savedId, validatedState.isEditMode))
        }
    }

    private inline fun updateAndValidate(
        markTouched: FormField? = null,
        transform: (EmployeeFormUiState) -> EmployeeFormUiState,
    ) {
        _uiState.update { current ->
            val updated = transform(current).let { next ->
                if (markTouched != null) {
                    next.copy(touchedFields = next.touchedFields + markTouched)
                } else {
                    next
                }
            }
            recomputeValidation(updated)
        }
    }

    private fun recomputeValidation(state: EmployeeFormUiState): EmployeeFormUiState {
        val allErrors = EmployeeFormValidator.validateAll(
            input = state.toFormInput(),
            todayEndMillis = timeProvider.endOfTodayUtcMillis(),
        )
        val touched = state.touchedFields
        val visible = EmployeeFormErrors(
            fullName = if (FormField.FULL_NAME in touched) allErrors.fullName else null,
            email = if (FormField.EMAIL in touched) allErrors.email else null,
            phoneNumber = if (FormField.PHONE in touched) allErrors.phoneNumber else null,
            address = if (FormField.ADDRESS in touched) allErrors.address else null,
            gender = if (FormField.GENDER in touched) allErrors.gender else null,
            department = if (FormField.DEPARTMENT in touched) allErrors.department else null,
            skills = if (FormField.SKILLS in touched) allErrors.skills else null,
            employmentType = if (FormField.EMPLOYMENT_TYPE in touched) allErrors.employmentType else null,
            joiningDate = if (FormField.JOINING_DATE in touched) allErrors.joiningDate else null,
            salary = if (FormField.SALARY in touched) allErrors.salary else null,
        )
        return state.copy(
            visibleErrors = visible,
            isFormValid = allErrors.isValid,
        )
    }
}
