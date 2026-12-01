package com.hsa.quizletoffline.domain

import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * SuperMemo-2 (SM-2) Spaced Repetition Scheduler integrated with Skill 4 (Auto Error Vault).
 *
 * Quality ratings:
 * - 1 (Again / Wrong): Resets SM-2 repetitions, increments wrongCount for Error Vault.
 * - 3 (Hard): Passes with shorter interval.
 * - 4 (Good / Know): Standard SM-2 interval growth.
 * - 5 (Easy): Accelerated SM-2 interval growth & ease boost.
 */
object Sm2Scheduler {

    const val QUALITY_AGAIN = 1
    const val QUALITY_HARD = 3
    const val QUALITY_GOOD = 4
    const val QUALITY_EASY = 5

    private const val MIN_EASE_FACTOR = 1.3f

    fun scheduleReview(
        card: FlashcardEntity,
        quality: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): FlashcardEntity {
        val q = quality.coerceIn(0, 5)
        val isCorrect = q >= 3

        // 1. Compute SM-2 parameters
        val newRepetitions: Int
        val newIntervalDays: Int
        var newEaseFactor = card.easeFactor + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f))
        newEaseFactor = max(MIN_EASE_FACTOR, newEaseFactor)

        if (!isCorrect) {
            newRepetitions = 0
            newIntervalDays = 1
        } else {
            newRepetitions = card.repetitions + 1
            newIntervalDays = when (newRepetitions) {
                1 -> 1
                2 -> 6
                else -> (card.intervalDays * newEaseFactor).roundToInt().coerceAtLeast(1)
            }
        }

        // If missed, schedule due in 10 minutes for rapid reinforcement; otherwise in N days
        val nextReviewTimestamp = if (!isCorrect) {
            nowMillis + TimeUnit.MINUTES.toMillis(10)
        } else {
            nowMillis + TimeUnit.DAYS.toMillis(newIntervalDays.toLong())
        }

        // 2. Skill 4: Auto "Error Vault" logic
        // - Any wrong answer increments wrongCount and resets consecutiveCorrectInVault.
        // - Once wrongCount >= 2, card stays in Error Vault until answered correctly 3 times in a row.
        val newWrongCount: Int
        val newConsecutiveCorrect: Int

        if (!isCorrect) {
            newWrongCount = card.wrongCount + 1
            newConsecutiveCorrect = 0
        } else if (card.wrongCount >= 2) {
            val incremented = card.consecutiveCorrectInVault + 1
            if (incremented >= 3) {
                // Graduated out of Error Vault!
                newWrongCount = 0
                newConsecutiveCorrect = 0
            } else {
                newWrongCount = card.wrongCount
                newConsecutiveCorrect = incremented
            }
        } else {
            newWrongCount = card.wrongCount
            newConsecutiveCorrect = 0
        }

        val mastered = isCorrect && newRepetitions >= 2 && newWrongCount < 2

        return card.copy(
            easeFactor = newEaseFactor,
            intervalDays = newIntervalDays,
            repetitions = newRepetitions,
            nextReviewTimestamp = nextReviewTimestamp,
            isMastered = mastered,
            wrongCount = newWrongCount,
            consecutiveCorrectInVault = newConsecutiveCorrect
        )
    }
}
