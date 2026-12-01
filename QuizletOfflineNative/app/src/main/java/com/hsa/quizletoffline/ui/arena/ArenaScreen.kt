package com.hsa.quizletoffline.ui.arena

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsa.quizletoffline.data.local.entity.StudySetWithCards
import com.hsa.quizletoffline.data.remote.ArenaMode
import com.hsa.quizletoffline.data.remote.ArenaRoom
import com.hsa.quizletoffline.data.remote.ArenaStatus
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.ArenaPurple
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.ui.theme.StarAmber
import com.hsa.quizletoffline.util.NetworkUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaScreen(
    username: String,
    displayName: String,
    preselectedSetId: Long? = null,
    mainViewModel: MainViewModel,
    arenaViewModel: ArenaViewModel
) {
    val context = LocalContext.current
    val isOnline = remember { NetworkUtils.isNetworkAvailable(context) }
    val allSets by mainViewModel.allSets.collectAsState()
    val state by arenaViewModel.uiState.collectAsState()

    var selectedSet by remember(allSets, preselectedSetId) {
        mutableStateOf(
            allSets.firstOrNull { it.studySet.id == preselectedSetId } ?: allSets.firstOrNull()
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, tint = ArenaPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đấu trường Wi-Fi", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    if (state.activeRoomCode != null) {
                        OutlinedButton(
                            onClick = { arenaViewModel.leaveRoom() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Rời phòng", color = CoralRed, fontSize = 12.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val room = state.room
            when {
                room == null -> {
                    ArenaEntryView(
                        isOnline = isOnline,
                        displayName = displayName,
                        allSets = allSets,
                        selectedSet = selectedSet,
                        selectedMode = state.selectedMode,
                        roomCodeInput = state.roomCodeInput,
                        isLoading = state.isLoading,
                        errorMessage = state.errorMessage,
                        onSelectSet = { selectedSet = it },
                        onSelectMode = arenaViewModel::selectMode,
                        onCodeChange = arenaViewModel::onRoomCodeInputChanged,
                        onHostClick = {
                            selectedSet?.let { arenaViewModel.hostRoom(username, displayName, it) }
                        },
                        onJoinClick = { arenaViewModel.joinRoom(username, displayName) }
                    )
                }

                room.status == ArenaStatus.WAITING -> {
                    ArenaLobbyView(
                        room = room,
                        isHost = room.hostUsername == username,
                        onStart = { arenaViewModel.startMatchAsHost() }
                    )
                }

                room.status == ArenaStatus.COUNTDOWN -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CHUẨN BỊ ĐUA!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ArenaPurple)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (state.countdownValue > 0) "${state.countdownValue}" else "GO!",
                                fontSize = 84.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StarAmber
                            )
                        }
                    }
                }

                room.status == ArenaStatus.RACING -> {
                    ArenaLiveRaceView(
                        room = room,
                        username = username,
                        bossRemainingSeconds = state.bossRemainingSeconds,
                        isFrozenPenalty = state.isFrozenPenalty,
                        onSelectChoice = { choice -> arenaViewModel.answerQuestion(username, choice) }
                    )
                }

                else -> {
                    ArenaPodiumView(
                        room = room,
                        onRematch = { arenaViewModel.rematch() },
                        onExit = { arenaViewModel.leaveRoom() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaEntryView(
    isOnline: Boolean,
    displayName: String,
    allSets: List<StudySetWithCards>,
    selectedSet: StudySetWithCards?,
    selectedMode: String,
    roomCodeInput: String,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectSet: (StudySetWithCards) -> Unit,
    onSelectMode: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onHostClick: () -> Unit,
    onJoinClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Wi-Fi Connectivity Check Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isOnline) MintGreen.copy(alpha = 0.14f) else CoralRed.copy(alpha = 0.16f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = if (isOnline) MintGreen else CoralRed
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            if (isOnline) "Đã kết nối Internet • Người chơi: $displayName" else "Chưa có kết nối Wi-Fi / Internet",
                            fontWeight = FontWeight.Bold,
                            color = if (isOnline) MintGreen else CoralRed,
                            fontSize = 13.sp
                        )
                        Text(
                            if (isOnline) "Sẵn sàng đồng bộ phòng đấu thời gian thực qua Firebase"
                            else "Bật Wi-Fi hoặc 4G để tạo / vào phòng đấu",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Mode Switcher: 1v1 Race vs Skill 3 Co-op Boss Raid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = selectedMode == ArenaMode.RACE_1V1,
                    onClick = { onSelectMode(ArenaMode.RACE_1V1) },
                    label = { Text("Đua tốc độ 1v1") },
                    leadingIcon = { Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedMode == ArenaMode.COOP_BOSS_RAID,
                    onClick = { onSelectMode(ArenaMode.COOP_BOSS_RAID) },
                    label = { Text("Co-op Boss Raid") },
                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Join Room Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Vào phòng bằng mã 6 số", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    OutlinedTextField(
                        value = roomCodeInput,
                        onValueChange = onCodeChange,
                        label = { Text("Nhập mã phòng (vd: 482910)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = onJoinClick,
                        enabled = isOnline && !isLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaPurple)
                    ) {
                        Text("Vào phòng ngay", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Host Room Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (selectedMode == ArenaMode.COOP_BOSS_RAID)
                            "Tạo phòng Co-op Boss Raid (180s diệt Boss)"
                        else
                            "Tạo phòng Đua tốc độ (Host)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text("Chọn học phần thi đấu:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    allSets.forEach { set ->
                        val picked = selectedSet?.studySet?.id == set.studySet.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) QuizletIndigo.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp,
                                    if (picked) QuizletIndigo else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectSet(set) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(set.studySet.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text("${set.totalCount} thẻ", fontSize = 12.sp, color = CyanAccent)
                        }
                    }

                    if (errorMessage != null) {
                        Text(errorMessage, color = CoralRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onHostClick,
                        enabled = isOnline && !isLoading && selectedSet != null,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Tạo phòng mới", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaLobbyView(
    room: ArenaRoom,
    isHost: Boolean,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            if (room.mode == ArenaMode.COOP_BOSS_RAID) "PHÒNG CHỜ CO-OP BOSS RAID" else "PHÒNG CHỜ ĐUA TỐC ĐỘ",
            color = ArenaPurple,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MÃ PHÒNG", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    room.roomCode,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StarAmber,
                    letterSpacing = 4.sp
                )
                Text("Bộ thẻ: ${room.setTitle} (${room.questions.size} câu)", fontSize = 13.sp, color = CyanAccent)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.People, contentDescription = null, tint = QuizletIndigo)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Người chơi đã vào (${room.players.size}):", fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(room.players.values.toList(), key = { it.username }) { player ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(player.displayName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (player.username == room.hostUsername) "Chủ phòng" else "Sẵn sàng",
                            color = MintGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (isHost) {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
            ) {
                Text("BẮT ĐẦU TRẬN ĐẤU!", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        } else {
            Text("Đang chờ chủ phòng bấm bắt đầu...", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ArenaLiveRaceView(
    room: ArenaRoom,
    username: String,
    bossRemainingSeconds: Int,
    isFrozenPenalty: Boolean,
    onSelectChoice: (String) -> Unit
) {
    val isBossRaid = room.mode == ArenaMode.COOP_BOSS_RAID
    val me = room.players[username]
    val totalQ = room.questions.size.coerceAtLeast(1)
    val qIndex = if (isBossRaid) (me?.progress ?: 0) % totalQ else (me?.progress ?: 0)
    val currentQuestion = room.questions.getOrNull(qIndex)

    // Red shake animation when frozen penalty triggers
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(isFrozenPenalty) {
        if (isFrozenPenalty) {
            repeat(4) {
                shakeOffset.animateTo(14f, tween(50))
                shakeOffset.animateTo(-14f, tween(50))
            }
            shakeOffset.animateTo(0f, tween(50))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Track Header OR Skill 3 Boss HP Bar
        if (isBossRaid) {
            val hpProgress = (room.bossCurrentHp.toFloat() / room.bossMaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CoralRed.copy(alpha = 0.16f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("BOSS TỪ VỰNG • HP: ${room.bossCurrentHp}/${room.bossMaxHp}", fontWeight = FontWeight.ExtraBold, color = CoralRed)
                        Text("${bossRemainingSeconds}s", fontWeight = FontWeight.ExtraBold, color = StarAmber)
                    }
                    LinearProgressIndicator(
                        progress = { hpProgress },
                        modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
                        color = CoralRed,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        room.players.values.forEach { p ->
                            Text("${p.displayName}: ${p.damageDealt} DMG", fontSize = 12.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    room.players.values.sortedByDescending { it.progress }.forEach { player ->
                        val frac = (player.progress.toFloat() / totalQ.toFloat()).coerceIn(0f, 1f)
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(player.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${player.progress}/$totalQ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CyanAccent)
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (player.username == username) QuizletIndigo else ArenaPurple,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (currentQuestion == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Bạn đã về đích! Đang chờ đối thủ hoàn thành...",
                    fontWeight = FontWeight.Bold,
                    color = MintGreen,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isFrozenPenalty) Modifier.border(2.dp, CoralRed, RoundedCornerShape(18.dp))
                        else Modifier
                    ),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (isFrozenPenalty) "SAI RỒI! ĐÓNG BĂNG 1.5 GIÂY..." else "Chọn nghĩa đúng:",
                        color = if (isFrozenPenalty) CoralRed else CyanAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        currentQuestion.prompt,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    if (currentQuestion.ipa.isNotBlank()) {
                        Text(currentQuestion.ipa, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                currentQuestion.choices.forEach { choice ->
                    Button(
                        onClick = { onSelectChoice(choice) },
                        enabled = !isFrozenPenalty,
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(choice, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaPodiumView(
    room: ArenaRoom,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val isBossRaid = room.mode == ArenaMode.COOP_BOSS_RAID
    val bossDefeated = room.bossCurrentHp <= 0
    val ranked = room.players.values.sortedWith(
        compareByDescending<com.hsa.quizletoffline.data.remote.ArenaPlayer> {
            if (isBossRaid) it.damageDealt else it.progress
        }.thenBy { if (it.finishedAt > 0L) it.finishedAt else Long.MAX_VALUE }
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = StarAmber, modifier = Modifier.size(64.dp))
        Text(
            text = when {
                isBossRaid && bossDefeated -> "CHIẾN THẮNG! ĐÃ TIÊU DIỆT BOSS!"
                isBossRaid -> "HẾT GIỜ! BOSS VẪN CÒN ${room.bossCurrentHp} HP"
                else -> "BẢNG XẾP HẠNG ĐẤU TRƯỜNG"
            },
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            color = if (!isBossRaid || bossDefeated) StarAmber else CoralRed
        )

        ranked.forEachIndexed { idx, p ->
            val totalAttempts = (p.correctCount + p.wrongCount).coerceAtLeast(1)
            val acc = (p.correctCount * 100) / totalAttempts
            val elapsedSec = if (p.finishedAt > room.startedAt && room.startedAt > 0L) {
                String.format("%.1fs", (p.finishedAt - room.startedAt) / 1000f)
            } else {
                "--"
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "#${idx + 1}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (idx == 0) StarAmber else CyanAccent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(p.displayName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Chính xác: $acc% • Thời gian: $elapsedSec", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        if (isBossRaid) "${p.damageDealt} DMG" else "${p.progress}/${room.questions.size}",
                        fontWeight = FontWeight.ExtraBold,
                        color = MintGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onExit,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Thoát")
            }
            Button(
                onClick = onRematch,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)
            ) {
                Text("Đua lại (Rematch)", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
