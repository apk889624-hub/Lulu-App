package com.example.luluapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.luluapp.model.AttendanceAction
import com.example.luluapp.model.AttendanceLog
import com.example.luluapp.model.Employee
import com.example.luluapp.model.EmployeeStatus
import com.example.luluapp.model.Notice
import com.example.luluapp.model.NoticeAudience
import com.example.luluapp.model.TaskPriority
import com.example.luluapp.model.TaskStatus
import com.example.luluapp.model.UiState
import com.example.luluapp.model.WorkTask
import com.example.luluapp.ui.components.DeveloperCredit
import com.example.luluapp.ui.components.EmployeeAvatar
import com.example.luluapp.ui.components.EmptyStateCard
import com.example.luluapp.ui.components.MetricTile
import com.example.luluapp.ui.components.StatusPill
import com.example.luluapp.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFontFamily

private enum class AdminTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Outlined.Dashboard),
    STAFF("Staff", Icons.Outlined.Group),
    LIVE_MAP("Live Map", Icons.Outlined.Map),
    TASKS("Tasks", Icons.AutoMirrored.Outlined.Assignment),
    BULLETINS("Notices", Icons.Outlined.Campaign)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    isBengali: Boolean,
    employeesState: UiState<List<Employee>>,
    tasksState: UiState<List<WorkTask>>,
    noticesState: UiState<List<Notice>>,
    attendanceState: UiState<List<AttendanceLog>>,
    isMutating: Boolean,
    onLockPortal: () -> Unit,
    onAddEmployee: (String, String, String, String, String, EmployeeStatus, Boolean, String?, () -> Unit) -> Unit,
    onUpdateEmployee: (String, String, String, String, String, String, EmployeeStatus, Boolean, String?, () -> Unit) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onAddTask: (String, String, Employee?, TaskPriority, () -> Unit) -> Unit,
    onUpdateTaskStatus: (String, TaskStatus) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddNotice: (String, String, NoticeAudience, Boolean, () -> Unit) -> Unit,
    onToggleNoticePinned: (Notice) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    BackHandler { onLockPortal() }

    var activeTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var focusedEmployeeId by remember { mutableStateOf<String?>(null) }
    var showEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<Employee?>(null) }
    var deletingEmployee by remember { mutableStateOf<Employee?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showNoticeDialog by remember { mutableStateOf(false) }

    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val logs = (attendanceState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (isBengali) "Lulu App - অ্যাডমিন প্যানেল" else "Admin Console",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${employees.size} Staff • ${tasks.count { it.status != TaskStatus.COMPLETED.name }} Open Tasks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        OutlinedButton(
                            onClick = onLockPortal,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("lock_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBengali) "লগআউট" else stringResource(R.string.switch_role))
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(modifier = Modifier.navigationBarsPadding()) {
                        AdminTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (activeTab) {
                    AdminTab.STAFF -> FloatingActionButton(
                        onClick = {
                            editingEmployee = null
                            showEmployeeDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_employee")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Employee")
                    }
                    AdminTab.TASKS -> FloatingActionButton(
                        onClick = { showTaskDialog = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_task")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Task")
                    }
                    AdminTab.BULLETINS -> FloatingActionButton(
                        onClick = { showNoticeDialog = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_notice")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Notice")
                    }
                    AdminTab.OVERVIEW, AdminTab.LIVE_MAP -> Unit
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AdminTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("admin_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize()
                    ) {
                        when (activeTab) {
                            AdminTab.OVERVIEW -> AdminOverviewTab(
                                isBengali = isBengali,
                                employeesState = employeesState,
                                tasksState = tasksState,
                                noticesState = noticesState,
                                logs = logs,
                                onQuickAddEmployee = {
                                    editingEmployee = null
                                    showEmployeeDialog = true
                                },
                                onQuickAddTask = { showTaskDialog = true },
                                onQuickAddNotice = { showNoticeDialog = true }
                            )
                            AdminTab.STAFF -> AdminStaffTab(
                                isBengali = isBengali,
                                employeesState = employeesState,
                                onAdd = {
                                    editingEmployee = null
                                    showEmployeeDialog = true
                                },
                                onEdit = {
                                    editingEmployee = it
                                    showEmployeeDialog = true
                                },
                                onDelete = { deletingEmployee = it },
                                onTrack = { emp ->
                                    focusedEmployeeId = emp.id
                                    activeTab = AdminTab.LIVE_MAP
                                }
                            )
                            AdminTab.LIVE_MAP -> AdminLiveMapTab(
                                isBengali = isBengali,
                                employeesState = employeesState,
                                focusedEmployeeId = focusedEmployeeId
                            )
                            AdminTab.TASKS -> AdminTasksTab(
                                tasksState = tasksState,
                                onUpdateStatus = onUpdateTaskStatus,
                                onDelete = onDeleteTask
                            )
                            AdminTab.BULLETINS -> AdminBulletinsTab(
                                noticesState = noticesState,
                                logs = logs,
                                onTogglePin = onToggleNoticePinned,
                                onDeleteNotice = onDeleteNotice
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEmployeeDialog) {
        val suggestedCode = "EMP%02d".format(employees.size + 1)
        EmployeeFormDialog(
            initialEmployee = editingEmployee,
            suggestedEmployeeCode = suggestedCode,
            isBengali = isBengali,
            isSaving = isMutating,
            onDismiss = { showEmployeeDialog = false },
            onConfirm = { employeeCode, name, pin, roleTitle, department, status, isActive, profileSelfieUrl ->
                val target = editingEmployee
                if (target == null) {
                    onAddEmployee(employeeCode, name, pin, roleTitle, department, status, isActive, profileSelfieUrl) {
                        showEmployeeDialog = false
                    }
                } else {
                    onUpdateEmployee(target.id, employeeCode, name, pin, roleTitle, department, status, isActive, profileSelfieUrl) {
                        showEmployeeDialog = false
                    }
                }
            }
        )
    }

    deletingEmployee?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingEmployee = null },
            title = { Text("Remove Employee?") },
            text = {
                Text("Remove ${target.name} from the roster? Their 6-digit login PIN will stop working immediately.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEmployee(target.id)
                        deletingEmployee = null
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEmployee = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showTaskDialog) {
        TaskFormDialog(
            employees = employees.filter { EmployeeStatus.fromRaw(it.status) != EmployeeStatus.INACTIVE },
            isSaving = isMutating,
            onDismiss = { showTaskDialog = false },
            onConfirm = { title, description, assignee, priority ->
                onAddTask(title, description, assignee, priority) {
                    showTaskDialog = false
                }
            }
        )
    }

    if (showNoticeDialog) {
        NoticeFormDialog(
            isSaving = isMutating,
            onDismiss = { showNoticeDialog = false },
            onConfirm = { title, message, audience, pinned ->
                onAddNotice(title, message, audience, pinned) {
                    showNoticeDialog = false
                }
            }
        )
    }
}

@Composable
fun AdminDashboardHeader(
    activeCount: Int,
    isBengali: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_dashboard_header"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isBengali) "মোট সক্রিয় কর্মচারী" else "Total Active Employees",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = if (isBengali) "$activeCount জন কর্মচারী বর্তমানে সক্রিয়" else "$activeCount Employees Currently Active",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun AdminOverviewTab(
    isBengali: Boolean,
    employeesState: UiState<List<Employee>>,
    tasksState: UiState<List<WorkTask>>,
    noticesState: UiState<List<Notice>>,
    logs: List<AttendanceLog>,
    onQuickAddEmployee: () -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickAddNotice: () -> Unit
) {
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()

    val checkedInCount = employees.count { it.checkedIn || it.isActive }
    val activeCount = employees.count { EmployeeStatus.fromRaw(it.status) == EmployeeStatus.ACTIVE }
    val sharingLocationCount = employees.count { it.isLocationSharingActive && it.latitude != null && it.longitude != null }
    val openTasksCount = tasks.count { it.status != TaskStatus.COMPLETED.name }
    val completedTasksCount = tasks.count { it.status == TaskStatus.COMPLETED.name }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdminDashboardHeader(
                activeCount = checkedInCount,
                isBengali = isBengali
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricTile(
                    title = "Total Staff",
                    value = employees.size.toString(),
                    subtitle = "$activeCount active accounts",
                    icon = Icons.Outlined.Group,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "On Shift / Active",
                    value = checkedInCount.toString(),
                    subtitle = "$sharingLocationCount sharing GPS",
                    icon = Icons.Outlined.Badge,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricTile(
                    title = "Open Tasks",
                    value = openTasksCount.toString(),
                    subtitle = "$completedTasksCount completed",
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Notices",
                    value = notices.size.toString(),
                    subtitle = "${notices.count { it.pinned }} pinned",
                    icon = Icons.Outlined.Campaign,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Quick Admin Actions",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onQuickAddEmployee,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Add Staff", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onQuickAddTask,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("New Task", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onQuickAddNotice,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Notice", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Recent Shift Activity",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = "No Shift Logs Yet",
                    subtitle = "When employees clock in or out with their 6-digit PIN, live shift logs appear here."
                )
            }
        } else {
            items(logs.take(8), key = { it.id }) { log ->
                AttendanceLogCard(log = log)
            }
        }

        item { DeveloperCredit() }
    }
}

@Composable
private fun AdminStaffTab(
    isBengali: Boolean,
    employeesState: UiState<List<Employee>>,
    onAdd: () -> Unit,
    onEdit: (Employee) -> Unit,
    onDelete: (Employee) -> Unit,
    onTrack: (Employee) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    when (employeesState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.Group,
                title = "Unable to Load Staff",
                subtitle = employeesState.message
            )
        }
        is UiState.Success -> {
            val filtered = employeesState.data.filter {
                searchQuery.isBlank() ||
                    it.employeeCode.contains(searchQuery, ignoreCase = true) ||
                    it.name.contains(searchQuery, ignoreCase = true) ||
                    it.roleTitle.contains(searchQuery, ignoreCase = true) ||
                    it.department.contains(searchQuery, ignoreCase = true)
            }

            val activeEmployeesCount = employeesState.data.count { it.checkedIn || it.isActive }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminDashboardHeader(
                        activeCount = activeEmployeesCount,
                        isBengali = isBengali
                    )
                }

                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isBengali) "কর্মচারী তালিকা (${employeesState.data.size})" else "Staff Directory (${employeesState.data.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(
                            onClick = onAdd,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("staff_add_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBengali) "কর্মচারী যোগ করুন" else "Add Staff")
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        placeholder = {
                            Text(
                                if (isBengali) "আইডি, নাম বা বিভাগ দিয়ে খুঁজুন"
                                else "Search staff by ID, name, role, or department"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Group,
                            title = if (employeesState.data.isEmpty()) "No Employees Enrolled" else "No Matching Staff",
                            subtitle = if (employeesState.data.isEmpty()) {
                                "Tap + to add your first employee and assign a 6-digit login PIN."
                            } else {
                                "Try a different name or department search."
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { emp ->
                        EmployeeCard(
                            employee = emp,
                            isBengali = isBengali,
                            onEdit = { onEdit(emp) },
                            onDelete = { onDelete(emp) },
                            onTrackClick = { onTrack(emp) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
fun EmployeeListItem(
    employee: Employee,
    onTrackClick: () -> Unit,
    isBengali: Boolean = false
) {
    val codeLabel = employee.employeeCode.ifBlank { employee.id }
    Card(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .fillMaxWidth()
            .testTag("employee_list_item_${employee.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = employee.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "ID: $codeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onTrackClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(if (isBengali) "ট্র্যাক করুন" else "Track Employee")
            }
        }
    }
}

@Composable
private fun EmployeeCard(
    employee: Employee,
    isBengali: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTrackClick: () -> Unit
) {
    val context = LocalContext.current
    var showPin by remember { mutableStateOf(false) }
    val status = EmployeeStatus.fromRaw(employee.status)
    val isCurrentlyActive = employee.isActive || employee.checkedIn

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                EmployeeAvatar(
                    name = employee.name,
                    selfieUrl = employee.profileSelfieUrl,
                    size = 46.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = employee.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val codeLabel = employee.employeeCode.ifBlank { employee.id.take(6) }
                    Text(
                        text = "ID: $codeLabel • ${employee.roleTitle} • ${employee.department}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = if (isCurrentlyActive) "Active" else status.label,
                    containerColor = if (isCurrentlyActive) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else if (status == EmployeeStatus.ACTIVE) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (isCurrentlyActive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else if (status == EmployeeStatus.ACTIVE) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (employee.isLocationSharingActive && employee.latitude != null && employee.longitude != null) {
                val lat = employee.latitude
                val lon = employee.longitude
                Surface(
                    onClick = {
                        val mapUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(employee.name)})")
                        val intent = Intent(Intent.ACTION_VIEW, mapUri)
                        runCatching { context.startActivity(intent) }
                    },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Live location",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Live GPS: ${"%.4f".format(lat)}, ${"%.4f".format(lon)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Text(
                            text = if (showPin) "PIN: ${employee.pin}" else "PIN: ••••••",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { showPin = !showPin },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPin) "Hide PIN" else "Show PIN",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onTrackClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("track_employee_button_${employee.id}")
                    ) {
                        Text(
                            text = if (isBengali) "ট্র্যাক করুন" else "Track Employee",
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit ${employee.name}"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove ${employee.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTasksTab(
    tasksState: UiState<List<WorkTask>>,
    onUpdateStatus: (String, TaskStatus) -> Unit,
    onDelete: (String) -> Unit
) {
    var filterStatus by remember { mutableStateOf<TaskStatus?>(null) }

    when (tasksState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.AutoMirrored.Outlined.Assignment,
                title = "Unable to Load Tasks",
                subtitle = tasksState.message
            )
        }
        is UiState.Success -> {
            val filtered = tasksState.data.filter {
                filterStatus == null || it.status == filterStatus?.name
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text("All") }
                        )
                        TaskStatus.entries.forEach { st ->
                            FilterChip(
                                selected = filterStatus == st,
                                onClick = { filterStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Outlined.Assignment,
                            title = "No Tasks in View",
                            subtitle = "Tap + to assign a new task to your team."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { task ->
                        AdminTaskCard(
                            task = task,
                            onCycleStatus = {
                                val next = when (TaskStatus.fromRaw(task.status)) {
                                    TaskStatus.OPEN -> TaskStatus.IN_PROGRESS
                                    TaskStatus.IN_PROGRESS -> TaskStatus.COMPLETED
                                    TaskStatus.COMPLETED -> TaskStatus.OPEN
                                }
                                onUpdateStatus(task.id, next)
                            },
                            onDelete = { onDelete(task.id) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun AdminTaskCard(
    task: WorkTask,
    onCycleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val status = TaskStatus.fromRaw(task.status)
    val priority = TaskPriority.fromRaw(task.priority)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = priority.label,
                    containerColor = when (priority) {
                        TaskPriority.HIGH -> MaterialTheme.colorScheme.errorContainer
                        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer
                        TaskPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = when (priority) {
                        TaskPriority.HIGH -> MaterialTheme.colorScheme.onErrorContainer
                        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.onTertiaryContainer
                        TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (task.assignedEmployeeName.isNotBlank()) {
                            "Assigned to ${task.assignedEmployeeName}"
                        } else {
                            "Open for team"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Status: ${status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCycleStatus) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            when (status) {
                                TaskStatus.OPEN -> "Start"
                                TaskStatus.IN_PROGRESS -> "Complete"
                                TaskStatus.COMPLETED -> "Reopen"
                            }
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete task",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBulletinsTab(
    noticesState: UiState<List<Notice>>,
    logs: List<AttendanceLog>,
    onTogglePin: (Notice) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    when (noticesState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.Campaign,
                title = "Unable to Load Notices",
                subtitle = noticesState.message
            )
        }
        is UiState.Success -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Announcements",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (noticesState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Campaign,
                            title = "No Announcements Posted",
                            subtitle = "Tap + to share updates with Employees, Guests, or Everyone."
                        )
                    }
                } else {
                    items(noticesState.data, key = { it.id }) { notice ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = notice.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        label = NoticeAudience.fromRaw(notice.audience).label,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = notice.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formatTimestamp(notice.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { onTogglePin(notice) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = if (notice.pinned) "Unpin" else "Pin",
                                                tint = if (notice.pinned) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteNotice(notice.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete notice",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Full Attendance Audit Trail",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (logs.isEmpty()) {
                    item {
                        Text(
                            text = "No check-in or check-out logs recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        AttendanceLogCard(log = log)
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
fun AttendanceLogCard(log: AttendanceLog) {
    val action = AttendanceAction.fromRaw(log.action)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = log.employeeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (log.note.isNotBlank()) {
                    Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatTimestamp(log.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                label = action.label,
                containerColor = if (action == AttendanceAction.CHECK_IN) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (action == AttendanceAction.CHECK_IN) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
