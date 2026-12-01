package com.hsa.quizletoffline.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.ArenaPurple
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber
import com.hsa.quizletoffline.util.TtsManager

private data class StudyModeTile(
    val routeKey: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetDetailScreen(
    setId: Long,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onBack: () -> Unit,
    onEditSet: (Long) -> Unit,
    onLaunchMode: (String, Long) -> Unit,
    onLaunchArenaWithSet: (Long) -> Unit
) {
    val setWithCards by mainViewModel.observeSet(setId).collectAsState(initial = null)
    val flippedPreview = remember { mutableStateMapOf<Int, Boolean>() }

    val modes = remember {
        listOf(
            StudyModeTile("flashcards", "1. Thẻ ghi nhớ", "Lật 3D & Vuốt", Icons.Default.Style, QuizletIndigo),
            StudyModeTile("learn", "2. Học (Learn)", "Trắc nghiệm → Viết", Icons.Default.School, CyanAccent),
            StudyModeTile("test", "3. Kiểm tra", "Đề 4 dạng chấm ngay", Icons.Default.Assignment, ArenaPurple),
            StudyModeTile("match", "4. Ghép thẻ", "Lưới 3x4 đua giây", Icons.Default.GridView, StarAmber),
            StudyModeTile("spell", "5. Nghe chép", "TTS + Diff ký tự", Icons.Default.Keyboard, MintGreen),
            StudyModeTile("cloze", "6. Điền từ & Form", "Cloze + Word Form", Icons.Default.AutoAwesome, QuizletIndigo),
            StudyModeTile("blitz", "7. Speed Blitz", "Đúng/Sai 60 giây", Icons.Default.FlashOn, CoralRed),
            StudyModeTile("speak", "8. Phát âm", "Mic + Chấm điểm %", Icons.Default.Mic, CyanAccent),
            StudyModeTile("audio_loop", "9. Nghe rảnh tay", "Audio Loop tự động", Icons.Default.Headphones, MintGreen),
            StudyModeTile("arena", "10. Đua Wi-Fi", "PvP 1v1 & Boss Raid", Icons.Default.SportsEsports, ArenaPurple)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(setWithCards?.studySet?.title ?: "Học phần", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditSet(setId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Chỉnh sửa")
                    }
                    IconButton(onClick = { mainViewModel.resetProgress(setId) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Đặt lại tiến độ")
                    }
                    IconButton(onClick = {
                        mainViewModel.deleteSet(setId)
                        onBack()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = CoralRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        val deck = setWithCards
        if (deck == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Đang tải học phần...")
            }
            return@Scaffold
        }

        val pagerState = rememberPagerState(pageCount = { deck.cards.size.coerceAtLeast(1) })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mini Interactive Flashcard Preview Pager
            if (deck.cards.isNotEmpty()) {
                item {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val card = deck.cards[page]
                        val isFlipped = flippedPreview[page] ?: false
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp)
                                .clickable { flippedPreview[page] = !isFlipped },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${page + 1}/${deck.cards.size} • ${if (isFlipped) "Định nghĩa" else "Thuật ngữ"}",
                                        fontSize = 12.sp,
                                        color = if (isFlipped) CyanAccent else QuizletIndigo,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { ttsManager.speak(if (isFlipped) card.definition else card.term) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Đọc", modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isFlipped) card.definition else card.term,
                                        fontSize = if (isFlipped) 17.sp else 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (!isFlipped && card.ipa.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(card.ipa, fontSize = 13.sp, color = CyanAccent)
                                    }
                                }
                                Text(
                                    "Chạm để lật thẻ",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }

            // Progress Bar
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tiến độ thành thạo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${deck.masteredCount}/${deck.totalCount} thẻ (${(deck.progress * 100).toInt()}%)",
                                color = MintGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = { deck.progress },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = MintGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // All 10 Study Modes Grid (2 columns)
            item {
                Text("10 Chế độ học & Đấu trường", style = MaterialTheme.typography.titleLarge)
            }

            items(modes.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (mode in pair) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (mode.routeKey == "arena") onLaunchArenaWithSet(setId)
                                    else onLaunchMode(mode.routeKey, setId)
                                },
                            shape = RoundedCornerShape(15.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(mode.accent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(mode.icon, contentDescription = null, tint = mode.accent, modifier = Modifier.size(21.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(mode.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                    Text(mode.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Cards List with Skill 1 Word Family & Root X-Ray
            item {
                Text("Danh sách từ vựng (${deck.cards.size})", style = MaterialTheme.typography.titleLarge)
            }

            items(deck.cards, key = { it.id }) { card ->
                CardListItemWithXRay(
                    card = card,
                    onSpeak = { slow -> ttsManager.speak(card.term, slowMode = slow) },
                    onToggleStar = { mainViewModel.toggleStar(card.id, !card.isStarred) }
                )
            }
        }
    }
}

@Composable
private fun CardListItemWithXRay(
    card: FlashcardEntity,
    onSpeak: (Boolean) -> Unit,
    onToggleStar: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (card.isInErrorVault) Modifier.border(1.dp, CoralRed.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(card.term, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        if (card.partOfSpeech.isNotBlank()) {
                            Text(
                                card.partOfSpeech,
                                fontSize = 11.sp,
                                color = CyanAccent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CyanAccent.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (card.ipa.isNotBlank()) {
                        Text(card.ipa, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(card.definition, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    if (card.exampleSentence.isNotBlank()) {
                        Text(
                            "\"${card.exampleSentence}\"",
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = { onSpeak(false) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Đọc")
                    }
                    IconButton(onClick = onToggleStar) {
                        Icon(
                            imageVector = if (card.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Gắn sao",
                            tint = if (card.isStarred) StarAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Skill 1: Word Family & Root X-Ray Panel
            if (card.wordFamily.isNotBlank() || card.rootOrigin.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (card.rootOrigin.isNotBlank()) {
                        Text("Root X-Ray: ${card.rootOrigin}", fontSize = 12.sp, color = StarAmber, fontWeight = FontWeight.SemiBold)
                    }
                    if (card.wordFamily.isNotBlank()) {
                        Text("Word Family: ${card.wordFamily}", fontSize = 12.sp, color = CyanAccent)
                    }
                }
            }

            if (card.isInErrorVault) {
                Text(
                    "Error Vault: Sai ${card.wrongCount} lần • Chuỗi đúng: ${card.consecutiveCorrectInVault}/3",
                    fontSize = 11.sp,
                    color = CoralRed,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
