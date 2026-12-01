package com.hsa.quizletoffline.data.remote

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.domain.LevenshteinHelper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import kotlin.random.Random

/**
 * Firebase Realtime Database repository powering:
 * - Mode 10: Real-Time Multiplayer Arena (1v1 / Group Wi-Fi Race)
 * - Skill 3: Co-op Boss Raid (Shared Boss HP Bar with 180s timer)
 * - Skill 3: Shared Duo Streak (Phạm Vinh & Phạm Hạnh synced at /duo_streak)
 */
class FirebaseArenaRepository {

    private fun rootRef(): DatabaseReference? = runCatching {
        FirebaseDatabase.getInstance().reference
    }.getOrNull()

    private fun roomsRef(): DatabaseReference? = rootRef()?.child("rooms")

    private fun duoStreakRef(): DatabaseReference? = rootRef()?.child("duo_streak")

    // --- Mode 10 & Skill 3: Host / Join / Play Arena Room ---

    suspend fun createRoom(
        hostUsername: String,
        hostDisplayName: String,
        setTitle: String,
        cards: List<FlashcardEntity>,
        mode: String
    ): Result<String> = runCatching {
        val ref = roomsRef() ?: error("Firebase chưa được cấu hình (kiểm tra google-services.json).")
        val roomCode = Random.nextInt(100000, 999999).toString()

        val selectedCards = if (mode == ArenaMode.COOP_BOSS_RAID) {
            cards.shuffled().take(20)
        } else {
            cards.shuffled().take(10)
        }

        // Uses Skill 5: Smart Distractor Engine to build challenging confusable choices!
        val questions = selectedCards.mapIndexed { idx, card ->
            ArenaQuestion(
                index = idx,
                prompt = card.term,
                ipa = card.ipa,
                correctAnswer = card.definition,
                choices = LevenshteinHelper.generateSmartChoices(
                    targetCard = card,
                    allCards = cards,
                    choiceCount = 4,
                    answerWithTerm = false
                )
            )
        }

        val hostPlayer = ArenaPlayer(
            username = hostUsername,
            displayName = hostDisplayName,
            progress = 0,
            correctCount = 0,
            wrongCount = 0,
            damageDealt = 0,
            finishedAt = 0L,
            isReady = true
        )

        val bossHp = (questions.size * 60).coerceAtLeast(600)
        val room = ArenaRoom(
            roomCode = roomCode,
            hostUsername = hostUsername,
            setTitle = setTitle,
            mode = mode,
            status = ArenaStatus.WAITING,
            createdAt = System.currentTimeMillis(),
            startedAt = 0L,
            bossMaxHp = bossHp,
            bossCurrentHp = bossHp,
            bossTimeLimitSeconds = 180,
            questions = questions,
            players = mapOf(hostUsername to hostPlayer)
        )

        ref.child(roomCode).setValue(room).await()
        roomCode
    }

    suspend fun joinRoom(
        roomCode: String,
        username: String,
        displayName: String
    ): Result<ArenaRoom> = runCatching {
        val ref = roomsRef() ?: error("Firebase chưa được cấu hình.")
        val snapshot = ref.child(roomCode).get().await()
        val room = snapshot.getValue(ArenaRoom::class.java)
            ?: error("Không tìm thấy phòng $roomCode")

        val player = ArenaPlayer(
            username = username,
            displayName = displayName,
            progress = 0,
            correctCount = 0,
            wrongCount = 0,
            damageDealt = 0,
            finishedAt = 0L,
            isReady = true
        )
        ref.child(roomCode).child("players").child(username).setValue(player).await()
        room
    }

