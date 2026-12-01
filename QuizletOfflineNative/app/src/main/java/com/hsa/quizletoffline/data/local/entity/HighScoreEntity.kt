package com.hsa.quizletoffline.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "high_scores",
    foreignKeys = [
        ForeignKey(
            entity = StudySetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["setId"]), Index(value = ["modeName"])]
)
data class HighScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val setId: Long,
    val modeName: String, // e.g., "MATCH", "TEST", "SPEED_BLITZ", "ARENA_RACE", "BOSS_RAID"
    val score: Int,
    val accuracyPercent: Int = 100,
    val durationMillis: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
