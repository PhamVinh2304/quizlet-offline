package com.hsa.quizletoffline.ui.modes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.domain.CharacterDiffSegment
import com.hsa.quizletoffline.domain.DiffType
import com.hsa.quizletoffline.domain.LevenshteinHelper
import com.hsa.quizletoffline.domain.Sm2Scheduler
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber
import com.hsa.quizletoffline.util.TtsManager

/**
 * Mode 5: Spell / Dictation — Audio-first dictation with Normal (1.0f) & Slow (0.65f) TTS
 * and character-by-character diff highlights.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpellScreen(
    deckId: Long,
    activeUsername: String,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    var cards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    var isExact by remember { mutableStateOf(false) }
    var diffSegments by remember { mutableStateOf<List<CharacterDiffSegment>>(emptyList()) }
    var useUk by remember { mutableStateOf(false) }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        cards = loaded.shuffled()
    }

    val current = cards.getOrNull(index)
    LaunchedEffect(index, cards) {
        if (current != null) {
            ttsManager.speak(current.term, useUkAccent = useUk, slowMode = false)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nghe chép (Spell) • ${(index + 1).coerceAtMost(cards.size)}/${cards.size}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = { useUk = !useUk },
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Text(if (useUk) "UK" else "US", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (cards.isEmpty() || index >= cards.size) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Hoàn thành bài nghe chép chính tả!", style = MaterialTheme.typography.headlineMedium, color = MintGreen)
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)) {
                    Text("Quay lại", color = Color.White)
                }
            }
            return@Scaffold
        }

        val card = current!!

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Nghe phát âm và gõ lại từ tiếng Anh:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Text(card.definition, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (card.ipa.isNotBlank()) {
                        Text(card.ipa, color = CyanAccent, fontSize = 14.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { ttsManager.speak(card.term, useUkAccent = useUk, slowMode = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đọc 1.0x", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { ttsManager.speak(card.term, useUkAccent = useUk, slowMode = true) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = StarAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Chậm 0.65x", color = StarAmber)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                enabled = !checked,
                label = { Text("Gõ chính xác những gì bạn nghe được...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            if (checked) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (isExact) "Chính xác tuyệt đối!" else "So sánh từng ký tự (Character Diff):",
                            fontWeight = FontWeight.Bold,
                            color = if (isExact) MintGreen else CoralRed
                        )
                        val annotated = buildAnnotatedString {
                            diffSegments.forEach { seg ->
                                when (seg.type) {
                                    DiffType.MATCH -> withStyle(SpanStyle(color = MintGreen, fontWeight = FontWeight.Bold)) {
                                        append(seg.char)
                                    }
                                    DiffType.WRONG -> withStyle(SpanStyle(color = CoralRed, fontWeight = FontWeight.ExtraBold)) {
                                        append(seg.char)
                                    }
                                    DiffType.MISSING -> withStyle(SpanStyle(color = StarAmber, textDecoration = TextDecoration.Underline)) {
                                        append(seg.char)
                                    }
                                    DiffType.EXTRA -> withStyle(SpanStyle(color = CoralRed, textDecoration = TextDecoration.LineThrough)) {
                                        append(seg.char)
                                    }
                                }
                            }
                        }
                        Text(annotated, fontSize = 22.sp, letterSpacing = 1.sp)
                        Text("Đáp án chuẩn: ${card.term}", color = MintGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (!checked) {
                Button(
                    onClick = {
                        checked = true
                        isExact = LevenshteinHelper.normalize(typed) == LevenshteinHelper.normalize(card.term)
                        diffSegments = LevenshteinHelper.computeCharacterDiff(card.term, typed)
                        val q = if (isExact) Sm2Scheduler.QUALITY_GOOD else Sm2Scheduler.QUALITY_AGAIN
                        mainViewModel.recordReview(card, q, "SPELL", activeUsername)
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                ) {
                    Text("Kiểm tra chính tả", fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else {
                Button(
                    onClick = {
                        index++
                        typed = ""
                        checked = false
                        diffSegments = emptyList()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                ) {
                    Text("Từ tiếp theo →", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