    fun observeRoom(roomCode: String): Flow<ArenaRoom?> = callbackFlow {
        val ref = roomsRef()?.child(roomCode)
        if (ref == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(ArenaRoom::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun startCountdown(roomCode: String) = runCatching {
        roomsRef()?.child(roomCode)?.child("status")?.setValue(ArenaStatus.COUNTDOWN)?.await()
    }

    suspend fun startRacing(roomCode: String) = runCatching {
        val updates = mapOf(
            "status" to ArenaStatus.RACING,
            "startedAt" to System.currentTimeMillis()
        )
        roomsRef()?.child(roomCode)?.updateChildren(updates)?.await()
    }

    suspend fun submitAnswer(
        roomCode: String,
        username: String,
        isCorrect: Boolean,
        newProgress: Int,
        newCorrect: Int,
        newWrong: Int,
        totalQuestions: Int,
        isBossRaid: Boolean
    ) = runCatching {
        val roomRef = roomsRef()?.child(roomCode) ?: return@runCatching
        val finishedAt = if (!isBossRaid && newProgress >= totalQuestions) {
            System.currentTimeMillis()
        } else {
            0L
        }

        val playerUpdates = mutableMapOf<String, Any>(
            "progress" to newProgress,
            "correctCount" to newCorrect,
            "wrongCount" to newWrong
        )
        if (finishedAt > 0L) {
            playerUpdates["finishedAt"] = finishedAt
        }
        if (isBossRaid && isCorrect) {
            playerUpdates["damageDealt"] = newCorrect * 50
        }
        roomRef.child("players").child(username).updateChildren(playerUpdates).await()

        // Skill 3: Co-op Boss Raid atomic Boss HP depletion
        if (isBossRaid && isCorrect) {
            roomRef.child("bossCurrentHp").runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val hp = currentData.getValue(Int::class.java) ?: return Transaction.success(currentData)
                    currentData.value = (hp - 50).coerceAtLeast(0)
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    val remaining = snapshot?.getValue(Int::class.java) ?: 1
                    if (remaining <= 0) {
                        roomRef.child("status").setValue(ArenaStatus.FINISHED)
                    }
                }
            })
        }
    }

    suspend fun finishRoom(roomCode: String) = runCatching {
        roomsRef()?.child(roomCode)?.child("status")?.setValue(ArenaStatus.FINISHED)?.await()
    }

    suspend fun rematchRoom(roomCode: String, currentRoom: ArenaRoom) = runCatching {
        val roomRef = roomsRef()?.child(roomCode) ?: return@runCatching
        val resetPlayers = currentRoom.players.mapValues { (_, p) ->
            p.copy(progress = 0, correctCount = 0, wrongCount = 0, damageDealt = 0, finishedAt = 0L)
        }
        val updates = mapOf(
            "status" to ArenaStatus.WAITING,
            "startedAt" to 0L,
            "bossCurrentHp" to currentRoom.bossMaxHp,
            "questions" to currentRoom.questions.shuffled().mapIndexed { idx, q -> q.copy(index = idx) },
            "players" to resetPlayers
        )
        roomRef.updateChildren(updates).await()
    }

    // --- Skill 3: Shared Duo Streak (Phạm Vinh & Phạm Hạnh at /duo_streak) ---

    fun observeDuoStreak(): Flow<DuoStreakState> = callbackFlow {
        val ref = duoStreakRef()
        if (ref == null) {
            trySend(DuoStreakState())
            close()
            return@callbackFlow
        }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val state = snapshot.getValue(DuoStreakState::class.java) ?: DuoStreakState()
                trySend(state)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(DuoStreakState())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun markDailyGoalCompleted(username: String) = runCatching {
        val ref = duoStreakRef() ?: return@runCatching
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()

        ref.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                val current = currentData.getValue(DuoStreakState::class.java) ?: DuoStreakState()
                val updatedVinh = if (username == "PhamVinh2304") today else current.phamVinhLastCompletedDate
                val updatedHanh = if (username == "PhamHanh2304") today else current.phamHanhLastCompletedDate

                var streak = current.currentStreak
                var lastInc = current.lastIncrementDate

                // Both Phạm Vinh and Phạm Hạnh finished today's SM-2 goal!
                if (updatedVinh == today && updatedHanh == today && lastInc != today) {
                    streak = if (lastInc == yesterday || streak == 0) streak + 1 else 1
                    lastInc = today
                }

                currentData.value = DuoStreakState(
                    currentStreak = streak,
                    lastIncrementDate = lastInc,
                    phamVinhLastCompletedDate = updatedVinh,
                    phamHanhLastCompletedDate = updatedHanh
                )
                return Transaction.success(currentData)
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {}
        })
    }
}
