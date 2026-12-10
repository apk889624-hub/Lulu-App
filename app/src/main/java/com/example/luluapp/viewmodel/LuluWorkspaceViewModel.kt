package com.example.luluapp.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.luluapp.data.WorkspaceRepository
import com.example.luluapp.model.AppConfig
import com.example.luluapp.model.AttendanceAction
import com.example.luluapp.model.AttendanceLog
import com.example.luluapp.model.Employee
import com.example.luluapp.model.EmployeeStatus
import com.example.luluapp.model.Notice
import com.example.luluapp.model.NoticeAudience
import com.example.luluapp.model.TaskPriority
import com.example.luluapp.model.TaskStatus
import com.example.luluapp.model.UiState
import com.example.luluapp.model.UserRole
import com.example.luluapp.model.WorkTask
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PortalSession {
    data object RoleSelection : PortalSession
    data object AdminPortal : PortalSession
    data class EmployeePortal(val employeeId: String) : PortalSession
    data object GuestPortal : PortalSession
}

class LuluWorkspaceViewModel(
    private val repository: WorkspaceRepository,
    val currentUserId: String
) : ViewModel() {

    val employeesState: StateFlow<UiState<List<Employee>>> =
        repository.observeEmployees(currentUserId).toUiState("employees")

    val tasksState: StateFlow<UiState<List<WorkTask>>> =
        repository.observeTasks(currentUserId).toUiState("tasks")

    val noticesState: StateFlow<UiState<List<Notice>>> =
        repository.observeNotices(currentUserId).toUiState("notices")

    val attendanceState: StateFlow<UiState<List<AttendanceLog>>> =
        repository.observeAttendance(currentUserId).toUiState("attendance")

    private val _portalSession = MutableStateFlow<PortalSession>(PortalSession.RoleSelection)
    val portalSession: StateFlow<PortalSession> = _portalSession.asStateFlow()

    private val _selectedRoleTab = MutableStateFlow(UserRole.ADMIN)
    val selectedRoleTab: StateFlow<UserRole> = _selectedRoleTab.asStateFlow()

    private val _employeeIdInput = MutableStateFlow("")
    val employeeIdInput: StateFlow<String> = _employeeIdInput.asStateFlow()

    private val _pinInput = MutableStateFlow("")
    val pinInput: StateFlow<String> = _pinInput.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private fun <T> Flow<List<T>>.toUiState(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun selectRoleTab(role: UserRole) {
        _selectedRoleTab.value = role
        _pinInput.value = ""
        _pinError.value = null
    }

    fun updateEmployeeIdInput(value: String) {
        _employeeIdInput.value = value.take(32)
        if (_pinError.value != null) {
            _pinError.value = null
        }
    }

    fun updatePinInput(value: String) {
        val maxLen = if (_selectedRoleTab.value == UserRole.ADMIN) {
            AppConfig.ADMIN_PIN_LENGTH
        } else {
            AppConfig.EMPLOYEE_PIN_LENGTH
        }
        val filtered = value.filter { it.isDigit() }.take(maxLen)
        _pinInput.value = filtered
        if (_pinError.value != null) {
            _pinError.value = null
        }
    }

    fun verifyAndEnterRole(pinOverride: String? = null) {
        val code = pinOverride ?: _pinInput.value
        when (_selectedRoleTab.value) {
            UserRole.ADMIN -> {
                if (code == AppConfig.ADMIN_PIN) {
                    _pinInput.value = ""
                    _pinError.value = null
                    _portalSession.value = PortalSession.AdminPortal
                } else {
                    _pinError.value = "Invalid 10-digit Admin PIN."
                }
            }
            UserRole.EMPLOYEE -> {
                val enteredId = _employeeIdInput.value.trim()
                val roster = (employeesState.value as? UiState.Success)?.data
                if (roster == null) {
                    _pinError.value = "Staff roster is still syncing. Please wait a moment."
                    return
                }
                if (roster.isEmpty()) {
                    _pinError.value = "No employees enrolled yet. Sign in as Admin to add staff IDs and PINs."
                    return
                }
                if (enteredId.isBlank()) {
                    _pinError.value = "Please enter your Employee ID first."
                    return
                }
                val match = roster.firstOrNull {
                    (it.employeeCode.equals(enteredId, ignoreCase = true) || it.id == enteredId) &&
                        it.pin == code
                }
                when {
                    match == null -> _pinError.value = "Invalid Employee ID or 6-digit PIN."
                    EmployeeStatus.fromRaw(match.status) == EmployeeStatus.INACTIVE -> {
                        _pinError.value = "This employee account is marked Inactive."
                    }
                    else -> {
                        _employeeIdInput.value = ""
                        _pinInput.value = ""
                        _pinError.value = null
                        _portalSession.value = PortalSession.EmployeePortal(match.id)
                    }
                }
            }
            UserRole.GUEST -> enterAsGuest()
        }
    }

    fun enterAsGuest() {
        _employeeIdInput.value = ""
        _pinInput.value = ""
        _pinError.value = null
        _portalSession.value = PortalSession.GuestPortal
    }

    fun lockPortal() {
        _employeeIdInput.value = ""
        _pinInput.value = ""
        _pinError.value = null
        _portalSession.value = PortalSession.RoleSelection
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun addEmployee(
        employeeCode: String,
        name: String,
        pin: String,
        roleTitle: String,
        department: String,
        status: EmployeeStatus,
        onSuccess: () -> Unit
    ) {
        val cleanCode = employeeCode.trim()
        val currentRoster = (employeesState.value as? UiState.Success)?.data.orEmpty()
        if (currentRoster.any { it.employeeCode.equals(cleanCode, ignoreCase = true) }) {
            _statusBanner.value = "Employee ID '$cleanCode' already exists."
            return
        }
        if (currentRoster.any { it.pin == pin.trim() }) {
            _statusBanner.value = "Another employee already uses PIN $pin."
            return
        }
        runMutation(
            successMessage = "Employee added successfully",
            onSuccess = onSuccess
        ) {
            repository.addEmployee(currentUserId, cleanCode, name, pin, roleTitle, department, status)
        }
    }

    fun updateEmployee(
        employeeId: String,
        employeeCode: String,
        name: String,
        pin: String,
        roleTitle: String,
        department: String,
        status: EmployeeStatus,
        onSuccess: () -> Unit
    ) {
        val cleanCode = employeeCode.trim()
        val currentRoster = (employeesState.value as? UiState.Success)?.data.orEmpty()
        if (currentRoster.any { it.id != employeeId && it.employeeCode.equals(cleanCode, ignoreCase = true) }) {
            _statusBanner.value = "Employee ID '$cleanCode' already exists."
            return
        }
        if (currentRoster.any { it.id != employeeId && it.pin == pin.trim() }) {
            _statusBanner.value = "Another employee already uses PIN $pin."
            return
        }
        runMutation(
            successMessage = "Employee profile updated",
            onSuccess = onSuccess
        ) {
            repository.updateEmployee(
                currentUserId,
                employeeId,
                cleanCode,
                name,
                pin,
                roleTitle,
                department,
                status
            )
        }
    }

    fun deleteEmployee(employeeId: String) {
        runMutation(successMessage = "Employee removed") {
            repository.deleteEmployee(currentUserId, employeeId)
        }
    }

    fun recordAttendance(employee: Employee, action: AttendanceAction, note: String) {
        val msg = if (action == AttendanceAction.CHECK_IN) {
            "Checked in for shift"
        } else {
            "Checked out from shift"
        }
        runMutation(successMessage = msg) {
            repository.recordAttendance(currentUserId, employee, action, note)
        }
    }

    fun addTask(
        title: String,
        description: String,
        assignedEmployee: Employee?,
        priority: TaskPriority,
        onSuccess: () -> Unit
    ) {
        runMutation(
            successMessage = "Task created",
            onSuccess = onSuccess
        ) {
            repository.addTask(
                userId = currentUserId,
                title = title,
                description = description,
                assignedEmployeeId = assignedEmployee?.id.orEmpty(),
                assignedEmployeeName = assignedEmployee?.name.orEmpty(),
                priority = priority
            )
        }
    }

    fun updateTaskStatus(taskId: String, status: TaskStatus) {
        runMutation(successMessage = "Task updated to ${status.label}") {
            repository.updateTaskStatus(currentUserId, taskId, status)
        }
    }

    fun deleteTask(taskId: String) {
        runMutation(successMessage = "Task deleted") {
            repository.deleteTask(currentUserId, taskId)
        }
    }

    fun addNotice(
        title: String,
        message: String,
        audience: NoticeAudience,
        pinned: Boolean,
        onSuccess: () -> Unit
    ) {
        runMutation(
            successMessage = "Announcement posted",
            onSuccess = onSuccess
        ) {
            repository.addNotice(currentUserId, title, message, audience, pinned)
        }
    }

    fun toggleNoticePinned(notice: Notice) {
        val msg = if (notice.pinned) "Announcement unpinned" else "Announcement pinned"
        runMutation(successMessage = msg) {
            repository.toggleNoticePinned(currentUserId, notice)
        }
    }

    fun deleteNotice(noticeId: String) {
        runMutation(successMessage = "Announcement removed") {
            repository.deleteNotice(currentUserId, noticeId)
        }
    }

    private fun runMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = block()
            _isMutating.value = false
            result.onSuccess {
                _statusBanner.value = successMessage
                onSuccess()
            }.onFailure { error ->
                _statusBanner.value = error.localizedMessage ?: "Operation failed"
            }
        }
    }

    private companion object {
        const val TAG = "LuluWorkspaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
