package com.hsa.quizletoffline.ui.modes

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

private enum class ExamType { TRUE_FALSE, MULTIPLE_CHOICE, MATCHING, WRITTEN }

private data class ExamItem(
    val id: Int,
    val type: ExamType,
    val card: FlashcardEntity,
    val prompt: String,
    val expectedAnswer: String,
    val tfShownDef: String = "",
    val tfIsTrue: Boolean = true,
    val choices: List<String> = emptyList()
)

/**
 * Mode 3: Test — Configurable 4-type exam (True/False, Smart Multiple Choice, Matching, Written)
 * with instant grading & SM-2 / Error Vault recording.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestScreen(
    deckId: Long,
    activeUsername: String,
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    var allCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var enableTf by remember { mutableStateOf(true) }
    var enableMc by remember { mutableStateOf(true) }
    var enableMatch by remember { mutableStateOf(true) }
    var enableWritten by remember { mutableStateOf(true) }
    var started by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    var items by remember { mutableStateOf<List<ExamItem>>(emptyList()) }
    val answers = remember { mutableStateMapOf<Int, String>() }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        allCards = loaded
    }

    fun generateExam() {
        val activeTypes = buildList {
            if (enableTf) add(ExamType.TRUE_FALSE)
            if (enableMc) add(ExamType.MULTIPLE_CHOICE)
            if (enableMatch) add(ExamType.MATCHING)
            if (enableWritten) add(ExamType.WRITTEN)
        }.ifEmpty { listOf(ExamType.MULTIPLE_CHOICE) }

        val shuffled = allCards.shuffled().take(12)
        val built = shuffled.mapIndexed { idx, card ->
            val type = activeTypes[idx % activeTypes.size]
            when (type) {
                ExamType.TRUE_FALSE -> {
                    val isTrue = idx % 2 == 0 || allCards.size < 2
                    val shown = if (isTrue) card.definition
                    else allCards.filter { it.id != card.id }.random().definition
                    ExamItem(
                        id = idx,
                        type = type,
                        card = card,
                        prompt = card.term,
                        expectedAnswer = if (shown == card.definition) "Đúng" else "Sai",
                        tfShownDef = shown,
                        tfIsTrue = shown == card.definition
                    )
                }

                ExamType.MULTIPLE_CHOICE, ExamType.MATCHING -> {
                    // Skill 5 Smart Distractors
                    val opts = LevenshteinHelper.generateSmartChoices(card, allCards, 4, answerWithTerm = false)
                    ExamItem(
                        id = idx,
                        type = type,
                        card = card,
                        prompt = card.term,
                        expectedAnswer = card.definition,
                        choices = opts
                    )
                }

                ExamType.WRITTEN -> {
                    ExamItem(
                        id = idx,
                        type = type,
                        card = card,
                        prompt = card.definition,
                        expectedAnswer = card.term
                    )
                }
            }
        }
        answers.clear()
        items = built
        submitted = false
        started = true
    }

    fun isItemCorrect(item: ExamItem): Boolean {
        val ans = answers[item.id].orEmpty()
        return if (item.type == ExamType.WRITTEN) {
            LevenshteinHelper.isCloseEnough(item.expectedAnswer, ans, allowTypo = false)
        } else {
            ans == item.expectedAnswer
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kiểm tra (Test)", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (!started) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Cấu hình đề kiểm tra", style = MaterialTheme.typography.headlineMedium)
                Text("Chọn các dạng câu hỏi có trong đề (${allCards.size} thẻ sẵn sàng):", color = MaterialTheme.colorScheme.onSurfaceVariant)

                ConfigToggleRow("Đúng / Sai (True/False)", enableTf) { enableTf = it }
                ConfigToggleRow("Nhiều lựa chọn thông minh (Smart MC)", enableMc) { enableMc = it }
                ConfigToggleRow("Ghép nghĩa nhanh (Matching)", enableMatch) { enableMatch = it }
                ConfigToggleRow("Tự luận gõ từ (Written)", enableWritten) { enableWritten = it }

                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { generateExam() },
                    enabled = allCards.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                ) {
                    Text("Bắt đầu làm bài", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                }
            }
            return@Scaffold
        }

        val correctTotal = if (submitted) items.count { isItemCorrect(it) } else 0
        val percent = if (items.isNotEmpty()) (correctTotal * 100) / items.size else 0

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (submitted) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (percent >= 70) MintGreen.copy(alpha = 0.16f) else CoralRed.copy(alpha = 0.16f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("$percent%", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = if (percent >= 70) MintGreen else CoralRed)
                            Text("Đúng $correctTotal / ${items.size} câu", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { generateExam() }) { Text("Đề mới") }
                                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)) {
                                    Text("Xong", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
                val ok = submitted && isItemCorrect(item)
                val border = when {
                    !submitted -> Color.Transparent
                    ok -> MintGreen
                    else -> CoralRed
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, border, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Câu ${idx + 1} • ${item.type.name}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent
                        )
                        Text(item.prompt, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                        when (item.type) {
                            ExamType.TRUE_FALSE -> {
                                Text("Nghĩa hiển thị: \"${item.tfShownDef}\"", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("Đúng", "Sai").forEach { label ->
                                        FilterChip(
                                            selected = answers[item.id] == label,
                                            onClick = { if (!submitted) answers[item.id] = label },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            ExamType.MULTIPLE_CHOICE, ExamType.MATCHING -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.choices.forEach { opt ->
                                        val selected = answers[item.id] == opt
                                        OutlinedButton(
                                            onClick = { if (!submitted) answers[item.id] = opt },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (selected) QuizletIndigo.copy(alpha = 0.22f) else Color.Transparent
                                            )
                                        ) {
                                            Text(opt, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }

                            ExamType.WRITTEN -> {
                                OutlinedTextField(
                                    value = answers[item.id].orEmpty(),
                                    onValueChange = { if (!submitted) answers[item.id] = it },
                                    enabled = !submitted,
                                    label = { Text("Gõ thuật ngữ tiếng Anh...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (submitted && !ok) {
                            Text("Đáp án đúng: ${item.expectedAnswer}", color = MintGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            if (!submitted) {
                item {
                    Button(
                        onClick = {
                            submitted = true
                            val scoreCount = items.count { isItemCorrect(it) }
                            val pct = if (items.isNotEmpty()) (scoreCount * 100) / items.size else 0
                            items.forEach { q ->
                                val qVal = if (isItemCorrect(q)) Sm2Scheduler.QUALITY_GOOD else Sm2Scheduler.QUALITY_AGAIN
                                mainViewModel.recordReview(q.card, qVal, "TEST", activeUsername)
                            }
                            mainViewModel.recordHighScore(deckId, "TEST", pct, pct, 0L)
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                    ) {
                        Text("NỘP BÀI & CHẤM ĐIỂM", fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Switch(checked = checked, onCheckedChange = onChecked)
        }
    }
}
