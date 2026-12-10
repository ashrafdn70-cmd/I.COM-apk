package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.data.auth.ActiveSession
import com.example.ui.EntryGate
import com.example.ui.IcomViewModel
import com.example.ui.screens.AboutIcomScreen
import com.example.ui.screens.AboutIndriventScreen
import com.example.ui.screens.AccountProfileScreen
import com.example.ui.screens.AppRoute
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.DiscoverFeaturesScreen
import com.example.ui.screens.IcomDrawerContent
import com.example.ui.screens.IcomSplashScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.IndriventRegisterScreen
import com.example.ui.screens.IndriventSignInScreen
import com.example.ui.screens.LibraryScreen
import com.example.data.local.AppLanguage
import com.example.ui.screens.MainChatScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RegistrationWelcomeScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.SettingsSubpage
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.IcomTheme
import com.example.voice.VoiceUiState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val launchedFromAssist = intent?.action == Intent.ACTION_ASSIST

        setContent {
            val viewModel: IcomViewModel = viewModel(
                factory = IcomViewModel.provideFactory(applicationContext)
            )
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()

            IcomTheme(
                accentOption = prefs.accent,
                backgroundOption = prefs.backgroundTheme
            ) {
                IcomRootApp(
                    viewModel = viewModel,
                    startInVoiceMode = launchedFromAssist
                )
            }
        }
    }
}

