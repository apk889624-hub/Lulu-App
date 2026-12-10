package com.example.luluapp.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.luluapp.model.AppConfig
import com.example.luluapp.model.Employee
import com.example.luluapp.model.EmployeeStatus
import com.example.luluapp.model.UiState
import com.example.luluapp.model.UserRole
import com.example.luluapp.ui.components.DeveloperCredit
import com.example.luluapp.ui.components.PinEntryPad
import com.example.luluapp.ui.components.StatusPill

import androidx.compose.material3.TextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RolePortalScreen(
    userEmail: String?,
    selectedRole: UserRole,
    isBengali: Boolean,
    employeeIdInput: String,
    pinInput: String,
    pinError: String?,
    employeesState: UiState<List<Employee>>,
    onToggleLanguage: () -> Unit,
    onSelectRole: (UserRole) -> Unit,
    onEmployeeIdChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onSubmitPin: (String) -> Unit,
    onEnterGuest: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeCount = (employeesState as? UiState.Success)?.data
        ?.count { EmployeeStatus.fromRaw(it.status) == EmployeeStatus.ACTIVE } ?: 0

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "LuluApp icon",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                        Column {
                            Text(
                                text = if (isBengali) "Lulu App" else stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("language_toggle_button")
                    ) {
                        Text(
                            text = if (isBengali) "EN" else "বাংলা",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 720.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWide) 920.dp else 540.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Compact Hero Banner
                    Card(
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_portal_banner),
                                contentDescription = "Workspace access banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xD90A1F17),
                                                Color(0x880A1F17),
                                                Color(0x330A1F17)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    label = if (isBengali) "$activeCount সক্রিয় কর্মচারী" else "$activeCount Active Staff",
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White
                                )
                                Text(
                                    text = if (isBengali) "Lulu App - ভূমিকা নির্বাচন" else "Select Access Role",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isBengali) {
                                        "অ্যাডমিন হিসেবে প্রবেশ, এমপ্লয়ি হিসেবে প্রবেশ অথবা গেস্ট পোর্টাল বেছে নিন"
                                    } else {
                                        "Choose Admin, Employee, or Guest portal"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RoleCardsColumn(
                                selectedRole = selectedRole,
                                isBengali = isBengali,
                                activeCount = activeCount,
                                onSelectRole = onSelectRole,
                                modifier = Modifier.weight(0.95f)
                            )
                            RoleActionCard(
                                selectedRole = selectedRole,
                                isBengali = isBengali,
                                employeeIdInput = employeeIdInput,
                                pinInput = pinInput,
                                pinError = pinError,
                                employeesState = employeesState,
                                onEmployeeIdChange = onEmployeeIdChange,
                                onPinChange = onPinChange,
                                onSubmitPin = onSubmitPin,
                                onEnterGuest = onEnterGuest,
                                modifier = Modifier.weight(1.05f)
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompactRoleTabCard(
                                role = UserRole.ADMIN,
                                title = if (isBengali) "অ্যাডমিন" else "Admin",
                                subtitle = if (isBengali) "অ্যাডমিন হিসেবে প্রবেশ" else "10-digit PIN",
                                icon = Icons.Outlined.AdminPanelSettings,
                                selected = selectedRole == UserRole.ADMIN,
                                onClick = { onSelectRole(UserRole.ADMIN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("role_tab_admin")
                            )
                            CompactRoleTabCard(
                                role = UserRole.EMPLOYEE,
                                title = if (isBengali) "এমপ্লয়ি" else "Employee",
                                subtitle = if (isBengali) "এমপ্লয়ি হিসেবে প্রবেশ" else "6-digit PIN",
                                icon = Icons.Outlined.Badge,
                                selected = selectedRole == UserRole.EMPLOYEE,
                                onClick = { onSelectRole(UserRole.EMPLOYEE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("role_tab_employee")
                            )
                            CompactRoleTabCard(
                                role = UserRole.GUEST,
                                title = if (isBengali) "গেস্ট" else "Guest",
                                subtitle = if (isBengali) "ভিজিটর ভিউ" else "View only",
                                icon = Icons.Outlined.Visibility,
                                selected = selectedRole == UserRole.GUEST,
                                onClick = { onSelectRole(UserRole.GUEST) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("role_tab_guest")
                            )
                        }

                        RoleActionCard(
                            selectedRole = selectedRole,
                            isBengali = isBengali,
                            employeeIdInput = employeeIdInput,
                            pinInput = pinInput,
                            pinError = pinError,
                            employeesState = employeesState,
                            onEmployeeIdChange = onEmployeeIdChange,
                            onPinChange = onPinChange,
                            onSubmitPin = onSubmitPin,
                            onEnterGuest = onEnterGuest,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                DeveloperCredit()
            }
        }
    }
}

@Composable
private fun RoleCardsColumn(
    selectedRole: UserRole,
    isBengali: Boolean,
    activeCount: Int,
    onSelectRole: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WideRoleOptionCard(
            title = if (isBengali) "অ্যাডমিন হিসেবে প্রবেশ" else "Administrator",
            description = if (isBengali) {
                "কর্মচারী যোগ করুন, পিন পরিচালনা করুন, টাস্ক নির্ধারণ ও নোটিশ প্রকাশ করুন।"
            } else {
                "Manage staff PINs, assign operational tasks, review shift logs & post notices."
            },
            badge = if (isBengali) "১০ ডিজিট পিন" else "10-digit PIN",
            icon = Icons.Outlined.AdminPanelSettings,
            selected = selectedRole == UserRole.ADMIN,
            onClick = { onSelectRole(UserRole.ADMIN) },
            modifier = Modifier.testTag("role_tab_admin")
        )
        WideRoleOptionCard(
            title = if (isBengali) "এমপ্লয়ি হিসেবে প্রবেশ" else "Employee",
            description = if (isBengali) {
                "এমপ্লয়ি আইডি ও ৬ ডিজিট পিন দিয়ে ড্যাশবোর্ডে প্রবেশ করুন এবং উপস্থিতি ও কাজ দেখুন।"
            } else {
                "Clock in & out of shifts, complete assigned tasks, and read team updates."
            },
            badge = if (isBengali) "$activeCount জন যুক্ত" else "$activeCount Enrolled",
            icon = Icons.Outlined.Badge,
            selected = selectedRole == UserRole.EMPLOYEE,
            onClick = { onSelectRole(UserRole.EMPLOYEE) },
            modifier = Modifier.testTag("role_tab_employee")
        )
        WideRoleOptionCard(
            title = if (isBengali) "গেস্ট ভিজিটর" else "Guest Visitor",
            description = if (isBengali) {
                "পিন ছাড়াই সর্বজনীন নোটিশ এবং ডিউটিতে থাকা কর্মচারীদের তালিকা দেখুন।"
            } else {
                "Read-only public announcements and on-duty staff directory without a PIN."
            },
            badge = if (isBengali) "রিড-অনলি" else "Open Access",
            icon = Icons.Outlined.Visibility,
            selected = selectedRole == UserRole.GUEST,
            onClick = { onSelectRole(UserRole.GUEST) },
            modifier = Modifier.testTag("role_tab_guest")
        )
    }
}

@Composable
private fun WideRoleOptionCard(
    title: String,
    description: String,
    badge: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(
                        label = badge,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactRoleTabCard(
    role: UserRole,
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RoleActionCard(
    selectedRole: UserRole,
    isBengali: Boolean,
    employeeIdInput: String,
    pinInput: String,
    pinError: String?,
    employeesState: UiState<List<Employee>>,
    onEmployeeIdChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onSubmitPin: (String) -> Unit,
    onEnterGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        AnimatedContent(
            targetState = selectedRole,
            label = "roleActionContent"
        ) { role ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (role) {
                    UserRole.ADMIN -> {
                        Text(
                            text = if (isBengali) "Lulu App - অ্যাডমিন লগইন" else "LuluApp - Admin Login",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PinEntryPad(
                            pin = pinInput,
                            maxLength = AppConfig.ADMIN_PIN_LENGTH,
                            prompt = if (isBengali) "১০ ডিজিট অ্যাডমিন পিন" else stringResource(R.string.admin_pin_prompt),
                            errorMessage = pinError,
                            onPinChange = onPinChange,
                            onSubmit = onSubmitPin
                        )
                        Button(
                            onClick = { onSubmitPin(pinInput) },
                            enabled = pinInput.length == AppConfig.ADMIN_PIN_LENGTH,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("unlock_admin_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBengali) "প্রবেশ করুন" else "Unlock Admin Console")
                        }
                    }

                    UserRole.EMPLOYEE -> {
                        Text(
                            text = if (isBengali) "Lulu App - এমপ্লয়ি লগইন" else "LuluApp - Employee Login",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val roster = (employeesState as? UiState.Success)?.data.orEmpty()
                        if (employeesState is UiState.Success && roster.isEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isBengali) {
                                        "এখনও কোনো কর্মচারী যুক্ত নেই। অ্যাডমিন কনসোলে গিয়ে এমপ্লয়ি আইডি ও পিন যুক্ত করুন।"
                                    } else {
                                        "No staff profiles yet. Log into the Admin Console first to add Employee IDs and 6-digit PINs."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = employeeIdInput,
                            onValueChange = onEmployeeIdChange,
                            label = { Text(if (isBengali) "এমপ্লয়ি আইডি" else "Employee ID (e.g. EMP01)") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Outlined.Badge, contentDescription = null)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employee_login_id_input")
                        )

                        if (roster.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                roster.take(3).forEach { emp ->
                                    val code = emp.employeeCode.ifBlank { emp.id }
                                    InputChip(
                                        selected = employeeIdInput.equals(code, ignoreCase = true),
                                        onClick = { onEmployeeIdChange(code) },
                                        label = {
                                            Text(
                                                text = code,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        PinEntryPad(
                            pin = pinInput,
                            maxLength = AppConfig.EMPLOYEE_PIN_LENGTH,
                            prompt = if (isBengali) "৬ ডিজিট পিন" else stringResource(R.string.employee_pin_prompt),
                            errorMessage = pinError,
                            onPinChange = onPinChange,
                            onSubmit = onSubmitPin
                        )

                        Button(
                            onClick = { onSubmitPin(pinInput) },
                            enabled = employeeIdInput.isNotBlank() && pinInput.length == AppConfig.EMPLOYEE_PIN_LENGTH,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("unlock_employee_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isBengali) "লগইন" else "Enter Employee Portal")
                        }
                    }

                    UserRole.GUEST -> {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (isBengali) "গেস্ট ভিজিটর অ্যাক্সেস" else "Guest Visitor Access",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isBengali) {
                                "গোপন পিন বা লগ ছাড়াই সর্বজনীন নোটিশ এবং কর্মচারীদের ডিরেক্টরি দেখুন।"
                            } else {
                                "View public notices, workspace availability, and the staff directory without revealing private PINs or internal logs."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onEnterGuest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("enter_guest_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Text(
                                text = if (isBengali) "গেস্ট হিসেবে প্রবেশ" else stringResource(R.string.enter_guest_portal),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
