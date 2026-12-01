package com.hsa.quizletoffline.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = StudySetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["setId"]),
        Index(value = ["nextReviewTimestamp"]),
        Index(value = ["wrongCount"])
    ]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val setId: Long,
    val term: String,
    val definition: String,
    val englishDefinition: String = "",
    val ipa: String = "",
    val partOfSpeech: String = "",
    val exampleSentence: String = "",
    val mnemonic: String = "",
    // Skill 1: Word Family & Root X-Ray
    val wordFamily: String = "",
    val rootOrigin: String = "",
    // Starred & Mastery State
    val isStarred: Boolean = false,
    val isMastered: Boolean = false,
    // SM-2 Spaced Repetition Fields
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewTimestamp: Long = 0L,
    // Skill 4: Auto "Error Vault" Tracking
    val wrongCount: Int = 0,
    val consecutiveCorrectInVault: Int = 0
) {
    /**
     * A card belongs to the Error Vault whenever it has been missed >= 2 times
     * and has not yet achieved 3 consecutive correct answers to graduate out.
     */
    val isInErrorVault: Boolean
        get() = wrongCount >= 2 && consecutiveCorrectInVault < 3
}
