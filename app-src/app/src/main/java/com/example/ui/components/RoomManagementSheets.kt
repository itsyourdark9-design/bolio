package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import com.example.ui.icons.Reply
import com.example.ui.icons.VolumeOff
import com.example.ui.icons.VolumeUp
import com.example.ui.icons.Archive
import com.example.ui.icons.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.PersonAdd
import com.example.ui.icons.PersonRemove
import com.example.ui.icons.PushPin
import com.example.ui.icons.Shield
import androidx.compose.material.icons.rounded.Star
import com.example.ui.icons.StarBorder
import com.example.ui.icons.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.StarredMessage
import com.example.util.MediaImageHelper

val QuickReactionEmojis = listOf("👍", "❤️", "😂", "😮", "🔥", "👏")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionSheet(
    message: ChatMessage,
    currentUserId: String,
    isGroupOwner: Boolean,
    isPinned: Boolean,
    isStarred: Boolean,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onForward: () -> Unit,
    onToggleStar: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isMine = message.senderId == currentUserId
    val canDelete = isMine || isGroupOwner
    val myReaction = message.reactions[currentUserId]

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickReactionEmojis.forEach { emoji ->
                    val selected = myReaction == emoji
                    Surface(
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable {
                                onReact(emoji)
                                onDismiss()
                            }
                            .testTag("react_emoji_$emoji")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            ListItem(
                headlineContent = { Text("Reply") },
                leadingContent = {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null)
                },
                modifier = Modifier
                    .clickable {
                        onReply()
                        onDismiss()
                    }
                    .testTag("action_reply_message")
            )

            if (message.pollQuestion.isNullOrBlank()) {
                ListItem(
                    headlineContent = { Text("Forward") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer { scaleX = -1f }
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            onForward()
                            onDismiss()
                        }
                        .testTag("action_forward_message")
                )
            }

            ListItem(
                headlineContent = { Text(if (isStarred) "Remove star" else "Star message") },
                leadingContent = {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        tint = if (isStarred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                modifier = Modifier
                    .clickable {
                        onToggleStar()
                        onDismiss()
                    }
                    .testTag("action_star_message")
            )

            ListItem(
                headlineContent = { Text(if (isPinned) "Unpin message" else "Pin to top") },
                leadingContent = {
                    Icon(Icons.Rounded.PushPin, contentDescription = null)
                },
                modifier = Modifier
                    .clickable {
                        onTogglePin()
                        onDismiss()
                    }
                    .testTag("action_pin_message")
            )

            if (message.text.isNotBlank()) {
                ListItem(
                    headlineContent = { Text("Copy text") },
                    leadingContent = {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                    },
                    modifier = Modifier
                        .clickable {
                            onCopy()
                            onDismiss()
                        }
                        .testTag("action_copy_message")
                )
            }

            if (isMine && message.text.isNotBlank() && message.pollQuestion.isNullOrBlank()) {
                ListItem(
                    headlineContent = { Text("Edit message") },
                    leadingContent = {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                    },
                    modifier = Modifier
                        .clickable {
                            onEdit()
                            onDismiss()
                        }
                        .testTag("action_edit_message")
                )
            }

            if (canDelete) {
                ListItem(
                    headlineContent = {
                        Text(
                            text = if (!isMine && isGroupOwner) "Delete message (Owner)" else "Delete message",
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            onDelete()
                            onDismiss()
                        }
                        .testTag("action_delete_message")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoSheet(
    room: ChatRoom,
    directoryById: Map<String, PublicUser>,
    friendsNotInRoom: List<PublicUser>,
    sharedPhotoMessages: List<ChatMessage>,
    currentUserId: String,
    isBusy: Boolean,
    onOpenPhoto: (String) -> Unit,
    onRenameGroup: (String) -> Unit,
    onAddFriendToGroup: (PublicUser) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDeleteGroup: () -> Unit,
    onDismiss: () -> Unit
) {
    val isGroup = room.roomType == RoomType.GROUP.name
    val isOwner = room.createdBy == currentUserId
    var renameDraft by remember(room.title) { mutableStateOf(room.title) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Group Room?") },
            text = {
                Text("This permanently deletes \"${room.title}\" for all members.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGroup()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_delete_group_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    displayName = room.resolvedTitle(currentUserId, directoryById),
                    size = 52.dp,
                    isGroup = isGroup
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.resolvedTitle(currentUserId, directoryById),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGroup) "${room.memberUids.size} members • Friends-only group" else "Direct chat",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isGroup && isOwner) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { if (it.length <= 60) renameDraft = it },
                        label = { Text("Group name") },
                        singleLine = true,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rename_group_input")
                    )
                    Button(
                        onClick = { onRenameGroup(renameDraft) },
                        enabled = !isBusy && renameDraft.trim().isNotEmpty() && renameDraft.trim() != room.title,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("rename_group_button")
                    ) {
                        Text("Save")
                    }
                }
            }

            if (isGroup) {
                HorizontalDivider()
                Text(
                    text = "Invite Friends",
                    style = MaterialTheme.typography.titleMedium
                )
                if (friendsNotInRoom.isEmpty()) {
                    Text(
                        text = "All of your friends are already in this group, or add new friends from the Friends tab first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        friendsNotInRoom.forEach { friend ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    UserAvatar(
                                        displayName = friend.displayName,
                                        photoUrl = friend.photoUrl,
                                        avatarBase64 = friend.avatarBase64,
                                        size = 38.dp,
                                        showOnlineDot = friend.onlineNow()
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = friend.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = friend.statusMessage?.ifBlank { null } ?: "Friend",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onAddFriendToGroup(friend) },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("invite_friend_${friend.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sharedPhotoMessages.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Shared Media (${sharedPhotoMessages.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sharedPhotoMessages, key = { it.id }) { msg ->
                        val bmp = remember(msg.imageBase64) {
                            MediaImageHelper.decodeBase64ToImageBitmap(msg.imageBase64)
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Shared photo by ${msg.senderName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { msg.imageBase64?.let(onOpenPhoto) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Members (${room.memberUids.size})",
                style = MaterialTheme.typography.titleMedium
            )

            val sortedMemberUids = remember(room.memberUids, room.createdBy, directoryById) {
                room.memberUids.distinct().sortedWith(
                    compareByDescending<String> { it == room.createdBy }
                        .thenByDescending { it == currentUserId }
                        .thenBy { uid ->
                            (directoryById[uid]?.displayName ?: room.memberNames[uid] ?: "Member").lowercase()
                        }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedMemberUids.forEach { memberUid ->
                    val publicProfile = directoryById[memberUid]
                    val memberName = publicProfile?.displayName?.takeIf { it.isNotBlank() }
                        ?: room.memberNames[memberUid]?.takeIf { it.isNotBlank() }
                        ?: "Bolio Member"
                    val memberIsOwner = memberUid == room.createdBy
                    val memberIsMe = memberUid == currentUserId

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(
                                displayName = memberName,
                                photoUrl = publicProfile?.photoUrl,
                                avatarBase64 = publicProfile?.avatarBase64,
                                size = 40.dp,
                                showOnlineDot = publicProfile?.onlineNow() == true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (memberIsMe) "$memberName (You)" else memberName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isGroup && memberIsOwner) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Shield,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Owner",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = if (publicProfile?.onlineNow() == true) {
                                        "Active now"
                                    } else {
                                        publicProfile?.statusMessage?.ifBlank { null } ?: "Bolio member"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isGroup && isOwner && !memberIsOwner) {
                                IconButton(
                                    onClick = { onRemoveMember(memberUid) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("remove_member_$memberUid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonRemove,
                                        contentDescription = "Remove $memberName",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isGroup) {
                HorizontalDivider()
                if (!isOwner) {
                    OutlinedButton(
                        onClick = {
                            onLeaveGroup()
                            onDismiss()
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("leave_group_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Leave Group")
                    }
                } else {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_group_button")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Group")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarredMessagesSheet(
    starredMessages: List<StarredMessage>,
    onOpenRoom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Starred Messages",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (starredMessages.isEmpty()) {
                Text(
                    text = "Long-press any message in a chat and tap \"Star message\" to bookmark it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                starredMessages.forEach { star ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onOpenRoom(star.roomId)
                                onDismiss()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${star.senderName} • ${star.roomTitle}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatMessageTime(star.starredAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = star.text,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomOptionsSheet(
    roomTitle: String,
    archived: Boolean,
    muted: Boolean,
    pinned: Boolean = false,
    canHideUser: Boolean = false,
    onTogglePin: () -> Unit = {},
    onToggleArchive: () -> Unit,
    onToggleMute: () -> Unit,
    onHideUser: () -> Unit = {},
    onDeleteChat: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete chat?") },
            text = { Text("Remove \"$roomTitle\" from your chat list? You can message them again anytime.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteChat()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_chat_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = roomTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider()
            if (!archived) {
                ListItem(
                    headlineContent = { Text(if (pinned) "Unpin chat" else "Pin to top") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            onTogglePin()
                            onDismiss()
                        }
                        .testTag("room_option_pin")
                )
            }
            ListItem(
                headlineContent = { Text(if (muted) "Unmute notifications" else "Mute notifications") },
                leadingContent = {
                    Icon(
                        imageVector = if (muted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .clickable {
                        onToggleMute()
                        onDismiss()
                    }
                    .testTag("room_option_mute")
            )
            ListItem(
                headlineContent = { Text(if (archived) "Unarchive chat" else "Archive chat") },
                leadingContent = {
                    Icon(
                        imageVector = if (archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .clickable {
                        onToggleArchive()
                        onDismiss()
                    }
                    .testTag("room_option_archive")
            )
            if (canHideUser) {
                ListItem(
                    headlineContent = { Text("Hide user") },
                    supportingContent = { Text("Hide from Home, Friends & Status") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.PersonRemove,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            onHideUser()
                            onDismiss()
                        }
                        .testTag("room_option_hide_user")
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            ListItem(
                headlineContent = {
                    Text(
                        text = "Delete chat",
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                modifier = Modifier
                    .clickable { showDeleteConfirm = true }
                    .testTag("room_option_delete_chat")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardMessageSheet(
    currentRoomId: String,
    currentUserId: String,
    rooms: List<ChatRoom>,
    friends: List<PublicUser>,
    directoryById: Map<String, PublicUser>,
    onForwardToRoom: (ChatRoom) -> Unit,
    onForwardToFriend: (PublicUser) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val normalized = query.trim().lowercase()

    val targetRooms = remember(rooms, currentRoomId, normalized, currentUserId, directoryById) {
        rooms
            .filter { it.id != currentRoomId }
            .filter { room ->
                normalized.isEmpty() ||
                    room.resolvedTitle(currentUserId, directoryById).lowercase().contains(normalized)
            }
    }

    val dmPeerIds = remember(rooms, currentUserId) {
        rooms
            .filter { it.roomType == RoomType.DIRECT.name }
            .mapNotNull { room -> room.memberUids.firstOrNull { it != currentUserId } }
            .toSet()
    }

    val extraFriends = remember(friends, dmPeerIds, normalized) {
        friends
            .filter { !dmPeerIds.contains(it.userId) }
            .filter { normalized.isEmpty() || it.displayName.lowercase().contains(normalized) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Forward to…",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            SmoothSearchPill(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search chats or friends…",
                inputTestTag = "forward_search_input"
            )

            if (targetRooms.isEmpty() && extraFriends.isEmpty()) {
                Text(
                    text = "No other chats or friends found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(targetRooms, key = { "fwd_room_${it.id}" }) { room ->
                        val isGroup = room.roomType == RoomType.GROUP.name
                        val title = room.resolvedTitle(currentUserId, directoryById)
                        val peer = if (!isGroup) {
                            room.memberUids.firstOrNull { it != currentUserId }?.let { directoryById[it] }
                        } else null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onForwardToRoom(room)
                                    onDismiss()
                                }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("forward_room_${room.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatar(
                                displayName = title,
                                photoUrl = peer?.photoUrl,
                                avatarBase64 = peer?.avatarBase64,
                                size = 44.dp,
                                isGroup = isGroup,
                                showOnlineDot = !isGroup && peer?.onlineNow() == true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isGroup) "${room.memberUids.size} members" else "Direct chat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = "Forward to $title",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { scaleX = -1f }
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    }

                    items(extraFriends, key = { "fwd_friend_${it.userId}" }) { friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onForwardToFriend(friend)
                                    onDismiss()
                                }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("forward_friend_${friend.userId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatar(
                                displayName = friend.displayName,
                                photoUrl = friend.photoUrl,
                                avatarBase64 = friend.avatarBase64,
                                size = 44.dp,
                                showOnlineDot = friend.onlineNow()
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Start new chat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = "Forward to ${friend.displayName}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { scaleX = -1f }
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}
