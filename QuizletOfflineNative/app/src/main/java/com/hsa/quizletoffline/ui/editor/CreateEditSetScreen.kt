package com.hsa.quizletoffline.ui.editor

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.data.local.entity.StudySetEntity
import com.hsa.quizletoffline.data.remote.WordAutoFillResult
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.theme.ArenaPurple
import com.hsa.quizletoffline.ui.theme.CoralRed
import com.hsa.quizletoffline.ui.theme.CyanAccent
import com.hsa.quizletoffline.ui.theme.MintGreen
import com.hsa.quizletoffline.ui.theme.QuizletIndigo
import com.hsa.quizletoffline.util.OcrScannerHelper
import com.hsa.quizletoffline.util.TtsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class EditableCardDraft(
    val key: Long = System.nanoTime(),
    val term: String = "",
    val definition: String = "",
    val englishDefinition: String = "",
    val ipa: String = "",
    val partOfSpeech: String = "",
    val exampleSentence: String = "",
    val mnemonic: String = "",
    val wordFamily: String = "",
    val rootOrigin: String = "",
    val suggestion: WordAutoFillResult? = null,
    val isLookingUp: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEditSetScreen(
    editSetId: Long? = null,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    onSaved: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val drafts = remember { mutableStateListOf(EditableCardDraft(), EditableCardDraft()) }
    var focusedIndex by remember { mutableStateOf<Int?>(null) }

    // Bulk Import Dialog State
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var bulkText by remember { mutableStateOf("") }
    var termDelimiter by remember { mutableStateOf("\t") }
    var cardDelimiter by remember { mutableStateOf("\n") }

    // Skill 2: ML Kit OCR Scanner State
    var showOcrDialog by remember { mutableStateOf(false) }
    var isScanningOcr by remember { mutableStateOf(false) }
    var ocrExtractedWords by remember { mutableStateOf<List<String>>(emptyList()) }
    val ocrSelectedWords = remember { mutableStateListOf<String>() }
    var isImportingOcrWords by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Load existing set if editing
    LaunchedEffect(editSetId) {
        if (editSetId != null && editSetId > 0L) {
            val existing = mainViewModel.repository.getSetOnce(editSetId)
            if (existing != null) {
                title = existing.studySet.title
                description = existing.studySet.description
                drafts.clear()
                drafts.addAll(
                    existing.cards.map { c ->
                        EditableCardDraft(
                            term = c.term,
                            definition = c.definition,
                            englishDefinition = c.englishDefinition,
                            ipa = c.ipa,
                            partOfSpeech = c.partOfSpeech,
                            exampleSentence = c.exampleSentence,
                            mnemonic = c.mnemonic,
                            wordFamily = c.wordFamily,
                            rootOrigin = c.rootOrigin
                        )
                    }
                )
            }
        }
    }

    // Debounced 500ms Live Smart Auto-Fill lookup for the currently edited Term field
    val activeTerm = focusedIndex?.let { idx -> drafts.getOrNull(idx)?.term } ?: ""
    LaunchedEffect(focusedIndex, activeTerm) {
        val idx = focusedIndex ?: return@LaunchedEffect
        val trimmed = activeTerm.trim()
        if (trimmed.length < 2) {
            if (idx in drafts.indices && drafts[idx].suggestion != null) {
                drafts[idx] = drafts[idx].copy(suggestion = null, isLookingUp = false)
            }
            return@LaunchedEffect
        }
        delay(500L)
        if (idx !in drafts.indices || drafts[idx].term.trim() != trimmed) return@LaunchedEffect
        drafts[idx] = drafts[idx].copy(isLookingUp = true)
        val result = mainViewModel.lookupAutoFill(trimmed)
        if (idx in drafts.indices && drafts[idx].term.trim() == trimmed) {
            drafts[idx] = drafts[idx].copy(suggestion = result, isLookingUp = false)
        }
    }

    fun processOcrUri(uri: Uri) {
        scope.launch {
            isScanningOcr = true
            showOcrDialog = true
            ocrSelectedWords.clear()
            val res = OcrScannerHelper.extractEnglishWordsFromUri(context, uri)
            isScanningOcr = false
            res.onSuccess { words ->
                ocrExtractedWords = words
                if (words.isEmpty()) {
                    Toast.makeText(context, "Không nhận diện được từ tiếng Anh nào trong ảnh.", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(context, "Lỗi quét OCR: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) processOcrUri(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) processOcrUri(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val file = OcrScannerHelper.createTempCameraFile(context)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Cần quyền Camera để chụp ảnh quét từ vựng.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editSetId == null) "Tạo học phần mới" else "Chỉnh sửa học phần", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val validCards = drafts
                            .filter { it.term.isNotBlank() && it.definition.isNotBlank() }
                            .map { d ->
                                FlashcardEntity(
                                    setId = editSetId ?: 0L,
                                    term = d.term.trim(),
                                    definition = d.definition.trim(),
                                    englishDefinition = d.englishDefinition.trim(),
                                    ipa = d.ipa.trim(),
                                    partOfSpeech = d.partOfSpeech.trim(),
                                    exampleSentence = d.exampleSentence.trim(),
                                    mnemonic = d.mnemonic.trim(),
                                    wordFamily = d.wordFamily.trim(),
                                    rootOrigin = d.rootOrigin.trim()
                                )
                            }
                        if (title.isBlank() || validCards.size < 2) {
                            Toast.makeText(context, "Nhập tiêu đề và ít nhất 2 thẻ đầy đủ Thuật ngữ & Định nghĩa!", Toast.LENGTH_SHORT).show()
                            return@IconButton
                        }
                        scope.launch {
                            val savedId = mainViewModel.saveStudySet(
                                StudySetEntity(id = editSetId ?: 0L, title = title.trim(), description = description.trim()),
                                validCards
                            )
                            onSaved(savedId)
                        }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Lưu", tint = MintGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tiêu đề học phần *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Mô tả (tùy chọn)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Action Toolbar: Bulk Import + Skill 2 Camera/Photo OCR Scanner
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showBulkImportDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bulk Import", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = ArenaPurple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera OCR", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ảnh OCR", fontSize = 12.sp)
                    }
                }
            }

            itemsIndexed(drafts, key = { _, item -> item.key }) { index, draft ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Thẻ #${index + 1}", fontWeight = FontWeight.Bold, color = QuizletIndigo)
                            if (drafts.size > 2) {
                                IconButton(
                                    onClick = { drafts.removeAt(index) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Xóa thẻ", tint = CoralRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Term Input (Triggers 500ms Smart Auto-Fill)
                        OutlinedTextField(
                            value = draft.term,
                            onValueChange = {
                                focusedIndex = index
                                drafts[index] = draft.copy(term = it)
                            },
                            label = { Text("Thuật ngữ (English Term) *") },
                            trailingIcon = {
                                if (draft.isLookingUp) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else if (draft.term.isNotBlank()) {
                                    IconButton(onClick = { ttsManager.speak(draft.term) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe phát âm")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // LIVE SMART AUTO-FILL SUGGESTION CARD
                        draft.suggestion?.let { sug ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(QuizletIndigo.copy(alpha = 0.14f))
                                    .border(1.dp, QuizletIndigo.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = listOfNotNull(
                                                sug.ipa.takeIf { it.isNotBlank() },
                                                sug.partOfSpeech.takeIf { it.isNotBlank() }?.let { "($it)" }
                                            ).joinToString(" "),
                                            color = CyanAccent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { ttsManager.speak(sug.term) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (sug.vietnameseMeaning.isNotBlank()) {
                                    Text("Nghĩa VI: ${sug.vietnameseMeaning}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                if (sug.englishDefinition.isNotBlank()) {
                                    Text("EN: ${sug.englishDefinition}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (sug.exampleSentence.isNotBlank()) {
                                    Text("Ex: \"${sug.exampleSentence}\"", fontSize = 12.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = {
                                        drafts[index] = drafts[index].copy(
                                            definition = sug.vietnameseMeaning.ifBlank { sug.englishDefinition },
                                            englishDefinition = sug.englishDefinition,
                                            ipa = sug.ipa,
                                            partOfSpeech = sug.partOfSpeech,
                                            exampleSentence = sug.exampleSentence,
                                            suggestion = null
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                                ) {
                                    Text("Điền tự động (Fill Card)", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draft.definition,
                            onValueChange = { drafts[index] = draft.copy(definition = it) },
                            label = { Text("Định nghĩa Tiếng Việt *") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.ipa,
                                onValueChange = { drafts[index] = draft.copy(ipa = it) },
                                label = { Text("IPA") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = draft.partOfSpeech,
                                onValueChange = { drafts[index] = draft.copy(partOfSpeech = it) },
                                label = { Text("Từ loại (POS)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        OutlinedTextField(
                            value = draft.exampleSentence,
                            onValueChange = { drafts[index] = draft.copy(exampleSentence = it) },
                            label = { Text("Câu ví dụ (dùng cho Context Cloze & Word Form)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Skill 1: Word Family & Root X-Ray Fields
                        OutlinedTextField(
                            value = draft.wordFamily,
                            onValueChange = { drafts[index] = draft.copy(wordFamily = it) },
                            label = { Text("Word Family (vd: predict (v), prediction (n))") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draft.rootOrigin,
                                onValueChange = { drafts[index] = draft.copy(rootOrigin = it) },
                                label = { Text("Root X-Ray (vd: pre- + dict)") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = draft.mnemonic,
                                onValueChange = { drafts[index] = draft.copy(mnemonic = it) },
                                label = { Text("Mẹo nhớ") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { drafts.add(EditableCardDraft()) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Thêm thẻ mới")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Bulk Import Dialog
    if (showBulkImportDialog) {
        AlertDialog(
            onDismissRequest = { showBulkImportDialog = false },
            title = { Text("Nhập hàng loạt (Bulk Import)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dán danh sách từ Quizlet Export / Excel (mỗi dòng 1 thẻ):", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = if (termDelimiter == "\t") "TAB" else termDelimiter,
                            onValueChange = { termDelimiter = if (it.equals("TAB", true)) "\t" else it },
                            label = { Text("Ngăn cách từ") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = if (cardDelimiter == "\n") "ENTER" else cardDelimiter,
                            onValueChange = { cardDelimiter = if (it.equals("ENTER", true)) "\n" else it },
                            label = { Text("Ngăn cách thẻ") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = { bulkText = it },
                        placeholder = { Text("adapt - thích nghi\nadopt - áp dụng") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = mainViewModel.repository.parseBulkImport(bulkText, termDelimiter, cardDelimiter)
                    if (parsed.isNotEmpty()) {
                        drafts.removeAll { it.term.isBlank() && it.definition.isBlank() }
                        drafts.addAll(parsed.map { EditableCardDraft(term = it.term, definition = it.definition) })
                        bulkText = ""
                        showBulkImportDialog = false
                    }
                }) { Text("Tách thẻ") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkImportDialog = false }) { Text("Hủy") }
            }
        )
    }

    // Skill 2: Offline ML Kit OCR Word Selection Dialog
    if (showOcrDialog) {
        AlertDialog(
            onDismissRequest = { if (!isImportingOcrWords) showOcrDialog = false },
            title = { Text("Quét từ vựng OCR (ML Kit)") },
            text = {
                if (isScanningOcr) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("Đang nhận diện văn bản offline...")
                    }
                } else if (ocrExtractedWords.isEmpty()) {
                    Text("Không tìm thấy từ tiếng Anh phù hợp trong ảnh.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Chạm chọn các từ bạn muốn tra nghĩa tự động & thêm vào bộ thẻ:", fontSize = 13.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ocrExtractedWords.forEach { word ->
                                val selected = word in ocrSelectedWords
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) ocrSelectedWords.remove(word) else ocrSelectedWords.add(word)
                                    },
                                    label = { Text(word) }
                                )
                            }
                        }
                        if (isImportingOcrWords) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Đang tự động tra nghĩa & IPA...", fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = ocrSelectedWords.isNotEmpty() && !isImportingOcrWords,
                    onClick = {
                        scope.launch {
                            isImportingOcrWords = true
                            drafts.removeAll { it.term.isBlank() && it.definition.isBlank() }
                            for (word in ocrSelectedWords.toList()) {
                                val sug = mainViewModel.lookupAutoFill(word)
                                drafts.add(
                                    EditableCardDraft(
                                        term = word,
                                        definition = sug?.vietnameseMeaning?.ifBlank { sug.englishDefinition } ?: "",
                                        englishDefinition = sug?.englishDefinition.orEmpty(),
                                        ipa = sug?.ipa.orEmpty(),
                                        partOfSpeech = sug?.partOfSpeech.orEmpty(),
                                        exampleSentence = sug?.exampleSentence.orEmpty()
                                    )
                                )
                            }
                            isImportingOcrWords = false
                            showOcrDialog = false
                        }
                    }
                ) {
                    Text("Thêm (${ocrSelectedWords.size})")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isImportingOcrWords,
                    onClick = { showOcrDialog = false }
                ) { Text("Đóng") }
            }
        )
    }
}
