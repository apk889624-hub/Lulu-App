package com.example.luluapp.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

object AppConfig {
    const val ADMIN_PIN = "9046669162" // ১০ ডিজিট অ্যাডমিন পিন
    const val ADMIN_PIN_LENGTH = 10
    const val EMPLOYEE_PIN_LENGTH = 6
}

enum class UserRole {
    ADMIN,
    EMPLOYEE,
    GUEST
}

enum class EmployeeStatus(val label: String) {
    ACTIVE("Active"),
    ON_LEAVE("On Leave"),
    INACTIVE("Inactive");

    companion object {
        fun fromRaw(raw: String): EmployeeStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class NoticeAudience(val label: String) {
    ALL("Everyone"),
    EMPLOYEES("Staff Only"),
    GUESTS("Guests Only");

    companion object {
        fun fromRaw(raw: String): NoticeAudience =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

enum class AttendanceAction(val label: String) {
    CHECK_IN("Checked In"),
    CHECK_OUT("Checked Out");

    companion object {
        fun fromRaw(raw: String): AttendanceAction =
            entries.firstOrNull { it.name == raw } ?: CHECK_IN
    }
}

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeCode: String = "",
    val name: String = "",
    val pin: String = "", // ৬ ডিজিট এমপ্লয়ি পিন
    val roleTitle: String = "Staff",
    val department: String = "Operations",
    val status: String = EmployeeStatus.ACTIVE.name,
    @get:PropertyName("isActive")
    val isActive: Boolean = false,
    val checkedIn: Boolean = false,
    val profileSelfieUrl: String? = null,
    @get:PropertyName("isLocationSharingActive")
    val isLocationSharingActive: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @ServerTimestamp val lastCheckInAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val assignedEmployeeId: String = "",
    val assignedEmployeeName: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Notice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val audience: String = NoticeAudience.ALL.name,
    val pinned: Boolean = false,
    val authorLabel: String = "Admin",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val action: String = AttendanceAction.CHECK_IN.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
