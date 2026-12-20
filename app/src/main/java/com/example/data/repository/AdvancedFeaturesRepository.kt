package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.engine.StudyPlannerEngine
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FirestoreCareerProfile
import com.example.data.model.FirestoreFocusSession
import com.example.data.model.FirestoreLeaderboardProfile
import com.example.data.model.FirestoreStudyPlan
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.StudyPlanUi
import com.google.firebase.Firebase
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdvancedFeaturesRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google.")
        }
        return uid
    }

    private fun <T> Flow<T>.guardErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- Focus Room ---
    fun observeFocusSessions(uid: String): Flow<List<FirestoreFocusSession>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/focusSessions"
        emitAll(
            db.collection("users").document(uid).collection("focusSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50L)
                .snapshots()
                .map { it.toObjects(FirestoreFocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun recordFocusSession(
        label: String,
        subject: String,
        durationMinutes: Int,
        sessionType: String,
        xpDelta: Int
    ): Result<Unit> {
        var path = "users/unauthenticated/focusSessions"
        return try {
            val uid = requireUserId()
            val safeDuration = durationMinutes.coerceIn(1, 240)
            val safeType = if (sessionType in listOf("POMODORO", "DEEP_WORK", "CUSTOM", "SHORT_BREAK", "LONG_BREAK")) sessionType else "POMODORO"
            val now = Date()
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
            val dayLabel = SimpleDateFormat("EEE", Locale.US).format(now)
            val ref = db.collection("users").document(uid).collection("focusSessions").document()
            val userRef = db.collection("users").document(uid)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "label" to label.trim().ifBlank { "Focused Study" }.take(120),
                "subject" to subject.trim().ifBlank { "General" }.take(60),
                "durationMinutes" to safeDuration,
                "sessionType" to safeType,
                "dateKey" to dateKey,
                "dayLabel" to dayLabel.take(10),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (safeType.endsWith("BREAK")) {
                ref.set(payload).await()
            } else {
                db.runBatch { batch ->
                    batch.set(ref, payload)
                    batch.update(
                        userRef,
                        mapOf(
                            "xpPoints" to FieldValue.increment(xpDelta.toLong()),
                            "studiedMinutesToday" to FieldValue.increment(safeDuration.toLong()),
                            "totalStudyHours" to FieldValue.increment(safeDuration / 60.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- AI Study Planner ---
    fun observeStudyPlan(uid: String): Flow<StudyPlanUi?> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/studyPlans/current"
        emitAll(
            db.collection("users").document(uid).collection("studyPlans").document("current")
                .snapshots()
                .map { snap ->
                    val dto = snap.toObject(FirestoreStudyPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@map null
                    StudyPlanUi(
                        gradeClass = dto.gradeClass,
                        subjects = dto.subjects,
                        examDateKey = dto.examDateKey,
                        daysRemaining = StudyPlannerEngine.calculateDaysRemaining(dto.examDateKey),
                        dailyHours = dto.dailyHours,
                        items = StudyPlannerEngine.deserializeItems(dto.itemsSerialized),
                        generatedByAi = dto.generatedByAi
                    )
                }
                .guardErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveStudyPlan(plan: StudyPlanUi): Result<Unit> {
        var path = "users/unauthenticated/studyPlans/current"
        return try {
            val uid = requireUserId()
            path = "users/$uid/studyPlans/current"
            val serialized = StudyPlannerEngine.serializeItems(plan.items)
            require(serialized.length <= 39000) { "Study plan too large to save." }
            db.collection("users").document(uid).collection("studyPlans").document("current")
                .set(
                    mapOf(
                        "userId" to uid,
                        "gradeClass" to plan.gradeClass.coerceIn(6, 12),
                        "subjects" to plan.subjects.take(12),
                        "examDateKey" to plan.examDateKey.ifBlank { StudyPlannerEngine.defaultExamDateKey() },
                        "dailyHours" to plan.dailyHours.coerceIn(0.5, 16.0),
                        "generatedByAi" to plan.generatedByAi,
                        "itemsSerialized" to serialized,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Career Navigator ---
    fun observeCareerProfile(uid: String): Flow<FirestoreCareerProfile?> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/careerProfile/summary"
        emitAll(
            db.collection("users").document(uid).collection("careerProfile").document("summary")
                .snapshots()
                .map { it.toObject(FirestoreCareerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun saveCareerProfile(profile: FirestoreCareerProfile): Result<Unit> {
        var path = "users/unauthenticated/careerProfile/summary"
        return try {
            val uid = requireUserId()
            path = "users/$uid/careerProfile/summary"
            db.collection("users").document(uid).collection("careerProfile").document("summary")
                .set(
                    mapOf(
                        "userId" to uid,
                        "recommendedStream" to profile.recommendedStream,
                        "pcmScore" to profile.pcmScore.coerceIn(0, 100),
                        "pcbScore" to profile.pcbScore.coerceIn(0, 100),
                        "commerceScore" to profile.commerceScore.coerceIn(0, 100),
                        "artsScore" to profile.artsScore.coerceIn(0, 100),
                        "savedCareerIds" to profile.savedCareerIds.distinct().take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- National Leaderboard (Privacy-Safe Public Projection) ---
    fun observeLeaderboardProfiles(uid: String, period: LeaderboardPeriod): Flow<List<FirestoreLeaderboardProfile>> = flow {
        if (uid.isBlank()) return@flow
        val path = "leaderboardProfiles"
        val sortField = when (period) {
            LeaderboardPeriod.DAILY -> "xpPoints"
            LeaderboardPeriod.WEEKLY -> "weeklyXp"
            LeaderboardPeriod.MONTHLY -> "monthlyXp"
        }
        emitAll(
            db.collection(path)
                .whereEqualTo("hidePublicProfile", false)
                .orderBy(sortField, Query.Direction.DESCENDING)
                .limit(50L)
                .snapshots()
                .map { it.toObjects(FirestoreLeaderboardProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun syncLeaderboardProfile(
        displayName: String,
        gradeLabel: String,
        xpPoints: Int,
        weeklyXp: Int,
        monthlyXp: Int,
        quizBestPercent: Int,
        streakDays: Int,
        badgeCount: Int,
        hidePublicProfile: Boolean
    ): Result<Unit> {
        var path = "leaderboardProfiles/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "leaderboardProfiles/$uid"
            val lbRef = db.collection("leaderboardProfiles").document(uid)
            val userRef = db.collection("users").document(uid)
            val lbPayload = mapOf(
                "userId" to uid,
                "displayName" to displayName.trim().ifBlank { "Student" }.take(100),
                "gradeLabel" to gradeLabel.trim().ifBlank { "Class 10 • CBSE" }.take(60),
                "xpPoints" to xpPoints.coerceIn(0, 10_000_000),
                "weeklyXp" to weeklyXp.coerceIn(0, 10_000_000),
                "monthlyXp" to monthlyXp.coerceIn(0, 10_000_000),
                "quizBestPercent" to quizBestPercent.coerceIn(0, 100),
                "streakDays" to streakDays.coerceIn(0, 10_000),
                "badgeCount" to badgeCount.coerceIn(0, 100),
                "hidePublicProfile" to hidePublicProfile,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(lbRef, lbPayload)
                batch.update(
                    userRef,
                    mapOf(
                        "hidePublicProfile" to hidePublicProfile,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
