package com.hsa.quizletoffline.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class StudySetWithCards(
    @Embedded val studySet: StudySetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "setId"
    )
    val cards: List<FlashcardEntity>
) {
    val totalCount: Int get() = cards.size
    val masteredCount: Int get() = cards.count { it.isMastered }
    val starredCount: Int get() = cards.count { it.isStarred }
    val errorVaultCount: Int get() = cards.count { it.isInErrorVault }
    val progress: Float
        get() = if (cards.isEmpty()) 0f else masteredCount.toFloat() / cards.size.toFloat()
}
