package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.example.ui.icons.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import com.example.ui.icons.CameraAlt
import com.example.ui.icons.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.DoneAll
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import com.example.ui.icons.Mic
import com.example.ui.icons.Poll
import com.example.ui.icons.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import com.example.ui.icons.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.DarkChatCanvas
import com.example.ui.theme.LightChatCanvas
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.TypingStatus
import com.example.data.model.UiState
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.components.BolioEmojiPicker
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.FileAttachmentBubbleCard
import com.example.ui.components.ForwardMessageSheet
import com.example.ui.components.GroupInfoSheet
import com.example.ui.components.MessageActionSheet
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.components.PollCardContent
import com.example.ui.components.SmoothSearchPill
import com.example.ui.components.TypingDotsIndicator
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserNameWithBadges
import com.example.ui.components.VideoAttachmentBubbleCard
import com.example.ui.components.VideoPreviewDialog
import com.example.ui.components.VoiceNoteContent
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatLastSeen
import com.example.ui.components.formatMessageTime
import com.example.ui.components.springPressScale
import com.example.util.EncodedFileAttachment
import com.example.util.EncodedVideoAttachment
import com.example.util.MediaAttachmentHelper
import com.example.util.MediaEncodeResult
import com.example.util.MediaImageHelper
import com.example.util.VoicePlayerController
import com.example.util.VoiceRecorderHelper
import com.example.util.formatDurationMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    room: ChatRoom,
    currentUserId: String,
    allRooms: List<ChatRoom>,
    friendsList: List<PublicUser>,
    directoryById: Map<String, PublicUser>,
    friendsNotInRoom: List<PublicUser>,
    starredMessageIds: Set<String>,
    messagesState: UiState<List<ChatMessage>>,
    typingUsers: List<TypingStatus>,
    draftTextFlow: StateFlow<String>,
    replyTarget: ChatMessage?,
    editingTarget: ChatMessage?,
    pendingPhotoBase64: String?,
    readReceiptsEnabled: Boolean,
    isActionBusy: Boolean,
    showBackButton: Boolean,
    handleSystemBack: Boolean,
    onBack: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onAttachPhoto: (String?) -> Unit,
    onSubmitComposer: () -> Unit,
    onSendVoiceNote: (audioBase64: String, durationMs: Long) -> Unit,
    onSendFileAttachment: (EncodedFileAttachment) -> Unit = {},
    onSendVideoAttachment: (EncodedVideoAttachment) -> Unit = {},
    onCreatePoll: (question: String, options: List<String>, onDone: () -> Unit) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onCancelComposerMode: () -> Unit,
    onReactMessage: (ChatMessage, String) -> Unit,
    onReplyMessage: (ChatMessage) -> Unit,
    onForwardToRoom: (ChatMessage, ChatRoom) -> Unit,
    onForwardToFriend: (ChatMessage, PublicUser) -> Unit,
    onToggleStarMessage: (ChatMessage) -> Unit,
    onEditMessage: (ChatMessage) -> Unit,
    onTogglePinMessage: (ChatMessage) -> Unit,
    onUnpinActiveMessage: () -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onRenameGroup: (String) -> Unit,
    onAddFriendToGroup: (PublicUser) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDeleteGroup: () -> Unit,
    onStartAudioCall: (PublicUser) -> Unit,
    onStartVideoCall: (PublicUser) -> Unit
) {
    if (handleSystemBack) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val voiceRecorder = remember(context) { VoiceRecorderHelper(context) }
    val voicePlayer = remember(context) { VoicePlayerController(context, scope) }
    val playbackState by voicePlayer.playbackState.collectAsStateWithLifecycle()

    DisposableEffect(room.id) {
        onDispose {
            voiceRecorder.stopAndDiscard()
            voicePlayer.stop()
        }
    }

    val isGroup = room.roomType == RoomType.GROUP.name
    val isGroupOwner = isGroup && room.createdBy == currentUserId
    val roomTitle = room.resolvedTitle(currentUserId, directoryById)
    val peerProfile = remember(room.memberUids, currentUserId, directoryById) {
        val peerUid = room.memberUids.firstOrNull { it != currentUserId }
        if (peerUid != null) directoryById[peerUid] else null
    }

    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var previewPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var previewVideoMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showEmojiPicker by rememberSaveable(room.id) { mutableStateOf(false) }
    var showGroupInfoSheet by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var isCompressingPhoto by remember { mutableStateOf(false) }

    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    var isSearchOpen by rememberSaveable(room.id) { mutableStateOf(false) }
    var inChatQuery by rememberSaveable(room.id) { mutableStateOf("") }
    var activeMatchCursor by remember { mutableIntStateOf(0) }
    var previousMessageCount by remember(room.id) { mutableIntStateOf(0) }
    var unseenBelowCount by remember(room.id) { mutableIntStateOf(0) }
    var highlightedMessageId by remember(room.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1600L)
            highlightedMessageId = null
        }
    }

    var pendingCallType by remember { mutableStateOf<CallType?>(null) }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val requested = pendingCallType
        pendingCallType = null
        val peer = peerProfile
        if (requested != null && peer != null) {
            val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            val camOk = requested == CallType.AUDIO ||
                grants[Manifest.permission.CAMERA] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (micOk && camOk) {
                if (requested == CallType.VIDEO) onStartVideoCall(peer) else onStartAudioCall(peer)
            } else {
                Toast.makeText(
                    context,
                    if (requested == CallType.VIDEO) "Microphone & camera permissions are required for video calls"
                    else "Microphone permission is required for voice calls",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun launchCallWithPermissionCheck(peer: PublicUser, type: CallType) {
        val perms = if (type == CallType.VIDEO) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        val allGranted = perms.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            if (type == CallType.VIDEO) onStartVideoCall(peer) else onStartAudioCall(peer)
        } else {
            pendingCallType = type
            callPermissionLauncher.launch(perms)
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingSeconds = 0
            while (isRecordingVoice) {
                delay(1000L)
                recordingSeconds += 1
                if (recordingSeconds >= 40) {
                    val encoded = voiceRecorder.stopAndEncode()
                    isRecordingVoice = false
                    if (encoded != null) {
                        onSendVoiceNote(encoded.first, encoded.second)
                    }
                    break
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (voiceRecorder.start()) {
                voicePlayer.stop()
                isRecordingVoice = true
            } else {
                Toast.makeText(context, "Unable to start microphone", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Microphone permission is required for voice notes", Toast.LENGTH_SHORT).show()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingPhoto = true
            scope.launch {
                val encoded = MediaImageHelper.encodeUriToBase64(
                    context = context,
                    uri = uri,
                    maxDimension = 720,
                    maxBytes = 160_000
                )
                isCompressingPhoto = false
                if (encoded != null) {
                    onAttachPhoto(encoded)
                } else {
                    Toast.makeText(context, "Could not attach selected photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingPhoto = true
            scope.launch {
                when (val result = MediaAttachmentHelper.encodeVideoUri(context, uri)) {
                    is MediaEncodeResult.Success -> onSendVideoAttachment(result.data)
                    is MediaEncodeResult.TooLarge -> {
                        val sizeKb = result.sizeBytes / 1024L
                        Toast.makeText(context, "Video too large (${sizeKb} KB). Pick a clip under 195 KB.", Toast.LENGTH_LONG).show()
                    }
                    MediaEncodeResult.Failed -> {
                        Toast.makeText(context, "Could not attach selected video", Toast.LENGTH_SHORT).show()
                    }
                }
                isCompressingPhoto = false
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isCompressingPhoto = true
            scope.launch {
                when (val result = MediaAttachmentHelper.encodeFileUri(context, uri)) {
                    is MediaEncodeResult.Success -> onSendFileAttachment(result.data)
                    is MediaEncodeResult.TooLarge -> {
                        val sizeKb = result.sizeBytes / 1024L
                        Toast.makeText(context, "File too large (${sizeKb} KB). Max size is 180 KB.", Toast.LENGTH_LONG).show()
                    }
                    MediaEncodeResult.Failed -> {
                        Toast.makeText(context, "Could not attach selected file", Toast.LENGTH_SHORT).show()
                    }
                }
                isCompressingPhoto = false
            }
        }
    }

    var pendingCameraUriString by rememberSaveable(room.id) { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val uriString = pendingCameraUriString
        pendingCameraUriString = null
        if (saved && !uriString.isNullOrBlank()) {
            val capturedUri = Uri.parse(uriString)
            isCompressingPhoto = true
            scope.launch {
                val encoded = MediaImageHelper.encodeUriToBase64(
                    context = context,
                    uri = capturedUri,
                    maxDimension = 720,
                    maxBytes = 160_000
                )
                isCompressingPhoto = false
                if (encoded != null) {
                    onAttachPhoto(encoded)
                } else {
                    Toast.makeText(context, "Could not process captured photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchQuickCamera() {
        runCatching {
            val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
            val photoFile = File(cameraDir, "bolio_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            pendingCameraUriString = uri.toString()
            takePictureLauncher.launch(uri)
        }.onFailure {
            pendingCameraUriString = null
            Toast.makeText(context, "Unable to open camera", Toast.LENGTH_SHORT).show()
        }
    }

    val quickCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchQuickCamera()
        } else {
            Toast.makeText(context, "Camera permission is required to take photos", Toast.LENGTH_SHORT).show()
        }
    }

    val messageList = (messagesState as? UiState.Success)?.data ?: emptyList()
    val sharedPhotoMessages = remember(messageList) {
        messageList.filter { !it.imageBase64.isNullOrBlank() }.reversed()
    }
    val matchedIndices = remember(messageList, inChatQuery, isSearchOpen) {
        val q = inChatQuery.trim().lowercase()
        if (!isSearchOpen || q.isEmpty()) emptyList()
        else messageList.mapIndexedNotNull { idx, msg ->
            val hit = msg.text.lowercase().contains(q) ||
                msg.senderName.lowercase().contains(q) ||
                (msg.pollQuestion?.lowercase()?.contains(q) == true)
            if (hit) idx else null
        }
    }

    LaunchedEffect(matchedIndices) {
        if (matchedIndices.isNotEmpty()) {
            activeMatchCursor = matchedIndices.lastIndex
            listState.animateScrollToItem(matchedIndices[activeMatchCursor])
        } else {
            activeMatchCursor = 0
        }
    }

    val isNearBottom by remember(messageList.size) {
        derivedStateOf {
            if (messageList.isEmpty()) true
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (messageList.lastIndex - 1).coerceAtLeast(0)
            }
        }
    }

    LaunchedEffect(isNearBottom) {
        if (isNearBottom) {
            unseenBelowCount = 0
        }
    }

    LaunchedEffect(messageList.size) {
        val count = messageList.size
        if (count == 0) {
            previousMessageCount = 0
            unseenBelowCount = 0
            return@LaunchedEffect
        }
        val prev = previousMessageCount
        previousMessageCount = count
        if (isSearchOpen) return@LaunchedEffect

        val added = count - prev
        val latestFromMe = messageList.lastOrNull()?.senderId == currentUserId
        if (prev == 0 || latestFromMe || isNearBottom) {
            unseenBelowCount = 0
            if (prev == 0) {
                listState.scrollToItem(messageList.lastIndex)
            } else {
                listState.animateScrollToItem(messageList.lastIndex)
            }
        } else if (added > 0) {
            unseenBelowCount += added
        }
    }

    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && messageList.isNotEmpty() && !isSearchOpen && isNearBottom) {
            listState.animateScrollToItem(messageList.lastIndex)
        }
    }

    if (selectedMessage != null) {
        val msg = selectedMessage!!
        MessageActionSheet(
            message = msg,
            currentUserId = currentUserId,
            isGroupOwner = isGroupOwner,
            isPinned = room.pinnedMessageId == msg.id,
            isStarred = starredMessageIds.contains(msg.id),
            onReact = { emoji -> onReactMessage(msg, emoji) },
            onReply = { onReplyMessage(msg) },
            onForward = { forwardingMessage = msg },
            onToggleStar = { onToggleStarMessage(msg) },
            onEdit = { onEditMessage(msg) },
            onTogglePin = { onTogglePinMessage(msg) },
            onCopy = { copyToClipboard(context, "Message", msg.text) },
            onDelete = { onDeleteMessage(msg) },
            onDismiss = { selectedMessage = null }
        )
    }

    if (forwardingMessage != null) {
        val msg = forwardingMessage!!
        ForwardMessageSheet(
            currentRoomId = room.id,
            currentUserId = currentUserId,
            rooms = allRooms,
            friends = friendsList,
            directoryById = directoryById,
            onForwardToRoom = { targetRoom -> onForwardToRoom(msg, targetRoom) },
            onForwardToFriend = { friend -> onForwardToFriend(msg, friend) },
            onDismiss = { forwardingMessage = null }
        )
    }

    if (showCreatePollDialog && isGroup) {
        CreatePollDialog(
            isBusy = isActionBusy,
            onDismiss = { showCreatePollDialog = false },
            onCreatePoll = { q, opts ->
                onCreatePoll(q, opts) { showCreatePollDialog = false }
            }
        )
    }

    if (previewPhotoBase64 != null) {
        PhotoPreviewDialog(
            imageBase64 = previewPhotoBase64!!,
            onDismiss = { previewPhotoBase64 = null }
        )
    }

    if (previewVideoMsg != null) {
        val vMsg = previewVideoMsg!!
        val vB64 = vMsg.videoBase64
        if (!vB64.isNullOrBlank()) {
            VideoPreviewDialog(
                cacheKey = vMsg.id.ifBlank { vB64.hashCode().toString() },
                videoBase64 = vB64,
                videoMimeType = vMsg.videoMimeType,
                onDismiss = { previewVideoMsg = null }
            )
        }
    }

    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp)
            ) {
                Text(
                    text = "Share in chat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text("Photo from gallery") },
                    leadingContent = {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier
                        .clickable {
                            showAttachSheet = false
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("attach_sheet_photo")
                )
                ListItem(
                    headlineContent = { Text("Short video clip") },
                    supportingContent = { Text("Under 195 KB for instant playback") },
                    leadingContent = {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier
                        .clickable {
                            showAttachSheet = false
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                        .testTag("attach_sheet_video")
                )
                ListItem(
                    headlineContent = { Text("Document or file") },
                    supportingContent = { Text("PDF, TXT, ZIP & more (up to 180 KB)") },
                    leadingContent = {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    },
                    modifier = Modifier
                        .clickable {
                            showAttachSheet = false
                            filePicker.launch(arrayOf("*/*"))
                        }
                        .testTag("attach_sheet_file")
                )
                if (isGroup) {
                    ListItem(
                        headlineContent = { Text("Create group poll") },
                        leadingContent = {
                            Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        },
                        modifier = Modifier
                            .clickable {
                                showAttachSheet = false
                                showCreatePollDialog = true
                            }
                            .testTag("attach_sheet_poll")
                    )
                }
            }
        }
    }

    if (showGroupInfoSheet) {
        GroupInfoSheet(
            room = room,
            directoryById = directoryById,
            friendsNotInRoom = friendsNotInRoom,
            sharedPhotoMessages = sharedPhotoMessages,
            currentUserId = currentUserId,
            isBusy = isActionBusy,
            onOpenPhoto = { b64 -> previewPhotoBase64 = b64 },
            onRenameGroup = onRenameGroup,
            onAddFriendToGroup = onAddFriendToGroup,
            onRemoveMember = onRemoveMember,
            onLeaveGroup = onLeaveGroup,
            onDeleteGroup = onDeleteGroup,
            onDismiss = { showGroupInfoSheet = false }
        )
    }

    val typingSubtitle = remember(typingUsers) {
        when (typingUsers.size) {
            0 -> null
            1 -> "${typingUsers.first().displayName} is typing"
            else -> "${typingUsers.first().displayName} and ${typingUsers.size - 1} other typing"
        }
    }

    val chatCanvasColor = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        DarkChatCanvas
    } else {
        LightChatCanvas
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = chatCanvasColor,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("room_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to chats"
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showGroupInfoSheet = true }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("room_header_info_button")
                        ) {
                            UserAvatar(
                                displayName = roomTitle,
                                photoUrl = if (!isGroup) peerProfile?.photoUrl else null,
                                avatarBase64 = if (!isGroup) peerProfile?.avatarBase64 else null,
                                size = 38.dp,
                                isGroup = isGroup,
                                showOnlineDot = !isGroup && peerProfile?.onlineNow() == true
                            )
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                UserNameWithBadges(
                                    name = roomTitle,
                                    rawBadges = if (!isGroup) peerProfile?.badges else null,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    badgeSize = 15.dp
                                )
                                if (typingSubtitle != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TypingDotsIndicator()
                                        Text(
                                            text = typingSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    val subText = if (isGroup) {
                                        val count = room.memberUids.size
                                        "$count ${if (count == 1) "member" else "members"}"
                                    } else {
                                        formatLastSeen(peerProfile)
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (!isGroup && peerProfile?.onlineNow() == true) {
                                            Color(0xFF10B981)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (!isGroup && peerProfile != null && peerProfile.userId != currentUserId) {
                            IconButton(
                                onClick = { launchCallWithPermissionCheck(peerProfile, CallType.AUDIO) },
                                modifier = Modifier.testTag("start_audio_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Voice call ${peerProfile.displayName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { launchCallWithPermissionCheck(peerProfile, CallType.VIDEO) },
                                modifier = Modifier.testTag("start_video_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video call ${peerProfile.displayName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                isSearchOpen = !isSearchOpen
                                if (!isSearchOpen) inChatQuery = ""
                            },
                            modifier = Modifier.testTag("in_chat_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search messages",
                                tint = if (isSearchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showGroupInfoSheet = true },
                            modifier = Modifier.testTag("group_members_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Room info, media, and members",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
            }
        },
        bottomBar = {
            ChatComposerDock(
                isGroup = isGroup,
                draftTextFlow = draftTextFlow,
                replyTarget = replyTarget,
                editingTarget = editingTarget,
                pendingPhotoBase64 = pendingPhotoBase64,
                isCompressingPhoto = isCompressingPhoto,
                isRecordingVoice = isRecordingVoice,
                recordingSeconds = recordingSeconds,
                showEmojiPicker = showEmojiPicker,
                onToggleEmojiPicker = { showEmojiPicker = !showEmojiPicker },
                onCloseEmojiPicker = { showEmojiPicker = false },
                onDraftChanged = onDraftChanged,
                onCancelComposerMode = onCancelComposerMode,
                onOpenAttachSheet = {
                    showEmojiPicker = false
                    showAttachSheet = true
                },
                onTakePhoto = {
                    showEmojiPicker = false
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        launchQuickCamera()
                    } else {
                        quickCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                onRemovePhoto = { onAttachPhoto(null) },
                onSubmitComposer = {
                    showEmojiPicker = false
                    onSubmitComposer()
                },
                onStartRecording = {
                    showEmojiPicker = false
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        if (voiceRecorder.start()) {
                            voicePlayer.stop()
                            isRecordingVoice = true
                        }
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onDiscardRecording = {
                    voiceRecorder.stopAndDiscard()
                    isRecordingVoice = false
                },
                onSendRecording = {
                    val encoded = voiceRecorder.stopAndEncode()
                    isRecordingVoice = false
                    if (encoded != null) {
                        onSendVoiceNote(encoded.first, encoded.second)
                    } else {
                        Toast.makeText(context, "Voice note too short or too large", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SmoothSearchPill(
                                query = inChatQuery,
                                onQueryChange = { inChatQuery = it },
                                placeholder = "Find in chat…",
                                inputTestTag = "in_chat_search_input",
                                modifier = Modifier.weight(1f)
                            )
                            if (matchedIndices.isNotEmpty()) {
                                Text(
                                    text = "${activeMatchCursor + 1}/${matchedIndices.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = {
                                        activeMatchCursor = if (activeMatchCursor > 0) activeMatchCursor - 1 else matchedIndices.lastIndex
                                        scope.launch { listState.animateScrollToItem(matchedIndices[activeMatchCursor]) }
                                    }
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
                                }
                                IconButton(
                                    onClick = {
                                        activeMatchCursor = if (activeMatchCursor < matchedIndices.lastIndex) activeMatchCursor + 1 else 0
                                        scope.launch { listState.animateScrollToItem(matchedIndices[activeMatchCursor]) }
                                    }
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
                                }
                            }
                            IconButton(
                                onClick = {
                                    isSearchOpen = false
                                    inChatQuery = ""
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close search")
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                }
            }

            AnimatedVisibility(
                visible = !room.pinnedMessageText.isNullOrBlank(),
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned message",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pinned • ${room.pinnedMessageSender ?: "Member"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = room.pinnedMessageText ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onUnpinActiveMessage) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Unpin message",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    is UiState.Error -> {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    }

                    is UiState.Success -> {
                        val messages = messagesState.data
                        val seenByNames = remember(room, currentUserId, directoryById) {
                            room.seenByNames(currentUserId, directoryById)
                        }

                        if (messages.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "No messages yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isGroup) {
                                        "Add friends from Group Info, create a poll, or send a voice note below."
                                    } else {
                                        "Send a message, photo, or voice note to start talking."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(
                                    items = messages,
                                    key = { _, it -> it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }
                                ) { idx, msg ->
                                    val prev = if (idx > 0) messages[idx - 1] else null
                                    val next = if (idx < messages.lastIndex) messages[idx + 1] else null
                                    val isNewDay = prev == null || isDifferentDay(prev.createdAt, msg.createdAt)
                                    val isNextNewDay = next == null || isDifferentDay(msg.createdAt, next.createdAt)
                                    val prevDiffMs = if (prev != null) timestampDiffMs(prev.createdAt, msg.createdAt) else Long.MAX_VALUE
                                    val nextDiffMs = if (next != null) timestampDiffMs(msg.createdAt, next.createdAt) else Long.MAX_VALUE
                                    val sameSenderAsPrev = prev != null && !isNewDay &&
                                        prev.senderId == msg.senderId &&
                                        prevDiffMs in 0L..(3 * 60_000L)
                                    val sameSenderAsNext = next != null && !isNextNewDay &&
                                        next.senderId == msg.senderId &&
                                        nextDiffMs in 0L..(3 * 60_000L)

                                    val topSpacing = when {
                                        idx == 0 -> 0.dp
                                        isNewDay -> 12.dp
                                        sameSenderAsPrev -> 3.dp
                                        else -> 10.dp
                                    }

                                    val isSearchHit = matchedIndices.contains(idx)
                                    val isHighlighted = highlightedMessageId != null && msg.id == highlightedMessageId
                                    val isLastMessage = idx == messages.lastIndex
                                    val showSeenReceipts = readReceiptsEnabled && seenByNames.isNotEmpty()

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = topSpacing)
                                            .animateItem()
                                    ) {
                                        if (isNewDay) {
                                            ChatDateDivider(
                                                label = formatChatDateDivider(msg.createdAt),
                                                modifier = Modifier.padding(bottom = 10.dp)
                                            )
                                        }
                                        MessageBubble(
                                            message = msg,
                                            currentUserId = currentUserId,
                                            showSenderName = isGroup && msg.senderId != currentUserId && !sameSenderAsPrev,
                                            groupWithPrevious = sameSenderAsPrev,
                                            groupWithNext = sameSenderAsNext,
                                            isStarred = starredMessageIds.contains(msg.id),
                                            isSearchHit = isSearchHit,
                                            isHighlighted = isHighlighted,
                                            isPlayingAudio = playbackState.playingMessageId == msg.id,
                                            audioProgress = if (playbackState.playingMessageId == msg.id) playbackState.progress else 0f,
                                            seenSummary = if (isLastMessage && msg.senderId == currentUserId) {
                                                when {
                                                    !showSeenReceipts -> "Sent"
                                                    !isGroup -> "Seen"
                                                    else -> "Seen by ${seenByNames.take(2).joinToString(", ")}" +
                                                        if (seenByNames.size > 2) " +${seenByNames.size - 2}" else ""
                                                }
                                            } else null,
                                            seenBySomeone = showSeenReceipts,
                                            onTogglePlayAudio = {
                                                msg.audioBase64?.let { b64 ->
                                                    voicePlayer.togglePlay(msg.id, b64)
                                                }
                                            },
                                            onVotePoll = { optionIdx -> onVotePoll(msg, optionIdx) },
                                            onSwipeReply = { onReplyMessage(msg) },
                                            onJumpToReply = { replyId ->
                                                val targetIdx = messages.indexOfFirst { it.id == replyId }
                                                if (targetIdx >= 0) {
                                                    scope.launch {
                                                        listState.animateScrollToItem(targetIdx)
                                                    }
                                                    highlightedMessageId = replyId
                                                } else {
                                                    Toast.makeText(context, "Original message not found", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onLongPress = { selectedMessage = msg },
                                            onTapReaction = { emoji -> onReactMessage(msg, emoji) },
                                            onTapPhoto = { b64 -> previewPhotoBase64 = b64 },
                                            onTapVideo = { videoMsg -> previewVideoMsg = videoMsg },
                                            onTapFile = { fileMsg ->
                                                val b64 = fileMsg.fileBase64 ?: return@MessageBubble
                                                scope.launch {
                                                    val cached = MediaAttachmentHelper.writeBase64ToCacheFile(
                                                        context = context,
                                                        cacheKey = fileMsg.id.ifBlank { b64.hashCode().toString() },
                                                        fileName = fileMsg.fileName ?: "attachment",
                                                        base64 = b64
                                                    )
                                                    if (cached == null || !MediaAttachmentHelper.openCachedFile(context, cached, fileMsg.fileMimeType)) {
                                                        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isNearBottom,
                                enter = scaleIn(initialScale = 0.7f) + fadeIn(),
                                exit = scaleOut(targetScale = 0.7f) + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 16.dp, bottom = 14.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        unseenBelowCount = 0
                                        scope.launch {
                                            if (messages.isNotEmpty()) {
                                                listState.animateScrollToItem(messages.lastIndex)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 4.dp,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("jump_to_latest_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (unseenBelowCount > 0) 12.dp else 10.dp,
                                            vertical = 10.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (unseenBelowCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (unseenBelowCount > 99) "99+" else unseenBelowCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Jump to latest message",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Isolated composer dock collecting [draftTextFlow] locally so keystrokes never recompose the
 * message LazyColumn. Uses ime.union(navigationBars) so Gboard/IME sits flush without any black gap.
 */
@Composable
private fun ChatComposerDock(
    isGroup: Boolean,
    draftTextFlow: StateFlow<String>,
    replyTarget: ChatMessage?,
    editingTarget: ChatMessage?,
    pendingPhotoBase64: String?,
    isCompressingPhoto: Boolean,
    isRecordingVoice: Boolean,
    recordingSeconds: Int,
    showEmojiPicker: Boolean,
    onToggleEmojiPicker: () -> Unit,
    onCloseEmojiPicker: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onCancelComposerMode: () -> Unit,
    onOpenAttachSheet: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSubmitComposer: () -> Unit,
    onStartRecording: () -> Unit,
    onDiscardRecording: () -> Unit,
    onSendRecording: () -> Unit
) {
    val draftText by draftTextFlow.collectAsStateWithLifecycle()

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
        ) {
            HorizontalDivider(
                thickness = 0.7.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )

            AnimatedVisibility(
                visible = editingTarget != null || replyTarget != null,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (editingTarget != null) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingTarget != null) "Editing message" else "Replying to ${replyTarget?.senderName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = editingTarget?.text ?: replyTarget?.text?.ifBlank {
                                    if (!replyTarget.audioBase64.isNullOrBlank()) "Voice message" else "Photo"
                                } ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onCancelComposerMode) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !pendingPhotoBase64.isNullOrBlank(),
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val previewBitmap = remember(pendingPhotoBase64) {
                    MediaImageHelper.decodeBase64ToImageBitmap(pendingPhotoBase64)
                }
                if (previewBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Selected photo attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Text(
                            text = "Photo ready to send",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRemovePhoto) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove photo")
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = isRecordingVoice,
                transitionSpec = {
                    fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                        fadeOut(spring(stiffness = Spring.StiffnessMedium))
                },
                label = "voiceComposerToggle"
            ) { recording ->
                if (recording) {
                    RecordingVoiceBar(
                        recordingSeconds = recordingSeconds,
                        onCancel = onDiscardRecording,
                        onSend = onSendRecording
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (editingTarget == null) {
                            IconButton(
                                onClick = onOpenAttachSheet,
                                enabled = !isCompressingPhoto,
                                modifier = Modifier.testTag("attach_media_button")
                            ) {
                                if (isCompressingPhoto) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Attach photo, video, file or poll",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            IconButton(
                                onClick = onTakePhoto,
                                enabled = !isCompressingPhoto,
                                modifier = Modifier.testTag("quick_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Take photo",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (draftText.isEmpty()) {
                                        Text(
                                            text = if (editingTarget != null) "Edit your message…" else stringResource(R.string.message_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = draftText,
                                        onValueChange = onDraftChanged,
                                        maxLines = 4,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                if (draftText.isNotBlank() || !pendingPhotoBase64.isNullOrBlank()) {
                                                    onSubmitComposer()
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("message_input")
                                    )
                                }
                                IconButton(
                                    onClick = onToggleEmojiPicker,
                                    modifier = Modifier.testTag("toggle_emoji_picker_button")
                                ) {
                                    Text(
                                        text = if (showEmojiPicker) "⌨️" else "😀",
                                        fontSize = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp)
                                    )
                                }
                            }
                        }

                        val hasSendable = if (editingTarget != null) {
                            draftText.isNotBlank()
                        } else {
                            draftText.isNotBlank() || !pendingPhotoBase64.isNullOrBlank()
                        }

                        AnimatedContent(
                            targetState = !hasSendable && editingTarget == null,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.75f, animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeIn()) togetherWith
                                    (scaleOut(targetScale = 0.75f) + fadeOut())
                            },
                            label = "micOrSendMorph"
                        ) { showMic ->
                            if (showMic) {
                                FilledIconButton(
                                    onClick = onStartRecording,
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("record_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Record voice note"
                                    )
                                }
                            } else {
                                FilledIconButton(
                                    onClick = onSubmitComposer,
                                    enabled = hasSendable,
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("send_message_button")
                                ) {
                                    Icon(
                                        imageVector = if (editingTarget != null) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = if (editingTarget != null) "Save edit" else stringResource(R.string.send_message)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showEmojiPicker && !isRecordingVoice,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    BolioEmojiPicker(
                        onEmojiSelected = { emoji ->
                            onDraftChanged(draftText + emoji)
                        },
                        onBackspace = {
                            if (draftText.isNotEmpty()) {
                                val end = draftText.offsetByCodePoints(draftText.length, -1)
                                onDraftChanged(draftText.substring(0, end))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordingVoiceBar(
    recordingSeconds: Int,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "recordPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
        )
        Text(
            text = "Recording voice note • ${formatDurationMs(recordingSeconds * 1000L)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onCancel,
            modifier = Modifier.testTag("cancel_voice_button")
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Discard voice note")
        }
        FilledIconButton(
            onClick = onSend,
            shape = CircleShape,
            modifier = Modifier
                .size(48.dp)
                .testTag("send_voice_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send voice note")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    currentUserId: String,
    showSenderName: Boolean,
    groupWithPrevious: Boolean,
    groupWithNext: Boolean,
    isStarred: Boolean,
    isSearchHit: Boolean,
    isHighlighted: Boolean,
    isPlayingAudio: Boolean,
    audioProgress: Float,
    seenSummary: String?,
    seenBySomeone: Boolean,
    onTogglePlayAudio: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onSwipeReply: () -> Unit,
    onJumpToReply: (String) -> Unit,
    onLongPress: () -> Unit,
    onTapReaction: (String) -> Unit,
    onTapPhoto: (String) -> Unit,
    onTapVideo: (ChatMessage) -> Unit = {},
    onTapFile: (ChatMessage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isMine = message.senderId == currentUserId
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val maxSwipePx = remember(density) { with(density) { 68.dp.toPx() } }
    val triggerSwipePx = remember(density) { with(density) { 48.dp.toPx() } }
    var rawDragOffset by remember(message.id) { mutableFloatStateOf(0f) }
    var triggeredHaptic by remember(message.id) { mutableStateOf(false) }
    val animatedOffset by androidx.compose.animation.core.animateFloatAsState(
        targetValue = rawDragOffset,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "swipeReplyOffset"
    )
    val replyReveal = (animatedOffset / triggerSwipePx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (rawDragOffset + dragAmount).coerceIn(0f, maxSwipePx)
                        if (next >= triggerSwipePx && !triggeredHaptic) {
                            triggeredHaptic = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (next < triggerSwipePx * 0.75f && triggeredHaptic) {
                            triggeredHaptic = false
                        }
                        rawDragOffset = next
                    },
                    onDragEnd = {
                        if (rawDragOffset >= triggerSwipePx) {
                            onSwipeReply()
                        }
                        rawDragOffset = 0f
                        triggeredHaptic = false
                    },
                    onDragCancel = {
                        rawDragOffset = 0f
                        triggeredHaptic = false
                    }
                )
            }
    ) {
        if (replyReveal > 0.05f) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = replyReveal),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        scaleX = 0.6f + (0.4f * replyReveal)
                        scaleY = 0.6f + (0.4f * replyReveal)
                        alpha = replyReveal
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = animatedOffset },
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            val bubbleShape = RoundedCornerShape(
                topStart = if (!isMine && groupWithPrevious) 6.dp else 18.dp,
                topEnd = if (isMine && groupWithPrevious) 6.dp else 18.dp,
                bottomStart = if (isMine) 18.dp else 6.dp,
                bottomEnd = if (isMine) 6.dp else 18.dp
            )
            val textColor = if (isMine) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val metaColor = if (isMine) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val linkColor = if (isMine) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.primary
            }

            Surface(
                color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                shape = bubbleShape,
                shadowElevation = if (isMine) 0.dp else 0.5.dp,
                border = when {
                    isHighlighted -> BorderStroke(2.dp, if (isMine) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                    isSearchHit -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
                    !isMine -> BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    else -> null
                },
                modifier = Modifier
                    .widthIn(
                        min = if (!message.pollQuestion.isNullOrBlank() || !message.audioBase64.isNullOrBlank() ||
                            !message.fileBase64.isNullOrBlank() || !message.videoBase64.isNullOrBlank()
                        ) 240.dp else 0.dp,
                        max = 320.dp
                    )
                    .springPressScale(interaction, pressedScale = 0.985f)
                    .clip(bubbleShape)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {
                            when {
                                !message.imageBase64.isNullOrBlank() && message.text.isBlank() -> onTapPhoto(message.imageBase64)
                                !message.videoBase64.isNullOrBlank() && message.text.isBlank() -> onTapVideo(message)
                                !message.fileBase64.isNullOrBlank() && message.text.isBlank() -> onTapFile(message)
                            }
                        },
                        onLongClick = onLongPress
                    )
            ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showSenderName) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!message.replyToText.isNullOrBlank()) {
                    val replyTargetId = message.replyToMessageId
                    Surface(
                        color = if (isMine) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = if (!replyTargetId.isNullOrBlank()) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onJumpToReply(replyTargetId) }
                                .testTag("reply_quote_${message.id}")
                        } else {
                            Modifier
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = message.replyToSenderName ?: "Reply",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!message.imageBase64.isNullOrBlank()) {
                    val bitmap = remember(message.imageBase64) {
                        MediaImageHelper.decodeBase64ToImageBitmap(message.imageBase64)
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Shared photo from ${message.senderName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 240.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onTapPhoto(message.imageBase64) },
                                    onLongClick = onLongPress
                                )
                        )
                    }
                }

                if (!message.videoBase64.isNullOrBlank()) {
                    VideoAttachmentBubbleCard(
                        message = message,
                        onPlayVideo = { onTapVideo(message) },
                        onLongClick = onLongPress
                    )
                }

                if (!message.fileBase64.isNullOrBlank()) {
                    FileAttachmentBubbleCard(
                        message = message,
                        isMine = isMine,
                        onOpenFile = { onTapFile(message) },
                        onLongClick = onLongPress
                    )
                }

                if (!message.audioBase64.isNullOrBlank()) {
                    VoiceNoteContent(
                        message = message,
                        isPlaying = isPlayingAudio,
                        progress = audioProgress,
                        isMine = isMine,
                        onTogglePlay = onTogglePlayAudio
                    )
                }

                if (!message.pollQuestion.isNullOrBlank()) {
                    PollCardContent(
                        message = message,
                        currentUserId = currentUserId,
                        isMine = isMine,
                        onVoteOption = onVotePoll
                    )
                } else if (message.text.isNotBlank()) {
                    val linkedText = remember(message.text, linkColor) {
                        buildLinkedText(
                            text = message.text,
                            linkColor = linkColor,
                            context = context
                        )
                    }
                    Text(
                        text = linkedText,
                        style = MaterialTheme.typography.bodyLarge.copy(color = textColor)
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isStarred) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Starred",
                            tint = metaColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    if (message.edited) {
                        Text(
                            text = "edited",
                            style = MaterialTheme.typography.labelSmall,
                            color = metaColor
                        )
                    }
                    Text(
                        text = formatMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                    if (isMine) {
                        Icon(
                            imageVector = if (seenBySomeone) Icons.Rounded.DoneAll else Icons.Rounded.Check,
                            contentDescription = if (seenBySomeone) "Read" else "Sent",
                            tint = metaColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            val grouped = remember(message.reactions) {
                message.reactions.values
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
            }
            val myReaction = message.reactions[currentUserId]

            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                grouped.forEach { (emoji, count) ->
                    val selected = myReaction == emoji
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTapReaction(emoji) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = emoji, style = MaterialTheme.typography.bodySmall)
                            if (count > 1) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (seenSummary != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (seenBySomeone) Icons.Rounded.DoneAll else Icons.Rounded.Check,
                    contentDescription = seenSummary,
                    tint = if (seenBySomeone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = seenSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (seenBySomeone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        }
    }
}

@Composable
private fun ChatDateDivider(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            shape = CircleShape,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

private fun isDifferentDay(a: Timestamp?, b: Timestamp?): Boolean {
    if (a == null || b == null) return false
    val calA = Calendar.getInstance().apply { time = a.toDate() }
    val calB = Calendar.getInstance().apply { time = b.toDate() }
    return calA.get(Calendar.YEAR) != calB.get(Calendar.YEAR) ||
        calA.get(Calendar.DAY_OF_YEAR) != calB.get(Calendar.DAY_OF_YEAR)
}

private fun timestampDiffMs(older: Timestamp?, newer: Timestamp?): Long {
    if (older == null || newer == null) return Long.MAX_VALUE
    return newer.toDate().time - older.toDate().time
}

private fun formatChatDateDivider(timestamp: Timestamp?): String {
    if (timestamp == null) return "Today"
    val date = timestamp.toDate()
    val msgCal = Calendar.getInstance().apply { time = date }
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        msgCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            msgCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) -> "Today"
        msgCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
            msgCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
        msgCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) ->
            SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        else ->
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date)
    }
}

private data class DetectedLinkSpan(
    val start: Int,
    val end: Int,
    val uriString: String,
    val action: String
)

private fun buildLinkedText(
    text: String,
    linkColor: Color,
    context: Context
): AnnotatedString {
    val candidates = mutableListOf<DetectedLinkSpan>()

    val emailMatcher = Patterns.EMAIL_ADDRESS.matcher(text)
    while (emailMatcher.find()) {
        val raw = emailMatcher.group() ?: continue
        candidates.add(
            DetectedLinkSpan(
                start = emailMatcher.start(),
                end = emailMatcher.end(),
                uriString = "mailto:$raw",
                action = Intent.ACTION_SENDTO
            )
        )
    }

    val urlMatcher = Patterns.WEB_URL.matcher(text)
    while (urlMatcher.find()) {
        val start = urlMatcher.start()
        val end = urlMatcher.end()
        if (candidates.any { start < it.end && end > it.start }) continue
        val raw = urlMatcher.group() ?: continue
        val trimmed = raw.trimEnd('.', ',', ';', ':', ')', ']', '!', '?')
        val adjEnd = start + trimmed.length
        if (trimmed.isEmpty()) continue
        val normalizedUrl = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        candidates.add(
            DetectedLinkSpan(
                start = start,
                end = adjEnd,
                uriString = normalizedUrl,
                action = Intent.ACTION_VIEW
            )
        )
    }

    val phoneMatcher = Patterns.PHONE.matcher(text)
    while (phoneMatcher.find()) {
        val start = phoneMatcher.start()
        val end = phoneMatcher.end()
        if (candidates.any { start < it.end && end > it.start }) continue
        val raw = phoneMatcher.group() ?: continue
        val digitCount = raw.count { it.isDigit() }
        if (digitCount < 7) continue
        val telValue = raw.filter { it.isDigit() || it == '+' }
        candidates.add(
            DetectedLinkSpan(
                start = start,
                end = end,
                uriString = "tel:$telValue",
                action = Intent.ACTION_DIAL
            )
        )
    }

    if (candidates.isEmpty()) return AnnotatedString(text)

    val sorted = candidates.sortedBy { it.start }
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline
        )
    )
    return buildAnnotatedString {
        append(text)
        sorted.forEach { span ->
            addLink(
                clickable = LinkAnnotation.Clickable(
                    tag = span.uriString,
                    styles = linkStyles,
                    linkInteractionListener = {
                        runCatching {
                            val intent = Intent(span.action, Uri.parse(span.uriString)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show()
                        }
                    }
                ),
                start = span.start,
                end = span.end
            )
        }
    }
}
