package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FirestoreAnnouncement
import com.example.data.model.FirestoreCommunityPost
import com.example.data.model.FirestoreCommunityReply
import com.example.data.model.FirestoreCommunityReport
import com.example.data.model.FirestoreDailyQuizEntry
import com.example.data.model.FirestoreFounderProfile
import com.example.data.model.FounderProfileUi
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

object BrandQueryLimits {
    const val FOUNDERS_LIMIT = 5L
    const val ANNOUNCEMENTS_LIMIT = 20L
    const val COMMUNITY_PAGE_SIZE = 25L
    const val REPORTS_LIMIT = 30L
    const val DAILY_QUIZ_LEADERBOARD_LIMIT = 50L
}

class CommunityAndBrandRepository(
    context: Context
) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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

    // --- Founder Corner ---
    fun observeFounders(uid: String): Flow<List<FirestoreFounderProfile>> = flow {
        if (uid.isBlank()) return@flow
        val path = "founders"
        emitAll(
            db.collection(path)
                .orderBy("displayOrder", Query.Direction.ASCENDING)
                .limit(BrandQueryLimits.FOUNDERS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreFounderProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveFounderProfile(founder: FounderProfileUi): Result<Unit> {
        val path = "founders/${founder.id}"
        return try {
            val uid = requireUserId()
            require(founder.id.isNotBlank())
            val payload = mapOf(
                "name" to founder.name.trim().ifBlank { "Co-Founder" }.take(100),
                "designation" to founder.designation.trim().ifBlank { "Co-Founder" }.take(80),
                "instagramHandle" to founder.instagramHandle.trim().take(60),
                "instagramUrl" to founder.instagramUrl.trim().take(200),
                "bio" to founder.bio.trim().take(1000),
                "photoUrl" to founder.photoUrl?.takeIf { it.isNotBlank() }?.take(600),
                "displayOrder" to founder.displayOrder.coerceIn(0, 10),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("founders").document(founder.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Official Announcements ---
    fun observeAnnouncements(uid: String): Flow<List<FirestoreAnnouncement>> = flow {
        if (uid.isBlank()) return@flow
        val path = "announcements"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(BrandQueryLimits.ANNOUNCEMENTS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addAnnouncement(title: String, body: String, category: String, authorName: String): Result<Unit> {
        var path = "announcements"
        return try {
            val uid = requireUserId()
            val ref = db.collection("announcements").document()
            path = ref.path
            val safeCategory = if (category in listOf("ANNOUNCEMENT", "UPDATE", "FEATURE")) category else "ANNOUNCEMENT"
            ref.set(
                mapOf(
                    "title" to title.trim().take(160),
                    "body" to body.trim().take(2000),
                    "category" to safeCategory,
                    "authorName" to authorName.trim().ifBlank { "EduLift Verse" }.take(100),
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

    suspend fun deleteAnnouncement(docId: String): Result<Unit> {
        val path = "announcements/$docId"
        return try {
            requireUserId()
            require(docId.isNotBlank())
            db.collection("announcements").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Student Community (Paginated + Atomic Reports) ---
    fun observeCommunityPostsPage(
        uid: String,
        pageSize: Long = BrandQueryLimits.COMMUNITY_PAGE_SIZE
    ): Flow<FirestorePage<FirestoreCommunityPost>> = flow {
        if (uid.isBlank()) return@flow
        val path = "communityPosts"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize)
                .snapshots()
                .map { snap ->
                    FirestorePage(
                        items = snap.toObjects(FirestoreCommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.documents.size.toLong() >= pageSize
                    )
                }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun fetchMoreCommunityPosts(
        afterSnapshot: DocumentSnapshot,
        pageSize: Long = BrandQueryLimits.COMMUNITY_PAGE_SIZE
    ): Result<FirestorePage<FirestoreCommunityPost>> {
        val path = "communityPosts"
        return try {
            requireUserId()
            val snap = db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(afterSnapshot)
                .limit(pageSize)
                .get()
                .await()
            Result.success(
                FirestorePage(
                    items = snap.toObjects(FirestoreCommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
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

    suspend fun createCommunityPost(
        authorName: String,
        authorRole: String,
        category: String,
        subject: String,
        chapter: String,
        title: String,
        body: String,
        resourceUrl: String? = null,
        xpDelta: Int = 0,
        studyMinutesDelta: Int = 0
    ): Result<Unit> {
        var path = "communityPosts"
        return try {
            val uid = requireUserId()
            val ref = db.collection("communityPosts").document()
            path = ref.path
            val safeCategory = if (category in listOf("DISCUSSION", "CHAPTER", "DOUBT", "TIP", "ACHIEVEMENT", "CHALLENGE")) category else "DISCUSSION"
            val cleanUrl = resourceUrl?.trim()?.takeIf {
                it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
            }?.take(500)
            val postPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Student" }.take(100),
                "authorRole" to authorRole.trim().ifBlank { "STUDENT" }.take(20),
                "category" to safeCategory,
                "subject" to subject.trim().take(60),
                "chapter" to chapter.trim().take(120),
                "title" to title.trim().take(160),
                "body" to body.trim().take(2000),
                "replyCount" to 0,
                "reportedCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUrl != null) postPayload["resourceUrl"] = cleanUrl
            if (xpDelta > 0 || studyMinutesDelta > 0) {
                val userRef = db.collection("users").document(uid)
                val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (xpDelta > 0) userUpdates["xpPoints"] = FieldValue.increment(xpDelta.toLong())
                if (studyMinutesDelta > 0) {
                    userUpdates["studiedMinutesToday"] = FieldValue.increment(studyMinutesDelta.toLong())
                    userUpdates["totalStudyHours"] = FieldValue.increment(studyMinutesDelta / 60.0)
                }
                db.runBatch { batch ->
                    batch.set(ref, postPayload)
                    batch.update(userRef, userUpdates)
                }.await()
            } else {
                ref.set(postPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val path = "communityPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            db.collection("communityPosts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observePostReplies(uid: String, postId: String): Flow<List<FirestoreCommunityReply>> = flow {
        if (uid.isBlank() || postId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "communityPosts/$postId/replies"
        emitAll(
            db.collection("communityPosts").document(postId).collection("replies")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(50L)
                .snapshots()
                .map { it.toObjects(FirestoreCommunityReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addPostReply(
        postId: String,
        authorName: String,
        authorRole: String,
        body: String,
        resourceUrl: String? = null
    ): Result<Unit> {
        var path = "communityPosts/$postId/replies"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank() && body.isNotBlank())
            val postRef = db.collection("communityPosts").document(postId)
            val replyRef = postRef.collection("replies").document()
            path = replyRef.path
            val cleanUrl = resourceUrl?.trim()?.takeIf {
                it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
            }?.take(500)
            val replyPayload = mutableMapOf<String, Any>(
                "postId" to postId,
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Student" }.take(100),
                "authorRole" to authorRole.trim().ifBlank { "STUDENT" }.take(20),
                "body" to body.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanUrl != null) replyPayload["resourceUrl"] = cleanUrl
            db.runBatch { batch ->
                batch.set(replyRef, replyPayload)
                batch.update(
                    postRef,
                    mapOf(
                        "replyCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportCommunityPost(postId: String, postTitle: String, reason: String): Result<Unit> {
        var path = "communityReports"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank())
            // Deterministic doc ID enforces one report per user per post & matches firestore.rules existsAfter() check
            val reportId = "${postId}_${uid}"
            val reportRef = db.collection("communityReports").document(reportId)
            val postRef = db.collection("communityPosts").document(postId)
            path = reportRef.path
            db.runBatch { batch ->
                batch.set(
                    reportRef,
                    mapOf(
                        "postId" to postId.take(128),
                        "postTitle" to postTitle.trim().ifBlank { "Community Post" }.take(160),
                        "reporterUid" to uid,
                        "reason" to reason.trim().ifBlank { "Inappropriate content" }.take(500),
                        "status" to "OPEN",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "reportedCount" to FieldValue.increment(1),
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

    suspend fun removeReportedPostAtomic(postId: String, reportId: String): Result<Unit> {
        val path = "communityPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank() && reportId.isNotBlank())
            val postRef = db.collection("communityPosts").document(postId)
            val reportRef = db.collection("communityReports").document(reportId)
            db.runBatch { batch ->
                batch.delete(postRef)
                batch.update(reportRef, mapOf("status" to "RESOLVED"))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCommunityReports(uid: String): Flow<List<FirestoreCommunityReport>> = flow {
        if (uid.isBlank()) return@flow
        val path = "communityReports"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "OPEN")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(BrandQueryLimits.REPORTS_LIMIT)
                .snapshots()
                .map { it.toObjects(FirestoreCommunityReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun resolveCommunityReport(reportId: String): Result<Unit> {
        val path = "communityReports/$reportId"
        return try {
            requireUserId()
            require(reportId.isNotBlank())
            db.collection("communityReports").document(reportId)
                .update(mapOf("status" to "RESOLVED"))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Daily Quiz Leaderboard (Server-Sorted & Capped) ---
    fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeDailyQuizEntries(uid: String, dateKey: String): Flow<List<FirestoreDailyQuizEntry>> = flow {
        if (uid.isBlank() || dateKey.isBlank()) return@flow
        val path = "dailyQuizEntries"
        emitAll(
            db.collection(path)
                .whereEqualTo("dateKey", dateKey)
                .orderBy("scorePercent", Query.Direction.DESCENDING)
                .orderBy("timeTakenSeconds", Query.Direction.ASCENDING)
                .limit(BrandQueryLimits.DAILY_QUIZ_LEADERBOARD_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreDailyQuizEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun submitDailyQuizEntry(
        dateKey: String,
        displayName: String,
        score: Int,
        totalQuestions: Int,
        timeTakenSeconds: Int,
        xpDelta: Int = 0,
        studyMinutesDelta: Int = 0
    ): Result<Unit> {
        var path = "dailyQuizEntries"
        return try {
            val uid = requireUserId()
            val safeTotal = totalQuestions.coerceIn(1, 10)
            val safeScore = score.coerceIn(0, safeTotal)
            val safePercent = ((safeScore.toFloat() / safeTotal) * 100).toInt().coerceIn(0, 100)
            val docId = "${dateKey}_${uid}"
            path = "dailyQuizEntries/$docId"
            val entryRef = db.collection("dailyQuizEntries").document(docId)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName.trim().ifBlank { "Student" }.take(100),
                "dateKey" to dateKey,
                "score" to safeScore,
                "totalQuestions" to safeTotal,
                "scorePercent" to safePercent,
                "timeTakenSeconds" to timeTakenSeconds.coerceIn(0, 3600),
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
                    batch.set(entryRef, payload)
                    batch.update(userRef, userUpdates)
                }.await()
            } else {
                entryRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
