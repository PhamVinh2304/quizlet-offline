package com.hsa.quizletoffline.ui.modes

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.hsa.quizletoffline.ui.theme.StarAmber
import com.hsa.quizletoffline.util.TtsManager
import java.util.Locale

/**
 * Mode 8: Speak & Shadowing — Android SpeechRecognizer + Levenshtein pronunciation accuracy (0-100%).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakShadowingScreen(
    deckId: Long,
    activeUsername: String,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var cards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var isListening by remember { mutableStateOf(false) }
    var spokenText by remember { mutableStateOf("") }
    var accuracyScore by remember { mutableStateOf<Int?>(null) }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    LaunchedEffect(deckId) {
        val (_, loaded) = mainViewModel.resolveCardsForDeckId(deckId)
        cards = loaded
    }

    val current = cards.getOrNull(index)

    fun startListeningForCard(card: FlashcardEntity) {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            Toast.makeText(context, "Thiết bị không hỗ trợ SpeechRecognizer.", Toast.LENGTH_SHORT).show()
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                Toast.makeText(context, "Không nghe rõ, hãy thử đọc lại gần mic hơn.", Toast.LENGTH_SHORT).show()
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val bestSpoken = matches.maxByOrNull { LevenshteinHelper.pronunciationScorePercent(card.term, it) } ?: ""
                val score = LevenshteinHelper.pronunciationScorePercent(card.term, bestSpoken)
                spokenText = bestSpoken
                accuracyScore = score
                val quality = if (score >= 75) Sm2Scheduler.QUALITY_GOOD else Sm2Scheduler.QUALITY_AGAIN
                mainViewModel.recordReview(card, quality, "SPEAK", activeUsername)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        recognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            current?.let { startListeningForCard(it) }
        } else {
            Toast.makeText(context, "Cần cấp quyền Micro để chấm điểm phát âm.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Luyện nói (Speak) • ${(index + 1).coerceAtMost(cards.size)}/${cards.size}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (cards.isEmpty() || index >= cards.size) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QuizletIndigo)) {
                    Text("Hoàn thành luyện nói!", color = Color.White)
                }
            }
            return@Scaffold
        }

        val card = current!!

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(card.term, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    if (card.ipa.isNotBlank()) {
                        Text(card.ipa, fontSize = 18.sp, color = CyanAccent)
                    }
                    Text(card.definition, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { ttsManager.speak(card.term, slowMode = false) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nghe mẫu")
                        }
                        OutlinedButton(onClick = { ttsManager.speak(card.term, slowMode = true) }) {
                            Text("Nghe chậm", color = StarAmber)
                        }
                    }
                }
            }

            // Big Mic Trigger
            Button(
                onClick = {
                    if (isListening) {
                        speechRecognizer?.stopListening()
                        isListening = false
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.size(92.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = if (isListening) CoralRed else QuizletIndigo)
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Đọc phát âm",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
            Text(
                if (isListening) "Đang nghe giọng bạn... Hãy đọc to từ trên!" else "Bấm Micro và đọc to từ vựng",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )

            accuracyScore?.let { score ->
                val color = when {
                    score >= 80 -> MintGreen
                    score >= 55 -> StarAmber
                    else -> CoralRed
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.16f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Độ chính xác phát âm: $score%", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
                        Text("Bạn đã đọc: \"$spokenText\"", fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    index++
                    spokenText = ""
                    accuracyScore = null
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
