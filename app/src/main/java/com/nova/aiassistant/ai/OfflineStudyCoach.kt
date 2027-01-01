package com.nova.aiassistant.ai

/**
 * Small, honest offline guidance for broad study-coaching prompts.
 *
 * This is deterministic local guidance, not a replacement for an AI model or
 * up-to-date exam notifications/syllabus lookup.
 */
object OfflineStudyCoach {
    fun responseFor(message: String, targetExam: String): String? {
        val query = message.trim().lowercase(java.util.Locale.ROOT)
        if (query.isBlank()) return null

        val broadStudyIntent = listOf(
            "study related", "study tips", "study plan", "study routine",
            "how to study", "how should i study", "padhai", "kaise padhu",
            "kaise padhe", "padhne ka", "revision plan", "study schedule"
        ).any { query.contains(it) }

        if (!broadStudyIntent) return null

        val exam = targetExam.trim().ifBlank { "your target exam" }
        return """
            Bilkul! ${exam} ke liye ek simple study sprint try karo:

            1. 10 minutes: Aaj ka ek chhota topic choose karo aur uska goal likho.
            2. 25 minutes: Topic ko concept ke saath padho; sirf lines ratto mat.
            3. 10 minutes: Book band karke jo padha hai, apne words mein recall karo.
            4. 20 minutes: 10–15 practice questions solve karo.
            5. 5 minutes: Galat answers ki ek small mistake list banao.

            Aaj ka rule: ek topic complete + questions practice + mistakes revise.

            Ye basic offline guidance hai. Latest syllabus, notification aur current affairs verify karne ke liye Web Search ya AI provider connection chahiye.

            Batao: kis subject se start karna hai?
        """.trimIndent()
    }
}
