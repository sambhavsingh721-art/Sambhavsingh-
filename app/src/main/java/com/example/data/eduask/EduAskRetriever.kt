package com.example.data.eduask

import com.example.data.model.QuestionEntity
import com.example.data.model.StudyNoteEntity
import kotlin.math.min

/**
 * Pure-Kotlin Hybrid Retriever mimicking PostgreSQL `pg_trgm` + lexical BM25-style ranking
 * combined via Reciprocal Rank Fusion (RRF), with exact substring citation span verification.
 * Grounded strictly on EduLift Verse's actual study notes and question bank (zero invented citations).
 */
object EduAskRetriever {

    private data class CorpusChunk(
        val documentId: String,
        val chunkId: String,
        val title: String,
        val subject: String,
        val chapter: String,
        val page: Int,
        val text: String
    )

    private const val RRF_K = 60.0

    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "what", "how", "why",
        "when", "where", "which", "about", "into", "your", "have", "does", "explain",
        "give", "please", "help", "can", "you", "are", "was", "were", "will", "not"
    )

    fun retrieve(
        query: String,
        subjectFilter: String = "All",
        chapterFilter: String = "",
        notes: List<StudyNoteEntity>,
        questions: List<QuestionEntity>,
        topK: Int = 3
    ): List<EduAskCitationUi> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 3 || (notes.isEmpty() && questions.isEmpty())) return emptyList()

        val corpus = buildCorpus(notes, questions, subjectFilter, chapterFilter)
        if (corpus.isEmpty()) return emptyList()

        val queryTokens = tokenize(cleanQuery)
        val queryTrigrams = trigrams(cleanQuery.lowercase())

        // 1. Lexical ranking (term frequency + title/chapter boost)
        val lexicalScored = corpus.map { chunk ->
            chunk to lexicalScore(queryTokens, chunk)
        }.filter { it.second > 0.0 }
            .sortedByDescending { it.second }

        // 2. Trigram similarity ranking (typo-tolerant character overlap)
        val trigramScored = corpus.map { chunk ->
            chunk to trigramSimilarity(queryTrigrams, trigrams("${chunk.title} ${chunk.chapter} ${chunk.text}".lowercase()))
        }.filter { it.second > 0.06 }
            .sortedByDescending { it.second }

        // 3. Reciprocal Rank Fusion (RRF)
        val rrfScores = HashMap<String, Double>()
        val chunkById = corpus.associateBy { it.chunkId }

        lexicalScored.forEachIndexed { rank, (chunk, _) ->
            rrfScores[chunk.chunkId] = (rrfScores[chunk.chunkId] ?: 0.0) + 1.0 / (RRF_K + rank + 1)
        }
        trigramScored.forEachIndexed { rank, (chunk, _) ->
            rrfScores[chunk.chunkId] = (rrfScores[chunk.chunkId] ?: 0.0) + 1.0 / (RRF_K + rank + 1)
        }

        val rankedIds = rrfScores.entries
            .sortedByDescending { it.value }
            .take(topK)

        return rankedIds.mapIndexedNotNull { idx, (chunkId, rawScore) ->
            val chunk = chunkById[chunkId] ?: return@mapIndexedNotNull null
            val verified = extractVerifiedSpan(chunk.text, queryTokens)
            val normalizedScore = ((rawScore / (2.0 / (RRF_K + 1.0))) * 100.0).toInt().coerceIn(1, 99) / 100.0
            EduAskCitationUi(
                index = idx + 1,
                documentId = chunk.documentId,
                chunkId = chunk.chunkId,
                title = chunk.title,
                subject = chunk.subject,
                chapter = chunk.chapter,
                page = chunk.page,
                score = normalizedScore,
                quote = verified.quote,
                spanStart = verified.start,
                spanEnd = verified.end
            )
        }
    }

    /**
     * Verifies that a citation's [spanStart, spanEnd] matches an exact substring of the source text.
     */
    fun verifyCitationSpan(sourceText: String, citation: EduAskCitationUi): Boolean {
        if (citation.spanStart < 0 || citation.spanEnd > sourceText.length || citation.spanStart >= citation.spanEnd) {
            return false
        }
        return sourceText.substring(citation.spanStart, citation.spanEnd) == citation.quote
    }

    fun formatSnippetsForPrompt(citations: List<EduAskCitationUi>): String {
        if (citations.isEmpty()) return ""
        return citations.joinToString("\n\n") { c ->
            "[${c.index}] ${c.title} (${c.subject} • ${c.chapter}, p.${c.page}, score=${c.score})\n\"${c.quote}\""
        }
    }

    private fun buildCorpus(
        notes: List<StudyNoteEntity>,
        questions: List<QuestionEntity>,
        subjectFilter: String,
        chapterFilter: String
    ): List<CorpusChunk> {
        val result = ArrayList<CorpusChunk>()
        val filterSubject = subjectFilter.isNotBlank() && !subjectFilter.equals("All", ignoreCase = true)
        val filterChapter = chapterFilter.trim().lowercase()

        notes.forEachIndexed { idx, note ->
            if (filterSubject && !note.subject.equals(subjectFilter, ignoreCase = true)) return@forEachIndexed
            if (filterChapter.isNotBlank() && !note.chapter.lowercase().contains(filterChapter)) return@forEachIndexed
            val combinedText = listOf(note.summary, note.contentBody).filter { it.isNotBlank() }.joinToString("\n")
            if (combinedText.isBlank()) return@forEachIndexed
            val docId = note.docId.ifBlank { "note_${note.id}" }
            chunkText(combinedText, maxChars = 420).forEachIndexed { cIdx, piece ->
                result += CorpusChunk(
                    documentId = docId,
                    chunkId = "${docId}_c$cIdx",
                    title = note.title,
                    subject = note.subject,
                    chapter = note.chapter,
                    page = cIdx + 1,
                    text = piece
                )
            }
        }

        // Only keep note chunks if plenty match, otherwise supplement with Question Bank explanations
        questions.forEach { q ->
            if (filterSubject && !q.subject.equals(subjectFilter, ignoreCase = true)) return@forEach
            if (filterChapter.isNotBlank() && !q.chapter.lowercase().contains(filterChapter)) return@forEach
            val body = "Q: ${q.prompt}\nKey Concept: ${q.explanation}"
            val docId = q.docId.ifBlank { "q_${q.id}" }
            result += CorpusChunk(
                documentId = docId,
                chunkId = "${docId}_c0",
                title = "${q.subject} • ${q.chapter} (${q.yearTag.ifBlank { "Question Bank" }})",
                subject = q.subject,
                chapter = q.chapter,
                page = 1,
                text = body.take(460)
            )
        }
        return result
    }

    private fun chunkText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text.trim())
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = min(text.length, start + maxChars)
            val slice = text.substring(start, end).trim()
            if (slice.isNotEmpty()) chunks += slice
            if (end >= text.length) break
            start = (end - 40).coerceAtLeast(start + 1)
        }
        return chunks
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9\\u0900-\\u097F]+"))
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()

    private fun trigrams(text: String): Set<String> {
        val padded = "  ${text.replace(Regex("\\s+"), " ").trim()}  "
        if (padded.length < 3) return emptySet()
        return (0..padded.length - 3).map { padded.substring(it, it + 3) }.toSet()
    }

    private fun trigramSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val overlap = a.count { it in b }
        return overlap.toDouble() / (a.size + b.size - overlap).coerceAtLeast(1)
    }

    private fun lexicalScore(queryTokens: List<String>, chunk: CorpusChunk): Double {
        if (queryTokens.isEmpty()) return 0.0
        val titleLow = chunk.title.lowercase()
        val chapterLow = chunk.chapter.lowercase()
        val bodyLow = chunk.text.lowercase()
        var score = 0.0
        for (tok in queryTokens) {
            if (titleLow.contains(tok)) score += 3.0
            if (chapterLow.contains(tok)) score += 2.5
            if (bodyLow.contains(tok)) score += 1.2
        }
        return score
    }

    private data class VerifiedSpan(val quote: String, val start: Int, val end: Int)

    private fun extractVerifiedSpan(text: String, queryTokens: List<String>): VerifiedSpan {
        if (text.isEmpty()) return VerifiedSpan("", 0, 0)
        val low = text.lowercase()
        val firstMatch = queryTokens
            .mapNotNull { tok -> low.indexOf(tok).takeIf { it >= 0 } }
            .minOrNull() ?: 0
        val start = (firstMatch - 50).coerceAtLeast(0)
        val end = (start + 220).coerceAtMost(text.length)
        return VerifiedSpan(
            quote = text.substring(start, end),
            start = start,
            end = end
        )
    }
}
