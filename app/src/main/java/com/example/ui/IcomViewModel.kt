package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ConversationModel
import com.example.data.FeedbackModel
import com.example.data.IcomUnifiedRepository
import com.example.data.LibraryItemModel
import com.example.data.MemoryModel
import com.example.data.MessageModel
import com.example.data.ProjectModel
import com.example.data.ai.AiConversationContext
import com.example.data.ai.AttachedPayload
import com.example.data.ai.AttachmentProcessor
import com.example.data.ai.ChatHistoryTurn
import com.example.data.ai.IcomAiEngine
import com.example.data.ai.ImageAspectOption
import com.example.data.ai.ImageSizeOption
import com.example.data.ai.ImageStylePreset
import com.example.data.ai.SearchSource
import com.example.data.ai.WebSearchService
import com.example.data.apk.ApkExportManager
import com.example.data.apk.ApkExportResult
import com.example.data.apk.ApkPackageInfo
import com.example.data.auth.ActiveSession
import com.example.data.auth.AuthCoordinator
import com.example.data.auth.IndriventRegistrationResult
import com.example.data.local.AccentOption
import com.example.data.local.AppLanguage
import com.example.data.local.AppPreferences
import com.example.data.local.BackgroundThemeOption
import com.example.data.local.IcomDao
import com.example.data.local.IcomDatabase
import com.example.data.local.ResponseStyle
import com.example.data.local.UserPreferencesState
import com.example.data.local.VoicePersona
import com.example.data.remote.CloudRepository
import com.example.data.remote.CloudUserProfile
import com.example.voice.IcomVoiceManager
import com.example.voice.VoiceUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "IcomViewModel"

