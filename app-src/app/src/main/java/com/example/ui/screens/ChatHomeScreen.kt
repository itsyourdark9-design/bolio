package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.Chat
import com.example.ui.icons.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.GroupAdd
import androidx.compose.material.icons.rounded.Home
import com.example.ui.icons.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import com.example.ui.icons.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.AppSettings
import com.example.data.model.AppUpdateInfo
import com.example.data.model.CallSession
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FriendRequest
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.TypingStatus
import com.example.data.model.UiState
import com.example.data.model.UserPrivatePrefs
import com.example.ui.components.CreateGroupDialog
import com.example.ui.components.ProfileSheet
import com.example.ui.components.RoomOptionsSheet
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.StarredMessagesSheet
import com.example.ui.components.springPressScale
import com.example.viewmodel.ChatViewModel

private enum class HomeTab {
    HOME,
    FRIENDS,
    ME
}

private enum class HomeSubTab {
    CHATS,
    CALLS
}

@Composable
fun BolioShell(
    viewModel: ChatViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val roomsState by viewModel.roomsState.collectAsStateWithLifecycle()
    val callHistoryState by viewModel.callHistoryState.collectAsStateWithLifecycle()
    val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
    val directoryById by viewModel.directoryById.collectAsStateWithLifecycle()
    val friendUids by viewModel.friendUids.collectAsStateWithLifecycle()
    val friendsList by viewModel.friendsList.collectAsStateWithLifecycle()
    val incomingFriendRequests by viewModel.incomingFriendRequests.collectAsStateWithLifecycle()
    val outgoingFriendRequests by viewModel.outgoingFriendRequests.collectAsStateWithLifecycle()
    val privatePrefs by viewModel.privatePrefsState.collectAsStateWithLifecycle()
    val starredMessages by viewModel.starredMessagesState.collectAsStateWithLifecycle()
    val liveProfile by viewModel.liveProfile.collectAsStateWithLifecycle()
    val effectiveUserName by viewModel.effectiveUserName.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val typingUsers by viewModel.typingUsersState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val replyTarget by viewModel.replyTarget.collectAsStateWithLifecycle()
    val editingTarget by viewModel.editingTarget.collectAsStateWithLifecycle()
    val pendingPhotoBase64 by viewModel.pendingPhotoBase64.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isActionBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()

    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
    val showWhatsNewDialog by viewModel.showWhatsNewDialog.collectAsStateWithLifecycle()

    val ringingIncomingCall by viewModel.ringingIncomingCall.collectAsStateWithLifecycle()
    val activeCallSession by viewModel.activeCallSession.collectAsStateWithLifecycle()
    val isCallConnected by viewModel.isCallConnected.collectAsStateWithLifecycle()
    val hasRemoteVideo by viewModel.hasRemoteVideo.collectAsStateWithLifecycle()
    val isRemoteCameraEnabled by viewModel.isRemoteCameraEnabled.collectAsStateWithLifecycle()
    val isCallMicMuted by viewModel.isCallMicMuted.collectAsStateWithLifecycle()
    val isCallSpeakerOn by viewModel.isCallSpeakerOn.collectAsStateWithLifecycle()
    val isCallCameraEnabled by viewModel.isCallCameraEnabled.collectAsStateWithLifecycle()
    val callElapsedSeconds by viewModel.callElapsedSeconds.collectAsStateWithLifecycle()

    val starredMessageIds = remember(starredMessages) {
        starredMessages.map { it.messageId }.toSet()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel.currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    var homeSubTab by rememberSaveable { mutableStateOf(HomeSubTab.CHATS) }
    var showArchivedOnly by rememberSaveable { mutableStateOf(false) }
    var isCallsSearchOpen by rememberSaveable { mutableStateOf(false) }
    var showClearCallsDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showCallPickerSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showStarredSheet by remember { mutableStateOf(false) }
    var roomOptionsTarget by remember { mutableStateOf<ChatRoom?>(null) }
    var unfriendConfirmTarget by remember { mutableStateOf<PublicUser?>(null) }
    var hideUserConfirmTarget by remember { mutableStateOf<PublicUser?>(null) }

    val hiddenUserIds = remember(privatePrefs.hiddenUserIds) {
        privatePrefs.hiddenUserIds.toSet()
    }
    val hiddenUsersList = remember(privatePrefs.hiddenUserIds, directoryById) {
        privatePrefs.hiddenUserIds.mapNotNull { directoryById[it] }
    }
    val liveProfileBadges = liveProfile?.badges ?: directoryById[viewModel.currentUserId]?.badges ?: emptyList()

    var pendingFriendCall by remember { mutableStateOf<Pair<PublicUser, CallType>?>(null) }
    val friendCallPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val request = pendingFriendCall
        pendingFriendCall = null
        if (request != null) {
            val (peer, type) = request
            val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            val camOk = type == CallType.AUDIO ||
                grants[Manifest.permission.CAMERA] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (micOk && camOk) {
                viewModel.startCallWithFriend(peer, type)
            } else {
                Toast.makeText(
                    context,
                    if (type == CallType.VIDEO) "Microphone & camera permissions are required for video calls"
                    else "Microphone permission is required for voice calls",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun startCallWithFriend(peer: PublicUser, type: CallType) {
        val perms = if (type == CallType.VIDEO) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        val allGranted = perms.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            viewModel.startCallWithFriend(peer, type)
        } else {
            pendingFriendCall = peer to type
            friendCallPermissionLauncher.launch(perms)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            availableFriends = friendsList,
            isBusy = isActionBusy,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { title, selectedFriends ->
                viewModel.createGroupRoom(title, selectedFriends) {
                    showCreateGroupDialog = false
                }
            }
        )
    }

    if (showCallPickerSheet) {
        StartCallPickerSheet(
            friends = friendsList,
            onCallFriend = ::startCallWithFriend,
            onDismiss = { showCallPickerSheet = false }
        )
    }

    if (showClearCallsDialog) {
        val allCallIds = (callHistoryState as? UiState.Success)?.data?.map { it.id }.orEmpty()
        AlertDialog(
            onDismissRequest = { showClearCallsDialog = false },
            title = { Text("Clear Call History?") },
            text = { Text("Remove all ${allCallIds.size} call records from your history?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCallLogs(allCallIds, successMessage = "Call history cleared")
                        showClearCallsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_calls_button")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCallsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showStarredSheet) {
        StarredMessagesSheet(
            starredMessages = starredMessages,
            onOpenRoom = { roomId -> viewModel.openRoom(roomId) },
            onDismiss = { showStarredSheet = false }
        )
    }

    if (roomOptionsTarget != null) {
        val target = roomOptionsTarget!!
        val peerUid = target.peerUid(viewModel.currentUserId)
        val isDm = target.roomType == RoomType.DIRECT.name && peerUid != null
        val targetTitle = target.resolvedTitle(viewModel.currentUserId, directoryById)
        RoomOptionsSheet(
            roomTitle = targetTitle,
            archived = privatePrefs.archivedRoomIds.contains(target.id),
            muted = privatePrefs.mutedRoomIds.contains(target.id),
            pinned = privatePrefs.pinnedRoomIds.contains(target.id),
            canHideUser = isDm,
            onTogglePin = { viewModel.toggleRoomPinned(target.id) },
            onToggleArchive = { viewModel.toggleRoomArchived(target.id) },
            onToggleMute = { viewModel.toggleRoomMuted(target.id) },
            onHideUser = {
                if (peerUid != null) {
                    viewModel.hideUser(peerUid, targetTitle)
                }
            },
            onDeleteChat = { viewModel.deleteChatForUser(target) },
            onDismiss = { roomOptionsTarget = null }
        )
    }

    if (hideUserConfirmTarget != null) {
        val user = hideUserConfirmTarget!!
        AlertDialog(
            onDismissRequest = { hideUserConfirmTarget = null },
            title = { Text("Hide User?") },
            text = { Text("Hide ${user.displayName} from Home, Friends & Status? You can unhide them anytime in Me → Privacy & Security.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.hideUser(user.userId, user.displayName)
                        hideUserConfirmTarget = null
                    },
                    modifier = Modifier.testTag("confirm_hide_user_button")
                ) {
                    Text("Hide")
                }
            },
            dismissButton = {
                TextButton(onClick = { hideUserConfirmTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (unfriendConfirmTarget != null) {
        val friend = unfriendConfirmTarget!!
        AlertDialog(
            onDismissRequest = { unfriendConfirmTarget = null },
            title = { Text("Remove Friend?") },
            text = { Text("Remove ${friend.displayName} from your friends list?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeFriend(friend)
                        unfriendConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_unfriend_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { unfriendConfirmTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showProfileSheet) {
        ProfileSheet(
            displayName = effectiveUserName,
            email = viewModel.currentUserEmail,
            photoUrl = viewModel.currentUserPhotoUrl,
            currentAvatarBase64 = liveProfile?.avatarBase64,
            userId = viewModel.currentUserId,
            currentStatus = liveProfile?.statusMessage ?: "Available on Bolio",
            currentHandle = privatePrefs.handle ?: liveProfile?.handle,
            isBusy = isActionBusy,
            onSaveProfile = { name, status, handle, newAvatar, clearAvatar ->
                viewModel.updateProfile(
                    newDisplayName = name,
                    newStatusMessage = status,
                    newHandle = handle,
                    newAvatarBase64 = newAvatar,
                    clearCustomAvatar = clearAvatar
                ) {
                    showProfileSheet = false
                }
            },
            onSignOut = {
                showProfileSheet = false
                viewModel.onAppForegroundChanged(false)
                onSignOut()
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    if (showWhatsNewDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissWhatsNewDialog,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text("What's New in Bolio v${BuildConfig.VERSION_NAME}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Welcome to Bolio — Connect Beyond Words:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("• Floating rounded Home, Friends & Me bar with no top bar")
                    Text("• File & video sharing with in-chat preview player")
                    Text("• Custom call ringtone & emoji picker inside message box")
                    Text("• React to and delete photos, files & videos")
                    Text("• Delete chats, hide users & Owner/Staff/Verified badges")
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::dismissWhatsNewDialog,
                    modifier = Modifier.testTag("whats_new_dismiss_button")
                ) {
                    Text("Got it")
                }
            }
        )
    }

    val updateInfo = availableUpdate
    if (showUpdateDialog && updateInfo != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdateDialog,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Update Available • v${updateInfo.versionName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Build ${updateInfo.versionCode} is ready to install.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (updateInfo.releaseNotes.isNotBlank()) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissUpdateDialog()
                        if (updateInfo.downloadUrl.isNotBlank()) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.downloadUrl))
                                )
                            }.onFailure {
                                Toast.makeText(context, "Could not open download link", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("dialog_download_update_button")
                ) {
                    Text("Download APK")
                }
            },
            dismissButton = {
                if (!updateInfo.mandatory) {
                    TextButton(onClick = viewModel::dismissUpdateDialog) {
                        Text("Later")
                    }
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = maxWidth >= 720.dp

            if (!isWideLayout) {
                AnimatedContent(
                    targetState = activeRoom,
                    transitionSpec = {
                        val enteringRoom = targetState != null
                        if (enteringRoom) {
                            (slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                initialOffsetX = { it }
                            ) + fadeIn(spring(stiffness = Spring.StiffnessMediumLow))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    targetOffsetX = { -it / 4 }
                                ) + fadeOut(spring(stiffness = Spring.StiffnessMedium)))
                        } else {
                            (slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                initialOffsetX = { -it / 4 }
                            ) + fadeIn(spring(stiffness = Spring.StiffnessMediumLow))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                                    targetOffsetX = { it }
                                ) + fadeOut(spring(stiffness = Spring.StiffnessMedium)))
                        }
                    },
                    label = "bolioRoomPushTransition"
                ) { roomTarget ->
                    if (roomTarget != null) {
                        val allRoomsList = (roomsState as? UiState.Success)?.data ?: emptyList()
                        val friendsNotInRoom = remember(friendsList, roomTarget.memberUids) {
                            friendsList.filter { !roomTarget.memberUids.contains(it.userId) }
                        }
                        ChatRoomScreen(
                            room = roomTarget,
                            currentUserId = viewModel.currentUserId,
                            allRooms = allRoomsList,
                            friendsList = friendsList,
                            directoryById = directoryById,
                            friendsNotInRoom = friendsNotInRoom,
                            starredMessageIds = starredMessageIds,
                            messagesState = messagesState,
                            typingUsers = typingUsers,
                            draftTextFlow = viewModel.draftText,
                            replyTarget = replyTarget,
                            editingTarget = editingTarget,
                            pendingPhotoBase64 = pendingPhotoBase64,
                            readReceiptsEnabled = appSettings.readReceiptsEnabled,
                            isActionBusy = isActionBusy,
                            showBackButton = true,
                            handleSystemBack = true,
                            onBack = viewModel::closeRoom,
                            onDraftChanged = viewModel::onDraftChanged,
                            onAttachPhoto = viewModel::attachPhotoBase64,
                            onSubmitComposer = viewModel::submitComposer,
                            onSendVoiceNote = viewModel::sendVoiceNote,
                            onSendFileAttachment = viewModel::sendFileAttachment,
                            onSendVideoAttachment = viewModel::sendVideoAttachment,
                            onCreatePoll = viewModel::createPoll,
                            onVotePoll = viewModel::votePoll,
                            onCancelComposerMode = viewModel::cancelComposerMode,
                            onReactMessage = viewModel::toggleReaction,
                            onReplyMessage = viewModel::startReply,
                            onForwardToRoom = viewModel::forwardMessageToRoom,
                            onForwardToFriend = viewModel::forwardMessageToFriend,
                            onToggleStarMessage = viewModel::toggleStarMessage,
                            onEditMessage = viewModel::startEdit,
                            onTogglePinMessage = viewModel::togglePinMessage,
                            onUnpinActiveMessage = viewModel::unpinActiveMessage,
                            onDeleteMessage = viewModel::deleteMessage,
                            onRenameGroup = { newTitle -> viewModel.renameGroup(roomTarget.id, newTitle) },
                            onAddFriendToGroup = { friend -> viewModel.addFriendToGroup(roomTarget.id, friend) },
                            onRemoveMember = { targetUid -> viewModel.removeMember(roomTarget.id, targetUid) },
                            onLeaveGroup = { viewModel.leaveGroup(roomTarget.id) },
                            onDeleteGroup = { viewModel.deleteGroup(roomTarget) },
                            onStartAudioCall = { peer -> viewModel.startCall(roomTarget.id, peer, CallType.AUDIO) },
                            onStartVideoCall = { peer -> viewModel.startCall(roomTarget.id, peer, CallType.VIDEO) }
                        )
                    } else {
                        HomeScaffoldContent(
                            isWideLayout = false,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            homeSubTab = homeSubTab,
                            onSelectHomeSubTab = { homeSubTab = it },
                            showArchivedOnly = showArchivedOnly,
                            onToggleArchivedFilter = { showArchivedOnly = it },
                            isCallsSearchOpen = isCallsSearchOpen,
                            onToggleCallsSearch = {
                                isCallsSearchOpen = !isCallsSearchOpen
                                if (!isCallsSearchOpen) viewModel.updateSearchQuery("")
                            },
                            onClearCallsClick = { showClearCallsDialog = true },
                            searchQuery = searchQuery,
                            viewModel = viewModel,
                            roomsState = roomsState,
                            callHistoryState = callHistoryState,
                            directoryState = directoryState,
                            directoryById = directoryById,
                            friendUids = friendUids,
                            friendsList = friendsList,
                            incomingFriendRequests = incomingFriendRequests,
                            outgoingFriendRequests = outgoingFriendRequests,
                            privatePrefs = privatePrefs,
                            hiddenUserIds = hiddenUserIds,
                            hiddenUsersList = hiddenUsersList,
                            starredMessageIds = starredMessageIds,
                            liveProfileAvatar = liveProfile?.avatarBase64,
                            liveProfileBadges = liveProfileBadges,
                            liveStatusMessage = liveProfile?.statusMessage ?: "Available on Bolio",
                            effectiveUserName = effectiveUserName,
                            activeRoom = activeRoom,
                            messagesState = messagesState,
                            typingUsers = typingUsers,
                            replyTarget = replyTarget,
                            editingTarget = editingTarget,
                            pendingPhotoBase64 = pendingPhotoBase64,
                            appSettings = appSettings,
                            availableUpdate = availableUpdate,
                            isCheckingUpdates = isCheckingUpdates,
                            isActionBusy = isActionBusy,
                            snackbarHostState = snackbarHostState,
                            onShowStarred = { showStarredSheet = true },
                            onShowProfile = { showProfileSheet = true },
                            onShowNewGroup = { showCreateGroupDialog = true },
                            onShowStartCallPicker = { showCallPickerSheet = true },
                            onLongPressRoom = { room -> roomOptionsTarget = room },
                            onStartFriendCall = ::startCallWithFriend,
                            onRequestUnfriend = { friend -> unfriendConfirmTarget = friend },
                            onRequestHideUser = { friend -> hideUserConfirmTarget = friend },
                            onSignOut = {
                                viewModel.onAppForegroundChanged(false)
                                onSignOut()
                            }
                        )
                    }
                }
            } else {
                HomeScaffoldContent(
                    isWideLayout = true,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    homeSubTab = homeSubTab,
                    onSelectHomeSubTab = { homeSubTab = it },
                    showArchivedOnly = showArchivedOnly,
                    onToggleArchivedFilter = { showArchivedOnly = it },
                    isCallsSearchOpen = isCallsSearchOpen,
                    onToggleCallsSearch = {
                        isCallsSearchOpen = !isCallsSearchOpen
                        if (!isCallsSearchOpen) viewModel.updateSearchQuery("")
                    },
                    onClearCallsClick = { showClearCallsDialog = true },
                    searchQuery = searchQuery,
                    viewModel = viewModel,
                    roomsState = roomsState,
                    callHistoryState = callHistoryState,
                    directoryState = directoryState,
                    directoryById = directoryById,
                    friendUids = friendUids,
                    friendsList = friendsList,
                    incomingFriendRequests = incomingFriendRequests,
                    outgoingFriendRequests = outgoingFriendRequests,
                    privatePrefs = privatePrefs,
                    hiddenUserIds = hiddenUserIds,
                    hiddenUsersList = hiddenUsersList,
                    starredMessageIds = starredMessageIds,
                    liveProfileAvatar = liveProfile?.avatarBase64,
                    liveProfileBadges = liveProfileBadges,
                    liveStatusMessage = liveProfile?.statusMessage ?: "Available on Bolio",
                    effectiveUserName = effectiveUserName,
                    activeRoom = activeRoom,
                    messagesState = messagesState,
                    typingUsers = typingUsers,
                    replyTarget = replyTarget,
                    editingTarget = editingTarget,
                    pendingPhotoBase64 = pendingPhotoBase64,
                    appSettings = appSettings,
                    availableUpdate = availableUpdate,
                    isCheckingUpdates = isCheckingUpdates,
                    isActionBusy = isActionBusy,
                    snackbarHostState = snackbarHostState,
                    onShowStarred = { showStarredSheet = true },
                    onShowProfile = { showProfileSheet = true },
                    onShowNewGroup = { showCreateGroupDialog = true },
                    onShowStartCallPicker = { showCallPickerSheet = true },
                    onLongPressRoom = { room -> roomOptionsTarget = room },
                    onStartFriendCall = ::startCallWithFriend,
                    onRequestUnfriend = { friend -> unfriendConfirmTarget = friend },
                    onRequestHideUser = { friend -> hideUserConfirmTarget = friend },
                    onSignOut = {
                        viewModel.onAppForegroundChanged(false)
                        onSignOut()
                    }
                )
            }
        }

        // Full-screen WebRTC call overlays
        AnimatedVisibility(
            visible = activeCallSession != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val session = activeCallSession
            if (session != null) {
                val peerUid = if (session.callerId == viewModel.currentUserId) session.calleeId else session.callerId
                ActiveCallScreen(
                    call = session,
                    currentUserId = viewModel.currentUserId,
                    currentUserName = effectiveUserName,
                    currentUserPhotoUrl = viewModel.currentUserPhotoUrl,
                    currentUserAvatarBase64 = liveProfile?.avatarBase64,
                    peerProfile = directoryById[peerUid],
                    callManager = viewModel.callManager,
                    isConnected = isCallConnected,
                    hasRemoteVideo = hasRemoteVideo,
                    isRemoteCameraEnabled = isRemoteCameraEnabled,
                    isMicMuted = isCallMicMuted,
                    isSpeakerOn = isCallSpeakerOn,
                    isCameraEnabled = isCallCameraEnabled,
                    elapsedSeconds = callElapsedSeconds,
                    onToggleMic = viewModel::toggleCallMic,
                    onToggleSpeaker = viewModel::toggleCallSpeaker,
                    onToggleCamera = viewModel::toggleCallCamera,
                    onSwitchCamera = viewModel::switchCallCamera,
                    onEndCall = viewModel::endActiveCall
                )
            }
        }

        AnimatedVisibility(
            visible = activeCallSession == null && ringingIncomingCall != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val ringing = ringingIncomingCall
            if (ringing != null) {
                IncomingCallOverlay(
                    call = ringing,
                    callerProfile = directoryById[ringing.callerId],
                    onAccept = { viewModel.acceptIncomingCall(ringing) },
                    onDecline = { viewModel.declineIncomingCall(ringing) }
                )
            }
        }
    }
}

@Composable
private fun HomeScaffoldContent(
    isWideLayout: Boolean,
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    homeSubTab: HomeSubTab,
    onSelectHomeSubTab: (HomeSubTab) -> Unit,
    showArchivedOnly: Boolean,
    onToggleArchivedFilter: (Boolean) -> Unit,
    isCallsSearchOpen: Boolean,
    onToggleCallsSearch: () -> Unit,
    onClearCallsClick: () -> Unit,
    searchQuery: String,
    viewModel: ChatViewModel,
    roomsState: UiState<List<ChatRoom>>,
    callHistoryState: UiState<List<CallSession>>,
    directoryState: UiState<List<PublicUser>>,
    directoryById: Map<String, PublicUser>,
    friendUids: Set<String>,
    friendsList: List<PublicUser>,
    incomingFriendRequests: List<FriendRequest>,
    outgoingFriendRequests: List<FriendRequest>,
    privatePrefs: UserPrivatePrefs,
    hiddenUserIds: Set<String>,
    hiddenUsersList: List<PublicUser>,
    starredMessageIds: Set<String>,
    liveProfileAvatar: String?,
    liveProfileBadges: List<String>,
    liveStatusMessage: String,
    effectiveUserName: String,
    activeRoom: ChatRoom?,
    messagesState: UiState<List<ChatMessage>>,
    typingUsers: List<TypingStatus>,
    replyTarget: ChatMessage?,
    editingTarget: ChatMessage?,
    pendingPhotoBase64: String?,
    appSettings: AppSettings,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdates: Boolean,
    isActionBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onShowStarred: () -> Unit,
    onShowProfile: () -> Unit,
    onShowNewGroup: () -> Unit,
    onShowStartCallPicker: () -> Unit,
    onLongPressRoom: (ChatRoom) -> Unit,
    onStartFriendCall: (PublicUser, CallType) -> Unit,
    onRequestUnfriend: (PublicUser) -> Unit,
    onRequestHideUser: (PublicUser) -> Unit,
    onSignOut: () -> Unit
) {
    val totalUnread = remember(roomsState, privatePrefs, hiddenUserIds, viewModel.currentUserId) {
        (roomsState as? UiState.Success)?.data
            ?.filter { room ->
                !privatePrefs.archivedRoomIds.contains(room.id) &&
                    !privatePrefs.deletedRoomIds.contains(room.id) &&
                    !(room.roomType == RoomType.DIRECT.name && hiddenUserIds.contains(room.peerUid(viewModel.currentUserId)))
            }
            ?.sumOf { it.unreadCountFor(viewModel.currentUserId) }
            ?: 0L
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideLayout) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationRailItem(
                            selected = selectedTab == HomeTab.HOME,
                            onClick = { onSelectTab(HomeTab.HOME) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (totalUnread > 0L) {
                                            Badge { Text(if (totalUnread > 99) "99+" else totalUnread.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = stringResource(R.string.tab_home)
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.tab_home)) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == HomeTab.FRIENDS,
                            onClick = { onSelectTab(HomeTab.FRIENDS) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (incomingFriendRequests.isNotEmpty()) {
                                            Badge { Text(incomingFriendRequests.size.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.People,
                                        contentDescription = stringResource(R.string.tab_friends)
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.tab_friends)) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == HomeTab.ME,
                            onClick = { onSelectTab(HomeTab.ME) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = stringResource(R.string.tab_me)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_me)) }
                        )
                    }
                    VerticalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                }

                if (selectedTab == HomeTab.ME) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        SettingsScreen(
                            displayName = effectiveUserName,
                            email = viewModel.currentUserEmail,
                            photoUrl = viewModel.currentUserPhotoUrl,
                            avatarBase64 = liveProfileAvatar,
                            statusMessage = liveStatusMessage,
                            handle = privatePrefs.handle ?: directoryById[viewModel.currentUserId]?.handle,
                            userBadges = liveProfileBadges,
                            dateOfBirthIso = privatePrefs.dateOfBirth,
                            hiddenUsers = hiddenUsersList,
                            settings = appSettings,
                            availableUpdate = availableUpdate,
                            isCheckingUpdates = isCheckingUpdates,
                            showBackButton = false,
                            onBack = { onSelectTab(HomeTab.HOME) },
                            onOpenEditProfile = onShowProfile,
                            onOpenStarredMessages = onShowStarred,
                            onUpdateBirthday = { dobIso -> viewModel.updatePrivateBirthday(dobIso) },
                            onUnhideUser = { user -> viewModel.unhideUser(user.userId, user.displayName) },
                            onCustomRingtoneChange = viewModel::setCustomRingtone,
                            onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                            onOpenWhatsNew = viewModel::openWhatsNewDialog,
                            onThemeModeChange = viewModel::setThemeMode,
                            onNotificationsEnabledChange = viewModel::setNotificationsEnabled,
                            onNotificationSoundChange = viewModel::setNotificationSoundEnabled,
                            onVibrationChange = viewModel::setVibrationEnabled,
                            onCallRingtoneChange = viewModel::setCallRingtoneEnabled,
                            onShowOnlineStatusChange = viewModel::setShowOnlineStatus,
                            onReadReceiptsChange = viewModel::setReadReceiptsEnabled,
                            onTypingIndicatorsChange = viewModel::setTypingIndicatorsEnabled,
                            onSignOut = onSignOut
                        )
                    }
                } else {
                    val listPaneModifier = if (isWideLayout) {
                        Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                fadeOut(spring(stiffness = Spring.StiffnessMedium))
                        },
                        label = "bolioHomeTabTransition",
                        modifier = listPaneModifier
                    ) { tab ->
                        when (tab) {
                            HomeTab.HOME -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                // Compact floating header strip (replaces TopAppBar)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_bolio_icon),
                                        contentDescription = stringResource(R.string.app_name),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                    )
                                    SegmentedPillBar(
                                        options = listOf(
                                            HomeSubTab.CHATS to stringResource(R.string.tab_chats),
                                            HomeSubTab.CALLS to stringResource(R.string.tab_calls)
                                        ),
                                        selected = homeSubTab,
                                        onSelect = onSelectHomeSubTab,
                                        modifier = Modifier
                                            .weight(1f)
                                            .widthIn(max = 220.dp)
                                            .testTag("home_subtab_pill")
                                    )
                                    if (homeSubTab == HomeSubTab.CHATS) {
                                        IconButton(
                                            onClick = onShowStarred,
                                            modifier = Modifier.testTag("starred_messages_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = "Starred messages",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        val hasCallHistory = (callHistoryState as? UiState.Success)?.data?.isNotEmpty() == true
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = onToggleCallsSearch,
                                                modifier = Modifier.testTag("calls_search_toggle_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = "Search calls",
                                                    tint = if (isCallsSearchOpen) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                            if (hasCallHistory) {
                                                IconButton(
                                                    onClick = onClearCallsClick,
                                                    modifier = Modifier.testTag("calls_clear_all_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = "Clear call history",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                AnimatedContent(
                                    targetState = homeSubTab,
                                    transitionSpec = {
                                        fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                            fadeOut(spring(stiffness = Spring.StiffnessMedium))
                                    },
                                    label = "bolioHomeSubTabTransition",
                                    modifier = Modifier.weight(1f)
                                ) { subTab ->
                                    when (subTab) {
                                        HomeSubTab.CHATS -> ChatsTabPane(
                                            searchQuery = searchQuery,
                                            showArchivedOnly = showArchivedOnly,
                                            currentUserId = viewModel.currentUserId,
                                            effectiveUserName = effectiveUserName,
                                            currentUserPhotoUrl = viewModel.currentUserPhotoUrl,
                                            liveProfileAvatar = liveProfileAvatar,
                                            activeRoomId = activeRoom?.id,
                                            roomsState = roomsState,
                                            directoryState = directoryState,
                                            directoryById = directoryById,
                                            friendsList = friendsList,
                                            privatePrefs = privatePrefs,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onToggleArchivedFilter = onToggleArchivedFilter,
                                            onOpenRoom = viewModel::openRoom,
                                            onLongPressRoom = onLongPressRoom,
                                            onStartDirectChat = { user -> viewModel.startDirectChat(user) },
                                            isOnlineStatusEnabled = appSettings.showOnlineStatus,
                                            onToggleOnlineStatus = {
                                                val next = !appSettings.showOnlineStatus
                                                viewModel.setShowOnlineStatus(next)
                                                viewModel.showBanner(if (next) "You're now Active" else "You're now Away")
                                            },
                                            onNewGroupClick = onShowNewGroup
                                        )

                                        HomeSubTab.CALLS -> CallsTabPane(
                                            currentUserId = viewModel.currentUserId,
                                            searchQuery = searchQuery,
                                            isSearchOpen = isCallsSearchOpen,
                                            callHistoryState = callHistoryState,
                                            directoryById = directoryById,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onCallUser = onStartFriendCall,
                                            onDeleteCalls = { callIds -> viewModel.deleteCallLogs(callIds) },
                                            onOpenStartCallPicker = onShowStartCallPicker
                                        )
                                    }
                                }
                            }

                            HomeTab.FRIENDS -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                ContactsTabPane(
                                    currentUserId = viewModel.currentUserId,
                                    effectiveUserName = effectiveUserName,
                                    currentUserPhotoUrl = viewModel.currentUserPhotoUrl,
                                    liveProfileAvatar = liveProfileAvatar,
                                    searchQuery = searchQuery,
                                    directoryState = directoryState,
                                    friendUids = friendUids,
                                    friendsList = friendsList,
                                    incomingFriendRequests = incomingFriendRequests,
                                    outgoingFriendRequests = outgoingFriendRequests,
                                    hiddenUserIds = hiddenUserIds,
                                    isActionBusy = isActionBusy,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onNewGroupClick = onShowNewGroup,
                                    onStartDirectChat = { user -> viewModel.startDirectChat(user) },
                                    onSendFriendRequest = viewModel::sendFriendRequest,
                                    onAcceptFriendRequest = viewModel::acceptFriendRequest,
                                    onDeclineFriendRequest = viewModel::declineFriendRequest,
                                    onCancelFriendRequest = viewModel::cancelFriendRequest,
                                    onStartFriendCall = onStartFriendCall,
                                    onRequestUnfriend = onRequestUnfriend,
                                    onRequestHideUser = onRequestHideUser
                                )
                            }

                            HomeTab.ME -> Unit
                        }
                    }

                    if (isWideLayout) {
                        VerticalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            if (activeRoom != null) {
                                val allRoomsList = (roomsState as? UiState.Success)?.data ?: emptyList()
                                val friendsNotInRoom = remember(friendsList, activeRoom.memberUids) {
                                    friendsList.filter { !activeRoom.memberUids.contains(it.userId) }
                                }
                                ChatRoomScreen(
                                    room = activeRoom,
                                    currentUserId = viewModel.currentUserId,
                                    allRooms = allRoomsList,
                                    friendsList = friendsList,
                                    directoryById = directoryById,
                                    friendsNotInRoom = friendsNotInRoom,
                                    starredMessageIds = starredMessageIds,
                                    messagesState = messagesState,
                                    typingUsers = typingUsers,
                                    draftTextFlow = viewModel.draftText,
                                    replyTarget = replyTarget,
                                    editingTarget = editingTarget,
                                    pendingPhotoBase64 = pendingPhotoBase64,
                                    readReceiptsEnabled = appSettings.readReceiptsEnabled,
                                    isActionBusy = isActionBusy,
                                    showBackButton = false,
                                    handleSystemBack = false,
                                    onBack = viewModel::closeRoom,
                                    onDraftChanged = viewModel::onDraftChanged,
                                    onAttachPhoto = viewModel::attachPhotoBase64,
                                    onSubmitComposer = viewModel::submitComposer,
                                    onSendVoiceNote = viewModel::sendVoiceNote,
                                    onSendFileAttachment = viewModel::sendFileAttachment,
                                    onSendVideoAttachment = viewModel::sendVideoAttachment,
                                    onCreatePoll = viewModel::createPoll,
                                    onVotePoll = viewModel::votePoll,
                                    onCancelComposerMode = viewModel::cancelComposerMode,
                                    onReactMessage = viewModel::toggleReaction,
                                    onReplyMessage = viewModel::startReply,
                                    onForwardToRoom = viewModel::forwardMessageToRoom,
                                    onForwardToFriend = viewModel::forwardMessageToFriend,
                                    onToggleStarMessage = viewModel::toggleStarMessage,
                                    onEditMessage = viewModel::startEdit,
                                    onTogglePinMessage = viewModel::togglePinMessage,
                                    onUnpinActiveMessage = viewModel::unpinActiveMessage,
                                    onDeleteMessage = viewModel::deleteMessage,
                                    onRenameGroup = { newTitle -> viewModel.renameGroup(activeRoom.id, newTitle) },
                                    onAddFriendToGroup = { friend -> viewModel.addFriendToGroup(activeRoom.id, friend) },
                                    onRemoveMember = { targetUid -> viewModel.removeMember(activeRoom.id, targetUid) },
                                    onLeaveGroup = { viewModel.leaveGroup(activeRoom.id) },
                                    onDeleteGroup = { viewModel.deleteGroup(activeRoom) },
                                    onStartAudioCall = { peer -> viewModel.startCall(activeRoom.id, peer, CallType.AUDIO) },
                                    onStartVideoCall = { peer -> viewModel.startCall(activeRoom.id, peer, CallType.VIDEO) }
                                )
                            } else {
                                EmptyDetailPane(onNewGroupClick = onShowNewGroup)
                            }
                        }
                    }
                }
            }

            // Floating Snackbar positioned above the pill nav
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (!isWideLayout) 84.dp else 16.dp)
            )

            // Floating Action Button above the rounded pill bottom nav
            if ((!isWideLayout || activeRoom == null) && selectedTab == HomeTab.HOME) {
                val fabInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(
                            end = 18.dp,
                            bottom = if (!isWideLayout) 90.dp else 20.dp
                        )
                ) {
                    if (homeSubTab == HomeSubTab.CHATS) {
                        FloatingActionButton(
                            onClick = onShowNewGroup,
                            interactionSource = fabInteraction,
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .springPressScale(fabInteraction, pressedScale = 0.92f)
                                .testTag("new_group_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.new_group_room)
                            )
                        }
                    } else {
                        FloatingActionButton(
                            onClick = onShowStartCallPicker,
                            interactionSource = fabInteraction,
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .springPressScale(fabInteraction, pressedScale = 0.92f)
                                .testTag("new_call_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Start a call"
                            )
                        }
                    }
                }
            }

            // Floating rounded pill bottom navigation (Home | Friends | Me)
            if (!isWideLayout) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BolioFloatingBottomBar(
                        selectedTab = selectedTab,
                        totalUnread = totalUnread,
                        friendRequestCount = incomingFriendRequests.size.toLong(),
                        onSelectTab = onSelectTab
                    )
                }
            }
        }
    }
}

