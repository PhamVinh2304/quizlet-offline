package com.hsa.quizletoffline.ui.modes

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MatchCell(
    val cellId: Int,
    val cardId: Long,
    val text: String,
    val isTerm: Boolean,
    val isMatched: Boolean = false
)

/**
 * Mode 4: Match — 3x4 Speed Grid (6 pairs) with millisecond timer & +1.0s mismatch penalty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchScreen(
    deckId: Long,
    mainViewModel: MainViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var sourceCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    val cells = remember { mutableStateListOf<MatchCell>() }
    var firstSelectedId by remember { mutableStateOf<Int?>(null) }
    var wrongPairIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    var penaltyMillis by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }

    fun startRound(cards: List<FlashcardEntity>) {
        val picked = cards.shuffled().take(6)
        val built = mutableListOf<MatchCell>()
        var cid = 0
        picked.forEach { c ->
            built.add(MatchCell(cid++, c.id, c.term, isTerm = true))
            built.add(MatchCell(cid++, c.id, c.definition, isTerm = false))
        }
        cells.clear()
        cells.addAll(built.shuffled())
        firstSelectedId = null
        wrongPairIds = emptySet()
        elapsedMillis = 0L
        penaltyMillis = 0L
        isFinished = false
        isRunning = picked.isNotEmpty()
    }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        sourceCards = loaded
        startRound(loaded)
    }

    LaunchedEffect(isRunning) {
        val start = System.currentTimeMillis()
        while (isRunning) {
            elapsedMillis = System.currentTimeMillis() - start
            delay(50L)
        }
    }

    val totalSec = (elapsedMillis + penaltyMillis) / 1000.0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ghép thẻ (Match)", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    Text(
                        text = String.format("%.2fs", totalSec),
                        color = if (wrongPairIds.isNotEmpty()) CoralRed else CyanAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (isFinished) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("HOÀN THÀNH GHÉP THẺ!", style = MaterialTheme.typography.headlineMedium, color = MintGreen)
                Spacer(modifier = Modifier.height(10.dp))
                Text(String.format("%.2f giây", totalSec), fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = CyanAccent)
                if (penaltyMillis > 0L) {
                    Text("(Bao gồm +${penaltyMillis / 1000}s phạt ghép sai)", color = CoralRed, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { startRound(sourceCards) }) { Text("Chơi lại") }
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)) {
                        Text("Xong", color = Color.White)
                    }
                }
            }
            return@Scaffold
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cells, key = { it.cellId }) { cell ->
                if (cell.isMatched) {
                    Box(modifier = Modifier.aspectRatio(0.85f))
                } else {
                    val isSelected = firstSelectedId == cell.cellId
                    val isWrong = cell.cellId in wrongPairIds
                    val borderColor = when {
                        isWrong -> CoralRed
                        isSelected -> QuizletIndigo
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Card(
                        modifier = Modifier
                            .aspectRatio(0.85f)
                            .border(2.dp, borderColor, RoundedCornerShape(14.dp))
                            .clickable(enabled = wrongPairIds.isEmpty()) {
                                val prevId = firstSelectedId
                                if (prevId == null) {
                                    firstSelectedId = cell.cellId
                                } else if (prevId == cell.cellId) {
                                    firstSelectedId = null
                                } else {
                                    val firstIdx = cells.indexOfFirst { it.cellId == prevId }
                                    val secondIdx = cells.indexOfFirst { it.cellId == cell.cellId }
                                    if (firstIdx >= 0 && secondIdx >= 0) {
                                        val first = cells[firstIdx]
                                        val second = cells[secondIdx]
                                        if (first.cardId == second.cardId && first.isTerm != second.isTerm) {
                                            cells[firstIdx] = first.copy(isMatched = true)
                                            cells[secondIdx] = second.copy(isMatched = true)
                                            firstSelectedId = null
                                            if (cells.all { it.isMatched }) {
                                                isRunning = false
                                                isFinished = true
                                                val totalMs = elapsedMillis + penaltyMillis
                                                mainViewModel.recordHighScore(deckId, "MATCH", (100000 / totalMs.coerceAtLeast(1000L)).toInt(), 100, totalMs)
                                            }
                                        } else {
                                            // +1.0s Mismatch Penalty
                                            penaltyMillis += 1000L
                                            wrongPairIds = setOf(first.cellId, second.cellId)
                                            firstSelectedId = null
                                            scope.launch {
                                                delay(450L)
                                                wrongPairIds = emptySet()
                                            }
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isWrong -> CoralRed.copy(alpha = 0.25f)
                                isSelected -> QuizletIndigo.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = cell.text,
                                fontSize = if (cell.isTerm) 14.sp else 12.sp,
                                fontWeight = if (cell.isTerm) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
