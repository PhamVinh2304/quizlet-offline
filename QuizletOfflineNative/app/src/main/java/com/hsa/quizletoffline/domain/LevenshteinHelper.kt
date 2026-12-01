package com.hsa.quizletoffline.domain

import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import kotlin.math.max
import kotlin.math.min

enum class DiffType {
    MATCH,
    WRONG,
    MISSING,
    EXTRA
}

data class CharacterDiffSegment(
    val char: Char,
    val type: DiffType
)

/**
 * Provides:
 * 1. Exact Levenshtein distance & similarity for Mode 8 (Speak & Shadowing) and typo tolerance.
 * 2. Character-level diffing for Mode 5 (Spell / Dictation).
 * 3. Skill 5: Confusing Words / Smart Distractor Engine prioritizing visually/phonetically similar words.
 * 4. Skill 1: Word Form Drill helper (extracting root word hint from wordFamily or term).
 */
object LevenshteinHelper {

    fun normalize(text: String): String =
        text.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9\\s'-]"), "")
            .replace(Regex("\\s+"), " ")

    fun distance(a: String, b: String): Int {
        val s1 = normalize(a)
        val s2 = normalize(b)
        if (s1 == s2) return 0
        if (s1.isEmpty()) return s2.length
        if (s2.isEmpty()) return s1.length

        var prev = IntArray(s2.length + 1) { it }
        var curr = IntArray(s2.length + 1)

        for (i in 1..s1.length) {
            curr[0] = i
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[s2.length]
    }

    /**
     * Normalized similarity between 0.0f and 1.0f.
     */
    fun similarity(a: String, b: String): Float {
        val s1 = normalize(a)
        val s2 = normalize(b)
        val maxLen = max(s1.length, s2.length)
        if (maxLen == 0) return 1.0f
        val dist = distance(s1, s2)
        return (1.0f - (dist.toFloat() / maxLen.toFloat())).coerceIn(0f, 1f)
    }

    /**
     * Pronunciation accuracy score (0..100%) for Mode 8: Speak & Shadowing.
     */
    fun pronunciationScorePercent(expected: String, spoken: String): Int {
        return (similarity(expected, spoken) * 100f).toInt().coerceIn(0, 100)
    }

    /**
     * Returns true if input is an exact match or within 1-character typo tolerance for longer words.
     */
    fun isCloseEnough(expected: String, actual: String, allowTypo: Boolean = false): Boolean {
        val n1 = normalize(expected)
        val n2 = normalize(actual)
        if (n1 == n2) return true
        if (!allowTypo) return false
        val maxTypos = if (n1.length >= 7) 2 else 1
        return distance(n1, n2) <= maxTypos
    }

    /**
     * Character-by-character diff alignment for Mode 5 (Spell / Dictation) feedback.
     */
    fun computeCharacterDiff(expected: String, typed: String): List<CharacterDiffSegment> {
        val s1 = expected.trim()
        val s2 = typed.trim()
        val m = s1.length
        val n = s2.length
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (s1[i - 1].equals(s2[j - 1], ignoreCase = true)) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
            }
        }

        val result = mutableListOf<CharacterDiffSegment>()
        var i = m
        var j = n
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && s1[i - 1].equals(s2[j - 1], ignoreCase = true) -> {
                    result.add(CharacterDiffSegment(s1[i - 1], DiffType.MATCH))
                    i--
                    j--
                }
                i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + 1 -> {
                    result.add(CharacterDiffSegment(s2[j - 1], DiffType.WRONG))
                    i--
                    j--
                }
                i > 0 && dp[i][j] == dp[i - 1][j] + 1 -> {
                    result.add(CharacterDiffSegment(s1[i - 1], DiffType.MISSING))
                    i--
                }
                else -> {
                    result.add(CharacterDiffSegment(s2[j - 1], DiffType.EXTRA))
                    j--
                }
            }
        }
        return result.reversed()
    }

    /**
     * Skill 5: Confusing Words / Smart Distractor Engine.
     * Prioritizes cards in the deck with high Levenshtein similarity or shared prefix
     * (e.g. affect/effect, adapt/adopt, complement/compliment) before falling back to random cards.
     */
    fun generateSmartChoices(
        targetCard: FlashcardEntity,
        allCards: List<FlashcardEntity>,
        choiceCount: Int = 4,
        answerWithTerm: Boolean = false
    ): List<String> {
        val correctText = if (answerWithTerm) targetCard.term else targetCard.definition
        val neededDistractors = (choiceCount - 1).coerceAtLeast(0)

        val candidates = allCards
            .filter { it.id != targetCard.id }
            .distinctBy { if (answerWithTerm) normalize(it.term) else normalize(it.definition) }
            .filter {
                val candidateAnswer = if (answerWithTerm) it.term else it.definition
                !normalize(candidateAnswer).equals(normalize(correctText), ignoreCase = true)
            }

        val targetTermNorm = normalize(targetCard.term)

        // Score every candidate by spelling similarity + shared 2-char prefix bonus + same POS bonus
        val scored = candidates.map { candidate ->
            val candNorm = normalize(candidate.term)
            val sim = similarity(targetTermNorm, candNorm)
            val prefixBonus = if (
                targetTermNorm.length >= 2 &&
                candNorm.length >= 2 &&
                targetTermNorm.take(2) == candNorm.take(2)
            ) 0.18f else 0f
            val posBonus = if (
                targetCard.partOfSpeech.isNotBlank() &&
                candidate.partOfSpeech.equals(targetCard.partOfSpeech, ignoreCase = true)
            ) 0.08f else 0f
            candidate to (sim + prefixBonus + posBonus)
        }

        // High-confusion distractors (>= 0.40 score) come first, then random fallback
        val confusingPool = scored
            .filter { it.second >= 0.40f }
            .sortedByDescending { it.second }
            .map { it.first }

        val fallbackPool = scored
            .filter { it.second < 0.40f }
            .map { it.first }
            .shuffled()

        val selectedDistractors = (confusingPool + fallbackPool)
            .take(neededDistractors)
            .map { if (answerWithTerm) it.term else it.definition }

        return (listOf(correctText) + selectedDistractors).shuffled()
    }

    /**
     * Skill 1: Extracts the base root cue in UPPERCASE for Word Form Drill
     * e.g., wordFamily = "predict (v), prediction (n), predictable (adj)" -> "PREDICT"
     */
    fun extractWordFormCue(card: FlashcardEntity): String {
        if (card.wordFamily.isNotBlank()) {
            val firstEntry = card.wordFamily
                .split(",", ";", "/")
                .firstOrNull()
                ?.substringBefore("(")
                ?.trim()
            if (!firstEntry.isNullOrBlank()) {
                return firstEntry.uppercase()
            }
        }
        return card.term.substringBefore(" ").uppercase()
    }
}
