package com.hsa.quizletoffline.ui.modes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber
import com.hsa.quizletoffline.util.TtsManager
import kotlinx.coroutines.delay

/**
 * Mode 9: Hands-Free Audio Loop — Auto-plays:
 * English Term (2x) -> 2.5s Pause -> Vietnamese Definition & Example -> Next Card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioLoopScreen(
    deckId: Long,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    var cards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var slowMode by remember { mutableStateOf(false) }
    var useUk by remember { mutableStateOf(false) }
    var phaseText by remember { mutableStateOf("Sẵn sàng phát âm thanh tự động") }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        cards = loaded
    }

    DisposableEffect(Unit) {
        onDispose { ttsManager.stop() }
    }

    LaunchedEffect(isPlaying, index, slowMode, useUk, cards) {
        if (!isPlaying || cards.isEmpty()) return@LaunchedEffect
        val card = cards[index % cards.size]

        phaseText = "Đang đọc thuật ngữ (Lần 1/2)..."
        ttsManager.speakAndAwait(card.term, useUkAccent = useUk, slowMode = slowMode)
        delay(600L)

        phaseText = "Đang đọc thuật ngữ (Lần 2/2)..."
        ttsManager.speakAndAwait(card.term, useUkAccent = useUk, slowMode = slowMode)

        phaseText = "Nghỉ 2.5 giây để bạn nhẩm lại nghĩa..."
        delay(2500L)

        phaseText = "Đang đọc định nghĩa..."
        ttsManager.speakAndAwait(card.definition, forceVietnamese = true)

        if (card.exampleSentence.isNotBlank()) {
            delay(500L)
            phaseText = "Đang đọc câu ví dụ..."
            ttsManager.speakAndAwait(card.exampleSentence, useUkAccent = useUk, slowMode = slowMode)
        }

        delay(1000L)
        if (isPlaying) {
            index = (index + 1) % cards.size
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nghe rảnh tay (Audio Loop)", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        ttsManager.stop()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        val card = cards.getOrNull(index % cards.size.coerceAtLeast(1))
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = !useUk, onClick = { useUk = false }, label = { Text("Giọng US") })
                FilterChip(selected = useUk, onClick = { useUk = true }, label = { Text("Giọng UK") })
                FilterChip(selected = slowMode, onClick = { slowMode = !slowMode }, label = { Text("Chậm 0.65x") })
            }

            Icon(Icons.Default.Headphones, contentDescription = null, tint = MintGreen, modifier = Modifier.size(48.dp))
            Text(phaseText, color = StarAmber, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            if (card != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("${(index % cards.size) + 1} / ${cards.size}", color = CyanAccent, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(card.term, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        if (card.ipa.isNotBlank()) {
                            Text(card.ipa, fontSize = 16.sp, color = CyanAccent)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(card.definition, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        if (card.exampleSentence.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "\"${card.exampleSentence}\"",
                                fontSize = 13.sp,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                IconButton(onClick = {
                    if (cards.isNotEmpty()) {
                        ttsManager.stop()
                        index = if (index - 1 < 0) cards.lastIndex else index - 1
                    }
                }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Trước", modifier = Modifier.size(36.dp))
                }
                Button(
                    onClick = {
                        isPlaying = !isPlaying
                        if (!isPlaying) {
                            ttsManager.stop()
                            phaseText = "Đã tạm dừng"
                        }
                    },
                    modifier = Modifier.size(74.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Phát/Tạm dừng",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = {
                    if (cards.isNotEmpty()) {
                        ttsManager.stop()
                        index = (index + 1) % cards.size
                    }
                }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Tiếp", modifier = Modifier.size(36.dp))
                }
            }
        }
    }
}