@Composable
private fun BolioFloatingBottomBar(
    selectedTab: HomeTab,
    totalUnread: Long,
    friendRequestCount: Long,
    onSelectTab: (HomeTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(34.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        tonalElevation = 4.dp,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BolioFloatingNavItem(
                selected = selectedTab == HomeTab.HOME,
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.tab_home),
                badgeCount = totalUnread,
                onClick = { onSelectTab(HomeTab.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_chats_tab")
            )
            BolioFloatingNavItem(
                selected = selectedTab == HomeTab.FRIENDS,
                icon = Icons.Rounded.People,
                label = stringResource(R.string.tab_friends),
                badgeCount = friendRequestCount,
                onClick = { onSelectTab(HomeTab.FRIENDS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_friends_tab")
            )
            BolioFloatingNavItem(
                selected = selectedTab == HomeTab.ME,
                icon = Icons.Rounded.Person,
                label = stringResource(R.string.tab_me),
                badgeCount = 0L,
                onClick = { onSelectTab(HomeTab.ME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_settings_tab")
            )
        }
    }
}

@Composable
private fun BolioFloatingNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    badgeCount: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bolioTabColor"
    )
    val pillBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bolioTabPillBg"
    )
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .springPressScale(interaction, pressedScale = 0.94f)
            .clip(RoundedCornerShape(28.dp))
            .background(pillBg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0L) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyDetailPane(
    onNewGroupClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            shape = CircleShape,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Select a chat on the left",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pick an existing conversation or create a friends-only group.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNewGroupClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Create Group")
        }
    }
}
