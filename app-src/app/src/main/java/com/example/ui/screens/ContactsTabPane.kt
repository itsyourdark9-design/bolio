package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.GroupAdd
import com.example.ui.icons.PersonAdd
import com.example.ui.icons.PersonRemove
import com.example.ui.icons.Schedule
import com.example.ui.icons.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CallType
import com.example.data.model.FriendRequest
import com.example.data.model.PublicUser
import com.example.data.model.UiState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.example.ui.components.SmoothSearchPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserNameWithBadges
import com.example.ui.components.formatLastSeen
import com.example.ui.components.springPressScale

@Composable
fun ContactsTabPane(
    currentUserId: String,
    effectiveUserName: String,
    currentUserPhotoUrl: String?,
    liveProfileAvatar: String?,
    searchQuery: String,
    directoryState: UiState<List<PublicUser>>,
    friendUids: Set<String>,
    friendsList: List<PublicUser>,
    incomingFriendRequests: List<FriendRequest>,
    outgoingFriendRequests: List<FriendRequest>,
    hiddenUserIds: Set<String> = emptySet(),
    isActionBusy: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onNewGroupClick: () -> Unit,
    onStartDirectChat: (PublicUser) -> Unit,
    onSendFriendRequest: (PublicUser) -> Unit,
    onAcceptFriendRequest: (FriendRequest) -> Unit,
    onDeclineFriendRequest: (FriendRequest) -> Unit,
    onCancelFriendRequest: (FriendRequest) -> Unit,
    onStartFriendCall: (PublicUser, CallType) -> Unit,
    onRequestUnfriend: (PublicUser) -> Unit,
    onRequestHideUser: (PublicUser) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SmoothSearchPill(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Search name or @handle…",
            inputTestTag = "home_search_input",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        when (directoryState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = directoryState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            is UiState.Success -> {
                val query = searchQuery.trim().lowercase()
                val handleQuery = query.removePrefix("@")
                val outgoingByTarget = remember(outgoingFriendRequests) {
                    outgoingFriendRequests.associateBy { it.toUid }
                }
                val incomingBySender = remember(incomingFriendRequests) {
                    incomingFriendRequests.associateBy { it.fromUid }
                }

                val filteredFriends = remember(friendsList, hiddenUserIds, query, handleQuery) {
                    friendsList.filter { user ->
                        !hiddenUserIds.contains(user.userId) && (
                            query.isEmpty() ||
                                user.displayName.lowercase().contains(query) ||
                                (handleQuery.isNotEmpty() && user.handle?.lowercase()?.contains(handleQuery) == true) ||
                                (user.statusMessage?.lowercase()?.contains(query) == true)
                            )
                    }
                }

                val groupedFriends = remember(filteredFriends) {
                    filteredFriends.groupBy { user ->
                        val ch = user.displayName.trim().firstOrNull()?.uppercaseChar()
                        if (ch != null && ch.isLetter()) ch.toString() else "#"
                    }.toSortedMap()
                }

                val searchNonFriends = remember(directoryState.data, friendUids, hiddenUserIds, query, handleQuery, currentUserId) {
                    if (query.isEmpty()) {
                        emptyList()
                    } else {
                        directoryState.data
                            .filter { user ->
                                user.userId != currentUserId &&
                                    !hiddenUserIds.contains(user.userId) &&
                                    !friendUids.contains(user.userId) && (
                                    user.displayName.lowercase().contains(query) ||
                                        (handleQuery.isNotEmpty() && user.handle?.lowercase()?.contains(handleQuery) == true) ||
                                        (user.statusMessage?.lowercase()?.contains(query) == true)
                                    )
                            }
                            .sortedBy { it.displayName.lowercase() }
                    }
                }

                val badgesByUid = remember(directoryState.data) {
                    directoryState.data.associate { it.userId to it.badges }
                }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 112.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (query.isEmpty()) {
                        item(key = "quick_actions") {
                            Column {
                                ContactQuickActionRow(
                                    icon = Icons.Rounded.GroupAdd,
                                    label = "New Group",
                                    onClick = onNewGroupClick,
                                    testTag = "contacts_new_group_row"
                                )
                                HorizontalDivider(
                                    thickness = 0.7.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    if (incomingFriendRequests.isNotEmpty()) {
                        item(key = "header_requests") {
                            ContactsSectionHeader("Friend Requests (${incomingFriendRequests.size})")
                        }
                        items(
                            items = incomingFriendRequests,
                            key = { "req_${it.id}" },
                            contentType = { "friend_request" }
                        ) { req ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                IncomingFriendRequestCard(
                                    request = req,
                                    badges = badgesByUid[req.fromUid],
                                    isBusy = isActionBusy,
                                    onAccept = { onAcceptFriendRequest(req) },
                                    onDecline = { onDeclineFriendRequest(req) }
                                )
                            }
                        }
                    }

                    if (filteredFriends.isEmpty() && query.isEmpty()) {
                        item(key = "empty_friends_card") {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                ContactsSectionHeader("Friends (0)")
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Search for a user's name above to send a friend request. Friends appear here and in your status bar.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    } else if (filteredFriends.isNotEmpty()) {
                        groupedFriends.forEach { (letter, groupMembers) ->
                            item(key = "letter_$letter") {
                                ContactsSectionHeader(letter)
                            }
                            items(
                                items = groupMembers,
                                key = { "friend_${it.userId}" },
                                contentType = { "friend_row" }
                            ) { friend ->
                                FriendListItem(
                                    user = friend,
                                    onChat = { onStartDirectChat(friend) },
                                    onAudioCall = { onStartFriendCall(friend, CallType.AUDIO) },
                                    onVideoCall = { onStartFriendCall(friend, CallType.VIDEO) },
                                    onUnfriend = { onRequestUnfriend(friend) },
                                    onHideUser = { onRequestHideUser(friend) },
                                    modifier = Modifier.animateItem()
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }

                    if (query.isNotEmpty()) {
                        item(key = "header_search_users") {
                            ContactsSectionHeader("Add Friends")
                        }

                        if (searchNonFriends.isEmpty()) {
                            item(key = "empty_search_users") {
                                Text(
                                    text = if (filteredFriends.isEmpty()) {
                                        "No users found matching \"$searchQuery\"."
                                    } else {
                                        "No new users matching \"$searchQuery\"."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else {
                            items(searchNonFriends, key = { "search_user_${it.userId}" }) { user ->
                                val outgoingReq = outgoingByTarget[user.userId]
                                val incomingReq = incomingBySender[user.userId]
                                SearchUserToAddItem(
                                    user = user,
                                    outgoingRequest = outgoingReq,
                                    incomingRequest = incomingReq,
                                    isBusy = isActionBusy,
                                    onAddFriend = { onSendFriendRequest(user) },
                                    onAcceptRequest = { incomingReq?.let(onAcceptFriendRequest) },
                                    onCancelRequest = { outgoingReq?.let(onCancelFriendRequest) },
                                    modifier = Modifier.animateItem()
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

@Composable
private fun ContactQuickActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun IncomingFriendRequestCard(
    request: FriendRequest,
    badges: List<String>? = null,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_request_card_${request.fromUid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    displayName = request.fromName,
                    photoUrl = request.fromPhotoUrl,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    UserNameWithBadges(
                        name = request.fromName,
                        rawBadges = badges,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        badgeSize = 15.dp
                    )
                    Text(
                        text = "Wants to be friends on Bolio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onAccept,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accept_friend_request_${request.fromUid}")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Accept")
                }
                OutlinedButton(
                    onClick = onDecline,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("decline_friend_request_${request.fromUid}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Decline")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FriendListItem(
    user: PublicUser,
    onChat: () -> Unit,
    onAudioCall: () -> Unit,
    onVideoCall: () -> Unit,
    onUnfriend: () -> Unit,
    onHideUser: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(interaction, pressedScale = 0.985f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onChat,
                onLongClick = onHideUser
            )
            .testTag("friend_item_${user.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                displayName = user.displayName,
                photoUrl = user.photoUrl,
                avatarBase64 = user.avatarBase64,
                size = 46.dp,
                showOnlineDot = user.onlineNow()
            )
            Column(modifier = Modifier.weight(1f)) {
                UserNameWithBadges(
                    name = user.displayName,
                    rawBadges = user.badges,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    badgeSize = 15.dp
                )
                val presence = if (user.onlineNow()) "Online" else formatLastSeen(user)
                Text(
                    text = if (!user.handle.isNullOrBlank()) "@${user.handle} • $presence" else presence,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (user.onlineNow()) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onAudioCall,
                modifier = Modifier.testTag("friend_audio_call_${user.userId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Voice call ${user.displayName}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onVideoCall,
                modifier = Modifier.testTag("friend_video_call_${user.userId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Video call ${user.displayName}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onUnfriend,
                modifier = Modifier.testTag("friend_remove_${user.userId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = "Remove friend ${user.displayName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SearchUserToAddItem(
    user: PublicUser,
    outgoingRequest: FriendRequest?,
    incomingRequest: FriendRequest?,
    isBusy: Boolean,
    onAddFriend: () -> Unit,
    onAcceptRequest: () -> Unit,
    onCancelRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .testTag("person_item_${user.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                displayName = user.displayName,
                photoUrl = user.photoUrl,
                avatarBase64 = user.avatarBase64,
                size = 46.dp,
                showOnlineDot = user.onlineNow()
            )
            Column(modifier = Modifier.weight(1f)) {
                UserNameWithBadges(
                    name = user.displayName,
                    rawBadges = user.badges,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    badgeSize = 15.dp
                )
                val subtitle = buildString {
                    if (!user.handle.isNullOrBlank()) {
                        append("@${user.handle}")
                        append(" • ")
                    }
                    append(
                        user.statusMessage?.ifBlank { null }
                            ?: if (user.onlineNow()) "Online" else formatLastSeen(user)
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (user.onlineNow()) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                incomingRequest != null -> {
                    FilledTonalButton(
                        onClick = onAcceptRequest,
                        enabled = !isBusy,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Accept")
                    }
                }
                outgoingRequest != null -> {
                    OutlinedButton(
                        onClick = onCancelRequest,
                        enabled = !isBusy,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cancel_friend_request_${user.userId}")
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pending")
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = onAddFriend,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("add_friend_button_${user.userId}")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add")
                    }
                }
            }
        }
    }
}
