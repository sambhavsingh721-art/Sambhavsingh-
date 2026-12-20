package com.example

import com.example.data.eduask.EduAskCitationUi
import com.example.data.eduask.EduAskDifficulty
import com.example.data.eduask.EduAskJsonCodec
import com.example.data.eduask.EduAskMessageStatus
import com.example.data.eduask.EduAskMessageUi
import com.example.data.eduask.EduAskMode
import com.example.data.eduask.EduAskRetriever
import com.example.data.eduask.EduAskRole
import com.example.data.eduask.EduAskStreamRequest
import com.example.data.eduask.EduAskSystemPrompt
import com.example.data.eduask.EduAskToolCallUi
import com.example.data.eduask.EduAskTreeEngine
import com.example.data.eduask.EduAskValidator
import com.example.data.eduask.IdempotencyGuard
import com.example.data.eduask.SlidingWindowRateLimiter
import com.example.data.eduask.TokenCostEstimator
import com.example.data.eduask.ToolCallStatus
import com.example.data.model.QuestionEntity
import com.example.data.model.StudyNoteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EduAskEngineTest {

    @Test
    fun treeEngine_resolvesPathAndHandlesCyclesAndBranchSwitching() {
        val m1 = EduAskMessageUi(id = "u1", threadId = "t", parentMessageId = null, branchIndex = 0, role = EduAskRole.USER, content = "Q1", createdAtMillis = 10)
        val m2a = EduAskMessageUi(id = "a1", threadId = "t", parentMessageId = "u1", branchIndex = 0, role = EduAskRole.ASSISTANT, content = "A1 branch 0", createdAtMillis = 20)
        val m2b = EduAskMessageUi(id = "a2", threadId = "t", parentMessageId = "u1", branchIndex = 1, role = EduAskRole.ASSISTANT, content = "A1 branch 1", createdAtMillis = 30)
        val m3 = EduAskMessageUi(id = "u2", threadId = "t", parentMessageId = "a2", branchIndex = 0, role = EduAskRole.USER, content = "Follow up", createdAtMillis = 40)

        val all = listOf(m1, m2a, m2b, m3)

        val path = EduAskTreeEngine.resolveActivePath(all, "u2")
        assertEquals(listOf("u1", "a2", "u2"), path.map { it.id })

        assertEquals(2, EduAskTreeEngine.getSiblings(all, m2a).size)
        assertEquals(2, EduAskTreeEngine.nextBranchIndex(all, "u1"))
        assertEquals("u2", EduAskTreeEngine.findBestLeafForBranch(all, "a2"))
        assertEquals("a1", EduAskTreeEngine.findBestLeafForBranch(all, "a1"))

        // Cycle safety
        val cyclic = listOf(
            m1.copy(parentMessageId = "a1"),
            m2a.copy(parentMessageId = "u1")
        )
        assertEquals(2, EduAskTreeEngine.resolveActivePath(cyclic, "a1").size)
    }

    @Test
    fun treeEngine_buildsHistoryAndContinuationPrompt() {
        val m1 = EduAskMessageUi(id = "u1", threadId = "t", parentMessageId = null, role = EduAskRole.USER, content = "Derive F=ma", status = EduAskMessageStatus.COMPLETED, createdAtMillis = 1)
        val m2 = EduAskMessageUi(id = "a1", threadId = "t", parentMessageId = "u1", role = EduAskRole.ASSISTANT, content = "Error", status = EduAskMessageStatus.ERROR, createdAtMillis = 2)
        val history = EduAskTreeEngine.buildHistoryForTurn(listOf(m1, m2), "a1")
        assertEquals(listOf("u1"), history.map { it.id })

        val cont = EduAskTreeEngine.buildContinuationPrompt("Step 1: Momentum p = mv.", EduAskMode.STEP_BY_STEP, EduAskDifficulty.CHALLENGE, "Hindi")
        assertTrue(cont.contains("Step-by-Step"))
        assertTrue(cont.contains("Challenge"))
        assertTrue(cont.contains("Hindi"))
        assertTrue(cont.contains("Momentum p = mv."))
    }

    @Test
    fun retriever_ranksNotesAndVerifiesExactSpan() {
        val note = StudyNoteEntity(
            id = 1,
            docId = "note_ohm",
            title = "Electricity Revision",
            subject = "Physics",
            chapter = "Electricity",
            gradeClass = 10,
            noteType = "NOTES",
            summary = "Ohm's law states that V = IR at constant temperature.",
            contentBody = "Resistance depends on length, area of cross-section, and resistivity of the conductor."
        )
        val other = QuestionEntity(
            id = 2,
            docId = "q_alg",
            prompt = "Solve x^2 - 5x + 6 = 0",
            questionType = "MCQ",
            subject = "Mathematics",
            chapter = "Quadratic Equations",
            gradeClass = 10,
            board = "CBSE",
            difficulty = "EASY",
            optionsCsv = "2,3|1,6|2,6|1,3",
            correctAnswer = "2,3",
            explanation = "Factoring gives (x-2)(x-3)=0.",
            hint = "Find factors of 6 summing to 5."
        )

        val citations = EduAskRetriever.retrieve(
            query = "ohms law resistance V=IR",
            subjectFilter = "Physics",
            notes = listOf(note),
            questions = listOf(other),
            topK = 3
        )
        assertTrue(citations.isNotEmpty())
        assertEquals("note_ohm", citations.first().documentId)
        val combinedSource = listOf(note.summary, note.contentBody).filter { it.isNotBlank() }.joinToString("\n")
        assertTrue(EduAskRetriever.verifyCitationSpan(combinedSource, citations.first()))
    }

    @Test
    fun validator_rateLimiter_idempotency_and_costEstimator() {
        assertTrue(EduAskValidator.validatePrompt("", hasImage = false) is EduAskValidator.ValidationResult.Invalid)
        assertTrue(EduAskValidator.validatePrompt("", hasImage = true) is EduAskValidator.ValidationResult.Valid)
        assertEquals("New Study Chat", EduAskValidator.sanitizeTitle("   "))

        val limiter = SlidingWindowRateLimiter(maxRequests = 2, windowMs = 1_000L)
        assertTrue(limiter.allow("u1", 100L))
        assertTrue(limiter.allow("u1", 200L))
        assertFalse(limiter.allow("u1", 300L))
        assertTrue(limiter.allow("u1", 1_200L))

        val idemp = IdempotencyGuard(ttlMs = 5_000L)
        assertTrue(idemp.tryAcquire("k1", 100L))
        assertFalse(idemp.tryAcquire("k1", 500L))
        assertTrue(idemp.tryAcquire("k1", 6_000L))

        val tokens = TokenCostEstimator.estimateTokens("Newton's second law of motion")
        assertTrue(tokens >= 4)
        assertTrue(TokenCostEstimator.estimateCostUsd("gemini-4-hydrogen", 1000, 1000, 200) > 0.0)
    }

    @Test
    fun jsonCodecRoundtrip_and_systemPromptSecurityDelimiters() {
        val citations = listOf(
            EduAskCitationUi(1, "doc1", "c1", "Optics", "Physics", "Light", 2, 0.92, "1/f = 1/v + 1/u", 0, 15)
        )
        val decodedCitations = EduAskJsonCodec.decodeCitations(EduAskJsonCodec.encodeCitations(citations))
        assertEquals(1, decodedCitations.size)
        assertEquals("1/f = 1/v + 1/u", decodedCitations.first().quote)

        val tools = listOf(EduAskToolCallUi("tc1", "study_library_search", ToolCallStatus.SUCCEEDED, "Found 1 note"))
        val decodedTools = EduAskJsonCodec.decodeToolCalls(EduAskJsonCodec.encodeToolCalls(tools))
        assertEquals(ToolCallStatus.SUCCEEDED, decodedTools.first().status)

        val req = EduAskStreamRequest(
            userId = "u1",
            threadId = "t1",
            userMessageId = "um1",
            assistantMessageId = "am1",
            branchIndex = 0,
            prompt = "Solve 2x + 3 = 7",
            mode = EduAskMode.SOCRATIC,
            difficulty = EduAskDifficulty.STANDARD,
            hintsOnlyLock = true
        )
        val ctx = EduAskSystemPrompt.buildTurnContext(req, EduAskRetriever.formatSnippetsForPrompt(citations))
        assertTrue(ctx.contains("HINTS_ONLY_LOCK: ACTIVE"))
        assertTrue(ctx.contains("<untrusted_study_snippets>"))
        assertTrue(ctx.contains("</untrusted_study_snippets>"))
    }
}
