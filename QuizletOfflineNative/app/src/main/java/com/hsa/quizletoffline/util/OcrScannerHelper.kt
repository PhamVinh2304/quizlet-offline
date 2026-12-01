package com.hsa.quizletoffline.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.io.File

/**
 * Skill 2: Offline Camera/Photo OCR Vocabulary Scanner powered by Google ML Kit.
 * Extracts clean English candidate vocabulary words from photos completely offline.
 */
object OcrScannerHelper {

    private val commonStopWords = setOf(
        "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
        "his", "from", "they", "say", "her", "she", "will", "one", "all", "would",
        "there", "their", "what", "out", "about", "who", "get", "which", "when",
        "make", "can", "like", "time", "just", "him", "know", "take", "into",
        "year", "your", "good", "some", "could", "them", "see", "other", "than",
        "then", "now", "look", "only", "come", "its", "over", "also", "back",
        "after", "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day", "most",
        "are", "was", "were", "been", "has", "had", "does", "did", "very", "more"
    )

    suspend fun extractEnglishWordsFromUri(context: Context, imageUri: Uri): Result<List<String>> {
        return runCatching {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val visionText = recognizer.process(image).await()
                val rawTokens = Regex("[A-Za-z][A-Za-z'-]{2,}")
                    .findAll(visionText.text)
                    .map { it.value.lowercase().trim('-', '\'') }
                    .filter { it.length >= 3 && it !in commonStopWords }
                    .distinct()
                    .take(40)
                    .toList()
                rawTokens
            } finally {
                recognizer.close()
            }
        }
    }

    fun createTempCameraFile(context: Context): File {
        val dir = File(context.cacheDir, "ocr").apply { mkdirs() }
        return File(dir, "ocr_capture_${System.currentTimeMillis()}.jpg")
    }
}
