package com.hsa.quizletoffline

import android.app.Application
import com.hsa.quizletoffline.data.local.QuizletDatabase
import com.hsa.quizletoffline.data.preferences.SessionManager
import com.hsa.quizletoffline.data.remote.FirebaseArenaRepository
import com.hsa.quizletoffline.data.repository.QuizletRepository
import com.hsa.quizletoffline.util.TtsManager

class QuizletApplication : Application() {

    val database: QuizletDatabase by lazy {
        QuizletDatabase.getInstance(this)
    }

    val repository: QuizletRepository by lazy {
        QuizletRepository(database.quizletDao())
    }

    val sessionManager: SessionManager by lazy {
        SessionManager(this)
    }

    val arenaRepository: FirebaseArenaRepository by lazy {
        FirebaseArenaRepository()
    }

    val ttsManager: TtsManager by lazy {
        TtsManager(this)
    }

    override fun onTerminate() {
        ttsManager.shutdown()
        super.onTerminate()
    }
}
