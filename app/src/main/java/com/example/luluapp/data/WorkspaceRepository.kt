package com.example.luluapp.data

import android.content.Context
import com.example.R
import com.example.luluapp.model.AttendanceAction
import com.example.luluapp.model.AttendanceLog
import com.example.luluapp.model.Employee
import com.example.luluapp.model.EmployeeStatus
import com.example.luluapp.model.Notice
import com.example.luluapp.model.NoticeAudience
import com.example.luluapp.model.TaskPriority
import com.example.luluapp.model.TaskStatus
import com.example.luluapp.model.WorkTask
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WorkspaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeEmployees(userId: String): Flow<List<Employee>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/employees"
        emitAll(
            userDoc(uid).collection("employees")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Employee::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeTasks(userId: String): Flow<List<WorkTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeNotices(userId: String): Flow<List<Notice>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/notices"
        emitAll(
            userDoc(uid).collection("notices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Notice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Notice> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    fun observeAttendance(userId: String): Flow<List<AttendanceLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/attendance"
        emitAll(
            userDoc(uid).collection("attendance")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, uid, path) }
        )
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    suspend fun addEmployee(
        userId: String,
        employeeCode: String,
        name: String,
        pin: String,
        roleTitle: String,
        department: String,
        status: EmployeeStatus,
        isActive: Boolean = false,
        profileSelfieUrl: String? = null
    ): Result<Unit> {
        var docPath = "users/$userId/employees"
        return try {
            val uid = requireUserId(userId)
            val cleanCode = employeeCode.trim()
            val cleanName = name.trim()
            val cleanPin = pin.trim()
            val cleanRole = roleTitle.trim().ifBlank { "Staff" }.take(40)
            val cleanDept = department.trim().ifBlank { "Operations" }.take(40)
            val cleanSelfie = profileSelfieUrl?.trim()?.take(48000)?.ifBlank { null }
            require(cleanCode.length in 1..32) { "Employee ID must be 1 to 32 characters." }
            require(cleanName.length in 2..60) { "Employee name must be 2 to 60 characters." }
            require(cleanPin.matches(Regex("^[0-9]{6}$"))) { "Employee PIN must be exactly 6 digits." }

            val docRef = userDoc(uid).collection("employees").document()
            docPath = docRef.path
            val payload = hashMapOf<String, Any?>(
                "userId" to uid,
                "employeeCode" to cleanCode,
                "name" to cleanName,
                "pin" to cleanPin,
                "roleTitle" to cleanRole,
                "department" to cleanDept,
                "status" to status.name,
                "isActive" to isActive,
                "checkedIn" to false,
                "profileSelfieUrl" to cleanSelfie,
                "isLocationSharingActive" to false,
                "latitude" to null,
                "longitude" to null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEmployee(
        userId: String,
        employeeId: String,
        employeeCode: String,
        name: String,
        pin: String,
        roleTitle: String,
        department: String,
        status: EmployeeStatus,
        isActive: Boolean,
        profileSelfieUrl: String?
    ): Result<Unit> {
        var docPath = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId(userId)
            require(employeeId.isNotBlank()) { "Employee ID is required." }
            val cleanCode = employeeCode.trim()
            val cleanName = name.trim()
            val cleanPin = pin.trim()
            val cleanRole = roleTitle.trim().ifBlank { "Staff" }.take(40)
            val cleanDept = department.trim().ifBlank { "Operations" }.take(40)
            val cleanSelfie = profileSelfieUrl?.trim()?.take(48000)?.ifBlank { null }
            require(cleanCode.length in 1..32) { "Employee ID must be 1 to 32 characters." }
            require(cleanName.length in 2..60) { "Employee name must be 2 to 60 characters." }
            require(cleanPin.matches(Regex("^[0-9]{6}$"))) { "Employee PIN must be exactly 6 digits." }

            val docRef = userDoc(uid).collection("employees").document(employeeId)
            docPath = docRef.path
            docRef.update(
                hashMapOf<String, Any?>(
                    "employeeCode" to cleanCode,
                    "name" to cleanName,
                    "pin" to cleanPin,
                    "roleTitle" to cleanRole,
                    "department" to cleanDept,
                    "status" to status.name,
                    "isActive" to isActive,
                    "profileSelfieUrl" to cleanSelfie,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEmployeeActiveState(
        userId: String,
        employeeId: String,
        isActive: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId(userId)
            require(employeeId.isNotBlank()) { "Employee ID is required." }
            userDoc(uid).collection("employees").document(employeeId)
                .update(
                    mapOf(
                        "isActive" to isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEmployeeSelfie(
        userId: String,
        employeeId: String,
        profileSelfieUrl: String?
    ): Result<Unit> {
        val docPath = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId(userId)
            require(employeeId.isNotBlank()) { "Employee ID is required." }
            val cleanSelfie = profileSelfieUrl?.trim()?.take(48000)?.ifBlank { null }
            userDoc(uid).collection("employees").document(employeeId)
                .update(
                    hashMapOf<String, Any?>(
                        "profileSelfieUrl" to cleanSelfie,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEmployeeLocation(
        userId: String,
        employeeId: String,
        isSharingActive: Boolean,
        latitude: Double?,
        longitude: Double?
    ): Result<Unit> {
        val docPath = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId(userId)
            require(employeeId.isNotBlank()) { "Employee ID is required." }
            if (latitude != null) {
                require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
            }
            if (longitude != null) {
                require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }
            }
            userDoc(uid).collection("employees").document(employeeId)
                .update(
                    hashMapOf<String, Any?>(
                        "isLocationSharingActive" to isSharingActive,
                        "latitude" to if (isSharingActive) latitude else null,
                        "longitude" to if (isSharingActive) longitude else null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(userId: String, employeeId: String): Result<Unit> {
        val docPath = "users/$userId/employees/$employeeId"
        return try {
            val uid = requireUserId(userId)
            require(employeeId.isNotBlank()) { "Employee ID is required." }
            userDoc(uid).collection("employees").document(employeeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordAttendance(
        userId: String,
        employee: Employee,
        action: AttendanceAction,
        note: String
    ): Result<Unit> {
        val docPath = "users/$userId/employees/${employee.id}"
        return try {
            val uid = requireUserId(userId)
            require(employee.id.isNotBlank()) { "Employee ID is required." }
            val cleanNote = note.trim().take(160)

            val empRef = userDoc(uid).collection("employees").document(employee.id)
            val logRef = userDoc(uid).collection("attendance").document()

            val batch = db.batch()
            val empUpdate = if (action == AttendanceAction.CHECK_IN) {
                mapOf(
                    "checkedIn" to true,
                    "isActive" to true,
                    "lastCheckInAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "checkedIn" to false,
                    "isActive" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            batch.update(empRef, empUpdate)

            val logPayload = mapOf(
                "userId" to uid,
                "employeeId" to employee.id,
                "employeeName" to employee.name.take(60).ifBlank { "Employee" },
                "action" to action.name,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(logRef, logPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        userId: String,
        title: String,
        description: String,
        assignedEmployeeId: String,
        assignedEmployeeName: String,
        priority: TaskPriority
    ): Result<Unit> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanDesc = description.trim().take(400)
            require(cleanTitle.length in 2..100) { "Task title must be 2 to 100 characters." }

            val docRef = userDoc(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "assignedEmployeeId" to assignedEmployeeId.trim().take(128),
                "assignedEmployeeName" to assignedEmployeeName.trim().take(60),
                "priority" to priority.name,
                "status" to TaskStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(
        userId: String,
        taskId: String,
        status: TaskStatus
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID is required." }
            userDoc(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID is required." }
            userDoc(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addNotice(
        userId: String,
        title: String,
        message: String,
        audience: NoticeAudience,
        pinned: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/notices"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanMessage = message.trim()
            require(cleanTitle.length in 2..100) { "Notice title must be 2 to 100 characters." }
            require(cleanMessage.length in 2..500) { "Notice message must be 2 to 500 characters." }

            val docRef = userDoc(uid).collection("notices").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "message" to cleanMessage,
                "audience" to audience.name,
                "pinned" to pinned,
                "authorLabel" to "Admin",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleNoticePinned(userId: String, notice: Notice): Result<Unit> {
        val docPath = "users/$userId/notices/${notice.id}"
        return try {
            val uid = requireUserId(userId)
            require(notice.id.isNotBlank()) { "Notice ID is required." }
            userDoc(uid).collection("notices").document(notice.id)
                .update(
                    mapOf(
                        "title" to notice.title,
                        "message" to notice.message,
                        "audience" to notice.audience,
                        "pinned" to !notice.pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(userId: String, noticeId: String): Result<Unit> {
        val docPath = "users/$userId/notices/$noticeId"
        return try {
            val uid = requireUserId(userId)
            require(noticeId.isNotBlank()) { "Notice ID is required." }
            userDoc(uid).collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