@Composable
private fun IcomRootApp(
    viewModel: IcomViewModel,
    startInVoiceMode: Boolean
) {
    val context = LocalContext.current
    val entryGate by viewModel.entryGate.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val session by viewModel.activeSession.collectAsStateWithLifecycle()
    val cloudProfile by viewModel.cloudProfile.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val recoveryCode by viewModel.oneTimeRecoveryCode.collectAsStateWithLifecycle()
    val welcomeName by viewModel.pendingWelcomeName.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (entryGate) {
                EntryGate.SPLASH -> IcomSplashScreen()

                EntryGate.WELCOME_AUTH -> WelcomeAuthScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onSignInIndrivent = { viewModel.navigateEntry(EntryGate.SIGN_IN_INDRIVENT) },
                    onCreateIndrivent = { viewModel.navigateEntry(EntryGate.REGISTER_INDRIVENT) },
                    onContinueGuest = { viewModel.continueAsGuest() }
                )

                EntryGate.REGISTER_INDRIVENT -> IndriventRegisterScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    oneTimeRecoveryCode = recoveryCode,
                    onBack = { viewModel.navigateEntry(EntryGate.WELCOME_AUTH) },
                    onRegister = { first, last, user, pass, bio, avatar ->
                        viewModel.registerIndriventAccount(first, last, user, pass, bio, avatar)
                    },
                    onRecoveryConfirmed = { viewModel.confirmRecoveryCodeSaved() }
                )

                EntryGate.SIGN_IN_INDRIVENT -> IndriventSignInScreen(
                    isLoading = authLoading,
                    errorMessage = authError,
                    onBack = { viewModel.navigateEntry(EntryGate.WELCOME_AUTH) },
                    onSignIn = { userOrId, pass -> viewModel.signInIndrivent(userOrId, pass) },
                    onRecoverPassword = { userOrId, code, newPass ->
                        viewModel.recoverIndriventPassword(userOrId, code, newPass)
                    }
                )

                EntryGate.REGISTRATION_WELCOME -> RegistrationWelcomeScreen(
                    firstName = welcomeName,
                    onContinue = { viewModel.completeWelcomeExperience() }
                )

                EntryGate.MAIN_CHAT -> {
                    val navController = rememberNavController()
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    val scope = rememberCoroutineScope()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val activeRoute = backStackEntry?.destination?.route ?: AppRoute.CHAT.route

                    LaunchedEffect(startInVoiceMode) {
                        if (startInVoiceMode) {
                            navController.navigate(AppRoute.VOICE.route) { launchSingleTop = true }
                        }
                    }

                    val displayName = when (val s = session) {
                        is ActiveSession.IndriventUser -> s.account.firstName
                        is ActiveSession.GoogleUser -> cloudProfile?.firstName?.ifBlank { null }
                            ?: s.displayName ?: "User"
                        ActiveSession.Guest -> "Guest"
                    }

                    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
                    val messages by viewModel.messages.collectAsStateWithLifecycle()
                    val feedbackByMessageId by viewModel.feedbackByMessageId.collectAsStateWithLifecycle()
                    val memories by viewModel.memories.collectAsStateWithLifecycle()
                    val projects by viewModel.projects.collectAsStateWithLifecycle()
                    val libraryItems by viewModel.libraryItems.collectAsStateWithLifecycle()
                    val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
                    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
                    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
                    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
                    val searchEnabled by viewModel.searchEnabled.collectAsStateWithLifecycle()
                    val reasonEnabled by viewModel.reasonEnabled.collectAsStateWithLifecycle()
                    val attachedPayload by viewModel.attachedPayload.collectAsStateWithLifecycle()
                    val searchSources by viewModel.lastSearchSources.collectAsStateWithLifecycle()
                    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
                    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
                    val voiceState by viewModel.voiceManager.voiceState.collectAsStateWithLifecycle()
                    val isMuted by viewModel.voiceManager.isMuted.collectAsStateWithLifecycle()
                    val apkInfo by viewModel.apkInfo.collectAsStateWithLifecycle()
                    val apkDownloadState by viewModel.apkDownloadState.collectAsStateWithLifecycle()

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            IcomDrawerContent(
                                session = session,
                                displayName = displayName,
                                activeRoute = activeRoute,
                                onNavigate = { dest ->
                                    scope.launch { drawerState.close() }
                                    navController.navigate(dest.route) { launchSingleTop = true }
                                },
                                onNewChat = {
                                    scope.launch { drawerState.close() }
                                    viewModel.startNewConversation()
                                    navController.popBackStack(AppRoute.CHAT.route, inclusive = false)
                                },
                                onOpenSignIn = {
                                    scope.launch { drawerState.close() }
                                    viewModel.navigateEntry(EntryGate.WELCOME_AUTH)
                                },
                                onOpenCreateAccount = {
                                    scope.launch { drawerState.close() }
                                    viewModel.navigateEntry(EntryGate.REGISTER_INDRIVENT)
                                },
                                onLogOut = {
                                    scope.launch { drawerState.close() }
                                    viewModel.logOut()
                                }
                            )
                        }
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.CHAT.route
                        ) {
                            composable(AppRoute.CHAT.route) {
                                val activeProjName = projects.firstOrNull { it.id == activeProjectId }?.name
                                MainChatScreen(
                                    session = session,
                                    prefs = prefs,
                                    messages = messages,
                                    feedbackByMessageId = feedbackByMessageId,
                                    isGenerating = isGenerating,
                                    isSpeaking = voiceState is VoiceUiState.Speaking,
                                    streamingText = streamingText,
                                    chatError = chatError,
                                    searchEnabled = searchEnabled,
                                    reasonEnabled = reasonEnabled,
                                    attachedPayload = attachedPayload,
                                    searchSourcesByMessage = searchSources,
                                    activeProjectName = activeProjName,
                                    isOnline = isOnline,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    onNewChat = { viewModel.startNewConversation() },
                                    onSendMessage = { viewModel.sendMessage(it) },
                                    onStopGeneration = { viewModel.stopGeneration() },
                                    onRegenerate = { viewModel.regenerateLastResponse() },
                                    onRegenerateImageInChat = { viewModel.regenerateImageInChat(it) },
                                    onEditMessage = { msg, txt -> viewModel.editAndResendUserMessage(msg, txt) },
                                    onToggleSearch = { viewModel.toggleSearch() },
                                    onToggleReason = { viewModel.toggleReason() },
                                    onAttachUri = { viewModel.attachUri(it) },
                                    onClearAttachment = { viewModel.clearAttachment() },
                                    onOpenImageStudio = { navController.navigate(AppRoute.IMAGE_STUDIO.route) },
                                    onOpenVoiceMode = { navController.navigate(AppRoute.VOICE.route) },
                                    onSpeakMessage = { msgText ->
                                        viewModel.voiceManager.speak(
                                            msgText,
                                            prefs.language,
                                            prefs.voicePersona,
                                            prefs.voiceSpeed
                                        )
                                    },
                                    onStopSpeaking = { viewModel.voiceManager.stopSpeaking() },
                                    onSubmitFeedback = { msg, rating, complaint, explanation ->
                                        viewModel.submitFeedback(msg, rating, complaint, explanation)
                                    },
                                    onOpenSignIn = { viewModel.navigateEntry(EntryGate.WELCOME_AUTH) },
                                    onOpenCreateAccount = { viewModel.navigateEntry(EntryGate.REGISTER_INDRIVENT) },
                                    onDismissGuestPrompt = { viewModel.dismissGuestRegistrationPrompt() },
                                    onClearError = { viewModel.clearChatError() },
                                    onNotify = { viewModel.showBanner(it) }
                                )
                            }

                            composable(AppRoute.IMAGE_STUDIO.route) {
                                ImageStudioScreen(
                                    uiState = imageGenState,
                                    onBack = { navController.popBackStack() },
                                    onGenerate = { prompt, style, aspect, size ->
                                        viewModel.generateImage(prompt, style, aspect, size)
                                    },
                                    onSendToChat = { prompt, localPath ->
                                        viewModel.sendGeneratedImageToChat(prompt, localPath)
                                        navController.popBackStack(AppRoute.CHAT.route, inclusive = false)
                                    },
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }

                            composable(AppRoute.VOICE.route) {
                                VoiceAssistantScreen(
                                    voiceState = voiceState,
                                    isMuted = isMuted,
                                    prefs = prefs,
                                    onBackToText = { navController.popBackStack() },
                                    onStartListening = { continuous -> viewModel.startVoiceTurn(continuous) },
                                    onStopAll = { viewModel.voiceManager.resetToIdle() },
                                    onToggleMute = { viewModel.voiceManager.toggleMute() },
                                    onChangeLanguage = { viewModel.setLanguage(it) }
                                )
                            }

                            composable(AppRoute.LIBRARY.route) {
                                LibraryScreen(
                                    items = libraryItems,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { viewModel.toggleLibraryFavorite(it) },
                                    onDeleteItem = { viewModel.deleteLibraryItem(it) },
                                    onOpenImageStudio = { navController.navigate(AppRoute.IMAGE_STUDIO.route) }
                                )
                            }

                            composable(AppRoute.HISTORY.route) {
                                ChatHistoryScreen(
                                    conversations = conversations,
                                    onBack = { navController.popBackStack() },
                                    onOpenConversation = { conv ->
                                        viewModel.openConversation(conv)
                                        navController.popBackStack(AppRoute.CHAT.route, inclusive = false)
                                    },
                                    onRenameConversation = { conv, title -> viewModel.renameConversation(conv, title) },
                                    onDeleteConversation = { viewModel.deleteConversation(it) },
                                    onClearAll = { viewModel.clearAllHistory() }
                                )
                            }

                            composable(AppRoute.PROJECTS.route) {
                                ProjectsScreen(
                                    projects = projects,
                                    onBack = { navController.popBackStack() },
                                    onSaveProject = { id, name, desc, inst -> viewModel.saveProject(id, name, desc, inst) },
                                    onDeleteProject = { viewModel.deleteProject(it) },
                                    onStartProjectChat = { proj ->
                                        viewModel.startNewConversation(proj.id)
                                        navController.popBackStack(AppRoute.CHAT.route, inclusive = false)
                                    }
                                )
                            }

                            composable(AppRoute.MEMORY.route) {
                                MemoryScreen(
                                    memories = memories,
                                    memoryEnabled = prefs.memoryEnabled,
                                    onBack = { navController.popBackStack() },
                                    onToggleGlobalMemory = { viewModel.setMemoryEnabled(it) },
                                    onSaveMemory = { id, cat, content, en -> viewModel.saveMemory(id, cat, content, en) },
                                    onDeleteMemory = { viewModel.deleteMemory(it) }
                                )
                            }

                            composable(AppRoute.PERSONALIZATION.route) {
                                SettingsHubScreen(
                                    initialSubpage = SettingsSubpage.PERSONALIZATION,
                                    session = session,
                                    prefs = prefs,
                                    libraryCount = libraryItems.size,
                                    conversationCount = conversations.size,
                                    onBack = { navController.popBackStack() },
                                    onSelectAccent = { viewModel.setAccent(it) },
                                    onSelectBackground = { viewModel.setBackground(it) },
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSelectStyle = { viewModel.setResponseStyle(it) },
                                    onToggleMemory = { viewModel.setMemoryEnabled(it) },
                                    onVoiceSettingsChange = { auto, speed, persona ->
                                        viewModel.setVoiceSettings(auto, speed, persona)
                                    },
                                    onTestVoice = {
                                        val sample = when (prefs.language) {
                                            AppLanguage.ARABIC -> "أهلاً بك، أنا I.COM من تطوير INDRIVENT."
                                            AppLanguage.FRENCH -> "Bonjour, je suis I.COM développé par INDRIVENT."
                                            AppLanguage.ENGLISH -> "Hello, I am I.COM, developed by INDRIVENT."
                                        }
                                        viewModel.voiceManager.speak(sample, prefs.language, prefs.voicePersona, prefs.voiceSpeed)
                                    },
                                    onNotificationSettingsChange = { u, s, up ->
                                        viewModel.setNotificationSettings(u, s, up)
                                    },
                                    onPickOfficialAsset = { slot, uri -> viewModel.setCustomOfficialAsset(slot, uri) },
                                    onExportData = { viewModel.exportUserDataJson() },
                                    onClearHistory = { viewModel.clearAllHistory() },
                                    onOpenAccount = { navController.navigate(AppRoute.PROFILE.route) },
                                    onOpenMemory = { navController.navigate(AppRoute.MEMORY.route) },
                                    onOpenSubscriptions = { navController.navigate(AppRoute.SUBSCRIPTIONS.route) },
                                    onOpenAboutIcom = { navController.navigate(AppRoute.ABOUT_ICOM.route) },
                                    onOpenLibrary = { navController.navigate(AppRoute.LIBRARY.route) },
                                    onOpenVoiceMode = { navController.navigate(AppRoute.VOICE.route) },
                                    onNotify = { viewModel.showBanner(it) }
                                )
                            }

                            composable(AppRoute.SETTINGS.route) {
                                SettingsHubScreen(
                                    initialSubpage = SettingsSubpage.HUB,
                                    session = session,
                                    prefs = prefs,
                                    libraryCount = libraryItems.size,
                                    conversationCount = conversations.size,
                                    onBack = { navController.popBackStack() },
                                    onSelectAccent = { viewModel.setAccent(it) },
                                    onSelectBackground = { viewModel.setBackground(it) },
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSelectStyle = { viewModel.setResponseStyle(it) },
                                    onToggleMemory = { viewModel.setMemoryEnabled(it) },
                                    onVoiceSettingsChange = { auto, speed, persona ->
                                        viewModel.setVoiceSettings(auto, speed, persona)
                                    },
                                    onTestVoice = {
                                        val sample = when (prefs.language) {
                                            AppLanguage.ARABIC -> "أهلاً بك، أنا I.COM من تطوير INDRIVENT."
                                            AppLanguage.FRENCH -> "Bonjour, je suis I.COM développé par INDRIVENT."
                                            AppLanguage.ENGLISH -> "Hello, I am I.COM, developed by INDRIVENT."
                                        }
                                        viewModel.voiceManager.speak(sample, prefs.language, prefs.voicePersona, prefs.voiceSpeed)
                                    },
                                    onNotificationSettingsChange = { u, s, up ->
                                        viewModel.setNotificationSettings(u, s, up)
                                    },
                                    onPickOfficialAsset = { slot, uri -> viewModel.setCustomOfficialAsset(slot, uri) },
                                    onExportData = { viewModel.exportUserDataJson() },
                                    onClearHistory = { viewModel.clearAllHistory() },
                                    onOpenAccount = { navController.navigate(AppRoute.PROFILE.route) },
                                    onOpenMemory = { navController.navigate(AppRoute.MEMORY.route) },
                                    onOpenSubscriptions = { navController.navigate(AppRoute.SUBSCRIPTIONS.route) },
                                    onOpenAboutIcom = { navController.navigate(AppRoute.ABOUT_ICOM.route) },
                                    onOpenLibrary = { navController.navigate(AppRoute.LIBRARY.route) },
                                    onOpenVoiceMode = { navController.navigate(AppRoute.VOICE.route) },
                                    onNotify = { viewModel.showBanner(it) }
                                )
                            }

                            composable(AppRoute.PROFILE.route) {
                                AccountProfileScreen(
                                    session = session,
                                    cloudProfile = cloudProfile,
                                    onBack = { navController.popBackStack() },
                                    onSaveProfile = { first, last, bio, avatar ->
                                        viewModel.updateUserProfile(first, last, bio, avatar)
                                    },
                                    onOpenSignIn = { viewModel.navigateEntry(EntryGate.WELCOME_AUTH) },
                                    onOpenCreateAccount = { viewModel.navigateEntry(EntryGate.REGISTER_INDRIVENT) },
                                    onLogOut = { viewModel.logOut() }
                                )
                            }

                            composable(AppRoute.SUBSCRIPTIONS.route) {
                                SubscriptionsScreen(
                                    prefs = prefs,
                                    cloudProfile = cloudProfile,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoute.DISCOVER.route) {
                                DiscoverFeaturesScreen(
                                    onBack = { navController.popBackStack() },
                                    onNavigate = { route ->
                                        navController.navigate(route.route) { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(AppRoute.ABOUT_ICOM.route) {
                                AboutIcomScreen(
                                    apkInfo = apkInfo,
                                    downloadState = apkDownloadState,
                                    onBack = { navController.popBackStack() },
                                    onDownloadApk = { viewModel.exportRealApk() }
                                )
                            }

                            composable(AppRoute.ABOUT_INDRIVENT.route) {
                                AboutIndriventScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }
                }
            }
        }
    }
}
