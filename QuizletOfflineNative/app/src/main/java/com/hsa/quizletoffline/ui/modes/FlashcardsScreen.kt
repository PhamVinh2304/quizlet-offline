package com.hsa.quizletoffline.ui.modes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SlowMotionVideo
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.domain.Sm2Scheduler
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber
import com.hsa.quizletoffline.util.TtsManager
import kotlin.math.roundToInt

/**
 * Mode 1: Flashcards — 3D Flip (graphicsLayer), Tinder-style Swipe Sorting,
 * Shuffle, Auto-TTS (Normal 1.0f / Slow 0.65f), Skill 1 Word Family & Root X-Ray.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
    deckId: Long,
    activeUsername: String,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    var deckTitle by remember { mutableStateOf("Thẻ ghi nhớ") }
    var cards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var knowCount by remember { mutableIntStateOf(0) }
    var learningCount by remember { mutableIntStateOf(0) }
    var autoTts by remember { mutableStateOf(true) }
    var slowMode by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(deckId) {
        val (title, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        deckTitle = title
        cards = loaded
    }

    val currentCard = cards.getOrNull(index)
    LaunchedEffect(index, cards, autoTts) {
        if (autoTts && currentCard != null) {
            ttsManager.speak(currentCard.term, slowMode = slowMode)
        }
    }

    fun answerCard(known: Boolean) {
        val card = cards.getOrNull(index) ?: return
        val quality = if (known) Sm2Scheduler.QUALITY_GOOD else Sm2Scheduler.QUALITY_AGAIN
        mainViewModel.recordReview(card, quality, "FLASHCARDS", activeUsername)
        if (known) knowCount++ else learningCount++
        isFlipped = false
        dragOffsetX = 0f
        index++
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(350),
        label = "card_flip"
    )
    val density = LocalDensity.current.density

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (cards.isEmpty()) deckTitle else "${(index + 1).coerceAtMost(cards.size)} / ${cards.size}",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = { slowMode = !slowMode }) {
                        Icon(
                            Icons.Default.SlowMotionVideo,
                            contentDescription = "Chế độ đọc chậm",
                            tint = if (slowMode) StarAmber else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = {
                        cards = cards.shuffled()
                        index = 0
                        isFlipped = false
                        knowCount = 0
                        learningCount = 0
                    }) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Trộn thẻ")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (cards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Không có thẻ nào để học.")
            }
            return@Scaffold
        }

        if (index >= cards.size) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Hoàn thành vòng thẻ!", style = MaterialTheme.typography.headlineMedium, color = MintGreen)
                Spacer(modifier = Modifier.height(12.dp))
                Text("Đã biết: $knowCount • Đang học: $learningCount", fontSize = 16.sp)
                Spacer(modifier = Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = {
                        index = 0
                        knowCount = 0
                        learningCount = 0
                        isFlipped = false
                    }) { Text("Học lại") }
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                    ) { Text("Xong", color = Color.White) }
                }
            }
            return@Scaffold
        }

        val card = currentCard!!
        val swipeBorderColor = when {
            dragOffsetX > 60f -> MintGreen
            dragOffsetX < -60f -> CoralRed
            isFlipped -> CyanAccent
            else -> QuizletIndigo
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Đang học: $learningCount", color = CoralRed, fontWeight = FontWeight.Bold)
                Text("Đã biết: $knowCount", color = MintGreen, fontWeight = FontWeight.Bold)
            }

            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / cards.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = QuizletIndigo,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // 3D Flippable & Swipeable Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(390.dp)
                        .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                        .pointerInput(index) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    when {
                                        dragOffsetX > 160f -> answerCard(true)
                                        dragOffsetX < -160f -> answerCard(false)
                                        else -> dragOffsetX = 0f
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragOffsetX += dragAmount
                                }
                            )
                        }
                        .graphicsLayer {
                            rotationY = rotation
                            rotationZ = (dragOffsetX / 35f).coerceIn(-12f, 12f)
                            cameraDistance = 12f * density
                        }
                        .border(2.dp, swipeBorderColor, RoundedCornerShape(24.dp))
                        .clickable { isFlipped = !isFlipped },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    if (rotation <= 90f) {
                        // FRONT FACE
                        Box(modifier = Modifier.fillMaxSize().padding(22.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "THUẬT NGỮ ${if (card.partOfSpeech.isNotBlank()) "• ${card.partOfSpeech}" else ""}",
                                    color = QuizletIndigo,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                IconButton(onClick = { ttsManager.speak(card.term, slowMode = slowMode) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Đọc")
                                }
                            }
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    card.term,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                if (card.ipa.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(card.ipa, fontSize = 16.sp, color = CyanAccent)
                                }
                            }
                            Text(
                                "Chạm để lật • Vuốt phải (Biết) / Vuốt trái (Đang học)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    } else {
                        // BACK FACE (mirrored back upright)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationY = 180f }
                                .padding(22.dp)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("ĐỊNH NGHĨA", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(
                                    card.definition,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                if (card.englishDefinition.isNotBlank()) {
                                    Text(
                                        card.englishDefinition,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (card.exampleSentence.isNotBlank()) {
                                    Text(
                                        "\"${card.exampleSentence}\"",
                                        fontSize = 13.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = CyanAccent,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (card.rootOrigin.isNotBlank() || card.wordFamily.isNotBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(10.dp)
                                    ) {
                                        if (card.rootOrigin.isNotBlank()) {
                                            Text("Gốc từ: ${card.rootOrigin}", fontSize = 11.sp, color = StarAmber, fontWeight = FontWeight.Bold)
                                        }
                                        if (card.wordFamily.isNotBlank()) {
                                            Text("Word Family: ${card.wordFamily}", fontSize = 11.sp, color = CyanAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Swipe Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { answerCard(false) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = CoralRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đang học", color = CoralRed, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { answerCard(true) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đã biết", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
