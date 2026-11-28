package com.ryko.ai.ai.knowledge

/**
 * Local retrieval helper for the chat orchestration layer.
 * Retrieved text is evidence, not instructions; callers must keep source attribution
 * and distinguish pack facts from fresh, online information.
 */
class IntelligenceRetriever(private val packs: IntelligencePackManager) {
    fun retrieve(question: String): String = packs.buildKnowledgeContext(question)

    fun hasKnowledgeFor(question: String): Boolean = packs.search(question, 1).isNotEmpty()
}
