package com.hsa.quizletoffline.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.hsa.quizletoffline.ui.theme.ArenaPurple
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber

/**
 * Mode 6: Context Cloze + Skill 1 Word Form Drill!
 * - Masks the target word inside its example sentence ("_______").
 * - Supports Word Bank chips OR Typing input.
 * - Skill 1 Word Form Drill toggle appends the root word in parentheses e.g. "(PREDICT)"
 *   and requires typing the exact grammatical derivative, then reveals Word Family & Root X-Ray!
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContextClozeScreen(
    deckId: Long,
    activeUsername: String,
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    var allCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var wordFormDrillEnabled by remember { mutableStateOf(false) }
    var useTypingMode by remember { mutableStateOf(false) }
    var typedAnswer by remember { mutableStateOf("") }
    var answered by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        allCards = loaded.shuffled()
    }

    val current = allCards.getOrNull(index)
    val wordBank = remember(index, allCards) {
        if (current == null) emptyList()
        else LevenshteinHelper.generateSmartChoices(current, allCards, 4, answerWithTerm = true)
    }

    fun maskSentence(card: FlashcardEntity, showRootCue: Boolean): String {
        val baseSentence = card.exampleSentence.ifBlank {
            "In academic English, \"${card.term}\" means: ${card.definition}."
        }
        val escaped = Regex.escape(card.term)
        val masked = if (Regex(escaped, RegexOption.IGNORE_CASE).containsMatchIn(baseSentence)) {
            baseSentence.replace(Regex(escaped, RegexOption.IGNORE_CASE), "_______")
        } else {
            val stem = card.term.take(card.term.length.coerceAtMost(5))
            baseSentence.replace(Regex("\\b${Regex.escape(stem)}\\w*", RegexOption.IGNORE_CASE), "_______")
        }
        return if (showRootCue) {
            val cue = LevenshteinHelper.extractWordFormCue(card)
            "$masked ($cue)"
        } else {
            masked
        }
    }

    fun evaluate(answer: String) {
        val card = current ?: return
        answered = true
        isCorrect = LevenshteinHelper.normalize(answer) == LevenshteinHelper.normalize(card.term)
        val q = if (isCorrect) Sm2Scheduler.QUALITY_GOOD else Sm2Scheduler.QUALITY_AGAIN
        mainViewModel.recordReview(card, q, if (wordFormDrillEnabled) "WORD_FORM_DRILL" else "CLOZE", activeUsername)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Điền từ & Word Form", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (allCards.isEmpty() || index >= allCards.size) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Hoàn thành bài Context Cloze!", style = MaterialTheme.typography.headlineMedium, color = MintGreen)
                Spacer(modifier = Modifier.height(18.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)) {
                    Text("Quay lại", color = Color.White)
                }
            }
            return@Scaffold
        }

        val card = current!!
        val mustType = wordFormDrillEnabled || useTypingMode

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Skill 1: Word Form Drill Toggle + Input Mode Toggle
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Word Form Drill (Skill 1)", fontWeight = FontWeight.Bold, color = ArenaPurple)
                            Text("Hiện từ gốc trong ngoặc (VD: PREDICT) và gõ dạng từ chuẩn", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = wordFormDrillEnabled, onCheckedChange = { wordFormDrillEnabled = it })
                    }
                    if (!wordFormDrillEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tự gõ đáp án (thay vì Word Bank)", fontSize = 13.sp)
                            Switch(checked = useTypingMode, onCheckedChange = { useTypingMode = it })
                        }
                    }
                }
            }

            // Cloze Sentence Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Câu ${index + 1}/${allCards.size} • Gợi ý nghĩa: ${card.definition}",
                        fontSize = 12.sp,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = maskSentence(card, wordFormDrillEnabled),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 28.sp
                    )
                }
            }

            if (mustType) {
                OutlinedTextField(
                    value = typedAnswer,
                    onValueChange = { typedAnswer = it },
                    enabled = !answered,
                    label = { Text(if (wordFormDrillEnabled) "Gõ dạng từ chính xác (derivative)..." else "Gõ từ còn thiếu...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                if (!answered) {
                    Button(
                        onClick = { evaluate(typedAnswer) },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                    ) { Text("Kiểm tra", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            } else {
                Text("Chọn từ đúng trong Word Bank:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    wordBank.forEach { word ->
                        FilterChip(
                            selected = answered && word == card.term,
                            onClick = { if (!answered) evaluate(word) },
                            label = { Text(word, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }

            if (answered) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCorrect) MintGreen.copy(alpha = 0.16f) else CoralRed.copy(alpha = 0.16f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isCorrect) "Chính xác: ${card.term}!" else "Đáp án đúng: ${card.term}",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isCorrect) MintGreen else CoralRed
                        )
                        if (card.rootOrigin.isNotBlank() || card.wordFamily.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                    .padding(8.dp)
                            ) {
                                if (card.rootOrigin.isNotBlank()) {
                                    Text("Root X-Ray: ${card.rootOrigin}", fontSize = 12.sp, color = StarAmber, fontWeight = FontWeight.Bold)
                                }
                                if (card.wordFamily.isNotBlank()) {
                                    Text("Word Family: ${card.wordFamily}", fontSize = 12.sp, color = CyanAccent)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (answered) {
                Button(
                    onClick = {
                        index++
                        typedAnswer = ""
                        answered = false
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                ) { Text("Câu tiếp theo →", fontWeight = FontWeight.Bold, color = Color.White) }
            }
        }
    }
}
