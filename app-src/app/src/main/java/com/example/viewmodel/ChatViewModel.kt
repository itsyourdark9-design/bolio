package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.call.CallTonePlayer
import com.example.call.WebRtcCallManager
import com.example.data.AppSettings
import com.example.data.ChatRepository
import com.example.data.SettingsRepository
import com.example.data.ThemeMode
import com.example.data.handleFirestoreError
import com.example.data.model.AppUpdateInfo
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FriendRequest
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.StarredMessage
import com.example.data.model.TypingStatus
import com.example.data.model.UiState
import com.example.data.model.UserPrivatePrefs
import com.example.service.BolioAppState
import com.example.util.EncodedFileAttachment
import com.example.util.EncodedVideoAttachment
import com.example.util.NotificationHelper
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate

data class OnboardingState(
    val checked: Boolean = false,
    val needsSetup: Boolean = false,
    val suggestedName: String = "",
    val isSaving: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val appContext: Context,
    private val repository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String?,
    val currentUserPhotoUrl: String?
) : ViewModel() {

    val callManager = WebRtcCallManager(appContext.applicationContext)

    val appSettingsState: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _onboardingState = MutableStateFlow(OnboardingState(suggestedName = currentUserName))
    val onboardingState: StateFlow<OnboardingState> = _onboardingState.asStateFlow()

    private val _draftText = MutableStateFlow("")
    val draftText: StateFlow<String> = _draftText.asStateFlow()

    private val _replyTarget = MutableStateFlow<ChatMessage?>(null)
    val replyTarget: StateFlow<ChatMessage?> = _replyTarget.asStateFlow()

    private val _editingTarget = MutableStateFlow<ChatMessage?>(null)
    val editingTarget: StateFlow<ChatMessage?> = _editingTarget.asStateFlow()

    private val _pendingPhotoBase64 = MutableStateFlow<String?>(null)
    val pendingPhotoBase64: StateFlow<String?> = _pendingPhotoBase64.asStateFlow()

    // App version & updates
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _showWhatsNewDialog = MutableStateFlow(false)
    val showWhatsNewDialog: StateFlow<Boolean> = _showWhatsNewDialog.asStateFlow()

    // Call UI state
    private val _activeCallSession = MutableStateFlow<CallSession?>(null)
    val activeCallSession: StateFlow<CallSession?> = _activeCallSession.asStateFlow()

    private val _ringingIncomingCall = MutableStateFlow<CallSession?>(null)
    val ringingIncomingCall: StateFlow<CallSession?> = _ringingIncomingCall.asStateFlow()

    private val _isCallMicMuted = MutableStateFlow(false)
    val isCallMicMuted: StateFlow<Boolean> = _isCallMicMuted.asStateFlow()

    private val _isCallSpeakerOn = MutableStateFlow(false)
    val isCallSpeakerOn: StateFlow<Boolean> = _isCallSpeakerOn.asStateFlow()

    private val _isCallCameraEnabled = MutableStateFlow(true)
    val isCallCameraEnabled: StateFlow<Boolean> = _isCallCameraEnabled.asStateFlow()

    private val _callElapsedSeconds = MutableStateFlow(0)
    val callElapsedSeconds: StateFlow<Int> = _callElapsedSeconds.asStateFlow()

    val isCallConnected: StateFlow<Boolean> = callManager.isConnected
    val hasRemoteVideo: StateFlow<Boolean> = callManager.hasRemoteVideo
    val isRemoteCameraEnabled: StateFlow<Boolean> = callManager.isRemoteCameraEnabled

    private var typingTimeoutJob: Job? = null
    private var lastTypingSentAt = 0L
    private var isAppInForeground = true
    private var callSessionObserverJob: Job? = null
    private var remoteIceObserverJob: Job? = null
    private var callTimerJob: Job? = null
    private var callTimeoutJob: Job? = null
    private var pendingCallCanceled = false
    private var lastNotifiedCallId: String? = null

    val roomsState: StateFlow<UiState<List<ChatRoom>>> = repository
        .observeRooms(currentUserId)
        .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
        .catch { e ->
            if (e is CancellationException) throw e
            val wrapped = handleFirestoreError(
                error = (e.cause as? FirebaseFirestoreException) ?: (e as? Exception ?: Exception(e)),
                operation = "observe_rooms",
                userId = currentUserId
            )
            emit(UiState.Error(wrapped.message ?: "Unable to load chats."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val callHistoryState: StateFlow<UiState<List<CallSession>>> = repository
        .observeCallHistory(currentUserId)
        .map<List<CallSession>, UiState<List<CallSession>>> { UiState.Success(it) }
        .catch { e ->
            if (e is CancellationException) throw e
            val wrapped = handleFirestoreError(
                error = (e.cause as? FirebaseFirestoreException) ?: (e as? Exception ?: Exception(e)),
                operation = "observe_call_history",
                userId = currentUserId
            )
            emit(UiState.Error(wrapped.message ?: "Unable to load call history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val directoryState: StateFlow<UiState<List<PublicUser>>> = repository
        .observeDirectoryUsers()
        .map<List<PublicUser>, UiState<List<PublicUser>>> { UiState.Success(it) }
        .catch { e ->
            if (e is CancellationException) throw e
            val wrapped = handleFirestoreError(
                error = (e.cause as? FirebaseFirestoreException) ?: (e as? Exception ?: Exception(e)),
                operation = "observe_directory",
                userId = currentUserId
            )
            emit(UiState.Error(wrapped.message ?: "Unable to load people directory."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val friendUids: StateFlow<Set<String>> = repository
        .observeFriendships(currentUserId)
        .map { list ->
            list.mapNotNull { friendship ->
                friendship.userIds.firstOrNull { it != currentUserId }
            }.toSet()
        }
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    val incomingFriendRequests: StateFlow<List<FriendRequest>> = repository
        .observeIncomingFriendRequests(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val outgoingFriendRequests: StateFlow<List<FriendRequest>> = repository
        .observeOutgoingFriendRequests(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val privatePrefsState: StateFlow<UserPrivatePrefs> = repository
        .observePrivatePrefs(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(UserPrivatePrefs())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPrivatePrefs()
        )

    val starredMessagesState: StateFlow<List<StarredMessage>> = repository
        .observeStarredMessages(currentUserId)
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val directoryById: StateFlow<Map<String, PublicUser>> = directoryState
        .map { state ->
            (state as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val friendsList: StateFlow<List<PublicUser>> = combine(directoryById, friendUids) { dir, friends ->
        friends.mapNotNull { dir[it] }.sortedBy { it.displayName.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val liveProfile: StateFlow<PublicUser?> = directoryById
        .map { it[currentUserId] }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val effectiveUserName: StateFlow<String> = liveProfile
        .map { it?.displayName?.takeIf { name -> name.isNotBlank() } ?: currentUserName }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = currentUserName
        )

    val activeRoom: StateFlow<ChatRoom?> = combine(roomsState, activeRoomId) { state, roomId ->
        if (roomId == null || state !is UiState.Success) null
        else state.data.firstOrNull { it.id == roomId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = activeRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(roomId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { e ->
                        if (e is CancellationException) throw e
                        val wrapped = handleFirestoreError(
                            error = (e.cause as? FirebaseFirestoreException) ?: (e as? Exception ?: Exception(e)),
                            operation = "observe_messages:$roomId",
                            userId = currentUserId
                        )
                        emit(UiState.Error(wrapped.message ?: "Unable to load messages."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val typingUsersState: StateFlow<List<TypingStatus>> = activeRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) flowOf(emptyList())
            else repository.observeTypingUsers(roomId, currentUserId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        // Auto-mark read when active room receives new messages
        viewModelScope.launch {
            activeRoom.filterNotNull().collect { room ->
                if (appSettingsState.value.readReceiptsEnabled && room.unreadCountFor(currentUserId) > 0L) {
                    repository.markRoomAsRead(room.id, currentUserId, room.messageCount)
                }
            }
        }

        // Fallback message notification watcher when background service is inactive
        viewModelScope.launch(Dispatchers.Default) {
            roomsState.collect { state ->
                if (state !is UiState.Success) return@collect
                if (BolioAppState.isSyncServiceRunning) return@collect

                val settings = appSettingsState.value
                val prefs = privatePrefsState.value
                val dir = directoryById.value

                state.data.forEach { room ->
                    val isIncoming = room.lastMessageSenderId != currentUserId &&
                        !room.lastMessageSenderId.isNullOrBlank()
                    val isRoomCurrentlyVisible = isAppInForeground && _activeRoomId.value == room.id
                    val isMuted = prefs.mutedRoomIds.contains(room.id) || prefs.archivedRoomIds.contains(room.id)
                    val canNotify = isIncoming &&
                        !isRoomCurrentlyVisible &&
                        !isMuted &&
                        settings.notificationsEnabled

                    val shouldNotify = NotificationHelper.shouldNotifyForIncomingMessage(
                        context = appContext,
                        userId = currentUserId,
                        roomId = room.id,
                        currentCount = room.messageCount,
                        canNotify = canNotify
                    )

                    if (shouldNotify) {
                        val senderName = room.lastMessageSender?.takeIf { it.isNotBlank() }
                            ?: room.lastMessageSenderId?.let { dir[it]?.displayName }
                            ?: room.resolvedTitle(currentUserId, dir)
                        val title = if (room.roomType == RoomType.GROUP.name) {
                            room.resolvedTitle(currentUserId, dir)
                        } else {
                            senderName
                        }
                        val body = NotificationHelper.formatInstagramMessageBody(
                            senderName = senderName,
                            rawMessage = room.lastMessageText
                        )
                        NotificationHelper.showMessageNotification(
                            context = appContext,
                            roomId = room.id,
                            title = title,
                            body = body,
                            soundEnabled = settings.notificationSoundEnabled,
                            vibrationEnabled = settings.vibrationEnabled,
                            messageCount = room.messageCount
                        )
                    }
                }
            }
        }

        // Incoming call listener for immediate full-screen overlay
        viewModelScope.launch {
            repository.observeIncomingCalls(currentUserId)
                .catch { e ->
                    if (e is CancellationException) throw e
                }
                .collect { incoming ->
                    val currentActive = _activeCallSession.value
                    val nextCall = incoming.firstOrNull {
                        it.status == CallStatus.RINGING.name && !it.offerSdp.isNullOrBlank()
                    }
                    if (currentActive == null && nextCall != null) {
                        _ringingIncomingCall.value = nextCall
                        if (!BolioAppState.isSyncServiceRunning && lastNotifiedCallId != nextCall.id) {
                            lastNotifiedCallId = nextCall.id
                            NotificationHelper.showIncomingCallNotification(
                                context = appContext,
                                callId = nextCall.id,
                                callerName = nextCall.callerName,
                                isVideo = nextCall.isVideo(),
                                soundEnabled = appSettingsState.value.callRingtoneEnabled,
                                postSystemNotification = !isAppInForeground
                            )
                        }
                    } else {
                        val existingRinging = _ringingIncomingCall.value
                        if (existingRinging != null && incoming.none { it.id == existingRinging.id }) {
                            NotificationHelper.cancelIncomingCallNotification(appContext, existingRinging.id)
                            _ringingIncomingCall.value = null
                        }
                    }
                }
        }

        // Show What's New dialog on first launch of a newly updated build + background update check
        viewModelScope.launch {
            val initialSettings = settingsRepository.settingsFlow.first()
            if (initialSettings.lastSeenVersionCode < BuildConfig.VERSION_CODE) {
                _showWhatsNewDialog.value = true
            }
            NotificationHelper.setCustomRingtoneUri(appContext, initialSettings.customRingtoneUri)
            checkForUpdates(manual = false)
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        BolioAppState.isAppInForeground = inForeground
        val showOnline = appSettingsState.value.showOnlineStatus
        setOnlinePresence(inForeground && showOnline)
    }

    fun syncUser(user: FirebaseUser) {
        viewModelScope.launch {
            val result = repository.syncSignedInUser(user, appSettingsState.value.showOnlineStatus)
            result.onSuccess { sync ->
                _onboardingState.value = OnboardingState(
                    checked = true,
                    needsSetup = sync.needsProfileSetup,
                    suggestedName = sync.displayName.ifBlank { currentUserName }
                )
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Failed to sync profile."
                _onboardingState.value = _onboardingState.value.copy(
                    checked = true,
                    needsSetup = false
                )
            }
        }
    }

    fun submitOnboardingProfile(username: String, dobIso: String) {
        if (_onboardingState.value.isSaving) return
        _onboardingState.value = _onboardingState.value.copy(isSaving = true, error = null)
        viewModelScope.launch {
            val result = repository.completeOnboardingProfile(
                currentUserId = currentUserId,
                username = username,
                dateOfBirth = dobIso
            )
            result.onSuccess {
                _onboardingState.value = _onboardingState.value.copy(
                    checked = true,
                    needsSetup = false,
                    suggestedName = username.trim(),
                    isSaving = false,
                    error = null
                )
            }.onFailure { err ->
                _onboardingState.value = _onboardingState.value.copy(
                    isSaving = false,
                    error = err.message ?: "Unable to save your profile. Please try again."
                )
            }
        }
    }

    fun dismissOnboardingError() {
        _onboardingState.value = _onboardingState.value.copy(error = null)
    }

    fun setOnlinePresence(online: Boolean) {
        viewModelScope.launch {
            val effective = online && appSettingsState.value.showOnlineStatus
            repository.setOnlinePresence(currentUserId, effective)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openRoom(roomId: String) {
        if (_activeRoomId.value == roomId) return
        clearTypingInActiveRoom()
        _draftText.value = ""
        _replyTarget.value = null
        _editingTarget.value = null
        _pendingPhotoBase64.value = null
        _activeRoomId.value = roomId
        BolioAppState.activeRoomId = roomId
        NotificationHelper.cancelMessageNotification(appContext, roomId)
    }

    fun closeRoom() {
        clearTypingInActiveRoom()
        _draftText.value = ""
        _replyTarget.value = null
        _editingTarget.value = null
        _pendingPhotoBase64.value = null
        _activeRoomId.value = null
        BolioAppState.activeRoomId = null
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun onDraftChanged(newText: String) {
        if (newText.length > 2000) return
        _draftText.value = newText
        val roomId = _activeRoomId.value ?: return
        if (_editingTarget.value != null) return
        if (!appSettingsState.value.typingIndicatorsEnabled) return

        val now = System.currentTimeMillis()
        if (newText.isBlank()) {
            clearTypingInActiveRoom()
            return
        }
        if (now - lastTypingSentAt > 3_000L) {
            lastTypingSentAt = now
            viewModelScope.launch {
                repository.setTypingStatus(roomId, currentUserId, effectiveUserName.value, true)
            }
        }
        typingTimeoutJob?.cancel()
        typingTimeoutJob = viewModelScope.launch {
            delay(4_500L)
            repository.setTypingStatus(roomId, currentUserId, effectiveUserName.value, false)
            lastTypingSentAt = 0L
        }
    }

    fun attachPhotoBase64(base64: String?) {
        _editingTarget.value = null
        _pendingPhotoBase64.value = base64
    }

    fun startReply(message: ChatMessage) {
        _editingTarget.value = null
        _replyTarget.value = message
    }

    fun startEdit(message: ChatMessage) {
        _replyTarget.value = null
        _pendingPhotoBase64.value = null
        _editingTarget.value = message
        _draftText.value = message.text
    }

    fun cancelComposerMode() {
        _replyTarget.value = null
        if (_editingTarget.value != null) {
            _editingTarget.value = null
            _draftText.value = ""
        }
    }

    fun submitComposer() {
        val room = activeRoom.value ?: return
        val text = _draftText.value
        val editing = _editingTarget.value

        if (editing != null) {
            viewModelScope.launch {
                val res = repository.editMessage(room.id, editing.id, text, currentUserId)
                res.onSuccess {
                    _editingTarget.value = null
                    _draftText.value = ""
                }.onFailure { err ->
                    _bannerMessage.value = err.message ?: "Could not edit message."
                }
            }
            return
        }

        val photo = _pendingPhotoBase64.value
        if (text.isBlank() && photo.isNullOrBlank()) return
        val reply = _replyTarget.value

        _draftText.value = ""
        _replyTarget.value = null
        _pendingPhotoBase64.value = null
        clearTypingInActiveRoom()

        viewModelScope.launch {
            val result = repository.sendMessage(
                roomId = room.id,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                text = text,
                imageBase64 = photo,
                replyTo = reply,
                currentMessageCount = room.messageCount
            )
            result.onFailure { err ->
                _bannerMessage.value = err.message ?: "Failed to send message."
            }
        }
    }

    fun sendVoiceNote(audioBase64: String, durationMs: Long) {
        val room = activeRoom.value ?: return
        val reply = _replyTarget.value
        _replyTarget.value = null

        viewModelScope.launch {
            val result = repository.sendMessage(
                roomId = room.id,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                text = "",
                audioBase64 = audioBase64,
                audioDurationMs = durationMs,
                replyTo = reply,
                currentMessageCount = room.messageCount
            )
            result.onFailure { err ->
                _bannerMessage.value = err.message ?: "Failed to send voice note."
            }
        }
    }

    fun sendFileAttachment(attachment: EncodedFileAttachment) {
        val room = activeRoom.value ?: return
        val reply = _replyTarget.value
        _replyTarget.value = null
        viewModelScope.launch {
            val result = repository.sendMessage(
                roomId = room.id,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                text = "",
                fileBase64 = attachment.base64,
                fileName = attachment.fileName,
                fileMimeType = attachment.mimeType,
                fileSizeBytes = attachment.sizeBytes,
                replyTo = reply,
                currentMessageCount = room.messageCount
            )
            result.onFailure { err ->
                _bannerMessage.value = err.message ?: "Failed to send file."
            }
        }
    }

    fun sendVideoAttachment(attachment: EncodedVideoAttachment) {
        val room = activeRoom.value ?: return
        val reply = _replyTarget.value
        _replyTarget.value = null
        viewModelScope.launch {
            val result = repository.sendMessage(
                roomId = room.id,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                text = "",
                videoBase64 = attachment.base64,
                videoMimeType = attachment.mimeType,
                replyTo = reply,
                currentMessageCount = room.messageCount
            )
            result.onFailure { err ->
                _bannerMessage.value = err.message ?: "Failed to send video."
            }
        }
    }

    fun createPoll(question: String, options: List<String>, onDone: () -> Unit = {}) {
        val room = activeRoom.value ?: return
        if (room.roomType != RoomType.GROUP.name) {
            _bannerMessage.value = "Polls are only available in group chats."
            return
        }
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.createPollMessage(
                roomId = room.id,
                roomType = room.roomType,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                question = question,
                options = options,
                currentMessageCount = room.messageCount
            )
            _isActionBusy.value = false
            res.onSuccess { onDone() }
                .onFailure { _bannerMessage.value = it.message ?: "Could not create poll." }
        }
    }

    fun votePoll(message: ChatMessage, optionIndex: Int) {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            repository.votePoll(roomId, message.id, currentUserId, optionIndex, message.pollVotes)
                .onFailure { _bannerMessage.value = it.message ?: "Could not record vote." }
        }
    }

    fun toggleStarMessage(message: ChatMessage) {
        val room = activeRoom.value ?: return
        val roomTitle = room.resolvedTitle(currentUserId, directoryById.value)
        val currentlyStarred = starredMessagesState.value.any { it.messageId == message.id }
        viewModelScope.launch {
            repository.toggleStarMessage(currentUserId, roomTitle, message, currentlyStarred)
                .onSuccess { starred ->
                    _bannerMessage.value = if (starred) "Message starred" else "Removed from Starred"
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not update bookmark." }
        }
    }

    fun toggleRoomArchived(roomId: String) {
        val archived = privatePrefsState.value.archivedRoomIds.contains(roomId)
        viewModelScope.launch {
            repository.toggleRoomArchived(currentUserId, roomId, !archived)
                .onSuccess {
                    if (!archived && _activeRoomId.value == roomId) {
                        closeRoom()
                    }
                    _bannerMessage.value = if (!archived) "Chat archived" else "Chat unarchived"
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not update archive." }
        }
    }

    fun toggleRoomMuted(roomId: String) {
        val muted = privatePrefsState.value.mutedRoomIds.contains(roomId)
        viewModelScope.launch {
            repository.toggleRoomMuted(currentUserId, roomId, !muted)
                .onSuccess {
                    _bannerMessage.value = if (!muted) "Notifications muted" else "Notifications unmuted"
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not update mute setting." }
        }
    }

    fun toggleRoomPinned(roomId: String) {
        val currentPinned = privatePrefsState.value.pinnedRoomIds
        val isPinned = currentPinned.contains(roomId)
        if (!isPinned && currentPinned.size >= 3) {
            _bannerMessage.value = "You can pin up to 3 chats"
            return
        }
        viewModelScope.launch {
            repository.toggleRoomPinned(currentUserId, roomId, !isPinned)
                .onSuccess {
                    _bannerMessage.value = if (!isPinned) "Chat pinned to top" else "Chat unpinned"
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not update pin." }
        }
    }

    fun deleteChatForUser(room: ChatRoom) {
        viewModelScope.launch {
            repository.deleteRoomForUser(currentUserId, room.id)
                .onSuccess {
                    if (_activeRoomId.value == room.id) {
                        closeRoom()
                    }
                    _bannerMessage.value = "Chat deleted"
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not delete chat." }
        }
    }

    fun hideUser(targetUserId: String, displayName: String) {
        if (targetUserId.isBlank() || targetUserId == currentUserId) return
        viewModelScope.launch {
            repository.setUserHidden(currentUserId, targetUserId, true)
                .onSuccess {
                    val active = activeRoom.value
                    if (active != null && active.peerUid(currentUserId) == targetUserId) {
                        closeRoom()
                    }
                    _bannerMessage.value = "$displayName hidden"
                }
                .onFailure { _bannerMessage.value = it.message ?: "Could not hide user." }
        }
    }

    fun unhideUser(targetUserId: String, displayName: String) {
        viewModelScope.launch {
            repository.setUserHidden(currentUserId, targetUserId, false)
                .onSuccess { _bannerMessage.value = "$displayName unhidden" }
                .onFailure { _bannerMessage.value = it.message ?: "Could not unhide user." }
        }
    }

    fun updatePrivateBirthday(dobIso: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.updatePrivateBirthday(currentUserId, dobIso)
            _isActionBusy.value = false
            result
                .onSuccess {
                    _bannerMessage.value = "Birthday updated"
                    onDone()
                }
                .onFailure { err ->
                    _bannerMessage.value = err.message ?: "Could not update birthday."
                }
        }
    }

    fun toggleReaction(message: ChatMessage, emoji: String) {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            val res = repository.toggleReaction(
                roomId = roomId,
                messageId = message.id,
                currentUserId = currentUserId,
                emoji = emoji,
                currentReactions = message.reactions
            )
            res.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not update reaction."
            }
        }
    }

    fun deleteMessage(message: ChatMessage) {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            val res = repository.deleteMessage(roomId, message.id, currentUserId)
            res.onSuccess {
                if (activeRoom.value?.pinnedMessageId == message.id) {
                    repository.unpinMessage(roomId, currentUserId)
                }
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not delete message."
            }
        }
    }

    fun togglePinMessage(message: ChatMessage) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            val res = if (room.pinnedMessageId == message.id) {
                repository.unpinMessage(room.id, currentUserId)
            } else {
                repository.pinMessage(room.id, message, currentUserId)
            }
            res.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not update pinned message."
            }
        }
    }

    fun unpinActiveMessage() {
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            repository.unpinMessage(roomId, currentUserId)
                .onFailure { _bannerMessage.value = it.message ?: "Could not unpin message." }
        }
    }

    fun forwardMessageToRoom(message: ChatMessage, targetRoom: ChatRoom) {
        val targetTitle = targetRoom.resolvedTitle(currentUserId, directoryById.value)
        viewModelScope.launch {
            val res = repository.sendMessage(
                roomId = targetRoom.id,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                text = message.text,
                imageBase64 = message.imageBase64,
                audioBase64 = message.audioBase64,
                audioDurationMs = message.audioDurationMs,
                fileBase64 = message.fileBase64,
                fileName = message.fileName,
                fileMimeType = message.fileMimeType,
                fileSizeBytes = message.fileSizeBytes,
                videoBase64 = message.videoBase64,
                videoMimeType = message.videoMimeType,
                currentMessageCount = targetRoom.messageCount
            )
            res.onSuccess {
                _bannerMessage.value = "Forwarded to $targetTitle"
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not forward message."
            }
        }
    }

    fun forwardMessageToFriend(message: ChatMessage, friend: PublicUser) {
        val currentRooms = (roomsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val roomRes = repository.openOrCreateDirectChat(
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                peer = friend,
                existingRooms = currentRooms
            )
            roomRes.onSuccess { roomId ->
                val existingRoom = currentRooms.firstOrNull { it.id == roomId }
                val res = repository.sendMessage(
                    roomId = roomId,
                    currentUserId = currentUserId,
                    currentUserName = effectiveUserName.value,
                    text = message.text,
                    imageBase64 = message.imageBase64,
                    audioBase64 = message.audioBase64,
                    audioDurationMs = message.audioDurationMs,
                    fileBase64 = message.fileBase64,
                    fileName = message.fileName,
                    fileMimeType = message.fileMimeType,
                    fileSizeBytes = message.fileSizeBytes,
                    videoBase64 = message.videoBase64,
                    videoMimeType = message.videoMimeType,
                    currentMessageCount = existingRoom?.messageCount ?: 0L
                )
                res.onSuccess {
                    _bannerMessage.value = "Forwarded to ${friend.displayName}"
                }.onFailure { err ->
                    _bannerMessage.value = err.message ?: "Could not forward message."
                }
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not open chat with ${friend.displayName}."
            }
        }
    }

    fun deleteCallLogs(callIds: List<String>, successMessage: String = "Call log deleted") {
        viewModelScope.launch {
            repository.deleteCalls(callIds, currentUserId)
                .onSuccess { _bannerMessage.value = successMessage }
                .onFailure { err -> _bannerMessage.value = err.message ?: "Could not delete call history." }
        }
    }

    // --- GROUPS & FRIENDS-ONLY INVITES ---

    fun createGroupRoom(
        title: String,
        initialFriends: List<PublicUser> = emptyList(),
        onSuccess: (ChatRoom) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.createGroupRoom(
                title = title,
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                initialFriends = initialFriends
            )
            _isActionBusy.value = false
            result
                .onSuccess { room ->
                    openRoom(room.id)
                    _bannerMessage.value = "Created \"${room.title}\""
                    onSuccess(room)
                }
                .onFailure { err ->
                    _bannerMessage.value = err.message ?: "Could not create room."
                }
        }
    }

    fun addFriendToGroup(roomId: String, friend: PublicUser) {
        if (!friendUids.value.contains(friend.userId)) {
            _bannerMessage.value = "You can only invite confirmed friends to a group."
            return
        }
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.addFriendToGroup(roomId, currentUserId, friend)
            _isActionBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "Added ${friend.displayName} to group"
            }.onFailure {
                _bannerMessage.value = it.message ?: "Could not add friend to group."
            }
        }
    }

    fun startDirectChat(peer: PublicUser, onSuccess: (String) -> Unit = {}) {
        val currentRooms = (roomsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.openOrCreateDirectChat(
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                peer = peer,
                existingRooms = currentRooms
            )
            _isActionBusy.value = false
            result
                .onSuccess { roomId ->
                    if (privatePrefsState.value.deletedRoomIds.contains(roomId)) {
                        repository.restoreRoomForUser(currentUserId, roomId)
                    }
                    openRoom(roomId)
                    onSuccess(roomId)
                }
                .onFailure { err ->
                    _bannerMessage.value = err.message ?: "Could not open direct chat."
                }
        }
    }

    fun renameGroup(roomId: String, newTitle: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.renameGroupRoom(roomId, newTitle, currentUserId)
            _isActionBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "Group renamed"
                onDone()
            }.onFailure { _bannerMessage.value = it.message ?: "Could not rename group." }
        }
    }

    fun removeMember(roomId: String, targetUserId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.removeMemberFromGroup(roomId, targetUserId, currentUserId)
            _isActionBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "Member removed"
            }.onFailure {
                _bannerMessage.value = it.message ?: "Could not remove member."
            }
        }
    }

    fun leaveGroup(roomId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.leaveGroupRoom(roomId, currentUserId)
            _isActionBusy.value = false
            res.onSuccess {
                closeRoom()
                _bannerMessage.value = "Left group"
                onDone()
            }.onFailure {
                _bannerMessage.value = it.message ?: "Could not leave group."
            }
        }
    }

    fun deleteGroup(room: ChatRoom, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.deleteGroupRoom(room.id, currentUserId)
            _isActionBusy.value = false
            res.onSuccess {
                closeRoom()
                _bannerMessage.value = "Group deleted"
                onDone()
            }.onFailure {
                _bannerMessage.value = it.message ?: "Could not delete group."
            }
        }
    }

    fun updateProfile(
        newDisplayName: String,
        newStatusMessage: String,
        newHandle: String? = null,
        newAvatarBase64: String? = null,
        clearCustomAvatar: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val profileResult = repository.updateUserProfile(
                currentUserId = currentUserId,
                displayName = newDisplayName,
                statusMessage = newStatusMessage,
                newAvatarBase64 = newAvatarBase64,
                clearCustomAvatar = clearCustomAvatar
            )
            if (profileResult.isFailure) {
                _isActionBusy.value = false
                _bannerMessage.value = profileResult.exceptionOrNull()?.message ?: "Could not update profile."
                return@launch
            }

            val currentHandle = privatePrefsState.value.handle
            val normalizedNewHandle = newHandle?.let(ChatRepository::normalizeHandle)?.ifBlank { null }
            if (normalizedNewHandle != null && normalizedNewHandle != currentHandle) {
                val handleResult = repository.claimHandle(
                    currentUserId = currentUserId,
                    rawHandle = normalizedNewHandle,
                    previousHandle = currentHandle
                )
                _isActionBusy.value = false
                handleResult
                    .onSuccess {
                        _bannerMessage.value = "Profile saved (@$it)"
                        onDone()
                    }
                    .onFailure { err ->
                        _bannerMessage.value = err.message ?: "Profile saved, but handle couldn't be claimed."
                    }
            } else {
                _isActionBusy.value = false
                _bannerMessage.value = "Profile updated"
                onDone()
            }
        }
    }

    // --- FRIENDS ACTIONS ---

    fun sendFriendRequest(target: PublicUser) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.sendFriendRequest(
                fromUid = currentUserId,
                fromName = effectiveUserName.value,
                fromPhotoUrl = liveProfile.value?.photoUrl ?: currentUserPhotoUrl,
                target = target
            )
            _isActionBusy.value = false
            res.onSuccess { msg -> _bannerMessage.value = msg }
                .onFailure { err -> _bannerMessage.value = err.message ?: "Could not send friend request." }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val res = repository.acceptFriendRequest(request, currentUserId)
            _isActionBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "${request.fromName} added to your friends"
            }.onFailure { err ->
                _bannerMessage.value = err.message ?: "Could not accept request."
            }
        }
    }

    fun declineFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            repository.deleteFriendRequest(request.id, currentUserId)
                .onSuccess { _bannerMessage.value = "Request declined" }
                .onFailure { _bannerMessage.value = it.message ?: "Could not decline request." }
        }
    }

    fun cancelFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            repository.deleteFriendRequest(request.id, currentUserId)
                .onSuccess { _bannerMessage.value = "Friend request canceled" }
                .onFailure { _bannerMessage.value = it.message ?: "Could not cancel request." }
        }
    }

    fun removeFriend(friend: PublicUser) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.removeFriend(currentUserId, friend.userId)
                .onSuccess { _bannerMessage.value = "Removed ${friend.displayName} from friends" }
                .onFailure { _bannerMessage.value = it.message ?: "Could not remove friend." }
            _isActionBusy.value = false
        }
    }

    // --- WEBRTC VOICE & VIDEO CALLS ---

    fun startCallWithFriend(peer: PublicUser, callType: CallType) {
        if (_activeCallSession.value != null || _ringingIncomingCall.value != null) {
            _bannerMessage.value = "A call is already in progress."
            return
        }
        val currentRooms = (roomsState.value as? UiState.Success)?.data ?: emptyList()
        val sorted = listOf(currentUserId, peer.userId).sorted()
        val deterministicRoomId = "dm_${sorted[0]}_${sorted[1]}"
        val existingRoomId = currentRooms.firstOrNull { it.id == deterministicRoomId }?.id

        if (existingRoomId != null) {
            startCall(existingRoomId, peer, callType)
            return
        }

        val isVideo = callType == CallType.VIDEO
        pendingCallCanceled = false
        _isCallMicMuted.value = false
        _isCallSpeakerOn.value = isVideo
        _isCallCameraEnabled.value = isVideo
        _callElapsedSeconds.value = 0

        val optimistic = CallSession(
            id = "pending",
            roomId = deterministicRoomId,
            callerId = currentUserId,
            callerName = effectiveUserName.value,
            callerPhotoUrl = liveProfile.value?.photoUrl ?: currentUserPhotoUrl,
            calleeId = peer.userId,
            calleeName = peer.displayName,
            calleePhotoUrl = peer.photoUrl,
            callType = callType.name,
            status = "CALLING"
        )
        _activeCallSession.value = optimistic
        CallTonePlayer.setMode(CallTonePlayer.ToneMode.CALLING)

        viewModelScope.launch {
            val roomRes = repository.openOrCreateDirectChat(
                currentUserId = currentUserId,
                currentUserName = effectiveUserName.value,
                peer = peer,
                existingRooms = currentRooms
            )
            if (pendingCallCanceled) {
                cleanupCallResources()
                return@launch
            }
            val roomId = roomRes.getOrElse { deterministicRoomId }
            launchCallSession(roomId = roomId, peer = peer, callType = callType)
        }
    }

    fun startCall(roomId: String, peer: PublicUser, callType: CallType) {
        if (_activeCallSession.value != null || _ringingIncomingCall.value != null) {
            _bannerMessage.value = "A call is already in progress."
            return
        }
        val isVideo = callType == CallType.VIDEO
        pendingCallCanceled = false
        _isCallMicMuted.value = false
        _isCallSpeakerOn.value = isVideo
        _isCallCameraEnabled.value = isVideo
        _callElapsedSeconds.value = 0

        // Show "Calling…" immediately with outgoing calling tone before offer SDP finishes
        val optimistic = CallSession(
            id = "pending",
            roomId = roomId,
            callerId = currentUserId,
            callerName = effectiveUserName.value,
            callerPhotoUrl = liveProfile.value?.photoUrl ?: currentUserPhotoUrl,
            calleeId = peer.userId,
            calleeName = peer.displayName,
            calleePhotoUrl = peer.photoUrl,
            callType = callType.name,
            status = "CALLING"
        )
        _activeCallSession.value = optimistic
        CallTonePlayer.setMode(CallTonePlayer.ToneMode.CALLING)

        viewModelScope.launch {
            launchCallSession(roomId = roomId, peer = peer, callType = callType)
        }
    }

    private suspend fun launchCallSession(roomId: String, peer: PublicUser, callType: CallType) {
        val isVideo = callType == CallType.VIDEO
        val created = repository.createCallSession(
            roomId = roomId,
            callerId = currentUserId,
            callerName = effectiveUserName.value,
            callerPhotoUrl = liveProfile.value?.photoUrl ?: currentUserPhotoUrl,
            callee = peer,
            callType = callType
        )
        created.onFailure { err ->
            cleanupCallResources()
            _bannerMessage.value = err.message ?: "Could not start call."
        }.onSuccess { session ->
            if (pendingCallCanceled) {
                repository.updateCallStatus(session.id, CallStatus.ENDED)
                cleanupCallResources()
                return@onSuccess
            }
            BolioAppState.activeCallId = session.id
            _activeCallSession.value = session.copy(status = "CALLING")
            callManager.startSession(
                isVideo = isVideo,
                onLocalIceCandidate = { cand ->
                    viewModelScope.launch {
                        repository.addIceCandidate(
                            callId = session.id,
                            isCaller = true,
                            sdp = cand.sdp,
                            sdpMid = cand.sdpMid ?: "0",
                            sdpMLineIndex = cand.sdpMLineIndex
                        )
                    }
                },
                onConnected = {
                    CallTonePlayer.stop()
                    callTimeoutJob?.cancel()
                    startCallTimer()
                },
                onDisconnected = { endActiveCall() }
            )
            callManager.createOffer { offerSdp ->
                viewModelScope.launch {
                    repository.updateCallOffer(session.id, offerSdp)
                    if (!pendingCallCanceled && _activeCallSession.value?.id == session.id) {
                        CallTonePlayer.setMode(CallTonePlayer.ToneMode.RINGING)
                    }
                }
            }
            observeCallSignaling(callId = session.id, isCaller = true)
            startCallerTimeout(session.id)
        }
    }

    fun acceptIncomingCallById(callId: String) {
        if (_activeCallSession.value?.id == callId) return
        val cached = _ringingIncomingCall.value?.takeIf { it.id == callId }
        if (cached != null) {
            acceptIncomingCall(cached)
            return
        }
        viewModelScope.launch {
            val fetched = repository.fetchCallSessionOnce(callId)
            if (fetched != null && fetched.status == CallStatus.RINGING.name) {
                acceptIncomingCall(fetched)
            } else {
                NotificationHelper.cancelIncomingCallNotification(appContext, callId)
                _bannerMessage.value = "Call is no longer active."
            }
        }
    }

    fun acceptIncomingCall(call: CallSession) {
        NotificationHelper.cancelIncomingCallNotification(appContext, call.id)
        CallTonePlayer.stop()
        _ringingIncomingCall.value = null
        val isVideo = call.isVideo()
        _isCallMicMuted.value = false
        _isCallSpeakerOn.value = isVideo
        _isCallCameraEnabled.value = isVideo
        _callElapsedSeconds.value = 0
        BolioAppState.activeCallId = call.id
        _activeCallSession.value = call

        callManager.startSession(
            isVideo = isVideo,
            onLocalIceCandidate = { cand ->
                viewModelScope.launch {
                    repository.addIceCandidate(
                        callId = call.id,
                        isCaller = false,
                        sdp = cand.sdp,
                        sdpMid = cand.sdpMid ?: "0",
                        sdpMLineIndex = cand.sdpMLineIndex
                    )
                }
            },
            onConnected = { startCallTimer() },
            onDisconnected = { endActiveCall() }
        )

        val existingOffer = call.offerSdp
        if (!existingOffer.isNullOrBlank()) {
            callManager.setRemoteOfferAndCreateAnswer(existingOffer) { answerSdp ->
                viewModelScope.launch {
                    repository.answerCallSession(call.id, answerSdp)
                }
            }
        }
        observeCallSignaling(callId = call.id, isCaller = false)
    }

    fun declineIncomingCall(call: CallSession) {
        NotificationHelper.cancelIncomingCallNotification(appContext, call.id)
        _ringingIncomingCall.value = null
        viewModelScope.launch {
            repository.updateCallStatus(call.id, CallStatus.DECLINED)
        }
    }

    fun endActiveCall() {
        val current = _activeCallSession.value
        if (current?.id == "pending") {
            pendingCallCanceled = true
        }
        cleanupCallResources()
        if (current != null && current.id != "pending") {
            viewModelScope.launch {
                repository.updateCallStatus(current.id, CallStatus.ENDED)
            }
        }
    }

    fun toggleCallMic() {
        val next = !_isCallMicMuted.value
        _isCallMicMuted.value = next
        callManager.setMicMuted(next)
    }

    fun toggleCallSpeaker() {
        val next = !_isCallSpeakerOn.value
        _isCallSpeakerOn.value = next
        callManager.setSpeakerphoneOn(next)
    }

    fun toggleCallCamera() {
        val next = !_isCallCameraEnabled.value
        _isCallCameraEnabled.value = next
        callManager.setCameraEnabled(next)
    }

    fun switchCallCamera() {
        callManager.switchCamera()
    }

    private fun startCallerTimeout(callId: String) {
        callTimeoutJob?.cancel()
        callTimeoutJob = viewModelScope.launch {
            delay(45_000L)
            val current = _activeCallSession.value
            if (current != null && current.id == callId && !callManager.isConnected.value &&
                current.status != CallStatus.ACTIVE.name
            ) {
                cleanupCallResources()
                repository.updateCallStatus(callId, CallStatus.MISSED)
                _bannerMessage.value = "No answer from ${current.calleeName}"
            }
        }
    }

    private fun observeCallSignaling(callId: String, isCaller: Boolean) {
        callSessionObserverJob?.cancel()
        remoteIceObserverJob?.cancel()

        var answerApplied = false
        var offerApplied = false

        callSessionObserverJob = viewModelScope.launch {
            repository.observeCallSession(callId).collect { session ->
                if (session == null) {
                    cleanupCallResources()
                    return@collect
                }
                _activeCallSession.value = session
                when (session.status) {
                    CallStatus.ENDED.name,
                    CallStatus.DECLINED.name,
                    CallStatus.MISSED.name -> {
                        val msg = if (session.status == CallStatus.DECLINED.name && isCaller) {
                            "${session.calleeName} declined the call"
                        } else null
                        cleanupCallResources()
                        if (msg != null) _bannerMessage.value = msg
                        return@collect
                    }
                    CallStatus.ACTIVE.name -> {
                        CallTonePlayer.stop()
                        callTimeoutJob?.cancel()
                    }
                    CallStatus.RINGING.name -> {
                        if (isCaller) {
                            if (session.offerSdp.isNullOrBlank()) {
                                CallTonePlayer.setMode(CallTonePlayer.ToneMode.CALLING)
                            } else {
                                CallTonePlayer.setMode(CallTonePlayer.ToneMode.RINGING)
                            }
                        }
                    }
                    else -> Unit
                }

                if (isCaller && !answerApplied && !session.answerSdp.isNullOrBlank()) {
                    answerApplied = true
                    CallTonePlayer.stop()
                    callTimeoutJob?.cancel()
                    callManager.setRemoteAnswer(session.answerSdp)
                } else if (!isCaller && !offerApplied && !session.offerSdp.isNullOrBlank()) {
                    offerApplied = true
                    callManager.setRemoteOfferAndCreateAnswer(session.offerSdp) { answerSdp ->
                        viewModelScope.launch {
                            repository.answerCallSession(callId, answerSdp)
                        }
                    }
                }
            }
        }

        remoteIceObserverJob = viewModelScope.launch {
            repository.observeRemoteIceCandidates(callId, observeCallerCandidates = !isCaller)
                .collect { candidates ->
                    candidates.forEach { cand ->
                        callManager.addRemoteIceCandidate(cand.sdp, cand.sdpMid, cand.sdpMLineIndex)
                    }
                }
        }
    }

    private fun startCallTimer() {
        if (callTimerJob?.isActive == true) return
        callTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _callElapsedSeconds.value += 1
            }
        }
    }

    private fun cleanupCallResources() {
        val endedCallId = _activeCallSession.value?.id
        val elapsed = _callElapsedSeconds.value
        if (!endedCallId.isNullOrBlank() && endedCallId != "pending" && elapsed > 0) {
            NotificationHelper.saveCallDuration(appContext, endedCallId, elapsed)
        }
        callSessionObserverJob?.cancel()
        callSessionObserverJob = null
        remoteIceObserverJob?.cancel()
        remoteIceObserverJob = null
        callTimerJob?.cancel()
        callTimerJob = null
        callTimeoutJob?.cancel()
        callTimeoutJob = null
        BolioAppState.activeCallId = null
        CallTonePlayer.stop()
        NotificationHelper.stopCallRingtone()
        _activeCallSession.value = null
        _callElapsedSeconds.value = 0
        callManager.release()
    }

    // --- SETTINGS ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun setNotificationSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setVibrationEnabled(enabled) }
    }

    fun setCallRingtoneEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCallRingtoneEnabled(enabled) }
    }

    fun setCustomRingtone(uriString: String?, title: String?) {
        NotificationHelper.setCustomRingtoneUri(appContext, uriString)
        viewModelScope.launch {
            settingsRepository.setCustomRingtone(uriString, title)
            _bannerMessage.value = if (uriString.isNullOrBlank()) {
                "Call ringtone reset to default"
            } else {
                "Ringtone set to ${title ?: "Custom tone"}"
            }
        }
    }

    fun setShowOnlineStatus(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowOnlineStatus(enabled)
            repository.setOnlinePresence(currentUserId, enabled)
        }
    }

    fun setReadReceiptsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReadReceiptsEnabled(enabled) }
    }

    fun setTypingIndicatorsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTypingIndicatorsEnabled(enabled)
            if (!enabled) clearTypingInActiveRoom()
        }
    }

    // --- APP VERSION & UPDATES ---

    fun checkForUpdates(manual: Boolean = true) {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            val res = repository.fetchLatestAppRelease()
            _isCheckingUpdates.value = false
            res.onSuccess { info ->
                if (info != null && info.versionCode > BuildConfig.VERSION_CODE) {
                    _availableUpdate.value = info
                    if (manual) {
                        _showUpdateDialog.value = true
                    }
                } else {
                    _availableUpdate.value = null
                    if (manual) {
                        _bannerMessage.value = "You are on the latest version (v${BuildConfig.VERSION_NAME})"
                    }
                }
            }.onFailure { err ->
                if (manual) {
                    _bannerMessage.value = err.message ?: "Could not check for updates."
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun openWhatsNewDialog() {
        _showWhatsNewDialog.value = true
    }

    fun dismissWhatsNewDialog() {
        _showWhatsNewDialog.value = false
        viewModelScope.launch {
            settingsRepository.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
        }
    }

    private fun clearTypingInActiveRoom() {
        typingTimeoutJob?.cancel()
        typingTimeoutJob = null
        lastTypingSentAt = 0L
        val roomId = _activeRoomId.value ?: return
        viewModelScope.launch {
            repository.setTypingStatus(roomId, currentUserId, effectiveUserName.value, false)
        }
    }

    override fun onCleared() {
        clearTypingInActiveRoom()
        NotificationHelper.stopCallRingtone()
        cleanupCallResources()
        super.onCleared()
    }
}
