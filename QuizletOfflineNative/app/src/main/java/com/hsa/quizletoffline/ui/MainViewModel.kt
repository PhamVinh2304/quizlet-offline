package com.hsa.quizletoffline.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.data.local.entity.FolderEntity
import com.hsa.quizletoffline.data.local.entity.StudySetEntity
import com.hsa.quizletoffline.data.local.entity.StudySetWithCards
import com.hsa.quizletoffline.data.remote.DuoStreakState
import com.hsa.quizletoffline.data.remote.FirebaseArenaRepository
import com.hsa.quizletoffline.data.remote.WordAutoFillResult
import com.hsa.quizletoffline.data.repository.QuizletRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    val repository: QuizletRepository,
    val arenaRepository: FirebaseArenaRepository
) : ViewModel() {

    val allSets: StateFlow<List<StudySetWithCards>> = repository.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFolders: StateFlow<List<FolderEntity>> = repository.observeAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueCards: StateFlow<List<FlashcardEntity>> = repository.observeDueCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Skill 4: Auto Error Vault */
    val errorVaultCards: StateFlow<List<FlashcardEntity>> = repository.observeErrorVaultCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayReviewCount: StateFlow<Int> = repository.observeTodayReviewCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Skill 3: Shared Duo Streak (Phạm Vinh & Phạm Hạnh) */
    val duoStreak: StateFlow<DuoStreakState> = arenaRepository.observeDuoStreak()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DuoStreakState())

    fun observeSet(setId: Long): Flow<StudySetWithCards?> = repository.observeSetById(setId)

    fun toggleStar(cardId: Long, starred: Boolean) {
        viewModelScope.launch { repository.toggleStar(cardId, starred) }
    }

    fun deleteSet(setId: Long) {
        viewModelScope.launch { repository.deleteStudySet(setId) }
    }

    fun resetProgress(setId: Long) {
        viewModelScope.launch { repository.resetSetProgress(setId) }
    }

    fun createFolder(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.insertFolder(name, description) }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch { repository.deleteFolder(folder) }
    }

    fun recordReview(
        card: FlashcardEntity,
        quality: Int,
        modeName: String,
        activeUsername: String
    ) {
        viewModelScope.launch {
            repository.recordCardReview(card, quality, modeName)
            // Skill 3: After completing daily SM-2 goal (>= 5 reviews today), sync Shared Duo Streak
            if (todayReviewCount.value + 1 >= 5 && activeUsername.isNotBlank()) {
                arenaRepository.markDailyGoalCompleted(activeUsername)
            }
        }
    }

    fun recordHighScore(
        setId: Long,
        modeName: String,
        score: Int,
        accuracyPercent: Int,
        durationMillis: Long
    ) {
        if (setId <= 0L) return
        viewModelScope.launch {
            repository.recordHighScore(setId, modeName, score, accuracyPercent, durationMillis)
        }
    }

    suspend fun saveStudySet(studySet: StudySetEntity, cards: List<FlashcardEntity>): Long =
        repository.saveStudySetWithCards(studySet, cards)

    suspend fun lookupAutoFill(term: String): WordAutoFillResult? =
        repository.lookupSmartAutoFill(term)

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun importBackupJson(json: String): Boolean = repository.importBackupJson(json)

    suspend fun resolveCardsForDeckId(deckId: Long): Pair<String, List<FlashcardEntity>> {
        return when (deckId) {
            DECK_ID_DUE_TODAY -> "Cần ôn hôm nay (SM-2)" to repository.getDueCardsOnce()
            DECK_ID_ERROR_VAULT -> "Error Vault (Từ hay sai)" to repository.getErrorVaultCardsOnce()
            else -> {
                val set = repository.getSetOnce(deckId)
                (set?.studySet?.title ?: "Học phần") to (set?.cards ?: emptyList())
            }
        }
    }

    companion object {
        const val DECK_ID_DUE_TODAY = -1L
        const val DECK_ID_ERROR_VAULT = -2L
    }
}
