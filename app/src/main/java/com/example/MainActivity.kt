package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutFromGoogle
import com.example.data.FirestoreSocialRepository
import com.example.data.LocalPreviewSocialRepository
import com.example.data.MultiplayerRepository
import com.example.data.SettingsStore
import com.example.game.AppScreen
import com.example.game.GameMode
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MultiplayerLobbyScreen
import com.example.ui.theme.TimberFiveTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.MultiplayerViewModel
import com.example.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TimberFiveTheme {
                TimberFiveApp()
            }
        }
    }
}

@Composable
fun TimberFiveApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember(context) { SettingsStore(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isMuted by settingsStore.isMutedFlow.collectAsStateWithLifecycle(initialValue = false)
    val guestName by settingsStore.guestNameFlow.collectAsStateWithLifecycle(initialValue = "Player")
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Lobby) }

    // Silent Credential Manager check on launch (uses GetGoogleIdOption alone)
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
        )
    }

    val offlineGameVm: GameViewModel = viewModel(
        key = "offline_game",
        factory = viewModelFactory {
            initializer { GameViewModel(repository = null) }
        },
    )

    when (val current = screen) {
        is AppScreen.Lobby -> {
            LobbyScreen(
                guestName = guestName,
                isMuted = isMuted,
                currentUser = currentUser,
                onGuestNameChange = { updated ->
                    scope.launch { settingsStore.setGuestName(updated) }
                },
                onToggleMute = {
                    scope.launch { settingsStore.setMuted(!isMuted) }
                },
                onPlayVsBot = {
                    offlineGameVm.startOfflineMatch(guestName)
                    screen = AppScreen.Game(GameMode.OFFLINE_BOT)
                },
                onOpenFriends = {
                    screen = AppScreen.Friends
                },
                onOpenMultiplayerLobby = {
                    if (currentUser != null) {
                        screen = AppScreen.MultiplayerLobby
                    }
                },
                onSignOut = {
                    signOutFromGoogle(credentialManager, scope) {
                        screen = AppScreen.Lobby
                    }
                },
                onAuthSuccess = {
                    screen = AppScreen.MultiplayerLobby
                },
            )
        }

        is AppScreen.Friends -> {
            val user = currentUser
            if (user != null) {
                val uid = user.uid
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: guestName
                key("friends_live_$uid") {
                    val socialVm: SocialViewModel = viewModel(
                        key = "social_live_$uid",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                SocialViewModel(
                                    socialRepository = FirestoreSocialRepository(db),
                                    multiplayerRepository = MultiplayerRepository(db),
                                    currentUserId = uid,
                                    displayName = displayName,
                                    email = user.email,
                                )
                            }
                        },
                    )
                    FriendsScreen(
                        viewModel = socialVm,
                        onBack = { screen = AppScreen.Lobby },
                        onEnterMatch = { room ->
                            screen = AppScreen.Game(GameMode.MULTIPLAYER, matchId = room.id)
                        },
                        onPlayDemoMatch = { friendName ->
                            offlineGameVm.startOfflineMatch(guestName, opponentName = friendName)
                            screen = AppScreen.Game(GameMode.OFFLINE_BOT)
                        },
                        onOpenMultiplayerLobby = {
                            screen = AppScreen.MultiplayerLobby
                        },
                    )
                }
            } else {
                key("friends_preview_local") {
                    val socialVm: SocialViewModel = viewModel(
                        key = "social_preview_local",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                SocialViewModel(
                                    socialRepository = LocalPreviewSocialRepository(
                                        context = app.applicationContext,
                                        guestName = guestName,
                                    ),
                                    multiplayerRepository = null,
                                    currentUserId = "preview_local",
                                    displayName = guestName,
                                    email = null,
                                )
                            }
                        },
                    )
                    FriendsScreen(
                        viewModel = socialVm,
                        onBack = { screen = AppScreen.Lobby },
                        onEnterMatch = { screen = AppScreen.Lobby },
                        onPlayDemoMatch = { friendName ->
                            offlineGameVm.startOfflineMatch(guestName, opponentName = friendName)
                            screen = AppScreen.Game(GameMode.OFFLINE_BOT)
                        },
                        onOpenMultiplayerLobby = { screen = AppScreen.Lobby },
                    )
                }
            }
        }

        is AppScreen.MultiplayerLobby -> {
            val user = currentUser
            if (user == null) {
                screen = AppScreen.Lobby
            } else {
                val uid = user.uid
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: guestName
                key(uid) {
                    val mpVm: MultiplayerViewModel = viewModel(
                        key = "mp_lobby_$uid",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                MultiplayerViewModel(
                                    repository = MultiplayerRepository(db),
                                    currentUserId = uid,
                                    displayName = displayName,
                                )
                            }
                        },
                    )
                    val socialVm: SocialViewModel = viewModel(
                        key = "social_live_$uid",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                SocialViewModel(
                                    socialRepository = FirestoreSocialRepository(db),
                                    multiplayerRepository = MultiplayerRepository(db),
                                    currentUserId = uid,
                                    displayName = displayName,
                                    email = user.email,
                                )
                            }
                        },
                    )
                    MultiplayerLobbyScreen(
                        viewModel = mpVm,
                        socialViewModel = socialVm,
                        onBack = { screen = AppScreen.Lobby },
                        onEnterMatch = { room ->
                            screen = AppScreen.Game(GameMode.MULTIPLAYER, matchId = room.id)
                        },
                    )
                }
            }
        }

        is AppScreen.Game -> {
            if (current.mode == GameMode.OFFLINE_BOT) {
                val gameState by offlineGameVm.uiState.collectAsStateWithLifecycle()
                GameScreen(
                    state = gameState,
                    isMuted = isMuted,
                    onToggleMute = { scope.launch { settingsStore.setMuted(!isMuted) } },
                    onRollClicked = offlineGameVm::onRollClicked,
                    onToggleHold = offlineGameVm::onToggleHold,
                    onRollAnimationComplete = offlineGameVm::onRollAnimationComplete,
                    onSelectCategory = offlineGameVm::onSelectCategory,
                    onPlayAgain = { offlineGameVm.startOfflineMatch(guestName) },
                    onConfirmLeave = {
                        offlineGameVm.leaveMatch { screen = AppScreen.Lobby }
                    },
                )
            } else {
                val user = currentUser
                val matchId = current.matchId
                if (user == null || matchId.isNullOrBlank()) {
                    screen = AppScreen.Lobby
                } else {
                    val uid = user.uid
                    val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: guestName
                    key("mp_game_${uid}_$matchId") {
                        val mpGameVm: GameViewModel = viewModel(
                            key = "mp_game_${uid}_$matchId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    val repo = MultiplayerRepository(db)
                                    GameViewModel(repository = repo).also { vm ->
                                        vm.startMultiplayerMatch(
                                            matchId = matchId,
                                            localUid = uid,
                                            localDisplayName = displayName,
                                            repo = repo,
                                        )
                                    }
                                }
                            },
                        )
                        val gameState by mpGameVm.uiState.collectAsStateWithLifecycle()
                        GameScreen(
                            state = gameState,
                            isMuted = isMuted,
                            onToggleMute = { scope.launch { settingsStore.setMuted(!isMuted) } },
                            onRollClicked = mpGameVm::onRollClicked,
                            onToggleHold = mpGameVm::onToggleHold,
                            onRollAnimationComplete = mpGameVm::onRollAnimationComplete,
                            onSelectCategory = mpGameVm::onSelectCategory,
                            onPlayAgain = {},
                            onConfirmLeave = {
                                mpGameVm.leaveMatch { screen = AppScreen.MultiplayerLobby }
                            },
                        )
                    }
                }
            }
        }
    }
}
