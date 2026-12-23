package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.AppSettings
import com.example.data.ChatRepository
import com.example.data.SettingsRepository
import com.example.data.ThemeMode
import com.example.service.BolioAppState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BolioShell
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.theme.BolioTheme
import com.example.util.NotificationHelper
import com.example.viewmodel.ChatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkRoomId by mutableStateOf<String?>(null)
    private var pendingAcceptCallId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        handleNotificationIntent(intent)

        setContent {
            val context = LocalContext.current
            val settingsRepository = remember(context) { SettingsRepository(context) }
            val appSettings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val isDark = when (appSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            BolioTheme(darkTheme = isDark) {
                val coroutineScope = rememberCoroutineScope()
                val firebaseAuth = remember { Firebase.auth }

                var currentUser by remember { mutableStateOf<FirebaseUser?>(firebaseAuth.currentUser) }
                var isSigningIn by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ -> }

                DisposableEffect(firebaseAuth) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    firebaseAuth.addAuthStateListener(listener)
                    onDispose {
                        firebaseAuth.removeAuthStateListener(listener)
                    }
                }

                LaunchedEffect(Unit) {
                    if (firebaseAuth.currentUser == null) {
                        GoogleAuthHelper.attemptAutoSignIn(
                            context = context,
                            onSuccess = { user -> currentUser = user }
                        )
                    }
                }

                AnimatedContent(
                    targetState = currentUser,
                    transitionSpec = {
                        (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                            scaleIn(initialScale = 0.97f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                            .togetherWith(fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)))
                    },
                    label = "rootAuthTransition"
                ) { signedInUser ->
                    if (signedInUser == null) {
                        AuthScreen(
                            isSigningIn = isSigningIn,
                            errorMessage = authError,
                            onGoogleSignInClick = {
                                if (!isSigningIn) {
                                    authError = null
                                    isSigningIn = true
                                    coroutineScope.launch {
                                        GoogleAuthHelper.signInWithGoogle(
                                            context = context,
                                            onSuccess = { user ->
                                                isSigningIn = false
                                                currentUser = user
                                            },
                                            onError = { msg ->
                                                isSigningIn = false
                                                authError = msg
                                            }
                                        )
                                    }
                                }
                            },
                            onDismissError = { authError = null }
                        )
                    } else {
                        key(signedInUser.uid) {
                            val repository = remember(context) { ChatRepository(context) }
                            val displayName = remember(signedInUser) {
                                ChatRepository.resolveDisplayName(signedInUser)
                            }
                            val chatViewModel: ChatViewModel = viewModel(
                                key = "chat_vm_${signedInUser.uid}",
                                factory = viewModelFactory {
                                    initializer {
                                        ChatViewModel(
                                            appContext = applicationContext,
                                            repository = repository,
                                            settingsRepository = settingsRepository,
                                            currentUserId = signedInUser.uid,
                                            currentUserName = displayName,
                                            currentUserEmail = signedInUser.email,
                                            currentUserPhotoUrl = signedInUser.photoUrl?.toString()
                                        )
                                    }
                                }
                            )

                            LaunchedEffect(signedInUser.uid) {
                                chatViewModel.syncUser(signedInUser)
                                BolioAppState.startSyncServiceIfSignedIn(applicationContext)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }

                            LaunchedEffect(pendingDeepLinkRoomId) {
                                val targetRoom = pendingDeepLinkRoomId
                                if (!targetRoom.isNullOrBlank()) {
                                    chatViewModel.openRoom(targetRoom)
                                    pendingDeepLinkRoomId = null
                                }
                            }

                            LaunchedEffect(pendingAcceptCallId) {
                                val callId = pendingAcceptCallId
                                if (!callId.isNullOrBlank()) {
                                    chatViewModel.acceptIncomingCallById(callId)
                                    pendingAcceptCallId = null
                                }
                            }

                            val onboardingState by chatViewModel.onboardingState.collectAsStateWithLifecycle()

                            val signOutAction: () -> Unit = {
                                BolioAppState.stopSyncService(applicationContext)
                                coroutineScope.launch {
                                    GoogleAuthHelper.signOut(context)
                                }
                            }

                            when {
                                !onboardingState.checked -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                                onboardingState.needsSetup -> {
                                    ProfileSetupScreen(
                                        suggestedUsername = onboardingState.suggestedName,
                                        isSaving = onboardingState.isSaving,
                                        errorMessage = onboardingState.error,
                                        onCompleteSetup = chatViewModel::submitOnboardingProfile,
                                        onDismissError = chatViewModel::dismissOnboardingError,
                                        onSignOut = signOutAction
                                    )
                                }
                                else -> {
                                    BolioShell(
                                        viewModel = chatViewModel,
                                        onSignOut = signOutAction
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val roomId = intent?.getStringExtra(NotificationHelper.EXTRA_ROOM_ID)
        if (!roomId.isNullOrBlank()) {
            pendingDeepLinkRoomId = roomId
        }
        val callId = intent?.getStringExtra(NotificationHelper.EXTRA_CALL_ID)
        val callAction = intent?.getStringExtra(NotificationHelper.EXTRA_CALL_ACTION)
        if (!callId.isNullOrBlank() && callAction == NotificationHelper.ACTION_ACCEPT_CALL) {
            pendingAcceptCallId = callId
        }
    }
}
