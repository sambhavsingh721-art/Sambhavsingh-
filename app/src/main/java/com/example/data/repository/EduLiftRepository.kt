package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.ai.AiRepository
import com.example.data.db.SeedData
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ClassChatMessageEntity
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.FirestoreAttempt
import com.example.data.model.FirestoreClassMessage
import com.example.data.model.FirestoreClassState
import com.example.data.model.FirestoreLiveClass
import com.example.data.model.FirestoreManagedUser
import com.example.data.model.FirestoreNotePref
import com.example.data.model.FirestoreQuestion
import com.example.data.model.FirestoreStudyMaterial
import com.example.data.model.FirestoreTestResult
import com.example.data.model.FirestoreUserProfile
import com.example.data.model.FirestoreVideoLecture
import com.example.data.model.FirestoreVideoProgress
import com.example.data.model.LiveClassEntity
import com.example.data.model.ManagedUserEntity
import com.example.data.model.QuestionEntity
import com.example.data.model.SamplePaperEntity
import com.example.data.model.StudyNoteEntity
import com.example.data.model.UserRole
import com.example.data.model.VideoLectureEntity
import com.example.data.prefs.PreferencesManager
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

private const val ADMIN_EMAIL = "Bheeshmsingh.06@gmail.com"
private const val MAX_BATCH_OPS = 450

data class FirestorePage<T>(
    val items: List<T>,
    val lastSnapshot: DocumentSnapshot?,
    val hasMore: Boolean
)

object QueryLimits {
    const val QUESTIONS_PAGE_SIZE = 40L
    const val MATERIALS_LIMIT = 40L
    const val VIDEOS_LIMIT = 30L
    const val CLASSES_LIMIT = 25L
    const val MESSAGES_LIMIT = 80L
    const val TEST_RESULTS_LIMIT = 30L
    const val MANAGED_USERS_LIMIT = 50L
    const val USER_MAP_LIMIT = 300L
}

