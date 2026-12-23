package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.VolumeOff
import com.example.ui.icons.ChatBubbleOutline
import com.example.ui.icons.GroupAdd
import com.example.ui.icons.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.UiState
import com.example.data.model.UserPrivatePrefs
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.SmoothSearchPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserNameWithBadges
import com.example.ui.components.formatRoomPreviewTime
import com.example.ui.components.springPressScale

@Composable
fun ChatsTabPane(
    searchQuery: String,
    showArchivedOnly: Boolean,
    currentUserId: String,
    effectiveUserName: String,
    currentUserPhotoUrl: String?,
    liveProfileAvatar: String?,
    activeRoomId: String?,
    roomsState: UiState<List<ChatRoom>>,
    directoryState: UiState<List<PublicUser>>,
    directoryById: Map<String, PublicUser>,
    friendsList: List<PublicUser>,
    privatePrefs: UserPrivatePrefs,
    onSearchQueryChange: (String) -> Unit,
    onToggleArchivedFilter: (Boolean) -> Unit,
    onOpenRoom: (String) -> Unit,
    onLongPressRoom: (ChatRoom) -> Unit,
    onStartDirectChat: (PublicUser) -> Unit,
    isOnlineStatusEnabled: Boolean,
    onToggleOnlineStatus: () -> Unit,
    onNewGroupClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SmoothSearchPill(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Search messages, people…",
            inputTestTag = "home_search_input",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        val hiddenUserIds = remember(privatePrefs.hiddenUserIds) {
            privatePrefs.hiddenUserIds.toSet()
        }
        val statusPeople = remember(friendsList, hiddenUserIds) {
            friendsList.filter { !hiddenUserIds.contains(it.userId) }
        }

        AnimatedVisibility(
            visible = searchQuery.isBlank() && !showArchivedOnly,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                StatusStrip(
                    effectiveUserName = effectiveUserName,
                    currentUserPhotoUrl = currentUserPhotoUrl,
                    liveProfileAvatar = liveProfileAvatar,
                    isOnlineStatusEnabled = isOnlineStatusEnabled,
                    people = statusPeople,
                    onToggleMyPresence = onToggleOnlineStatus,
                    onPersonClick = onStartDirectChat
                )
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            }
        }

        when (roomsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = roomsState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            is UiState.Success -> {
                val archivedIds = remember(privatePrefs.archivedRoomIds) { privatePrefs.archivedRoomIds.toSet() }
                val mutedIds = remember(privatePrefs.mutedRoomIds) { privatePrefs.mutedRoomIds.toSet() }
                val pinnedIds = remember(privatePrefs.pinnedRoomIds) { privatePrefs.pinnedRoomIds.toSet() }
                val deletedIds = remember(privatePrefs.deletedRoomIds) { privatePrefs.deletedRoomIds.toSet() }
                val visibleRooms = remember(roomsState.data, deletedIds, hiddenUserIds, currentUserId) {
                    roomsState.data.filter { room ->
                        if (deletedIds.contains(room.id)) return@filter false
                        val dmPeer = room.peerUid(currentUserId)
                        if (dmPeer != null && hiddenUserIds.contains(dmPeer)) return@filter false
                        true
                    }
                }
                val archivedCount = remember(visibleRooms, archivedIds) {
                    visibleRooms.count { archivedIds.contains(it.id) }
                }

                AnimatedVisibility(
                    visible = archivedCount > 0 || showArchivedOnly,
                    enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SegmentedPillBar(
                        options = listOf(
                            false to "Active",
                            true to "Archived ($archivedCount)"
                        ),
                        selected = showArchivedOnly,
                        onSelect = onToggleArchivedFilter,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                val query = searchQuery.trim().lowercase()
                val filteredRooms = remember(visibleRooms, archivedIds, pinnedIds, showArchivedOnly, query, currentUserId, directoryById) {
                    visibleRooms
                        .filter { room ->
                            val isArchived = archivedIds.contains(room.id)
                            val tabMatch = if (showArchivedOnly) isArchived else !isArchived
                            val queryMatch = query.isEmpty() ||
                                room.resolvedTitle(currentUserId, directoryById).lowercase().contains(query) ||
                                (room.lastMessageText?.lowercase()?.contains(query) == true)
                            tabMatch && queryMatch
                        }
                        .let { list ->
                            if (showArchivedOnly) list
                            else list.sortedByDescending { pinnedIds.contains(it.id) }
                        }
                }

                if (filteredRooms.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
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
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = when {
                                showArchivedOnly -> "No archived chats"
                                query.isEmpty() -> "No conversations yet"
                                else -> "No matching chats"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (showArchivedOnly) {
                                "Long-press any chat in Active to archive or mute it."
                            } else {
                                "Message a contact or create a friends-only group."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (!showArchivedOnly && query.isEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onNewGroupClick,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("quick_new_group_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("New Group")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = filteredRooms,
                            key = { it.id },
                            contentType = { "chat_room_row" }
                        ) { room ->
                            BolioChatRow(
                                room = room,
                                currentUserId = currentUserId,
                                directoryById = directoryById,
                                muted = mutedIds.contains(room.id),
                                pinned = !showArchivedOnly && pinnedIds.contains(room.id),
                                selected = room.id == activeRoomId,
                                onClick = { onOpenRoom(room.id) },
                                onLongClick = { onLongPressRoom(room) },
                                modifier = Modifier.animateItem()
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 82.dp, end = 16.dp),
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusStrip(
    effectiveUserName: String,
    currentUserPhotoUrl: String?,
    liveProfileAvatar: String?,
    isOnlineStatusEnabled: Boolean,
    people: List<PublicUser>,
    onToggleMyPresence: () -> Unit,
    onPersonClick: (PublicUser) -> Unit
) {
    val presenceColor = if (isOnlineStatusEnabled) Color(0xFF10B981) else Color(0xFF9CA3AF)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "my_status") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .width(62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleMyPresence)
                    .padding(vertical = 2.dp)
                    .testTag("my_status_tile")
            ) {
                Box(modifier = Modifier.size(54.dp)) {
                    UserAvatar(
                        displayName = effectiveUserName,
                        photoUrl = currentUserPhotoUrl,
                        avatarBase64 = liveProfileAvatar,
                        size = 54.dp,
                        showOnlineDot = false
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(presenceColor)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
                Text(
                    text = if (isOnlineStatusEnabled) "Active" else "Away",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnlineStatusEnabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (isOnlineStatusEnabled) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(people, key = { "status_${it.userId}" }) { user ->
            val firstName = remember(user.displayName) {
                user.displayName.trim().split(Regex("\\s+")).firstOrNull()?.ifBlank { "User" } ?: "User"
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .width(62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPersonClick(user) }
                    .padding(vertical = 2.dp)
                    .testTag("status_user_${user.userId}")
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .then(
                            if (user.onlineNow()) {
                                Modifier
                                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(3.dp)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatar(
                        displayName = user.displayName,
                        photoUrl = user.photoUrl,
                        avatarBase64 = user.avatarBase64,
                        size = if (user.onlineNow()) 50.dp else 54.dp,
                        showOnlineDot = user.onlineNow()
                    )
                }
                Text(
                    text = firstName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (user.onlineNow()) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BolioChatRow(
    room: ChatRoom,
    currentUserId: String,
    directoryById: Map<String, PublicUser>,
    muted: Boolean,
    pinned: Boolean = false,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGroup = room.roomType == RoomType.GROUP.name
    val title = room.resolvedTitle(currentUserId, directoryById)
    val peerProfile = remember(room.memberUids, currentUserId, directoryById) {
        val peerUid = room.memberUids.firstOrNull { it != currentUserId }
        if (peerUid != null) directoryById[peerUid] else null
    }
    val unreadCount = room.unreadCountFor(currentUserId)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(interaction, pressedScale = 0.985f)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("room_item_${room.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            UserAvatar(
                displayName = title,
                photoUrl = if (!isGroup) peerProfile?.photoUrl else null,
                avatarBase64 = if (!isGroup) peerProfile?.avatarBase64 else null,
                size = 52.dp,
                isGroup = isGroup,
                showOnlineDot = !isGroup && peerProfile?.onlineNow() == true
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserNameWithBadges(
                        name = title,
                        rawBadges = if (!isGroup) peerProfile?.badges else null,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                        badgeSize = 15.dp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (pinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp)
                        )
                    }
                    if (muted) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Muted",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(15.dp)
                        )
                    }
                    Text(
                        text = formatRoomPreviewTime(room.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unreadCount > 0 && !muted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (unreadCount > 0 && !muted) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = room.lastMessageText?.ifBlank { null } ?: "Tap to start chatting",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                        color = if (unreadCount > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (unreadCount > 0L) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    if (muted) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.primary
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99" else unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (muted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
