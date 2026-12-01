package com.hsa.quizletoffline.ui.modes

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.domain.LevenshteinHelper
import com.hsa.quizletoffline.domain.Sm2Scheduler
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.util.TtsManager

/**
 * Mode 2: Learn — Adaptive rounds of 7 cards:
 * Stage 0 -> Multiple Choice (powered by Skill 5 Smart Distractor Engine)
 * Stage 1 -> Written Recall with Typo Override ("Tôi đã đúng") & Mandatory Correction Re-type!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    deckId: Long,
    activeUsername: String,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    var allCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var roundCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    val masteryStage = remember { mutableStateMapOf<Long, Int>() } // 0 = MC, 1 = Written, 2 = Mastered
    var currentCard by remember { mutableStateOf<FlashcardEntity?>(null) }
    var choices by remember { mutableStateOf<List<String>>(emptyList()) }
    var answered by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }
    var needsCorrectionRetype by remember { mutableStateOf(false) }
    var correctionInput by remember { mutableStateOf("") }
    var isFinished by remember { mutableStateOf(false) }

    fun loadNextQuestion(cards: List<FlashcardEntity>, round: List<FlashcardEntity>) {
        val activePool = round.filter { (masteryStage[it.id] ?: 0) < 2 }
        if (activePool.isEmpty()) {
            // Pull next round of 7 unmastered cards
            val remaining = cards.filter { (masteryStage[it.id] ?: 0) < 2 }
            if (remaining.isEmpty()) {
                isFinished = true
                currentCard = null
                return
            }
            val nextBatch = remaining.take(7)
            roundCards = nextBatch
            loadNextQuestion(cards, nextBatch)
            return
        }
        val next = activePool.random()
        currentCard = next
        answered = false
        isCorrect = false
        typedInput = ""
        needsCorrectionRetype = false
        correctionInput = ""

        val stage = masteryStage[next.id] ?: 0
        if (stage == 0) {
            // Skill 5: Smart Distractor Engine prioritizes confusable pairs!
            choices = LevenshteinHelper.generateSmartChoices(
                targetCard = next,
                allCards = cards,
                choiceCount = 4,
                answerWithTerm = false
            )
            ttsManager.speak(next.term)
        }
    }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        allCards = loaded
        loaded.forEach { masteryStage[it.id] = 0 }
        val firstRound = loaded.take(7)
        roundCards = firstRound
        if (firstRound.isNotEmpty()) loadNextQuestion(loaded, firstRound)
    }

    fun submitAnswer(correct: Boolean, requireRetypeIfWrong: Boolean) {
        val card = currentCard ?: return
        answered = true
        isCorrect = correct
        val currentStage = masteryStage[card.id] ?: 0
        if (correct) {
            masteryStage[card.id] = (currentStage + 1).coerceAtMost(2)
            mainViewModel.recordReview(card, Sm2Scheduler.QUALITY_GOOD, "LEARN", activeUsername)
        } else {
            masteryStage[card.id] = 0
            needsCorrectionRetype = requireRetypeIfWrong
            mainViewModel.recordReview(card, Sm2Scheduler.QUALITY_AGAIN, "LEARN", activeUsername)
        }
    }

    val masteredCount = allCards.count { (masteryStage[it.id] ?: 0) >= 2 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Học (Learn) • $masteredCount/${allCards.size}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (allCards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Không có thẻ để học.")
            }
            return@Scaffold
        }

        if (isFinished) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("THÀNH THẠO 100%!", style = MaterialTheme.typography.headlineMedium, color = MintGreen)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Bạn đã hoàn thành toàn bộ ${allCards.size} thuật ngữ qua cả 2 vòng Trắc nghiệm & Tự luận.")
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                ) { Text("Quay lại học phần", color = Color.White) }
            }
            return@Scaffold
        }

        val card = currentCard ?: return@Scaffold
        val stage = masteryStage[card.id] ?: 0
        val isWrittenStage = stage == 1

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinearProgressIndicator(
                progress = { masteredCount.toFloat() / allCards.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = MintGreen,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Prompt Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (isWrittenStage) "VÒNG 2: GÕ THUẬT NGỮ (WRITTEN)" else "VÒNG 1: TRẮC NGHIỆM THÔNG MINH",
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        IconButton(onClick = { ttsManager.speak(card.term) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Đọc")
                        }
                    }
                    Text(
                        text = if (isWrittenStage) card.definition else card.term,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (!isWrittenStage && card.ipa.isNotBlank()) {
                        Text(card.ipa, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }

            if (!isWrittenStage) {
                // Stage 0: Multiple Choice
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    choices.forEach { option ->
                        val isOptionCorrect = option == card.definition
                        val borderColor = when {
                            answered && isOptionCorrect -> MintGreen
                            answered && !isCorrect -> CoralRed.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Card(
                            onClick = { if (!answered) submitAnswer(isOptionCorrect, false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, borderColor, RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = option,
                                modifier = Modifier.padding(16.dp),
                                fontWeight = FontWeight.SemiBold,
                                color = if (answered && isOptionCorrect) MintGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else {
                // Stage 1: Written Recall + Typo Override + Mandatory Correction Re-type
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = { typedInput = it },
                    enabled = !answered,
                    label = { Text("Gõ từ tiếng Anh tương ứng...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                if (!answered) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = { submitAnswer(false, true) }) {
                            Text("Không biết", color = CoralRed)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                val exact = LevenshteinHelper.isCloseEnough(card.term, typedInput, allowTypo = false)
                                submitAnswer(exact, !exact)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                        ) { Text("Kiểm tra", color = Color.White) }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCorrect) MintGreen.copy(alpha = 0.16f) else CoralRed.copy(alpha = 0.16f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isCorrect) "Chính xác!" else "Đáp án đúng: ${card.term}",
                                fontWeight = FontWeight.Bold,
                                color = if (isCorrect) MintGreen else CoralRed
                            )
                            if (!isCorrect) {
                                OutlinedButton(
                                    onClick = {
                                        // Typo Override
                                        isCorrect = true
                                        needsCorrectionRetype = false
                                        masteryStage[card.id] = 2
                                    }
                                ) {
                                    Text("Bỏ qua lỗi gõ: Tôi đã trả lời đúng")
                                }
                            }
                        }
                    }

                    if (needsCorrectionRetype) {
                        OutlinedTextField(
                            value = correctionInput,
                            onValueChange = {
                                correctionInput = it
                                if (LevenshteinHelper.normalize(it) == LevenshteinHelper.normalize(card.term)) {
                                    needsCorrectionRetype = false
                                }
                            },
                            label = { Text("Gõ lại chính xác \"${card.term}\" để tiếp tục") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (answered && !needsCorrectionRetype) {
                Button(
                    onClick = { loadNextQuestion(allCards, roundCards) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isCorrect) MintGreen else QuizletIndigo)
                ) {
                    Text("Tiếp tục →", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
