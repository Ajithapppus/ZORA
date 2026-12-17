package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ConnectedDevice
import com.example.data.model.DetectionSource
import com.example.data.model.DeviceSyncStatus
import com.example.data.model.GymWorkoutLog
import com.example.data.model.MotivationHistoryEntry
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SessionStatus
import com.example.data.model.SleepAchievement
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SomnaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireOwnerUid(requestedUserId: String): String {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing cloud data.")
        require(requestedUserId.isNotBlank() && requestedUserId == currentUid) {
            "Access denied: user mismatch."
        }
        return currentUid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid"
        emitAll(
            userDoc(ownerUid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, ownerUid)
                    throw error
                }
        )
    }

    fun observeGymWorkouts(userId: String): Flow<List<GymWorkoutLog>> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid/gym_workouts"
        emitAll(
            userDoc(ownerUid).collection("gym_workouts")
                .orderBy("completedAtMs", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GymWorkoutLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, ownerUid)
                    throw error
                }
        )
    }

    fun observeSleepSessions(userId: String): Flow<List<SleepSession>> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid/sleep_sessions"
        emitAll(
            userDoc(ownerUid).collection("sleep_sessions")
                .orderBy("estimatedRestStartMs", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SleepSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, ownerUid)
                    throw error
                }
        )
    }

    fun observeRecoveryRecords(userId: String): Flow<List<RecoveryRecord>> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid/recovery_records"
        emitAll(
            userDoc(ownerUid).collection("recovery_records")
                .orderBy("measurementDateKey", Query.Direction.DESCENDING)
                .limit(90)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RecoveryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, ownerUid)
                    throw error
                }
        )
    }

    fun observeMotivationHistory(userId: String): Flow<List<MotivationHistoryEntry>> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid/motivation_history"
        emitAll(
            userDoc(ownerUid).collection("motivation_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MotivationHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, ownerUid)
                    throw error
                }
        )
    }

    fun observeAchievements(userId: String): Flow<List<SleepAchievement>> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid/sleep_achievements"
        emitAll(
            userDoc(ownerUid).collection("sleep_achievements")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SleepAchievement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, ownerUid)
                    throw error
                }
        )
    }

    fun observeConnectedDevices(userId: String): Flow<List<ConnectedDevice>> = flow {
        val ownerUid = requireOwnerUid(userId)
        val path = "users/$ownerUid/connected_devices"
        emitAll(
            userDoc(ownerUid).collection("connected_devices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ConnectedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, ownerUid)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, userId: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun getOrCreateProfile(
        displayName: String,
        email: String?
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val initial = UserProfile(
                userId = uid,
                displayName = displayName.trim().ifBlank { "Sleeper" }.take(80),
                email = email?.trim()?.take(120)
            )
            docRef.set(initial.toCreateMap()).await()
            val fresh = docRef.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: initial
            Result.success(fresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(updates: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val filtered = updates.filterKeys { it in ALLOWED_PROFILE_UPDATE_KEYS }
            if (filtered.isEmpty()) return Result.success(Unit)
            val payload = filtered.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSleepSession(sessionId: String, session: SleepSession): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(sessionId)
            ?: return Result.failure(IllegalArgumentException("Invalid session identifier"))
        val path = "users/$uid/sleep_sessions/$safeId"
        return try {
            val docRef = userDoc(uid).collection("sleep_sessions").document(safeId)
            val existingSnap = docRef.get().await()
            val scopedSession = session.copy(userId = uid)
            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "sessionDateKey" to scopedSession.sessionDateKey,
                    "lastActivityAtMs" to scopedSession.lastActivityAtMs.coerceAtLeast(0L),
                    "estimatedRestStartMs" to scopedSession.estimatedRestStartMs.coerceAtLeast(0L),
                    "totalRestMinutes" to scopedSession.totalRestMinutes.coerceIn(0L, 1440L),
                    "sleepScore" to scopedSession.sleepScore.coerceIn(0L, 100L),
                    "sleepConsistencyScore" to scopedSession.sleepConsistencyScore.coerceIn(0L, 100L),
                    "detectionSource" to DetectionSource.fromRaw(scopedSession.detectionSource).name,
                    "confidenceLevel" to ConfidenceLevel.fromRaw(scopedSession.confidenceLevel).name,
                    "sessionStatus" to SessionStatus.fromRaw(scopedSession.sessionStatus).name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                scopedSession.screenOffAtMs?.let { updatePayload["screenOffAtMs"] = it }
                scopedSession.confirmedRestStartMs?.let { updatePayload["confirmedRestStartMs"] = it }
                scopedSession.estimatedWakeMs?.let { updatePayload["estimatedWakeMs"] = it }
                scopedSession.confirmedWakeMs?.let { updatePayload["confirmedWakeMs"] = it }
                scopedSession.actualSleepMinutes?.let { updatePayload["actualSleepMinutes"] = it.coerceIn(0L, 1440L) }
                scopedSession.sleepEfficiencyPercent?.let { updatePayload["sleepEfficiencyPercent"] = it.coerceIn(0L, 100L) }
                scopedSession.deepMinutes?.let { updatePayload["deepMinutes"] = it.coerceIn(0L, 720L) }
                scopedSession.remMinutes?.let { updatePayload["remMinutes"] = it.coerceIn(0L, 720L) }
                scopedSession.lightMinutes?.let { updatePayload["lightMinutes"] = it.coerceIn(0L, 720L) }
                scopedSession.awakeMinutes?.let { updatePayload["awakeMinutes"] = it.coerceIn(0L, 720L) }
                scopedSession.healthConnectRecordId?.let { updatePayload["healthConnectRecordId"] = it.take(128) }
                scopedSession.notes?.let { updatePayload["notes"] = it.take(500) }
                docRef.update(updatePayload).await()
            } else {
                docRef.set(scopedSession.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSleepSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(sessionId)
            ?: return Result.failure(IllegalArgumentException("Invalid session identifier"))
        val path = "users/$uid/sleep_sessions/$safeId"
        return try {
            userDoc(uid).collection("sleep_sessions").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRecoveryRecord(recordId: String, record: RecoveryRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(recordId)
            ?: return Result.failure(IllegalArgumentException("Invalid recovery record identifier"))
        val path = "users/$uid/recovery_records/$safeId"
        return try {
            val docRef = userDoc(uid).collection("recovery_records").document(safeId)
            val existing = docRef.get().await()
            val scoped = record.copy(userId = uid)
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "recoveryStatus" to RecoveryStatus.fromRaw(scoped.recoveryStatus).name,
                    "calculationVersion" to scoped.calculationVersion.take(20),
                    "recommendationText" to scoped.recommendationText.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                scoped.sleepSessionId?.let { updateMap["sleepSessionId"] = it.take(128) }
                    ?: run { updateMap["sleepSessionId"] = FieldValue.delete() }
                scoped.recoveryScore?.let { updateMap["recoveryScore"] = it.coerceIn(0L, 100L) }
                    ?: run { updateMap["recoveryScore"] = FieldValue.delete() }
                scoped.restingHeartRateBpm?.let { updateMap["restingHeartRateBpm"] = it.coerceIn(30.0, 180.0) }
                scoped.hrvRmssdMs?.let { updateMap["hrvRmssdMs"] = it.coerceIn(5.0, 300.0) }
                scoped.respiratoryRateBrpm?.let { updateMap["respiratoryRateBrpm"] = it.coerceIn(5.0, 60.0) }
                scoped.stepsCount?.let { updateMap["stepsCount"] = it.coerceIn(0L, 200000L) }
                docRef.update(updateMap).await()
            } else {
                docRef.set(scoped.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecoveryRecord(recordId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(recordId)
            ?: return Result.failure(IllegalArgumentException("Invalid recovery record identifier"))
        val path = "users/$uid/recovery_records/$safeId"
        return try {
            userDoc(uid).collection("recovery_records").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMotivationEntry(entryId: String, entry: MotivationHistoryEntry): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(entryId)
            ?: return Result.failure(IllegalArgumentException("Invalid entry identifier"))
        val path = "users/$uid/motivation_history/$safeId"
        return try {
            val docRef = userDoc(uid).collection("motivation_history").document(safeId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(entry.copy(userId = uid).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockAchievement(achievementId: String, achievement: SleepAchievement): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(achievementId)
            ?: return Result.failure(IllegalArgumentException("Invalid achievement identifier"))
        val path = "users/$uid/sleep_achievements/$safeId"
        return try {
            val docRef = userDoc(uid).collection("sleep_achievements").document(safeId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(achievement.copy(userId = uid).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertConnectedDevice(deviceId: String, device: ConnectedDevice): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(deviceId)
            ?: return Result.failure(IllegalArgumentException("Invalid device identifier"))
        val path = "users/$uid/connected_devices/$safeId"
        return try {
            val docRef = userDoc(uid).collection("connected_devices").document(safeId)
            val existing = docRef.get().await()
            val scoped = device.copy(userId = uid)
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "deviceName" to scoped.deviceName.take(100),
                    "syncStatus" to DeviceSyncStatus.fromRaw(scoped.syncStatus).name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                scoped.lastSyncedAtMs?.let { updateMap["lastSyncedAtMs"] = it }
                docRef.update(updateMap).await()
            } else {
                docRef.set(scoped.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeConnectedDevice(deviceId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(deviceId)
            ?: return Result.failure(IllegalArgumentException("Invalid device identifier"))
        val path = "users/$uid/connected_devices/$safeId"
        return try {
            userDoc(uid).collection("connected_devices").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun getRecentSleepSessionsOnce(userId: String): List<SleepSession> {
        if (userId.isBlank() || auth.currentUser?.uid != userId) return emptyList()
        return try {
            userDoc(userId).collection("sleep_sessions")
                .orderBy("estimatedRestStartMs", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
                .toObjects(SleepSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$userId/sleep_sessions")
            emptyList()
        }
    }

    suspend fun getRecentRecoveryRecordsOnce(userId: String): List<RecoveryRecord> {
        if (userId.isBlank() || auth.currentUser?.uid != userId) return emptyList()
        return try {
            userDoc(userId).collection("recovery_records")
                .orderBy("measurementDateKey", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
                .toObjects(RecoveryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$userId/recovery_records")
            emptyList()
        }
    }

    suspend fun getRecentMotivationIdsOnce(userId: String): List<String> {
        if (userId.isBlank() || auth.currentUser?.uid != userId) return emptyList()
        return try {
            userDoc(userId).collection("motivation_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()
                .documents
                .mapNotNull { it.getString("messageId") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$userId/motivation_history")
            emptyList()
        }
    }

    suspend fun saveGymWorkout(workoutId: String, log: GymWorkoutLog): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(workoutId)
            ?: return Result.failure(IllegalArgumentException("Invalid workout identifier"))
        val path = "users/$uid/gym_workouts/$safeId"
        return try {
            val docRef = userDoc(uid).collection("gym_workouts").document(safeId)
            val existing = docRef.get().await()
            val scoped = log.copy(userId = uid)
            if (existing.exists()) {
                val safeNames = scoped.workoutNames.mapNotNull { it.trim().take(80).takeIf(String::isNotBlank) }.take(8)
                    .ifEmpty { listOf("Gym Workout") }
                val safeExercises = scoped.exercisesCompleted.mapNotNull { it.trim().take(120).takeIf(String::isNotBlank) }.take(50)
                    .ifEmpty { listOf("Completed session") }
                docRef.update(
                    mapOf(
                        "workoutNames" to safeNames,
                        "exercisesCompleted" to safeExercises,
                        "totalExercisesPlanned" to scoped.totalExercisesPlanned.coerceIn(1L, 50L),
                        "durationMinutes" to scoped.durationMinutes.coerceIn(5L, 360L),
                        "waterIntakeLiters" to scoped.waterIntakeLiters.coerceIn(0.0, 12.0),
                        "waterTargetLiters" to scoped.waterTargetLiters.coerceIn(1.5, 10.0),
                        "recoveryChecklistDone" to scoped.recoveryChecklistDone.coerceIn(0L, 10L),
                        "motivationMessage" to scoped.motivationMessage.trim().take(500).ifBlank { "Great workout completed!" },
                        "completedAtMs" to scoped.completedAtMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(scoped.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGymWorkout(workoutId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = sanitizeAndValidateDocId(workoutId)
            ?: return Result.failure(IllegalArgumentException("Invalid workout identifier"))
        val path = "users/$uid/gym_workouts/$safeId"
        return try {
            userDoc(uid).collection("gym_workouts").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val subcollections = listOf(
                "sleep_sessions",
                "recovery_records",
                "motivation_history",
                "sleep_achievements",
                "connected_devices",
                "gym_workouts"
            )
            for (sub in subcollections) {
                val docs = userDoc(uid).collection(sub).get().await()
                for (doc in docs.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val SAFE_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        private val ALLOWED_PROFILE_UPDATE_KEYS = setOf(
            "displayName",
            "email",
            "age",
            "preferredBedtimeMinutes",
            "preferredWakeMinutes",
            "sleepGoalMinutes",
            "activityLevel",
            "nightWindowStartMinutes",
            "nightWindowEndMinutes",
            "morningReportNotifEnabled",
            "bedtimeReminderEnabled",
            "healthConnectEnabled",
            "usageAccessEnabled",
            "onboardingCompleted",
            "baselineRestingHr",
            "baselineHrvMs",
            "streakCount",
            "personalBestSleepMinutes"
        )

        fun sanitizeAndValidateDocId(rawId: String): String? {
            val trimmed = rawId.trim()
            if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains('/') || trimmed.contains('\\')) {
                return null
            }
            val normalized = trimmed.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            return normalized.takeIf { SAFE_DOC_ID_REGEX.matches(it) }
        }
    }
}
