package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.luluapp.auth.AuthScreen
import com.example.luluapp.auth.signOut
import com.example.luluapp.data.WorkspaceRepository
import com.example.luluapp.ui.screens.AdminPortalScreen
import com.example.luluapp.ui.screens.EmployeePortalScreen
import com.example.luluapp.ui.screens.GuestPortalScreen
import com.example.luluapp.ui.screens.RolePortalScreen
import com.example.luluapp.viewmodel.LuluWorkspaceViewModel
import com.example.luluapp.viewmodel.PortalSession
import com.example.ui.theme.LuluAppTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuluAppTheme {
                LuluAppRoot()
            }
        }
    }
}

@Composable
fun LuluAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: LuluWorkspaceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LuluWorkspaceViewModel(
                    repository = WorkspaceRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val portalSession by viewModel.portalSession.collectAsStateWithLifecycle()
    val selectedRoleTab by viewModel.selectedRoleTab.collectAsStateWithLifecycle()
    val isBengali by viewModel.isBengali.collectAsStateWithLifecycle()
    val employeeIdInput by viewModel.employeeIdInput.collectAsStateWithLifecycle()
    val pinInput by viewModel.pinInput.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val employeesState by viewModel.employeesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val message = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusBanner()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val session = portalSession) {
            PortalSession.RoleSelection -> {
                RolePortalScreen(
                    userEmail = userEmail,
                    selectedRole = selectedRoleTab,
                    isBengali = isBengali,
                    employeeIdInput = employeeIdInput,
                    pinInput = pinInput,
                    pinError = pinError,
                    employeesState = employeesState,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onSelectRole = viewModel::selectRoleTab,
                    onEmployeeIdChange = viewModel::updateEmployeeIdInput,
                    onPinChange = viewModel::updatePinInput,
                    onSubmitPin = viewModel::verifyAndEnterRole,
                    onEnterGuest = viewModel::enterAsGuest,
                    onSignOut = {
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }

            PortalSession.AdminPortal -> {
                AdminPortalScreen(
                    isBengali = isBengali,
                    employeesState = employeesState,
                    tasksState = tasksState,
                    noticesState = noticesState,
                    attendanceState = attendanceState,
                    isMutating = isMutating,
                    onLockPortal = viewModel::lockPortal,
                    onAddEmployee = viewModel::addEmployee,
                    onUpdateEmployee = viewModel::updateEmployee,
                    onDeleteEmployee = viewModel::deleteEmployee,
                    onAddTask = viewModel::addTask,
                    onUpdateTaskStatus = viewModel::updateTaskStatus,
                    onDeleteTask = viewModel::deleteTask,
                    onAddNotice = viewModel::addNotice,
                    onToggleNoticePinned = viewModel::toggleNoticePinned,
                    onDeleteNotice = viewModel::deleteNotice
                )
            }

            is PortalSession.EmployeePortal -> {
                EmployeePortalScreen(
                    isBengali = isBengali,
                    employeeId = session.employeeId,
                    employeesState = employeesState,
                    tasksState = tasksState,
                    noticesState = noticesState,
                    attendanceState = attendanceState,
                    isMutating = isMutating,
                    onLockPortal = viewModel::lockPortal,
                    onRecordAttendance = viewModel::recordAttendance,
                    onUpdateTaskStatus = viewModel::updateTaskStatus,
                    onToggleActive = viewModel::toggleEmployeeActive,
                    onUpdateSelfie = viewModel::updateEmployeeSelfie,
                    onUpdateLocation = viewModel::updateEmployeeLocation,
                    onShowMessage = viewModel::showMessage
                )
            }

            PortalSession.GuestPortal -> {
                GuestPortalScreen(
                    isBengali = isBengali,
                    employeesState = employeesState,
                    noticesState = noticesState,
                    onLockPortal = viewModel::lockPortal
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}