enum class EntryGate {
    SPLASH,
    MAIN_CHAT,
    WELCOME_AUTH,
    REGISTER_INDRIVENT,
    SIGN_IN_INDRIVENT,
    REGISTRATION_WELCOME
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val savedToLibrary: Boolean,
        val localPath: String? = null
    ) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface ApkDownloadUiState {
    data object Idle : ApkDownloadUiState
    data class Exporting(val progress: Float) : ApkDownloadUiState
    data class Ready(val location: String, val shareUri: Uri) : ApkDownloadUiState
    data class Error(val message: String) : ApkDownloadUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class IcomViewModel(
    private val appContext: Context,
    private val preferences: AppPreferences,
    private val dao: IcomDao,
    private val cloudRepository: CloudRepository,
    private val authCoordinator: AuthCoordinator,
    private val repository: IcomUnifiedRepository,
    private val aiEngine: IcomAiEngine,
    private val searchService: WebSearchService,
    val voiceManager: IcomVoiceManager
) : ViewModel() {

    val prefs: StateFlow<UserPreferencesState> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    private val _entryGate = MutableStateFlow(EntryGate.SPLASH)
    val entryGate: StateFlow<EntryGate> = _entryGate.asStateFlow()

    private val _hasPlayedSplash = MutableStateFlow(false)
    private val _pendingWelcomeName = MutableStateFlow("")
    val pendingWelcomeName: StateFlow<String> = _pendingWelcomeName.asStateFlow()

    private val _oneTimeRecoveryCode = MutableStateFlow<String?>(null)
    val oneTimeRecoveryCode: StateFlow<String?> = _oneTimeRecoveryCode.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val firebaseUserFlow: Flow<com.google.firebase.auth.FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
        Firebase.auth.addAuthStateListener(listener)
        awaitClose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val activeSession: StateFlow<ActiveSession> = combine(
        firebaseUserFlow,
        preferences.preferencesFlow
    ) { fbUser, prefState ->
        when {
            fbUser != null -> ActiveSession.GoogleUser(
                uid = fbUser.uid,
                email = fbUser.email,
                displayName = fbUser.displayName,
                photoUrl = fbUser.photoUrl?.toString()
            )
            !prefState.activeIndriventAccountId.isNullOrBlank() -> {
                val acc = dao.getAccountById(prefState.activeIndriventAccountId)
                if (acc != null) ActiveSession.IndriventUser(acc) else ActiveSession.Guest
            }
            else -> ActiveSession.Guest
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ActiveSession.Guest)

    val cloudProfile: StateFlow<CloudUserProfile?> = activeSession
        .flatMapLatest { session ->
            if (session is ActiveSession.GoogleUser) {
                cloudRepository.observeUserProfile(session.uid)
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        Log.w(TAG, "Profile observe error", fsErr ?: err)
                        emit(null)
                    }
            } else flowOf(null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val conversations: StateFlow<List<ConversationModel>> = activeSession
        .flatMapLatest { session ->
            repository.observeConversations(session)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    Log.w(TAG, "Conversations observe error", fsErr ?: err)
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryModel>> = activeSession
        .flatMapLatest { session ->
            repository.observeMemories(session)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<ProjectModel>> = activeSession
        .flatMapLatest { session ->
            repository.observeProjects(session)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryItems: StateFlow<List<LibraryItemModel>> = activeSession
        .flatMapLatest { session ->
            repository.observeLibrary(session)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    val messages: StateFlow<List<MessageModel>> = combine(activeSession, _activeConversationId) { session, convId ->
        session to convId
    }.flatMapLatest { (session, convId) ->
        if (convId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeMessages(session, convId)
            .catch { err ->
                val fsErr = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && err is CancellationException) throw err
                emit(emptyList())
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feedbackByMessageId: StateFlow<Map<String, FeedbackModel>> = activeSession
        .flatMapLatest { session ->
            repository.observeFeedback(session)
                .map { list -> list.associateBy { it.messageId } }
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    emit(emptyMap())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Chat Composer & Generation State
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _searchEnabled = MutableStateFlow(false)
    val searchEnabled: StateFlow<Boolean> = _searchEnabled.asStateFlow()

    private val _reasonEnabled = MutableStateFlow(false)
    val reasonEnabled: StateFlow<Boolean> = _reasonEnabled.asStateFlow()

    private val _attachedPayload = MutableStateFlow<AttachedPayload?>(null)
    val attachedPayload: StateFlow<AttachedPayload?> = _attachedPayload.asStateFlow()

    private val _lastSearchSources = MutableStateFlow<Map<String, List<SearchSource>>>(emptyMap())
    val lastSearchSources: StateFlow<Map<String, List<SearchSource>>> = _lastSearchSources.asStateFlow()

    // Image Studio
    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    // Network Connectivity
    private val _isOnline = MutableStateFlow(checkOnlineNow())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // APK Info & Export
    private val _apkInfo = MutableStateFlow(ApkExportManager.inspectInstalledApk(appContext))
    val apkInfo: StateFlow<ApkPackageInfo> = _apkInfo.asStateFlow()

    private val _apkDownloadState = MutableStateFlow<ApkDownloadUiState>(ApkDownloadUiState.Idle)
    val apkDownloadState: StateFlow<ApkDownloadUiState> = _apkDownloadState.asStateFlow()

    // Status Snackbar / Toast message
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var generationJob: Job? = null
    private var voiceJob: Job? = null

    init {
        observeConnectivity()
        runStartupSequence()
    }

    private fun runStartupSequence() {
        viewModelScope.launch {
            val currentPrefs = preferences.preferencesFlow.first()
            val hasGoogle = Firebase.auth.currentUser != null
            val hasIndrivent = !currentPrefs.activeIndriventAccountId.isNullOrBlank() &&
                dao.getAccountById(currentPrefs.activeIndriventAccountId) != null

            if (!hasGoogle && !hasIndrivent && !currentPrefs.hasExplicitlyLoggedOut) {
                // Silent check only if user hasn't explicitly logged out
                runCatching { authCoordinator.attemptSilentGoogleSignIn(appContext) }
            }

            if (!_hasPlayedSplash.value) {
                delay(1150L)
                _hasPlayedSplash.value = true
            }

            val updatedPrefs = preferences.preferencesFlow.first()
            val activeGoogle = Firebase.auth.currentUser != null
            val activeInd = !updatedPrefs.activeIndriventAccountId.isNullOrBlank() &&
                dao.getAccountById(updatedPrefs.activeIndriventAccountId) != null

            _entryGate.value = when {
                activeGoogle || activeInd -> EntryGate.MAIN_CHAT
                updatedPrefs.hasExplicitlyLoggedOut -> EntryGate.WELCOME_AUTH
                else -> EntryGate.MAIN_CHAT // Instant Access (Guest Mode)
            }
        }
    }

    private fun observeConnectivity() {
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { _isOnline.value = true }
                override fun onLost(network: Network) { _isOnline.value = checkOnlineNow() }
            })
        }
    }

    private fun checkOnlineNow(): Boolean = runCatching {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(true)

    fun showBanner(message: String) { _statusBanner.value = message }
    fun clearStatusBanner() { _statusBanner.value = null }
    fun clearChatError() { _chatError.value = null }
    fun clearAuthError() { _authError.value = null }

    fun navigateEntry(gate: EntryGate) {
        _authError.value = null
        _entryGate.value = gate
    }

    // --- Authentication Actions ---
    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val result = authCoordinator.signInWithGoogleInteractive(activityContext)
            _authLoading.value = false
            result.onSuccess {
                _activeConversationId.value = null
                _entryGate.value = EntryGate.MAIN_CHAT
            }.onFailure { err ->
                if (err !is androidx.credentials.exceptions.GetCredentialCancellationException) {
                    _authError.value = err.localizedMessage ?: "Google Sign-In failed."
                }
            }
        }
    }

    fun registerIndriventAccount(
        firstName: String,
        lastName: String,
        username: String,
        password: String,
        bio: String,
        avatarUri: String
    ) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = authCoordinator.registerIndriventAccount(
                firstName, lastName, username, password, bio, avatarUri
            )
            _authLoading.value = false
            res.onSuccess { reg: IndriventRegistrationResult ->
                _pendingWelcomeName.value = reg.account.firstName
                _oneTimeRecoveryCode.value = reg.oneTimeRecoveryCode
                _activeConversationId.value = null
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: "Registration failed."
            }
        }
    }

    fun confirmRecoveryCodeSaved() {
        _oneTimeRecoveryCode.value = null
        _entryGate.value = EntryGate.REGISTRATION_WELCOME
    }

    fun completeWelcomeExperience() {
        _entryGate.value = EntryGate.MAIN_CHAT
    }

    fun signInIndrivent(usernameOrId: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = authCoordinator.signInIndrivent(usernameOrId, password)
            _authLoading.value = false
            res.onSuccess {
                _activeConversationId.value = null
                _entryGate.value = EntryGate.MAIN_CHAT
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: "Sign in failed."
            }
        }
    }

    fun recoverIndriventPassword(usernameOrId: String, recoveryCode: String, newPassword: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = authCoordinator.recoverIndriventPassword(usernameOrId, recoveryCode, newPassword)
            _authLoading.value = false
            res.onSuccess {
                _statusBanner.value = "Password updated. You can now sign in with INDRIVENT."
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: "Password recovery failed."
            }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            authCoordinator.continueAsGuest()
            _activeConversationId.value = null
            _entryGate.value = EntryGate.MAIN_CHAT
        }
    }

    fun logOut() {
        viewModelScope.launch {
            stopGeneration()
            voiceManager.resetToIdle()
            _activeConversationId.value = null
            _activeProjectId.value = null
            authCoordinator.logOut(appContext)
            _entryGate.value = EntryGate.WELCOME_AUTH
        }
    }

    fun dismissGuestRegistrationPrompt() {
        viewModelScope.launch { preferences.dismissGuestPrompt() }
    }

    fun updateUserProfile(firstName: String, lastName: String, bio: String, avatarUri: String) {
        viewModelScope.launch {
            val session = activeSession.value
            when (session) {
                is ActiveSession.GoogleUser -> {
                    val existing = cloudProfile.value
                    cloudRepository.updateUserProfile(
                        uid = session.uid,
                        firstName = firstName,
                        lastName = lastName,
                        username = existing?.username.orEmpty(),
                        bio = bio,
                        avatarUri = avatarUri
                    ).onSuccess { _statusBanner.value = "Profile updated." }
                        .onFailure { _statusBanner.value = it.localizedMessage }
                }
                is ActiveSession.IndriventUser -> {
                    authCoordinator.updateIndriventProfile(session.account, firstName, lastName, bio, avatarUri)
                        .onSuccess { _statusBanner.value = "Profile updated." }
                        .onFailure { _statusBanner.value = it.localizedMessage }
                }
                ActiveSession.Guest -> Unit
            }
        }
    }

    // --- Chat Actions ---
    fun toggleSearch() { _searchEnabled.value = !_searchEnabled.value }
    fun toggleReason() { _reasonEnabled.value = !_reasonEnabled.value }

    fun attachUri(uri: Uri) {
        viewModelScope.launch {
            AttachmentProcessor.loadAttachment(appContext, uri)
                .onSuccess { _attachedPayload.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to read attachment." }
        }
    }

    fun clearAttachment() { _attachedPayload.value = null }

    fun startNewConversation(projectId: String? = null) {
        stopGeneration()
        _activeConversationId.value = null
        _activeProjectId.value = projectId
        _chatError.value = null
        _streamingText.value = ""
    }

    fun openConversation(conversation: ConversationModel) {
        stopGeneration()
        _activeConversationId.value = conversation.id
        _activeProjectId.value = conversation.projectId.ifBlank { null }
        _chatError.value = null
        _streamingText.value = ""
    }

    fun renameConversation(conversation: ConversationModel, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateConversation(
                session = activeSession.value,
                conversationId = conversation.id,
                title = newTitle.trim(),
                projectId = conversation.projectId,
                preview = conversation.lastMessagePreview
            )
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(activeSession.value, conversationId)
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        val attachment = _attachedPayload.value
        if (text.isBlank() && attachment == null) return
        if (_isGenerating.value) return
        if (!isOnline.value) {
            _chatError.value = "No internet connection detected. Please reconnect and try again."
            return
        }

        val currentSession = activeSession.value
        val currentPrefs = prefs.value
        val isPro = cloudProfile.value?.plan == "PRO"

        viewModelScope.launch {
            if (!isPro && currentPrefs.cooldownUntilMillis > System.currentTimeMillis()) {
                val minsLeft = ((currentPrefs.cooldownUntilMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)
                _chatError.value = "Daily Free plan limit (24 messages) reached. Your quota resets in ~${minsLeft / 60}h ${minsLeft % 60}m."
                return@launch
            }

            val allowed = repository.checkAndConsumePromptQuota(isPro)
            if (!allowed) {
                _chatError.value = "Daily Free plan limit reached. Please wait 2h 45m or upgrade to Pro."
                return@launch
            }

            if (currentSession is ActiveSession.Guest) {
                preferences.incrementGuestMessageCount()
            }

            _chatError.value = null
            val promptText = text.ifBlank { "Analyze the attached file: ${attachment?.displayName.orEmpty()}" }
            val useSearch = _searchEnabled.value
            val useReason = _reasonEnabled.value
            _attachedPayload.value = null

            val existingConvId = _activeConversationId.value
            val projectId = _activeProjectId.value.orEmpty()
            val convId = existingConvId ?: repository.createConversation(
                session = currentSession,
                title = promptText.take(48),
                projectId = projectId,
                preview = promptText.take(120)
            ).getOrElse { err ->
                _chatError.value = err.localizedMessage ?: "Failed to create conversation."
                return@launch
            }
            if (existingConvId == null) {
                _activeConversationId.value = convId
            }

            val priorMessages = messages.value
            repository.addMessage(
                session = currentSession,
                conversationId = convId,
                role = "user",
                content = promptText,
                attachmentName = attachment?.displayName.orEmpty(),
                attachmentType = attachment?.mimeType.orEmpty(),
                searchUsed = useSearch,
                reasonUsed = useReason
            )

            val imgGenPrompt = extractDirectImageGenPrompt(promptText)
            if (attachment == null && imgGenPrompt != null) {
                generateImageInsideChat(
                    session = currentSession,
                    conversationId = convId,
                    imagePrompt = imgGenPrompt,
                    isPro = isPro
                )
            } else {
                generateAssistantReply(
                    session = currentSession,
                    conversationId = convId,
                    promptText = promptText,
                    historyTurns = priorMessages.map { ChatHistoryTurn(it.role, it.content) },
                    attachment = attachment,
                    useSearch = useSearch,
                    useReason = useReason,
                    isPro = isPro
                )
            }
        }
    }

    private fun extractDirectImageGenPrompt(raw: String): String? {
        val trimmed = raw.trim()
        val prefixes = listOf(
            "/image ", "generate image of ", "generate an image of ", "create image of ", "create an image of ",
            "draw ", "اصنع صورة ", "أنشئ صورة ", "انشئ صورة ", "ارسم ", "توليد صورة "
        )
        val lower = trimmed.lowercase()
        for (p in prefixes) {
            if (lower.startsWith(p)) {
                val subject = trimmed.drop(p.length).trim()
                if (subject.length >= 3) return subject
            }
        }
        return null
    }

    private fun generateImageInsideChat(
        session: ActiveSession,
        conversationId: String,
        imagePrompt: String,
        isPro: Boolean
    ) {
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingText.value = ""
            _chatError.value = null
            try {
                val bitmap = aiEngine.generateImage(
                    imagePrompt,
                    ImageStylePreset.CINEMATIC,
                    ImageAspectOption.SQUARE,
                    ImageSizeOption.SIZE_1K
                )
                val savedItem = repository.saveGeneratedBitmapToLibrary(session, bitmap, imagePrompt).getOrThrow()
                val replyText = "تم إنشاء الصورة المطلوبة لـ: \"$imagePrompt\""
                repository.addMessage(
                    session = session,
                    conversationId = conversationId,
                    role = "model",
                    content = replyText,
                    generatedImagePath = savedItem.localPath,
                    generatedImagePrompt = imagePrompt
                )
                val activeConv = conversations.value.firstOrNull { it.id == conversationId }
                repository.updateConversation(
                    session = session,
                    conversationId = conversationId,
                    title = activeConv?.title ?: imagePrompt.take(48),
                    projectId = _activeProjectId.value.orEmpty(),
                    preview = replyText.take(120)
                )
                if (session is ActiveSession.GoogleUser && !isPro) {
                    val p = prefs.value
                    cloudRepository.updateUsageCounters(session.uid, p.dailyPromptCount.toLong(), p.cooldownUntilMillis)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "In-chat image generation failed", e)
                _chatError.value = e.localizedMessage ?: "فشل إنشاء الصورة داخل المحادثة."
            } finally {
                _isGenerating.value = false
                _streamingText.value = ""
            }
        }
    }

    fun regenerateImageInChat(message: MessageModel) {
        val convId = message.conversationId.ifBlank { _activeConversationId.value.orEmpty() }
        val imgPrompt = message.generatedImagePrompt.ifBlank { message.content }.trim()
        if (convId.isBlank() || imgPrompt.isBlank() || _isGenerating.value) return
        viewModelScope.launch {
            _isGenerating.value = true
            _chatError.value = null
            try {
                val bitmap = aiEngine.generateImage(
                    imgPrompt,
                    ImageStylePreset.CINEMATIC,
                    ImageAspectOption.SQUARE,
                    ImageSizeOption.SIZE_1K
                )
                val savedItem = repository.saveGeneratedBitmapToLibrary(activeSession.value, bitmap, imgPrompt).getOrThrow()
                repository.updateMessageGeneratedImage(
                    session = activeSession.value,
                    conversationId = convId,
                    messageId = message.id,
                    generatedImagePath = savedItem.localPath,
                    generatedImagePrompt = imgPrompt
                )
                _statusBanner.value = "تمت إعادة إنشاء الصورة بنجاح"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate image in chat failed", e)
                _chatError.value = e.localizedMessage ?: "فشلت إعادة إنشاء الصورة."
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun sendGeneratedImageToChat(prompt: String, localPath: String) {
        if (localPath.isBlank()) return
        viewModelScope.launch {
            val session = activeSession.value
            val convId = _activeConversationId.value ?: repository.createConversation(
                session = session,
                title = prompt.take(48).ifBlank { "I.COM Image" },
                projectId = _activeProjectId.value.orEmpty(),
                preview = prompt.take(120)
            ).getOrNull()?.also { _activeConversationId.value = it } ?: return@launch

            repository.addMessage(
                session = session,
                conversationId = convId,
                role = "user",
                content = prompt.ifBlank { "Create image" }
            )
            repository.addMessage(
                session = session,
                conversationId = convId,
                role = "model",
                content = "تم إنشاء هذه الصورة عبر I.COM Image Studio:",
                generatedImagePath = localPath,
                generatedImagePrompt = prompt
            )
        }
    }

    fun regenerateLastResponse() {
        val currentMsgs = messages.value
        val convId = _activeConversationId.value ?: return
        if (currentMsgs.isEmpty() || _isGenerating.value) return
        val last = currentMsgs.last()
        val lastUser = if (last.role == "model") {
            currentMsgs.dropLast(1).lastOrNull { it.role == "user" }
        } else {
            currentMsgs.lastOrNull { it.role == "user" }
        } ?: return

        viewModelScope.launch {
            if (last.role == "model") {
                repository.deleteMessage(activeSession.value, convId, last.id)
            }
            val historyBeforeUser = currentMsgs
                .takeWhile { it.id != lastUser.id }
                .map { ChatHistoryTurn(it.role, it.content) }
            generateAssistantReply(
                session = activeSession.value,
                conversationId = convId,
                promptText = lastUser.content,
                historyTurns = historyBeforeUser,
                attachment = null,
                useSearch = lastUser.searchUsed,
                useReason = lastUser.reasonUsed,
                isPro = cloudProfile.value?.plan == "PRO"
            )
        }
    }

    fun editAndResendUserMessage(userMessage: MessageModel, newContent: String) {
        val clean = newContent.trim()
        if (clean.isBlank() || _isGenerating.value) return
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            val currentMsgs = messages.value
            val idx = currentMsgs.indexOfFirst { it.id == userMessage.id }
            if (idx >= 0) {
                currentMsgs.drop(idx + 1).forEach { trailing ->
                    repository.deleteMessage(activeSession.value, convId, trailing.id)
                }
            }
            repository.updateMessageContent(activeSession.value, convId, userMessage.id, clean)
            val historyBefore = currentMsgs.take(idx.coerceAtLeast(0)).map { ChatHistoryTurn(it.role, it.content) }
            generateAssistantReply(
                session = activeSession.value,
                conversationId = convId,
                promptText = clean,
                historyTurns = historyBefore,
                attachment = null,
                useSearch = userMessage.searchUsed,
                useReason = userMessage.reasonUsed,
                isPro = cloudProfile.value?.plan == "PRO"
            )
        }
    }

    fun stopGeneration() {
        val partial = _streamingText.value
        val convId = _activeConversationId.value
        generationJob?.cancel()
        generationJob = null
        if (_isGenerating.value && partial.isNotBlank() && convId != null) {
            viewModelScope.launch {
                repository.addMessage(
                    session = activeSession.value,
                    conversationId = convId,
                    role = "model",
                    content = partial
                )
            }
        }
        _isGenerating.value = false
        _streamingText.value = ""
    }

    private fun generateAssistantReply(
        session: ActiveSession,
        conversationId: String,
        promptText: String,
        historyTurns: List<ChatHistoryTurn>,
        attachment: AttachedPayload?,
        useSearch: Boolean,
        useReason: Boolean,
        isPro: Boolean
    ) {
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingText.value = ""
            _chatError.value = null
            try {
                val sources = if (useSearch) {
                    searchService.search(promptText, prefs.value.language.code)
                } else emptyList()

                val retrievedImagesJson = if (useSearch || WebSearchService.shouldSearchImagesForPrompt(promptText)) {
                    val webImages = searchService.searchImages(promptText, prefs.value.language.code)
                    WebSearchService.encodeImagesJson(webImages)
                } else ""

                val aiContext = buildAiContext(session, useReason, sources)
                val finalBuffer = StringBuilder()

                aiEngine.streamReply(
                    userMessage = promptText,
                    history = historyTurns,
                    context = aiContext,
                    attachment = attachment
                ).collect { fullSoFar ->
                    finalBuffer.clear()
                    finalBuffer.append(fullSoFar)
                    _streamingText.value = fullSoFar
                }

                val replyText = finalBuffer.toString()
                val msgId = repository.addMessage(
                    session = session,
                    conversationId = conversationId,
                    role = "model",
                    content = replyText,
                    searchUsed = useSearch,
                    reasonUsed = useReason,
                    retrievedImagesJson = retrievedImagesJson
                ).getOrNull()

                if (msgId != null && sources.isNotEmpty()) {
                    _lastSearchSources.value = _lastSearchSources.value + (msgId to sources)
                }

                val activeConv = conversations.value.firstOrNull { it.id == conversationId }
                repository.updateConversation(
                    session = session,
                    conversationId = conversationId,
                    title = activeConv?.title ?: promptText.take(48),
                    projectId = _activeProjectId.value.orEmpty(),
                    preview = replyText.take(120)
                )

                // Sync Free usage counters to Firestore when Google user
                if (session is ActiveSession.GoogleUser && !isPro) {
                    val p = prefs.value
                    cloudRepository.updateUsageCounters(
                        session.uid,
                        p.dailyPromptCount.toLong(),
                        p.cooldownUntilMillis
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to get response from I.COM AI."
            } finally {
                _isGenerating.value = false
                _streamingText.value = ""
            }
        }
    }

    private fun buildAiContext(
        session: ActiveSession,
        reasonMode: Boolean,
        sources: List<SearchSource>
    ): AiConversationContext {
        val currentPrefs = prefs.value
        val activeProj = projects.value.firstOrNull { it.id == _activeProjectId.value }
        val activeMemories = if (currentPrefs.memoryEnabled) {
            memories.value.filter { it.enabled }.map { "[${it.category}] ${it.content}" }
        } else emptyList()

        val (firstName, lastName, bio, isGuest) = when (session) {
            is ActiveSession.GoogleUser -> {
                val cp = cloudProfile.value
                val fn = cp?.firstName?.ifBlank { null }
                    ?: session.displayName?.split(" ")?.firstOrNull()
                Quad(fn, cp?.lastName, cp?.bio, false)
            }
            is ActiveSession.IndriventUser -> Quad(
                session.account.firstName,
                session.account.lastName,
                session.account.bio,
                false
            )
            ActiveSession.Guest -> Quad(null, null, null, true)
        }

        return AiConversationContext(
            userFirstName = firstName,
            userLastName = lastName,
            userBio = bio,
            isGuest = isGuest,
            language = currentPrefs.language,
            responseStyle = currentPrefs.responseStyle,
            memories = activeMemories,
            projectName = activeProj?.name,
            projectInstructions = activeProj?.instructions,
            reasonMode = reasonMode,
            searchSources = sources
        )
    }

    // --- Voice Assistant ---
    fun startVoiceTurn(continuousMode: Boolean) {
        voiceManager.startListening(prefs.value.language) { spokenText ->
            voiceJob?.cancel()
            voiceJob = viewModelScope.launch {
                voiceManager.setProcessing()
                try {
                    val ctx = buildAiContext(activeSession.value, reasonMode = false, sources = emptyList())
                    val sb = StringBuilder()
                    aiEngine.streamReply(spokenText, emptyList(), ctx).collect { latest ->
                        sb.clear()
                        sb.append(latest)
                    }
                    val answer = sb.toString()
                    val p = prefs.value
                    if (p.voiceAutoSpeak && !voiceManager.isMuted.value) {
                        voiceManager.speak(answer, p.language, p.voicePersona, p.voiceSpeed)
                    } else {
                        voiceManager.resetToIdle()
                    }
                    // Also record into an active voice conversation if signed in or guest
                    val convId = _activeConversationId.value ?: repository.createConversation(
                        activeSession.value,
                        "Voice: ${spokenText.take(36)}",
                        "",
                        answer.take(120)
                    ).getOrNull()?.also { _activeConversationId.value = it }
                    if (convId != null) {
                        repository.addMessage(activeSession.value, convId, "user", spokenText)
                        repository.addMessage(activeSession.value, convId, "model", answer)
                    }
                    if (continuousMode) {
                        // User can tap mic again or wait for speaking to finish
                        while (voiceManager.voiceState.value is VoiceUiState.Speaking) {
                            delay(300L)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Voice AI error", e)
                    _statusBanner.value = e.localizedMessage ?: "Voice AI request failed."
                    voiceManager.resetToIdle()
                }
            }
        }
    }

    // --- Image Generation ---
    fun generateImage(
        prompt: String,
        style: ImageStylePreset,
        aspect: ImageAspectOption,
        size: ImageSizeOption
    ) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            try {
                val bitmap = aiEngine.generateImage(prompt, style, aspect, size)
                val saved = repository.saveGeneratedBitmapToLibrary(activeSession.value, bitmap, prompt)
                _imageGenState.value = ImageGenUiState.Success(
                    bitmap = bitmap,
                    prompt = prompt,
                    savedToLibrary = saved.isSuccess,
                    localPath = saved.getOrNull()?.localPath
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation error", e)
                _imageGenState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Image generation failed."
                )
            }
        }
    }

    // --- Message Feedback ---
    fun submitFeedback(message: MessageModel, rating: String, complaint: String, explanation: String) {
        if (feedbackByMessageId.value.containsKey(message.id)) return
        val convId = message.conversationId.ifBlank { _activeConversationId.value.orEmpty() }
        if (convId.isBlank()) return
        viewModelScope.launch {
            repository.submitFeedback(
                session = activeSession.value,
                conversationId = convId,
                messageId = message.id,
                rating = rating,
                complaint = complaint,
                explanation = explanation
            ).onSuccess { recorded ->
                if (recorded) {
                    _statusBanner.value = "شكراً لك، نشكرك على ملاحظتك!"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Unable to submit feedback."
            }
        }
    }

    // --- Memory, Projects, Library, Preferences ---
    fun saveMemory(id: String? = null, category: String, content: String, enabled: Boolean = true) {
        viewModelScope.launch {
            repository.upsertMemory(activeSession.value, id, category, content, enabled)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(activeSession.value, id) }
    }

    fun saveProject(id: String? = null, name: String, description: String, instructions: String) {
        viewModelScope.launch {
            repository.upsertProject(activeSession.value, id, name, description, instructions)
                .onSuccess { _statusBanner.value = "Project saved." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(activeSession.value, id)
            if (_activeProjectId.value == id) _activeProjectId.value = null
        }
    }

    fun toggleLibraryFavorite(item: LibraryItemModel) {
        viewModelScope.launch { repository.toggleLibraryFavorite(activeSession.value, item) }
    }

    fun deleteLibraryItem(itemId: String) {
        viewModelScope.launch { repository.deleteLibraryItem(activeSession.value, itemId) }
    }

    fun setAccent(option: AccentOption) = viewModelScope.launch { preferences.setAccent(option) }
    fun setBackground(option: BackgroundThemeOption) = viewModelScope.launch { preferences.setBackgroundTheme(option) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { preferences.setLanguage(lang) }
    fun setResponseStyle(style: ResponseStyle) = viewModelScope.launch { preferences.setResponseStyle(style) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setMemoryEnabled(enabled) }
    fun setVoiceSettings(autoSpeak: Boolean, speed: Float, persona: VoicePersona) =
        viewModelScope.launch { preferences.setVoiceSettings(autoSpeak, speed, persona) }

    fun setNotificationSettings(usageAlerts: Boolean, subscriptionAlerts: Boolean, updates: Boolean) =
        viewModelScope.launch { preferences.setNotificationSettings(usageAlerts, subscriptionAlerts, updates) }

    fun setCustomOfficialAsset(slotId: String, uri: Uri?) {
        viewModelScope.launch {
            preferences.setCustomOfficialAsset(slotId, uri?.toString())
            _statusBanner.value = "Official asset slot updated."
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            val currentSession = activeSession.value
            if (currentSession is ActiveSession.GoogleUser) {
                conversations.value.forEach { cloudRepository.deleteConversation(currentSession.uid, it.id) }
            } else {
                repository.clearAllLocalHistory(currentSession)
            }
            _activeConversationId.value = null
            _statusBanner.value = "Conversation history cleared."
        }
    }

    suspend fun exportUserDataJson(): String =
        repository.exportLocalDataJson(conversations.value, memories.value, projects.value)

    // --- APK Download / Export ---
    fun exportRealApk() {
        if (_apkDownloadState.value is ApkDownloadUiState.Exporting) return
        viewModelScope.launch {
            _apkDownloadState.value = ApkDownloadUiState.Exporting(0.05f)
            when (val res = ApkExportManager.exportRealApk(appContext) { prog ->
                _apkDownloadState.value = ApkDownloadUiState.Exporting(prog)
            }) {
                is ApkExportResult.Success -> {
                    _apkDownloadState.value = ApkDownloadUiState.Ready(res.displayLocation, res.shareUri)
                    _statusBanner.value = "I.COM.apk saved to ${res.displayLocation}"
                }
                is ApkExportResult.Failure -> {
                    _apkDownloadState.value = ApkDownloadUiState.Error(res.reason)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                val prefs = AppPreferences(app)
                val dao = IcomDatabase.getInstance(app).icomDao()
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val cloud = CloudRepository(db)
                val authCoord = AuthCoordinator(dao, prefs, cloud)
                val unified = IcomUnifiedRepository(app, dao, cloud, prefs)
                val ai = IcomAiEngine()
                val search = WebSearchService()
                val voice = IcomVoiceManager(app)
                IcomViewModel(app, prefs, dao, cloud, authCoord, unified, ai, search, voice)
            }
        }
    }
}
