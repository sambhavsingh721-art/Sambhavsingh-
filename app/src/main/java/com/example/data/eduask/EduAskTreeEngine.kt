package com.example.data.eduask

/**
 * Deterministic branching conversation tree invariants for EduAsk.
 * Every turn links to parentMessageId (null for root) with a unique sibling branchIndex.
 */
object EduAskTreeEngine {

    /**
     * Resolves the linear active conversation path from root to activeLeafMessageId.
     * Uses a visited set to guarantee cycle safety even if malformed data is ever synced.
     */
    fun resolveActivePath(
        messages: List<EduAskMessageUi>,
        activeLeafMessageId: String?
    ): List<EduAskMessageUi> {
        if (messages.isEmpty()) return emptyList()
        val byId = messages.associateBy { it.id }

        val leaf = activeLeafMessageId?.takeIf { it.isNotBlank() }?.let { byId[it] }
            ?: messages.maxByOrNull { it.createdAtMillis }
            ?: return emptyList()

        val path = ArrayDeque<EduAskMessageUi>()
        val visited = HashSet<String>()
        var cursor: EduAskMessageUi? = leaf
        while (cursor != null && visited.add(cursor.id)) {
            path.addFirst(cursor)
            cursor = cursor.parentMessageId?.let { byId[it] }
        }
        return path.toList()
    }

    /**
     * Returns all sibling messages sharing the same parentMessageId, sorted by branchIndex.
     */
    fun getSiblings(
        messages: List<EduAskMessageUi>,
        message: EduAskMessageUi
    ): List<EduAskMessageUi> = messages
        .filter { it.parentMessageId == message.parentMessageId }
        .sortedWith(compareBy<EduAskMessageUi> { it.branchIndex }.thenBy { it.createdAtMillis })

    /**
     * Computes the next sibling branchIndex (`max + 1`, or `0` if first child).
     */
    fun nextBranchIndex(
        messages: List<EduAskMessageUi>,
        parentMessageId: String?
    ): Int {
        val siblings = messages.filter { it.parentMessageId == parentMessageId }
        return if (siblings.isEmpty()) 0 else (siblings.maxOf { it.branchIndex } + 1)
    }

    /**
     * Walks downward from a newly selected sibling branch to its newest descendant leaf
     * so switching `< 1/2 >` displays the full downstream branch cleanly.
     */
    fun findBestLeafForBranch(
        messages: List<EduAskMessageUi>,
        rootNodeId: String
    ): String {
        val childrenByParent = messages.groupBy { it.parentMessageId }
        val visited = HashSet<String>()
        var current = rootNodeId
        while (visited.add(current)) {
            val nextChildren = childrenByParent[current].orEmpty()
            if (nextChildren.isEmpty()) break
            val latestChild = nextChildren.maxWithOrNull(
                compareBy<EduAskMessageUi> { it.createdAtMillis }.thenBy { it.branchIndex }
            ) ?: break
            current = latestChild.id
        }
        return current
    }

    /**
     * Builds the ordered ancestor history passed to Gemini multi-turn chat,
     * excluding empty, errored, or target messages so context stays crisp and valid.
     */
    fun buildHistoryForTurn(
        messages: List<EduAskMessageUi>,
        parentMessageId: String?,
        maxTurns: Int = 12
    ): List<EduAskMessageUi> {
        if (parentMessageId.isNullOrBlank()) return emptyList()
        val path = resolveActivePath(messages, parentMessageId)
        return path
            .filter {
                it.content.isNotBlank() &&
                    it.status != EduAskMessageStatus.ERROR &&
                    it.status != EduAskMessageStatus.PENDING
            }
            .takeLast(maxTurns)
    }

    /**
     * Builds a mode-aware continuation prompt from the last saved assistant text.
     */
    fun buildContinuationPrompt(
        partialText: String,
        mode: EduAskMode,
        difficulty: EduAskDifficulty,
        language: String
    ): String {
        val tail = partialText.takeLast(320).trim()
        return buildString {
            append("Continue your previous answer seamlessly from exactly where it stopped. ")
            append("Do NOT repeat already written sentences or headings.\n")
            append("Keep mode '${mode.label}', difficulty '${difficulty.label}', and language '$language'.\n")
            append("Last emitted snippet:\n\"\"\"\n$tail\n\"\"\"")
        }
    }

    fun generateThreadTitle(prompt: String): String {
        val cleaned = prompt.trim()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[\\r\\n]+"), " ")
        if (cleaned.isBlank()) return "Image Question"
        val words = cleaned.split(" ").take(7).joinToString(" ")
        return if (words.length > 48) words.take(48).trimEnd() + "…" else words
    }
}
