package com.hsa.quizletoffline.util

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * Native Android TextToSpeech manager supporting US/UK accents, Normal (1.0f) & Slow (0.65f) rates,
 * Vietnamese pronunciation detection, and suspending speech completion for Mode 9 Hands-Free Audio Loop.
 */
class TtsManager(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady: Boolean = false
    private val pendingCompletions = ConcurrentHashMap<String, () -> Unit>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
            if (isReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        utteranceId?.let { pendingCompletions.remove(it)?.invoke() }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        utteranceId?.let { pendingCompletions.remove(it)?.invoke() }
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        utteranceId?.let { pendingCompletions.remove(it)?.invoke() }
                    }
                })
            }
        }
    }

    private val vietnameseRegex =
        Regex("[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", RegexOption.IGNORE_CASE)

    fun speak(
        text: String,
        useUkAccent: Boolean = false,
        slowMode: Boolean = false,
        forceVietnamese: Boolean = false
    ) {
        if (!isReady || text.isBlank()) return
        val engine = tts ?: return
        val locale = when {
            forceVietnamese || vietnameseRegex.containsMatchIn(text) -> Locale("vi", "VN")
            useUkAccent -> Locale.UK
            else -> Locale.US
        }
        engine.language = locale
        engine.setSpeechRate(if (slowMode) 0.65f else 1.0f)
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
    }

    suspend fun speakAndAwait(
        text: String,
        useUkAccent: Boolean = false,
        slowMode: Boolean = false,
        forceVietnamese: Boolean = false
    ) {
        if (!isReady || text.isBlank()) return
        val engine = tts ?: return
        val locale = when {
            forceVietnamese || vietnameseRegex.containsMatchIn(text) -> Locale("vi", "VN")
            useUkAccent -> Locale.UK
            else -> Locale.US
        }
        engine.language = locale
        engine.setSpeechRate(if (slowMode) 0.65f else 1.0f)
        val utteranceId = UUID.randomUUID().toString()

        suspendCancellableCoroutine { cont ->
            pendingCompletions[utteranceId] = {
                if (cont.isActive) cont.resume(Unit)
            }
            cont.invokeOnCancellation {
                pendingCompletions.remove(utteranceId)
                engine.stop()
            }
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                pendingCompletions.remove(utteranceId)
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    fun stop() {
        pendingCompletions.values.forEach { it.invoke() }
        pendingCompletions.clear()
        tts?.stop()
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
