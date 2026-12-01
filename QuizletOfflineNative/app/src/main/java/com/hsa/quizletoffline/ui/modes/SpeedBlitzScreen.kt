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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Mode 7: Speed Blitz 60s — 60-second True/False rapid-fire arcade mode with combo multipliers (x2, x3, x4).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedBlitzScreen(
    deckId: Long,
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    var cards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var secondsLeft by remember { mutableIntStateOf(60) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var totalAttempts by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var isOver by remember { mutableStateOf(false) }

    var promptCard by remember { mutableStateOf<FlashcardEntity?>(null) }
    var shownDef by remember { mutableStateOf("") }
    var isPairTrue by remember { mutableStateOf(true) }

    fun nextRound(pool: List<FlashcardEntity>) {
        if (pool.isEmpty()) return
        val card = pool.random()
        val makeTrue = Random.nextBoolean() || pool.size < 2
        val def = if (makeTrue) card.definition
        else pool.filter { it.id != card.id }.random().definition
        promptCard = card
        shownDef = def
        isPairTrue = (def == card.definition)
    }

    fun restart() {
        secondsLeft = 60
        score = 0
        streak = 0
        correctCount = 0
        totalAttempts = 0
        isOver = false
        isRunning = cards.isNotEmpty()
        nextRound(cards)
    }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        cards = loaded
        if (loaded.isNotEmpty()) {
            isRunning = true
            nextRound(loaded)
        }
    }

    LaunchedEffect(isRunning) {
        while (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (isRunning && secondsLeft <= 0) {
            isRunning = false
            isOver = true
            val acc = if (totalAttempts > 0) (correctCount * 100) / totalAttempts else 0
            mainViewModel.recordHighScore(deckId, "SPEED_BLITZ", score, acc, 60_000L)
        }
    }

    val multiplier = when {
        streak >= 9 -> 4
        streak >= 6 -> 3
        streak >= 3 -> 2
        else -> 1
    }

    fun answer(userSaysTrue: Boolean) {
        if (!isRunning) return
        totalAttempts++
        if (userSaysTrue == isPairTrue) {
            streak++
            correctCount++
            score += 100 * multiplier
        } else {
            streak = 0
        }
        nextRound(cards)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Speed Blitz 60s", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    Text(
                        "${secondsLeft}s",
                        color = if (secondsLeft <= 10) CoralRed else StarAmber,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isOver) {
            val acc = if (totalAttempts > 0) (correctCount * 100) / totalAttempts else 0
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("HẾT 60 GIÂY!", style = MaterialTheme.typography.headlineMedium, color = StarAmber)
                Spacer(modifier = Modifier.height(10.dp))
                Text("$score điểm", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = CyanAccent)
                Text("Đúng $correctCount/$totalAttempts câu ($acc%)", fontSize = 16.sp)
                Spacer(modifier = Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { restart() }) { Text("Chơi lại") }
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)) {
                        Text("Xong", color = Color.White)
                    }
                }
            }
            return@Scaffold
        }

        val card = promptCard ?: return@Scaffold

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LinearProgressIndicator(
                progress = { secondsLeft / 60f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = if (secondsLeft <= 10) CoralRed else StarAmber,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ĐIỂM: $score", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "COMBO x$multiplier (Chuỗi $streak)",
                    color = if (multiplier > 1) StarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(card.term, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Text("=", fontSize = 22.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
                        Text(shownDef, fontSize = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = { answer(false) },
                    modifier = Modifier.weight(1f).height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRed)
                ) {
                    Text("SAI", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                Button(
                    onClick = { answer(true) },
                    modifier = Modifier.weight(1f).height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                ) {
                    Text("ĐÚNG", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}
