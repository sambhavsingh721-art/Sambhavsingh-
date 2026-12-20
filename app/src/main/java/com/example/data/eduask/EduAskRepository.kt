package com.example.data.eduask

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firestore repository for EduAsk branching conversation threads, messages, and versioned artifacts.
 * All paths live strictly inside `users/{uid}/eduaskThreads/{threadId}` on the named Firestore DB.
 */
class EduAskRepository(context: Context) {

    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required to save EduAsk conversations.")

    private fun threadsCol(uid: String) =
        db.collection("users").document(uid).collection("eduaskThreads")

    private fun messagesCol(uid: String, threadId: String) =
        threadsCol(uid).document(threadId).collection("messages")

    private fun artifactsCol(uid: String, threadId: String) =
        threadsCol(uid).document(threadId).collection("artifacts")

    fun observeThreads(uid: String, limit: Long = 50L): Flow<List<EduAskThreadUi>> =
        threadsCol(uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreEduAskThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                        ?.toUi()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, "users/$uid/eduaskThreads")
                emit(emptyList())
            }

    fun observeMessages(uid: String, threadId: String, limit: Long = 200L): Flow<List<EduAskMessageUi>> =
        messagesCol(uid, threadId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreEduAskMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                        ?.toUi()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, "users/$uid/eduaskThreads/$threadId/messages")
                emit(emptyList())
            }

    fun observeArtifacts(uid: String, threadId: String, limit: Long = 30L): Flow<List<EduAskArtifactUi>> =
        artifactsCol(uid, threadId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreEduAskArtifact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                        ?.toUi()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, "users/$uid/eduaskThreads/$threadId/artifacts")
                emit(emptyList())
            }

    data class TurnIds(
        val threadId: String,
        val userMessageId: String,
        val assistantMessageId: String
    )

    suspend fun createThreadWithTurn(
        title: String,
        subject: String,
        chapter: String,
        language: String,
        mode: EduAskMode,
        difficulty: EduAskDifficulty,
        prompt: String,
        imageUri: String?
    ): Result<TurnIds> = runCatching {
        val uid = requireUserId()
        val threadId = "thr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val userMsgId = "msg_u_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val assistantMsgId = "msg_a_${UUID.randomUUID().toString().replace("-", "").take(14)}"

        val threadRef = threadsCol(uid).document(threadId)
        val userRef = messagesCol(uid, threadId).document(userMsgId)
        val assistantRef = messagesCol(uid, threadId).document(assistantMsgId)

        val now = FieldValue.serverTimestamp()
        val cleanTitle = EduAskValidator.sanitizeTitle(title)
        val cleanPrompt = EduAskValidator.sanitizeContent(prompt)

        val batch = db.batch()
        batch.set(
            threadRef,
            mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "subject" to subject.take(60),
                "chapter" to chapter.take(120),
                "language" to language.take(30),
                "mode" to mode.name,
                "difficulty" to difficulty.name,
                "activeLeafMessageId" to assistantMsgId,
                "pinned" to false,
                "archived" to false,
                "messageCount" to 2,
                "createdAt" to now,
                "updatedAt" to now
            )
        )
        batch.set(
            userRef,
            buildMessageCreateMap(
                uid = uid,
                threadId = threadId,
                parentMessageId = null,
                branchIndex = 0,
                role = EduAskRole.USER,
                content = cleanPrompt,
                status = EduAskMessageStatus.COMPLETED,
                modelId = "",
                mode = mode,
                difficulty = difficulty,
                language = language,
                imageUri = imageUri
            )
        )
        batch.set(
            assistantRef,
            buildMessageCreateMap(
                uid = uid,
                threadId = threadId,
                parentMessageId = userMsgId,
                branchIndex = 0,
                role = EduAskRole.ASSISTANT,
                content = "",
                status = EduAskMessageStatus.STREAMING,
                modelId = "gemini-4-hydrogen",
                mode = mode,
                difficulty = difficulty,
                language = language,
                imageUri = null
            )
        )
        batch.commit().await()
        TurnIds(threadId, userMsgId, assistantMsgId)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "eduaskThreads/createThreadWithTurn")
    }

    suspend fun appendTurnPair(
        threadId: String,
        parentMessageId: String?,
        userBranchIndex: Int,
        mode: EduAskMode,
        difficulty: EduAskDifficulty,
        language: String,
        subject: String,
        chapter: String,
        prompt: String,
        imageUri: String?
    ): Result<TurnIds> = runCatching {
        val uid = requireUserId()
        val userMsgId = "msg_u_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val assistantMsgId = "msg_a_${UUID.randomUUID().toString().replace("-", "").take(14)}"

        val threadRef = threadsCol(uid).document(threadId)
        val userRef = messagesCol(uid, threadId).document(userMsgId)
        val assistantRef = messagesCol(uid, threadId).document(assistantMsgId)

        val batch = db.batch()
        batch.set(
            userRef,
            buildMessageCreateMap(
                uid = uid,
                threadId = threadId,
                parentMessageId = parentMessageId,
                branchIndex = userBranchIndex.coerceAtLeast(0),
                role = EduAskRole.USER,
                content = EduAskValidator.sanitizeContent(prompt),
                status = EduAskMessageStatus.COMPLETED,
                modelId = "",
                mode = mode,
                difficulty = difficulty,
                language = language,
                imageUri = imageUri
            )
        )
        batch.set(
            assistantRef,
            buildMessageCreateMap(
                uid = uid,
                threadId = threadId,
                parentMessageId = userMsgId,
                branchIndex = 0,
                role = EduAskRole.ASSISTANT,
                content = "",
                status = EduAskMessageStatus.STREAMING,
                modelId = "gemini-4-hydrogen",
                mode = mode,
                difficulty = difficulty,
                language = language,
                imageUri = null
            )
        )
        batch.update(
            threadRef,
            mapOf(
                "subject" to subject.take(60),
                "chapter" to chapter.take(120),
                "language" to language.take(30),
                "mode" to mode.name,
                "difficulty" to difficulty.name,
                "activeLeafMessageId" to assistantMsgId,
                "messageCount" to FieldValue.increment(2L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        TurnIds(threadId, userMsgId, assistantMsgId)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "eduaskThreads/$threadId/appendTurnPair")
    }

    suspend fun createRegenerateBranch(
        threadId: String,
        parentUserMessageId: String,
        branchIndex: Int,
        mode: EduAskMode,
        difficulty: EduAskDifficulty,
        language: String
    ): Result<String> = runCatching {
        val uid = requireUserId()
        val assistantMsgId = "msg_a_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val threadRef = threadsCol(uid).document(threadId)
        val assistantRef = messagesCol(uid, threadId).document(assistantMsgId)

        val batch = db.batch()
        batch.set(
            assistantRef,
            buildMessageCreateMap(
                uid = uid,
                threadId = threadId,
                parentMessageId = parentUserMessageId,
                branchIndex = branchIndex.coerceAtLeast(0),
                role = EduAskRole.ASSISTANT,
                content = "",
                status = EduAskMessageStatus.STREAMING,
                modelId = "gemini-4-hydrogen",
                mode = mode,
                difficulty = difficulty,
                language = language,
                imageUri = null
            )
        )
        batch.update(
            threadRef,
            mapOf(
                "activeLeafMessageId" to assistantMsgId,
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        assistantMsgId
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "eduaskThreads/$threadId/createRegenerateBranch")
    }

    suspend fun commitMessageState(
        threadId: String,
        messageId: String,
        content: String,
        status: EduAskMessageStatus,
        modelId: String,
        citations: List<EduAskCitationUi>,
        toolCalls: List<EduAskToolCallUi>,
        followUps: List<String>,
        artifactId: String?,
        usage: EduAskUsageUi,
        errorCode: EduAskErrorCode?,
        errorMessage: String?
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val threadRef = threadsCol(uid).document(threadId)
        val msgRef = messagesCol(uid, threadId).document(messageId)

        val batch = db.batch()
        batch.update(
            msgRef,
            mapOf(
                "content" to EduAskValidator.sanitizeContent(content),
                "status" to status.name,
                "modelId" to modelId.take(64),
                "citationsJson" to EduAskJsonCodec.encodeCitations(citations),
                "toolCallsJson" to EduAskJsonCodec.encodeToolCalls(toolCalls),
                "followUpsJson" to EduAskJsonCodec.encodeStrings(followUps),
                "artifactId" to artifactId?.take(128),
                "inputTokens" to usage.inputTokens.coerceAtLeast(0),
                "outputTokens" to usage.outputTokens.coerceAtLeast(0),
                "reasoningTokens" to usage.reasoningTokens.coerceAtLeast(0),
                "estimatedCostUsd" to usage.estimatedCostUsd.coerceAtLeast(0.0),
                "latencyMs" to usage.latencyMs.coerceAtLeast(0L),
                "errorCode" to errorCode?.name,
                "errorMessage" to errorMessage?.take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            threadRef,
            mapOf(
                "activeLeafMessageId" to messageId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "eduaskThreads/$threadId/messages/$messageId")
    }

    suspend fun saveArtifactVersion(
        threadId: String,
        messageId: String,
        artifactId: String,
        title: String,
        format: String,
        nextVersion: Int,
        content: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeArtifactId = artifactId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        artifactsCol(uid, threadId).document(safeArtifactId).set(
            mapOf(
                "userId" to uid,
                "threadId" to threadId,
                "messageId" to messageId,
                "title" to title.trim().ifBlank { "Study Sheet" }.take(140),
                "format" to format.ifBlank { "MARKDOWN" }.take(24),
                "version" to nextVersion.coerceAtLeast(1),
                "content" to EduAskValidator.sanitizeContent(content),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "eduaskThreads/$threadId/artifacts/$artifactId")
    }

    suspend fun updateActiveLeaf(threadId: String, leafMessageId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        threadsCol(uid).document(threadId).update(
            mapOf(
                "activeLeafMessageId" to leafMessageId.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "eduaskThreads/$threadId")
    }

    suspend fun renameThread(threadId: String, title: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        threadsCol(uid).document(threadId).update(
            mapOf(
                "title" to EduAskValidator.sanitizeTitle(title),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "eduaskThreads/$threadId")
    }

    suspend fun togglePinThread(threadId: String, pinned: Boolean): Result<Unit> = runCatching {
        val uid = requireUserId()
        threadsCol(uid).document(threadId).update(
            mapOf(
                "pinned" to pinned,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "eduaskThreads/$threadId")
    }

    suspend fun deleteThread(threadId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val msgs = messagesCol(uid, threadId).limit(200).get().await()
        val arts = artifactsCol(uid, threadId).limit(50).get().await()
        val batch = db.batch()
        msgs.documents.forEach { batch.delete(it.reference) }
        arts.documents.forEach { batch.delete(it.reference) }
        batch.delete(threadsCol(uid).document(threadId))
        batch.commit().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "eduaskThreads/$threadId")
    }

    private fun buildMessageCreateMap(
        uid: String,
        threadId: String,
        parentMessageId: String?,
        branchIndex: Int,
        role: EduAskRole,
        content: String,
        status: EduAskMessageStatus,
        modelId: String,
        mode: EduAskMode,
        difficulty: EduAskDifficulty,
        language: String,
        imageUri: String?
    ): Map<String, Any?> {
        val now = FieldValue.serverTimestamp()
        return mapOf(
            "userId" to uid,
            "threadId" to threadId,
            "parentMessageId" to parentMessageId,
            "branchIndex" to branchIndex,
            "role" to role.name,
            "content" to content,
            "status" to status.name,
            "modelId" to modelId.take(64),
            "mode" to mode.name,
            "difficulty" to difficulty.name,
            "language" to language.take(30),
            "imageUri" to imageUri?.take(600),
            "citationsJson" to "[]",
            "toolCallsJson" to "[]",
            "followUpsJson" to "[]",
            "artifactId" to null,
            "inputTokens" to 0,
            "outputTokens" to 0,
            "reasoningTokens" to 0,
            "estimatedCostUsd" to 0.0,
            "latencyMs" to 0L,
            "errorCode" to null,
            "errorMessage" to null,
            "createdAt" to now,
            "updatedAt" to now
        )
    }
}
