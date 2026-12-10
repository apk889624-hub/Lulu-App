package com.example.luluapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.luluapp.model.Employee
import com.example.luluapp.model.EmployeeStatus
import com.example.luluapp.model.NoticeAudience
import com.example.luluapp.model.TaskPriority
import com.example.luluapp.ui.components.EmployeeAvatar
import com.example.luluapp.util.uriToProfileDataUri
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeFormDialog(
    initialEmployee: Employee?,
    suggestedEmployeeCode: String,
    isBengali: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        employeeCode: String,
        name: String,
        pin: String,
        roleTitle: String,
        department: String,
        status: EmployeeStatus,
        isActive: Boolean,
        profileSelfieUrl: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var employeeCode by remember {
        mutableStateOf(initialEmployee?.employeeCode?.ifBlank { suggestedEmployeeCode } ?: suggestedEmployeeCode)
    }
    var name by remember { mutableStateOf(initialEmployee?.name.orEmpty()) }
    var pin by remember { mutableStateOf(initialEmployee?.pin.orEmpty()) }
    var roleTitle by remember { mutableStateOf(initialEmployee?.roleTitle ?: "Staff") }
    var department by remember { mutableStateOf(initialEmployee?.department ?: "Operations") }
    var status by remember {
        mutableStateOf(
            initialEmployee?.let { EmployeeStatus.fromRaw(it.status) } ?: EmployeeStatus.ACTIVE
        )
    }
    var isActive by remember { mutableStateOf(initialEmployee?.isActive ?: false) }
    var profileSelfieUrl by remember { mutableStateOf(initialEmployee?.profileSelfieUrl.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val dataUri = uriToProfileDataUri(context, uri)
                if (dataUri != null) {
                    profileSelfieUrl = dataUri
                } else {
                    validationError = if (isBengali) "ছবি প্রক্রিয়া করা যায়নি।" else "Could not process selected photo."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = when {
                    initialEmployee == null && isBengali -> "কর্মচারী যোগ করুন"
                    initialEmployee == null -> "Add Employee"
                    isBengali -> "কর্মচারী সম্পাদনা"
                    else -> "Edit Employee"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        validationError = null
                    },
                    label = { Text(if (isBengali) "নাম" else "Full Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_name_input")
                )

                OutlinedTextField(
                    value = employeeCode,
                    onValueChange = {
                        employeeCode = it.take(32)
                        validationError = null
                    },
                    label = { Text(if (isBengali) "আইডি (যেমন EMP01)" else "Employee ID (e.g. EMP01)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_code_input")
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(6)
                        validationError = null
                    },
                    label = { Text(if (isBengali) "৬ ডিজিট পিন সেট করুন" else "6-Digit Login PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                pin = (100000 + Random.nextInt(900000)).toString()
                                validationError = null
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Casino,
                                contentDescription = "Generate random 6-digit PIN"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_pin_input")
                )

                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it.take(40) },
                    label = { Text(if (isBengali) "পদবি" else "Role Title (e.g. Floor Lead)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_role_input")
                )

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it.take(40) },
                    label = { Text(if (isBengali) "বিভাগ" else "Department") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_dept_input")
                )

                Text(
                    text = if (isBengali) "অ্যাকাউন্ট স্ট্যাটাস" else "Account Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EmployeeStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EmployeeAvatar(
                        name = name.ifBlank { "Staff" },
                        selfieUrl = profileSelfieUrl.ifBlank { null },
                        size = 48.dp
                    )
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isBengali) "সেলফি / ছবি বাছাই" else "Pick Selfie Photo")
                    }
                }

                OutlinedTextField(
                    value = if (profileSelfieUrl.startsWith("data:image/")) "" else profileSelfieUrl,
                    onValueChange = { profileSelfieUrl = it.take(512) },
                    label = { Text(if (isBengali) "প্রোফাইল সেলফি URL (ঐচ্ছিক)" else "Profile Selfie URL (Optional)") },
                    placeholder = {
                        if (profileSelfieUrl.startsWith("data:image/")) {
                            Text(if (isBengali) "ছবি সংযুক্ত আছে" else "Photo attached")
                        } else {
                            Text("https://...")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBengali) "সক্রিয় কর্মচারী (Active)" else "Active Status (isActive)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanCode = employeeCode.trim()
                    val cleanName = name.trim()
                    val cleanPin = pin.trim()
                    when {
                        cleanCode.isEmpty() -> validationError = if (isBengali) "ত্রুটি: এমপ্লয়ি আইডি লিখুন।" else "Enter an Employee ID."
                        cleanName.length < 2 -> validationError = if (isBengali) "ত্রুটি: নাম কমপক্ষে ২ অক্ষরের হতে হবে।" else "Enter a name with at least 2 characters."
                        !cleanPin.matches(Regex("^[0-9]{6}$")) -> validationError = if (isBengali) "ত্রুটি: পিন অবশ্যই ৬ ডিজিটের হতে হবে।" else "PIN must be exactly 6 digits."
                        else -> onConfirm(
                            cleanCode,
                            cleanName,
                            cleanPin,
                            roleTitle,
                            department,
                            status,
                            isActive,
                            profileSelfieUrl.trim().ifBlank { null }
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("save_employee_button")
            ) {
                Text(
                    when {
                        isSaving && isBengali -> "সংরক্ষণ হচ্ছে..."
                        isSaving -> "Saving..."
                        isBengali -> "কর্মচারী যোগ করুন"
                        else -> "Save"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(if (isBengali) "বাতিল" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormDialog(
    employees: List<Employee>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        description: String,
        assignedEmployee: Employee?,
        priority: TaskPriority
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedEmployee by remember { mutableStateOf<Employee?>(null) }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(text = "Assign New Task", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(100)
                        validationError = null
                    },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(400) },
                    label = { Text("Instructions (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_description_input")
                )

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedEmployee?.name ?: "Open for any team member",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assign To") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open for any team member") },
                            onClick = {
                                selectedEmployee = null
                                dropdownExpanded = false
                            }
                        )
                        employees.forEach { emp ->
                            DropdownMenuItem(
                                text = { Text("${emp.name} (${emp.roleTitle})") },
                                onClick = {
                                    selectedEmployee = emp
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TaskPriority.entries.forEach { option ->
                        FilterChip(
                            selected = priority == option,
                            onClick = { priority = option },
                            label = { Text(option.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.length < 2) {
                        validationError = "Enter a task title with at least 2 characters."
                    } else {
                        onConfirm(cleanTitle, description.trim(), selectedEmployee, priority)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text(if (isSaving) "Creating..." else "Create Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun NoticeFormDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        message: String,
        audience: NoticeAudience,
        pinned: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf(NoticeAudience.ALL) }
    var pinned by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(text = "Post Announcement", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(100)
                        validationError = null
                    },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notice_title_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        message = it.take(500)
                        validationError = null
                    },
                    label = { Text("Announcement Details") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notice_message_input")
                )

                Text(
                    text = "Visible To",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NoticeAudience.entries.forEach { option ->
                        FilterChip(
                            selected = audience == option,
                            onClick = { audience = option },
                            label = { Text(option.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Checkbox(
                        checked = pinned,
                        onCheckedChange = { pinned = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Pin to top of bulletins",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanMessage = message.trim()
                    when {
                        cleanTitle.length < 2 -> validationError = "Headline must be at least 2 characters."
                        cleanMessage.length < 2 -> validationError = "Message must be at least 2 characters."
                        else -> onConfirm(cleanTitle, cleanMessage, audience, pinned)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("save_notice_button")
            ) {
                Text(if (isSaving) "Posting..." else "Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}
