package com.hsa.quizletoffline.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hsa.quizletoffline.ui.MainViewModel
import com.hsa.quizletoffline.ui.arena.ArenaScreen
import com.hsa.quizletoffline.ui.arena.ArenaViewModel
import com.hsa.quizletoffline.ui.auth.AuthViewModel
import com.hsa.quizletoffline.ui.auth.LoginScreen
import com.hsa.quizletoffline.ui.detail.SetDetailScreen
import com.hsa.quizletoffline.ui.editor.CreateEditSetScreen
import com.hsa.quizletoffline.ui.home.HomeScreen
import com.hsa.quizletoffline.ui.library.LibraryScreen
import com.hsa.quizletoffline.ui.modes.AudioLoopScreen
import com.hsa.quizletoffline.ui.modes.ContextClozeScreen
import com.hsa.quizletoffline.ui.modes.FlashcardsScreen
import com.hsa.quizletoffline.ui.modes.LearnScreen
import com.hsa.quizletoffline.ui.modes.MatchScreen
import com.hsa.quizletoffline.ui.modes.SpeakShadowingScreen
import com.hsa.quizletoffline.ui.modes.SpeedBlitzScreen
import com.hsa.quizletoffline.ui.modes.SpellScreen
import com.hsa.quizletoffline.ui.modes.TestScreen
import com.hsa.quizletoffline.util.TtsManager

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun QuizletNavHost(
    authViewModel: AuthViewModel,
    mainViewModel: MainViewModel,
    arenaViewModel: ArenaViewModel,
    ttsManager: TtsManager
) {
    val navController = rememberNavController()
    val authUi by authViewModel.uiState.collectAsState()
    val session by authViewModel.sessionState.collectAsState()

    val activeUsername = authUi.activeUser?.username ?: session.username
    val activeDisplayName = authUi.activeUser?.displayName ?: session.displayName.ifBlank { "Người học" }
    val isAuthenticated = authUi.activeUser != null || session.isLoggedIn

    val startRoute = if (isAuthenticated) "home" else "login"

    val bottomTabs = listOf(
        BottomTab("home", "Home", Icons.Default.Home),
        BottomTab("library", "Library", Icons.Default.FolderCopy),
        BottomTab("arena", "Arena", Icons.Default.SportsEsports),
        BottomTab("create", "Create", Icons.Default.AddCircle)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf("home", "library", "arena")

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (tab.route == "create") {
                                    navController.navigate("editor/0")
                                } else if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("login") {
                LoginScreen(
                    authViewModel = authViewModel,
                    onLoginSuccess = {
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable("home") {
                HomeScreen(
                    displayName = activeDisplayName,
                    mainViewModel = mainViewModel,
                    onOpenSet = { id -> navController.navigate("detail/$id") },
                    onStartDueReview = { navController.navigate("mode/flashcards/${MainViewModel.DECK_ID_DUE_TODAY}") },
                    onStartErrorVault = { navController.navigate("mode/learn/${MainViewModel.DECK_ID_ERROR_VAULT}") },
                    onOpenArena = { navController.navigate("arena") }
                )
            }

            composable("library") {
                LibraryScreen(
                    username = activeUsername,
                    displayName = activeDisplayName,
                    mainViewModel = mainViewModel,
                    authViewModel = authViewModel,
                    onOpenSet = { id -> navController.navigate("detail/$id") },
                    onLoggedOut = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable("arena") {
                ArenaScreen(
                    username = activeUsername.ifBlank { "PhamVinh2304" },
                    displayName = activeDisplayName,
                    preselectedSetId = null,
                    mainViewModel = mainViewModel,
                    arenaViewModel = arenaViewModel
                )
            }

            composable(
                route = "arena/{setId}",
                arguments = listOf(navArgument("setId") { type = NavType.LongType })
            ) { entry ->
                val setId = entry.arguments?.getLong("setId")
                ArenaScreen(
                    username = activeUsername.ifBlank { "PhamVinh2304" },
                    displayName = activeDisplayName,
                    preselectedSetId = setId,
                    mainViewModel = mainViewModel,
                    arenaViewModel = arenaViewModel
                )
            }

            composable(
                route = "detail/{setId}",
                arguments = listOf(navArgument("setId") { type = NavType.LongType })
            ) { entry ->
                val setId = entry.arguments?.getLong("setId") ?: 0L
                SetDetailScreen(
                    setId = setId,
                    mainViewModel = mainViewModel,
                    ttsManager = ttsManager,
                    onBack = { navController.popBackStack() },
                    onEditSet = { id -> navController.navigate("editor/$id") },
                    onLaunchMode = { modeKey, id -> navController.navigate("mode/$modeKey/$id") },
                    onLaunchArenaWithSet = { id -> navController.navigate("arena/$id") }
                )
            }

            composable(
                route = "editor/{setId}",
                arguments = listOf(navArgument("setId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("setId") ?: 0L
                CreateEditSetScreen(
                    editSetId = if (id > 0L) id else null,
                    mainViewModel = mainViewModel,
                    ttsManager = ttsManager,
                    onSaved = { savedId ->
                        navController.popBackStack()
                        if (id == 0L) navController.navigate("detail/$savedId")
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // Solo Modes 1..9
            composable(
                route = "mode/{modeKey}/{deckId}",
                arguments = listOf(
                    navArgument("modeKey") { type = NavType.StringType },
                    navArgument("deckId") { type = NavType.LongType }
                )
            ) { entry ->
                val modeKey = entry.arguments?.getString("modeKey") ?: "flashcards"
                val deckId = entry.arguments?.getLong("deckId") ?: 0L
                val pop = { navController.popBackStack(); Unit }

                when (modeKey) {
                    "flashcards" -> FlashcardsScreen(deckId, activeUsername, mainViewModel, ttsManager, pop)
                    "learn" -> LearnScreen(deckId, activeUsername, mainViewModel, ttsManager, pop)
                    "test" -> TestScreen(deckId, activeUsername, mainViewModel, pop)
                    "match" -> MatchScreen(deckId, mainViewModel, pop)
                    "spell" -> SpellScreen(deckId, activeUsername, mainViewModel, ttsManager, pop)
                    "cloze" -> ContextClozeScreen(deckId, activeUsername, mainViewModel, pop)
                    "blitz" -> SpeedBlitzScreen(deckId, mainViewModel, pop)
                    "speak" -> SpeakShadowingScreen(deckId, activeUsername, mainViewModel, ttsManager, pop)
                    "audio_loop" -> AudioLoopScreen(deckId, mainViewModel, ttsManager, pop)
                    else -> FlashcardsScreen(deckId, activeUsername, mainViewModel, ttsManager, pop)
                }
            }
        }
    }
}