class EduLiftRepository(
    private val db: FirebaseFirestore,
    val prefs: PreferencesManager,
    val aiRepository: AiRepository
) {
    constructor(
        context: Context,
        prefs: PreferencesManager,
        aiRepository: AiRepository
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        prefs = prefs,
        aiRepository = aiRepository
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun <T> Flow<T>.guardFirestoreErrors(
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

    // --- User Profile ---
    suspend fun ensureUserProfileExists(uid: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val isAdminUser = user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Student"),
                    "email" to (user.email?.takeIf { it.isNotBlank() } ?: "student@edulift.app"),
                    "photoUrl" to user.photoUrl?.toString(),
                    "gradeClass" to 10,
                    "board" to "CBSE",
                    "subjects" to listOf("Mathematics", "Physics", "Chemistry", "Biology"),
                    "dailyGoalMinutes" to 120,
                    "studiedMinutesToday" to 0,
                    "totalStudyHours" to 0.0,
                    "streakDays" to 1,
                    "completedChapters" to 0,
                    "totalChapters" to 45,
                    "xpPoints" to 0,
                    "weeklyChallengeDone" to 0,
                    "weeklyChallengeTarget" to 5,
                    "weeklyRewardClaimed" to false,
                    "role" to if (isAdminUser) UserRole.ADMIN.name else UserRole.STUDENT.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(uid: String): Flow<FirestoreUserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val sanitized = fields.filterValues { it != null }.toMutableMap()
            sanitized["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementXpAndMinutes(xpDelta: Int, studyMinutesDelta: Int): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (xpDelta != 0) updates["xpPoints"] = FieldValue.increment(xpDelta.toLong())
            if (studyMinutesDelta > 0) {
                updates["studiedMinutesToday"] = FieldValue.increment(studyMinutesDelta.toLong())
                updates["totalStudyHours"] = FieldValue.increment(studyMinutesDelta / 60.0)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimWeeklyReward(xpBonus: Int = 250): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "weeklyRewardClaimed" to true,
                    "xpPoints" to FieldValue.increment(xpBonus.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Real-Time Catalog & User Subcollections (Bounded & Paginated) ---
    fun observeQuestionsPage(
        uid: String,
        pageSize: Long = QueryLimits.QUESTIONS_PAGE_SIZE
    ): Flow<FirestorePage<FirestoreQuestion>> = flow {
        if (uid.isBlank()) return@flow
        val path = "questions"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize)
                .snapshots()
                .map { snap ->
                    val items = snap.toObjects(FirestoreQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    FirestorePage(
                        items = items,
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.documents.size.toLong() >= pageSize
                    )
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun fetchMoreQuestions(
        afterSnapshot: DocumentSnapshot,
        pageSize: Long = QueryLimits.QUESTIONS_PAGE_SIZE
    ): Result<FirestorePage<FirestoreQuestion>> {
        val path = "questions"
        return try {
            requireUserId()
            val snap = db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(afterSnapshot)
                .limit(pageSize)
                .get()
                .await()
            val items = snap.toObjects(FirestoreQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(
                FirestorePage(
                    items = items,
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.documents.size.toLong() >= pageSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeBookmarks(uid: String): Flow<Set<String>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .limit(QueryLimits.USER_MAP_LIMIT)
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAttempts(uid: String): Flow<Map<String, FirestoreAttempt>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/attempts"
        emitAll(
            db.collection("users").document(uid).collection("attempts")
                .limit(QueryLimits.USER_MAP_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { doc.id to it }
                    }.toMap()
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudyMaterialsByKind(
        uid: String,
        materialKind: String
    ): Flow<List<FirestoreStudyMaterial>> = flow {
        if (uid.isBlank()) return@flow
        val path = "studyMaterials"
        emitAll(
            db.collection(path)
                .whereEqualTo("materialKind", materialKind)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(QueryLimits.MATERIALS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreStudyMaterial::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotePrefs(uid: String): Flow<Map<String, FirestoreNotePref>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/notePrefs"
        emitAll(
            db.collection("users").document(uid).collection("notePrefs")
                .limit(QueryLimits.USER_MAP_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreNotePref::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { doc.id to it }
                    }.toMap()
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeVideoLectures(uid: String): Flow<List<FirestoreVideoLecture>> = flow {
        if (uid.isBlank()) return@flow
        val path = "videoLectures"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(QueryLimits.VIDEOS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreVideoLecture::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeVideoProgress(uid: String): Flow<Map<String, FirestoreVideoProgress>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/videoProgress"
        emitAll(
            db.collection("users").document(uid).collection("videoProgress")
                .limit(QueryLimits.USER_MAP_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreVideoProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { doc.id to it }
                    }.toMap()
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTestResults(uid: String): Flow<List<FirestoreTestResult>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/testResults"
        emitAll(
            db.collection("users").document(uid).collection("testResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(QueryLimits.TEST_RESULTS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreTestResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeLiveClasses(uid: String): Flow<List<FirestoreLiveClass>> = flow {
        if (uid.isBlank()) return@flow
        val path = "liveClasses"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(QueryLimits.CLASSES_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreLiveClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeClassStates(uid: String): Flow<Map<String, FirestoreClassState>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/classState"
        emitAll(
            db.collection("users").document(uid).collection("classState")
                .limit(QueryLimits.USER_MAP_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(FirestoreClassState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { doc.id to it }
                    }.toMap()
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeClassMessages(uid: String, classDocId: String): Flow<List<FirestoreClassMessage>> = flow {
        if (uid.isBlank() || classDocId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "liveClasses/$classDocId/messages"
        emitAll(
            db.collection("liveClasses").document(classDocId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(QueryLimits.MESSAGES_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreClassMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeManagedUsers(uid: String): Flow<List<FirestoreManagedUser>> = flow {
        if (uid.isBlank()) return@flow
        val path = "managedUsers"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(QueryLimits.MANAGED_USERS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreManagedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Student Mutations (Strictly Scoped to Own UID) ---
    suspend fun setBookmark(questionDocId: String, bookmarked: Boolean): Result<Unit> {
        var path = "users/unauthenticated/bookmarks/$questionDocId"
        return try {
            val uid = requireUserId()
            require(questionDocId.isNotBlank())
            path = "users/$uid/bookmarks/$questionDocId"
            val ref = db.collection("users").document(uid).collection("bookmarks").document(questionDocId)
            if (bookmarked) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "questionId" to questionDocId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAttempt(
        questionDocId: String,
        attemptedCount: Int,
        correctCount: Int,
        lastWrong: Boolean,
        awardXpDelta: Int = 0,
        studyMinutesDelta: Int = 0
    ): Result<Unit> {
        var path = "users/unauthenticated/attempts/$questionDocId"
        return try {
            val uid = requireUserId()
            require(questionDocId.isNotBlank())
            path = "users/$uid/attempts/$questionDocId"
            val safeAttempted = attemptedCount.coerceIn(0, 10000)
            val safeCorrect = correctCount.coerceIn(0, safeAttempted)
            val ref = db.collection("users").document(uid).collection("attempts").document(questionDocId)
            val payload = mapOf(
                "userId" to uid,
                "questionId" to questionDocId,
                "attemptedCount" to safeAttempted,
                "correctCount" to safeCorrect,
                "lastWrong" to lastWrong,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Single write with zero preceding .get() read; batches optional XP increment atomically
            if (awardXpDelta > 0 || studyMinutesDelta > 0) {
                val userRef = db.collection("users").document(uid)
                val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (awardXpDelta > 0) userUpdates["xpPoints"] = FieldValue.increment(awardXpDelta.toLong())
                if (studyMinutesDelta > 0) {
                    userUpdates["studiedMinutesToday"] = FieldValue.increment(studyMinutesDelta.toLong())
                    userUpdates["totalStudyHours"] = FieldValue.increment(studyMinutesDelta / 60.0)
                }
                db.runBatch { batch ->
                    batch.set(ref, payload)
                    batch.update(userRef, userUpdates)
                }.await()
            } else {
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTestResult(
        attempt: ExamAttemptEntity,
        xpDelta: Int = 0,
        studyMinutesDelta: Int = 0
    ): Result<Unit> {
        var path = "users/unauthenticated/testResults"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("testResults").document()
            path = ref.path
            val safeTotal = attempt.totalQuestions.coerceIn(1, 300)
            val safeAttempted = attempt.attempted.coerceIn(0, safeTotal)
            val safeCorrect = attempt.correct.coerceIn(0, safeAttempted)
            val safeWrong = attempt.wrong.coerceIn(0, safeAttempted - safeCorrect)
            val safePercent = ((safeCorrect.toFloat() / safeTotal) * 100).toInt().coerceIn(0, 100)
            val resultPayload = mapOf(
                "userId" to uid,
                "paperTitle" to attempt.paperTitle.trim().ifBlank { "Mock Test" }.take(160),
                "subject" to attempt.subject.trim().ifBlank { "Mixed" }.take(60),
                "totalQuestions" to safeTotal,
                "attempted" to safeAttempted,
                "correct" to safeCorrect,
                "wrong" to safeWrong,
                "markedForReview" to attempt.markedForReview.coerceIn(0, safeTotal),
                "scorePercent" to safePercent,
                "timeTakenSeconds" to attempt.timeTakenSeconds.coerceIn(0, 21600),
                "mode" to attempt.mode.trim().ifBlank { "Smart Timer" }.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (xpDelta > 0 || studyMinutesDelta > 0) {
                val userRef = db.collection("users").document(uid)
                val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (xpDelta > 0) userUpdates["xpPoints"] = FieldValue.increment(xpDelta.toLong())
                if (studyMinutesDelta > 0) {
                    userUpdates["studiedMinutesToday"] = FieldValue.increment(studyMinutesDelta.toLong())
                    userUpdates["totalStudyHours"] = FieldValue.increment(studyMinutesDelta / 60.0)
                }
                db.runBatch { batch ->
                    batch.set(ref, resultPayload)
                    batch.update(userRef, userUpdates)
                }.await()
            } else {
                ref.set(resultPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVideoProgress(lectureDocId: String, progressPercent: Int, notesDownloaded: Boolean): Result<Unit> {
        var path = "users/unauthenticated/videoProgress/$lectureDocId"
        return try {
            val uid = requireUserId()
            require(lectureDocId.isNotBlank())
            path = "users/$uid/videoProgress/$lectureDocId"
            val ref = db.collection("users").document(uid).collection("videoProgress").document(lectureDocId)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "lectureId" to lectureDocId,
                    "progressPercent" to progressPercent.coerceIn(0, 100),
                    "notesDownloaded" to notesDownloaded,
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

    suspend fun saveNotePref(noteDocId: String, bookmarked: Boolean, downloaded: Boolean): Result<Unit> {
        var path = "users/unauthenticated/notePrefs/$noteDocId"
        return try {
            val uid = requireUserId()
            require(noteDocId.isNotBlank())
            path = "users/$uid/notePrefs/$noteDocId"
            val ref = db.collection("users").document(uid).collection("notePrefs").document(noteDocId)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "noteId" to noteDocId,
                    "bookmarked" to bookmarked,
                    "downloaded" to downloaded,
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

    suspend fun saveClassState(
        classDocId: String,
        attended: Boolean,
        reminderSet: Boolean,
        notesDownloaded: Boolean,
        incrementAttendee: Boolean = false,
        xpDelta: Int = 0,
        studyMinutesDelta: Int = 0
    ): Result<Unit> {
        var path = "users/unauthenticated/classState/$classDocId"
        return try {
            val uid = requireUserId()
            require(classDocId.isNotBlank())
            path = "users/$uid/classState/$classDocId"
            val stateRef = db.collection("users").document(uid).collection("classState").document(classDocId)
            val statePayload = mapOf(
                "userId" to uid,
                "classId" to classDocId,
                "attended" to attended,
                "reminderSet" to reminderSet,
                "notesDownloaded" to notesDownloaded,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementAttendee || xpDelta > 0 || studyMinutesDelta > 0) {
                db.runBatch { batch ->
                    batch.set(stateRef, statePayload)
                    if (incrementAttendee) {
                        val classRef = db.collection("liveClasses").document(classDocId)
                        batch.update(
                            classRef,
                            mapOf(
                                "attendees" to FieldValue.increment(1),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (xpDelta > 0 || studyMinutesDelta > 0) {
                        val userRef = db.collection("users").document(uid)
                        val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                        if (xpDelta > 0) userUpdates["xpPoints"] = FieldValue.increment(xpDelta.toLong())
                        if (studyMinutesDelta > 0) {
                            userUpdates["studiedMinutesToday"] = FieldValue.increment(studyMinutesDelta.toLong())
                            userUpdates["totalStudyHours"] = FieldValue.increment(studyMinutesDelta / 60.0)
                        }
                        batch.update(userRef, userUpdates)
                    }
                }.await()
            } else {
                stateRef.set(statePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun postClassMessage(classDocId: String, senderName: String, senderRole: String, text: String, isDoubt: Boolean): Result<Unit> {
        var path = "liveClasses/$classDocId/messages"
        return try {
            val uid = requireUserId()
            require(classDocId.isNotBlank() && text.isNotBlank())
            val ref = db.collection("liveClasses").document(classDocId).collection("messages").document()
            path = ref.path
            ref.set(
                mapOf(
                    "classId" to classDocId,
                    "userId" to uid,
                    "senderName" to senderName.take(100),
                    "senderRole" to senderRole.take(20),
                    "message" to text.trim().take(1000),
                    "doubt" to isDoubt,
                    "answered" to false,
                    "answerText" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin & Teacher Operations (Protected by Firestore RBAC Rules) ---
    suspend fun addQuestion(q: QuestionEntity): Result<Unit> {
        var path = "questions"
        return try {
            val uid = requireUserId()
            val ref = db.collection("questions").document()
            path = ref.path
            ref.set(
                mapOf(
                    "prompt" to q.prompt.trim().take(2000),
                    "questionType" to q.questionType,
                    "subject" to q.subject.trim().take(60),
                    "chapter" to q.chapter.trim().take(120),
                    "gradeClass" to q.gradeClass.coerceIn(6, 12),
                    "board" to q.board.trim().take(40),
                    "difficulty" to q.difficulty,
                    "optionsCsv" to q.optionsCsv.take(1000),
                    "correctAnswer" to q.correctAnswer.trim().take(1000),
                    "explanation" to q.explanation.trim().take(3000),
                    "hint" to q.hint.trim().take(600),
                    "marks" to q.marks.coerceIn(1, 20),
                    "yearTag" to q.yearTag.take(20),
                    "pyq" to q.isPyq,
                    "repeated" to q.isRepeated,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(docId: String): Result<Unit> {
        val path = "questions/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            db.collection("questions").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addSamplePaper(p: SamplePaperEntity): Result<Unit> {
        var path = "studyMaterials"
        return try {
            val uid = requireUserId()
            val ref = db.collection("studyMaterials").document()
            path = ref.path
            ref.set(
                mapOf(
                    "materialKind" to "PAPER",
                    "title" to p.title.trim().take(200),
                    "subject" to p.subject.trim().take(60),
                    "chapter" to "",
                    "gradeClass" to p.gradeClass.coerceIn(6, 12),
                    "board" to p.board.trim().take(40),
                    "year" to p.year.coerceIn(2000, 2035),
                    "durationMinutes" to p.durationMinutes.coerceIn(5, 360),
                    "totalMarks" to p.totalMarks.coerceIn(5, 300),
                    "patternLabel" to p.patternLabel.take(120),
                    "markingScheme" to p.markingScheme.take(1000),
                    "answerKeySummary" to p.answerKeySummary.take(1500),
                    "pyqPaper" to p.isPyqPaper,
                    "storageUrl" to p.storageUrl,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudyNote(n: StudyNoteEntity): Result<Unit> {
        var path = "studyMaterials"
        return try {
            val uid = requireUserId()
            val ref = db.collection("studyMaterials").document()
            path = ref.path
            ref.set(
                mapOf(
                    "materialKind" to "NOTE",
                    "title" to n.title.trim().take(200),
                    "subject" to n.subject.trim().take(60),
                    "chapter" to n.chapter.trim().take(120),
                    "gradeClass" to n.gradeClass.coerceIn(6, 12),
                    "board" to "CBSE",
                    "noteType" to n.noteType,
                    "summary" to n.summary.take(600),
                    "contentBody" to n.contentBody.take(8000),
                    "storageUrl" to n.storageUrl,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addLiveClass(c: LiveClassEntity): Result<Unit> {
        var path = "liveClasses"
        return try {
            val uid = requireUserId()
            val ref = db.collection("liveClasses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to c.title.trim().take(200),
                    "teacherName" to c.teacherName.trim().take(100),
                    "subject" to c.subject.trim().take(60),
                    "chapter" to c.chapter.trim().take(120),
                    "gradeClass" to c.gradeClass.coerceIn(6, 12),
                    "scheduleTime" to c.scheduleTime.trim().take(80),
                    "status" to c.status,
                    "attendees" to c.attendees.coerceAtLeast(0),
                    "notesSummary" to c.notesSummary.take(1000),
                    "meetingLink" to c.meetingLink,
                    "recordingLink" to c.recordingLink,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun answerClassDoubt(classDocId: String, messageDocId: String, answerText: String): Result<Unit> {
        val path = "liveClasses/$classDocId/messages/$messageDocId"
        return try {
            requireUserId()
            require(classDocId.isNotBlank() && messageDocId.isNotBlank())
            db.collection("liveClasses").document(classDocId)
                .collection("messages").document(messageDocId)
                .update(
                    mapOf(
                        "answered" to true,
                        "answerText" to answerText.trim().take(2000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addManagedUser(u: ManagedUserEntity): Result<Unit> {
        var path = "managedUsers"
        return try {
            val uid = requireUserId()
            val ref = db.collection("managedUsers").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to u.name.trim().take(100),
                    "role" to u.role,
                    "gradeOrDept" to u.gradeOrDept.trim().take(60),
                    "board" to u.board.trim().take(40),
                    "accuracyPercent" to u.accuracyPercent.coerceIn(0, 100),
                    "xpPoints" to u.xpPoints.coerceAtLeast(0),
                    "status" to u.status.take(30),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteManagedUser(docId: String): Result<Unit> {
        val path = "managedUsers/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            db.collection("managedUsers").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialCatalogToFirestore(): Result<Int> {
        return try {
            val uid = requireUserId()
            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            SeedData.questions.forEach { q ->
                ops += db.collection("questions").document() to mapOf(
                    "prompt" to q.prompt.trim().take(2000),
                    "questionType" to q.questionType,
                    "subject" to q.subject.trim().take(60),
                    "chapter" to q.chapter.trim().take(120),
                    "gradeClass" to q.gradeClass.coerceIn(6, 12),
                    "board" to q.board.trim().take(40),
                    "difficulty" to q.difficulty,
                    "optionsCsv" to q.optionsCsv.take(1000),
                    "correctAnswer" to q.correctAnswer.trim().take(1000),
                    "explanation" to q.explanation.trim().take(3000),
                    "hint" to q.hint.trim().take(600),
                    "marks" to q.marks.coerceIn(1, 20),
                    "yearTag" to q.yearTag.take(20),
                    "pyq" to q.isPyq,
                    "repeated" to q.isRepeated,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            SeedData.samplePapers.forEach { p ->
                ops += db.collection("studyMaterials").document() to mapOf(
                    "materialKind" to "PAPER",
                    "title" to p.title.trim().take(200),
                    "subject" to p.subject.trim().take(60),
                    "chapter" to "",
                    "gradeClass" to p.gradeClass.coerceIn(6, 12),
                    "board" to p.board.trim().take(40),
                    "year" to p.year.coerceIn(2000, 2035),
                    "durationMinutes" to p.durationMinutes.coerceIn(5, 360),
                    "totalMarks" to p.totalMarks.coerceIn(5, 300),
                    "patternLabel" to p.patternLabel.take(120),
                    "markingScheme" to p.markingScheme.take(1000),
                    "answerKeySummary" to p.answerKeySummary.take(1500),
                    "pyqPaper" to p.isPyqPaper,
                    "storageUrl" to p.storageUrl,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
            }
            SeedData.studyNotes.forEach { n ->
                ops += db.collection("studyMaterials").document() to mapOf(
                    "materialKind" to "NOTE",
                    "title" to n.title.trim().take(200),
                    "subject" to n.subject.trim().take(60),
                    "chapter" to n.chapter.trim().take(120),
                    "gradeClass" to n.gradeClass.coerceIn(6, 12),
                    "board" to "CBSE",
                    "noteType" to n.noteType,
                    "summary" to n.summary.take(600),
                    "contentBody" to n.contentBody.take(8000),
                    "storageUrl" to n.storageUrl,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
            }
            SeedData.liveClasses.forEach { c ->
                ops += db.collection("liveClasses").document() to mapOf(
                    "title" to c.title.trim().take(200),
                    "teacherName" to c.teacherName.trim().take(100),
                    "subject" to c.subject.trim().take(60),
                    "chapter" to c.chapter.trim().take(120),
                    "gradeClass" to c.gradeClass.coerceIn(6, 12),
                    "scheduleTime" to c.scheduleTime.trim().take(80),
                    "status" to c.status,
                    "attendees" to c.attendees.coerceAtLeast(0),
                    "notesSummary" to c.notesSummary.take(1000),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            SeedData.videoLectures.forEach { v ->
                ops += db.collection("videoLectures").document() to mapOf(
                    "title" to v.title.trim().take(200),
                    "subject" to v.subject.trim().take(60),
                    "chapter" to v.chapter.trim().take(120),
                    "gradeClass" to v.gradeClass.coerceIn(6, 12),
                    "durationLabel" to v.durationLabel.take(24),
                    "shortRevision" to v.isShortRevision,
                    "teacherName" to v.teacherName.trim().take(100),
                    "keyTakeaways" to v.keyTakeaways.take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            // Commit in chunked atomic batches (well under Firestore's 500-op batch ceiling)
            ops.chunked(MAX_BATCH_OPS).forEach { chunk ->
                db.runBatch { batch ->
                    chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                }.await()
            }
            Result.success(ops.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }
}
