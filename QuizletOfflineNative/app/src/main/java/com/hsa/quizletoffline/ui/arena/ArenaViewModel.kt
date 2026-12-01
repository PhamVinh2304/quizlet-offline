package com.hsa.quizletoffline.ui.arena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsa.quizletoffline.data.local.entity.StudySetWithCards
import com.hsa.quizletoffline.data.remote.ArenaMode
import com.hsa.quizletoffline.data.remote.ArenaRoom
import com.hsa.quizletoffline.data.remote.ArenaStatus
import com.hsa.quizletoffline.data.remote.FirebaseArenaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ArenaUiState(
    val selectedMode: String = ArenaMode.RACE_1V1,
    val roomCodeInput: String = "",
    val activeRoomCode: String? = null,
    val room: ArenaRoom? = null,
    val countdownValue: Int = 0,
    val bossRemainingSeconds: Int = 180,
    val isFrozenPenalty: Boolean = false,
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)

class ArenaViewModel(
    private val arenaRepository: FirebaseArenaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    private var roomObserverJob: Job? = null
    private var bossTimerJob: Job? = null

    fun selectMode(mode: String) {
        _uiState.value = _uiState.value.copy(selectedMode = mode, errorMessage = null)
    }

    fun onRoomCodeInputChanged(code: String) {
        _uiState.value = _uiState.value.copy(roomCodeInput = code.filter { it.isDigit() }.take(6), errorMessage = null)
    }

    fun hostRoom(
        username: String,
        displayName: String,
        studySet: StudySetWithCards
    ) {
        if (studySet.cards.size < 2) {
            _uiState.value = _uiState.value.copy(errorMessage = "Bộ thẻ cần ít nhất 2 thẻ để tạo phòng.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = arenaRepository.createRoom(
                hostUsername = username,
                hostDisplayName = displayName,
                setTitle = studySet.studySet.title,
                cards = studySet.cards,
                mode = _uiState.value.selectedMode
            )
            result.onSuccess { code ->
                _uiState.value = _uiState.value.copy(activeRoomCode = code, isLoading = false)
                observeRoom(code)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Không thể tạo phòng Firebase."
                )
            }
        }
    }

    fun joinRoom(username: String, displayName: String) {
        val code = _uiState.value.roomCodeInput.trim()
        if (code.length != 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập đủ 6 chữ số mã phòng.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = arenaRepository.joinRoom(code, username, displayName)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(activeRoomCode = code, isLoading = false)
                observeRoom(code)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Không thể tham gia phòng."
                )
            }
        }
    }

    private fun observeRoom(code: String) {
        roomObserverJob?.cancel()
        roomObserverJob = viewModelScope.launch {
            arenaRepository.observeRoom(code).collect { room ->
                val prevStatus = _uiState.value.room?.status
                _uiState.value = _uiState.value.copy(room = room)

                if (room != null) {
                    if (room.status == ArenaStatus.COUNTDOWN && prevStatus != ArenaStatus.COUNTDOWN) {
                        runCountdownVisual()
                    }
                    if (room.status == ArenaStatus.RACING && room.mode == ArenaMode.COOP_BOSS_RAID && prevStatus != ArenaStatus.RACING) {
                        startBossCountdown(code, room.bossTimeLimitSeconds)
                    }
                    if (room.status == ArenaStatus.FINISHED) {
                        bossTimerJob?.cancel()
                    }
                }
            }
        }
    }

    private fun runCountdownVisual() {
        viewModelScope.launch {
            for (n in 3 downTo 1) {
                _uiState.value = _uiState.value.copy(countdownValue = n)
                delay(1000L)
            }
            _uiState.value = _uiState.value.copy(countdownValue = 0)
        }
    }

    private fun startBossCountdown(code: String, limitSeconds: Int) {
        bossTimerJob?.cancel()
        bossTimerJob = viewModelScope.launch {
            var remaining = limitSeconds
            while (remaining > 0 && _uiState.value.room?.status == ArenaStatus.RACING) {
                _uiState.value = _uiState.value.copy(bossRemainingSeconds = remaining)
                delay(1000L)
                remaining--
            }
            if (remaining <= 0 && _uiState.value.room?.status == ArenaStatus.RACING) {
                arenaRepository.finishRoom(code)
            }
        }
    }

    fun startMatchAsHost() {
        val code = _uiState.value.activeRoomCode ?: return
        viewModelScope.launch {
            arenaRepository.startCountdown(code)
            delay(3100L)
            arenaRepository.startRacing(code)
        }
    }

    fun answerQuestion(username: String, selectedChoice: String) {
        val state = _uiState.value
        val room = state.room ?: return
        val code = state.activeRoomCode ?: return
        if (state.isFrozenPenalty || room.status != ArenaStatus.RACING) return

        val player = room.players[username] ?: return
        val isBossRaid = room.mode == ArenaMode.COOP_BOSS_RAID
        val qIdx = if (isBossRaid) {
            player.progress % room.questions.size.coerceAtLeast(1)
        } else {
            player.progress
        }
        val question = room.questions.getOrNull(qIdx) ?: return
        val isCorrect = selectedChoice == question.correctAnswer

        if (isCorrect) {
            val newProgress = player.progress + 1
            val newCorrect = player.correctCount + 1
            viewModelScope.launch {
                arenaRepository.submitAnswer(
                    roomCode = code,
                    username = username,
                    isCorrect = true,
                    newProgress = newProgress,
                    newCorrect = newCorrect,
                    newWrong = player.wrongCount,
                    totalQuestions = room.questions.size,
                    isBossRaid = isBossRaid
                )
                // If in Race 1v1 and all players finished, mark room FINISHED
                if (!isBossRaid && newProgress >= room.questions.size) {
                    val othersFinished = room.players.values
                        .filter { it.username != username }
                        .all { it.finishedAt > 0L }
                    if (othersFinished) {
                        arenaRepository.finishRoom(code)
                    }
                }
            }
        } else {
            // 1.5s freeze penalty with red shake
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(isFrozenPenalty = true)
                arenaRepository.submitAnswer(
                    roomCode = code,
                    username = username,
                    isCorrect = false,
                    newProgress = player.progress,
                    newCorrect = player.correctCount,
                    newWrong = player.wrongCount + 1,
                    totalQuestions = room.questions.size,
                    isBossRaid = isBossRaid
                )
                delay(1500L)
                _uiState.value = _uiState.value.copy(isFrozenPenalty = false)
            }
        }
    }

    fun rematch() {
        val code = _uiState.value.activeRoomCode ?: return
        val room = _uiState.value.room ?: return
        viewModelScope.launch {
            arenaRepository.rematchRoom(code, room)
        }
    }

    fun leaveRoom() {
        roomObserverJob?.cancel()
        bossTimerJob?.cancel()
        _uiState.value = ArenaUiState(selectedMode = _uiState.value.selectedMode)
    }

    override fun onCleared() {
        roomObserverJob?.cancel()
        bossTimerJob?.cancel()
        super.onCleared()
    }
}
