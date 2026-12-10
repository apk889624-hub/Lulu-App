package com.example.luluapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.luluapp.model.AttendanceAction
import com.example.luluapp.model.AttendanceLog
import com.example.luluapp.model.Employee
import com.example.luluapp.model.Notice
import com.example.luluapp.model.NoticeAudience
import com.example.luluapp.model.TaskPriority
import com.example.luluapp.model.TaskStatus
import com.example.luluapp.model.UiState
import com.example.luluapp.model.WorkTask
import com.example.luluapp.ui.components.DeveloperCredit
import com.example.luluapp.ui.components.EmptyStateCard
import com.example.luluapp.ui.components.StatusPill
import com.example.luluapp.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeePortalScreen(
    isBengali: Boolean,
    employeeId: String,
    employeesState: UiState<List<Employee>>,
    tasksState: UiState<List<WorkTask>>,
    noticesState: UiState<List<Notice>>,
    attendanceState: UiState<List<AttendanceLog>>,
    isMutating: Boolean,
    onLockPortal: () -> Unit,
    onRecordAttendance: (Employee, AttendanceAction, String) -> Unit,
    onUpdateTaskStatus: (String, TaskStatus) -> Unit
) {
    BackHandler { onLockPortal() }

    val employee = (employeesState as? UiState.Success)?.data?.firstOrNull { it.id == employeeId }
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val myTasks = allTasks.filter {
        it.assignedEmployeeId == employeeId || it.assignedEmployeeId.isBlank()
    }
    val teamNotices = (noticesState as? UiState.Success)?.data.orEmpty().filter {
        it.audience == NoticeAudience.ALL.name || it.audience == NoticeAudience.EMPLOYEES.name
    }
    val myLogs = (attendanceState as? UiState.Success)?.data.orEmpty().filter {
        it.employeeId == employeeId
    }

    var shiftNote by remember { mutableStateOf("") }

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
                            text = if (isBengali) "Lulu App - এমপ্লয়ি ড্যাশবোর্ড" else (employee?.name ?: "Employee Portal"),
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (employee != null) {
                            val codeLabel = employee.employeeCode.ifBlank { employee.id.take(6) }
                            Text(
                                text = "ID: $codeLabel • ${employee.roleTitle} • ${employee.department}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = onLockPortal,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("lock_employee_button")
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
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (employee == null) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Lock,
                        title = "Profile Unavailable",
                        subtitle = "This employee record was updated or removed. Return to Role Selection to sign in again."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Employee Identity Summary Card
                    item {
                        val codeLabel = employee.employeeCode.ifBlank { employee.id.take(6) }
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isBengali) "পূর্ণ নাম: ${employee.name}" else "Full Name: ${employee.name}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isBengali) "এমপ্লয়ি আইডি: $codeLabel" else "Employee ID: $codeLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Shift Check-In Card
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = if (employee.checkedIn) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = if (employee.checkedIn) "Currently On Shift" else "Off Shift",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Text(
                                            text = if (employee.lastCheckInAt != null) {
                                                "Last check-in: ${formatTimestamp(employee.lastCheckInAt)}"
                                            } else {
                                                "Ready to start your shift"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        label = if (employee.checkedIn) "ACTIVE SHIFT" else "OFF DUTY",
                                        containerColor = if (employee.checkedIn) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (employee.checkedIn) {
                                            MaterialTheme.colorScheme.onSecondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                OutlinedTextField(
                                    value = shiftNote,
                                    onValueChange = { shiftNote = it.take(160) },
                                    label = { Text("Shift Note (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("employee_shift_note_input")
                                )

                                val nextAction = if (employee.checkedIn) {
                                    AttendanceAction.CHECK_OUT
                                } else {
                                    AttendanceAction.CHECK_IN
                                }

                                Button(
                                    onClick = {
                                        onRecordAttendance(employee, nextAction, shiftNote)
                                        shiftNote = ""
                                    },
                                    enabled = !isMutating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (employee.checkedIn) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("employee_clock_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(
                                        imageVector = if (employee.checkedIn) Icons.AutoMirrored.Outlined.Logout else Icons.AutoMirrored.Outlined.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (employee.checkedIn) "Clock Out" else "Clock In Now")
                                }
                            }
                        }
                    }

                    // Assigned & Team Tasks
                    item {
                        Text(
                            text = "My & Open Tasks (${myTasks.count { it.status != TaskStatus.COMPLETED.name }})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (myTasks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Outlined.Assignment,
                                title = "No Tasks Assigned",
                                subtitle = "Tasks assigned to you or open for the team will appear here."
                            )
                        }
                    } else {
                        items(myTasks, key = { it.id }) { task ->
                            val st = TaskStatus.fromRaw(task.status)
                            val pr = TaskPriority.fromRaw(task.priority)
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
                                            label = "${pr.label} • ${st.label}",
                                            containerColor = if (st == TaskStatus.COMPLETED) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            },
                                            contentColor = if (st == TaskStatus.COMPLETED) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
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
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        when (st) {
                                            TaskStatus.OPEN -> TextButton(
                                                onClick = { onUpdateTaskStatus(task.id, TaskStatus.IN_PROGRESS) }
                                            ) {
                                                Text("Start Task")
                                            }
                                            TaskStatus.IN_PROGRESS -> Button(
                                                onClick = { onUpdateTaskStatus(task.id, TaskStatus.COMPLETED) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Mark Complete")
                                            }
                                            TaskStatus.COMPLETED -> Text(
                                                text = "Completed",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Team Notices
                    item {
                        Text(
                            text = "Team Notices",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (teamNotices.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Campaign,
                                title = "No Team Notices",
                                subtitle = "Bulletins posted by Admin for staff will appear here."
                            )
                        }
                    } else {
                        items(teamNotices, key = { it.id }) { notice ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = notice.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (notice.pinned) {
                                            StatusPill(
                                                label = "Pinned",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                    Text(
                                        text = notice.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatTimestamp(notice.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Personal Shift History
                    item {
                        Text(
                            text = "My Recent Shifts",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (myLogs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.History,
                                title = "No Shift History Yet",
                                subtitle = "Your clock-in and clock-out entries will show up here."
                            )
                        }
                    } else {
                        items(myLogs.take(10), key = { it.id }) { log ->
                            AttendanceLogCard(log = log)
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = onLockPortal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("employee_bottom_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBengali) "লগআউট" else "Log Out")
                        }
                    }

                    item { DeveloperCredit() }
                }
            }
        }
    }
}
