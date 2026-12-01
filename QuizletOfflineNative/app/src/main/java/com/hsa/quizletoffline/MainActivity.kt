package com.hsa.quizletoffline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.arena.ArenaViewModel
import com.hsa.quizletoffline.ui.auth.AuthViewModel
import com.hsa.quizletoffline.ui.navigation.QuizletNavHost
import com.hsa.quizletoffline.ui.theme.QuizletOfflineTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as QuizletApplication

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                        AuthViewModel(app.sessionManager) as T
                    modelClass.isAssignableFrom(MainViewModel::class.java) ->
                        MainViewModel(app.repository, app.arenaRepository) as T
                    modelClass.isAssignableFrom(ArenaViewModel::class.java) ->
                        ArenaViewModel(app.arenaRepository) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
                }
            }
        }

        setContent {
            val authViewModel: AuthViewModel = viewModel(factory = factory)
            val mainViewModel: MainViewModel = viewModel(factory = factory)
            val arenaViewModel: ArenaViewModel = viewModel(factory = factory)
            val session by authViewModel.sessionState.collectAsState()

            QuizletOfflineTheme(darkTheme = session.isDarkMode) {
                QuizletNavHost(
                    authViewModel = authViewModel,
                    mainViewModel = mainViewModel,
                    arenaViewModel = arenaViewModel,
                    ttsManager = app.ttsManager
                )
            }
        }
    }
}
