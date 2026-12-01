package com.hsa.quizletoffline.data.remote

/**
 * Firebase Realtime Database DTOs (default no-arg values required by Firebase deserialization).
 * Covers Mode 10 (1v1/Group Wi-Fi Race) + Skill 3 (Co-op Boss Raid & Shared Duo Streak).
 */
data class ArenaRoom(
    val roomCode: String = "",
    val hostUsername: String = "",
    val setTitle: String = "",
    val mode: String = ArenaMode.RACE_1V1, // "RACE_1V1" or "COOP_BOSS_RAID"
    val status: String = ArenaStatus.WAITING, // "WAITING", "COUNTDOWN", "RACING", "FINISHED"
    val createdAt: Long = 0L,
    val startedAt: Long = 0L,
    val bossMaxHp: Int = 1000,
    val bossCurrentHp: Int = 1000,
    val bossTimeLimitSeconds: Int = 180,
    val questions: List<ArenaQuestion> = emptyList(),
    val players: Map<String, ArenaPlayer> = emptyMap()
)

data class ArenaQuestion(
    val index: Int = 0,
    val prompt: String = "",
    val ipa: String = "",
    val correctAnswer: String = "",
    val choices: List<String> = emptyList()
)

data class ArenaPlayer(
    val username: String = "",
    val displayName: String = "",
    val progress: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val damageDealt: Int = 0,
    val finishedAt: Long = 0L,
    val isReady: Boolean = true
)

data class DuoStreakState(
    val currentStreak: Int = 0,
    val lastIncrementDate: String = "", // yyyy-MM-dd
    val phamVinhLastCompletedDate: String = "",
    val phamHanhLastCompletedDate: String = ""
)

object ArenaMode {
    const val RACE_1V1 = "RACE_1V1"
    const val COOP_BOSS_RAID = "COOP_BOSS_RAID"
}

object ArenaStatus {
    const val WAITING = "WAITING"
    const val COUNTDOWN = "COUNTDOWN"
    const val RACING = "RACING"
    const val FINISHED = "FINISHED"
}
