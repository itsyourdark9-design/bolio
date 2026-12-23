package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.CallMade
import com.example.ui.icons.CallMissed
import com.example.ui.icons.CallReceived
import androidx.compose.material.icons.rounded.Call
import com.example.ui.icons.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.PublicUser
import com.example.data.model.UiState
import com.example.ui.components.SmoothSearchPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserNameWithBadges
import com.example.util.NotificationHelper
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class CallFilterTab { ALL, MISSED }

private data class CallHistoryGroup(
    val id: String,
    val calls: List<CallSession>,
    val latest: CallSession,
    val peerUid: String,
    val peerName: String,
    val peerPhotoUrl: String?,
    val peerAvatarBase64: String?,
    val peerBadges: List<String> = emptyList(),
    val isOnline: Boolean,
    val isOutgoing: Boolean,
    val isMissed: Boolean,
    val isVideo: Boolean
)

@Composable
fun CallsTabPane(
    currentUserId: String,
    searchQuery: String,
    isSearchOpen: Boolean,
    callHistoryState: UiState<List<CallSession>>,
    directoryById: Map<String, PublicUser>,
    onSearchQueryChange: (String) -> Unit,
    onCallUser: (PublicUser, CallType) -> Unit,
    onDeleteCalls: (List<String>) -> Unit,
    onOpenStartCallPicker: () -> Unit
) {
    val context = LocalContext.current
    var filterTab by rememberSaveable { mutableStateOf(CallFilterTab.ALL) }
    var deleteTarget by remember { mutableStateOf<CallHistoryGroup?>(null) }

    if (deleteTarget != null) {
        val group = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(if (group.calls.size > 1) "Delete ${group.calls.size} calls?" else "Delete call log?") },
            text = {
                Text(
                    if (group.calls.size > 1) {
                        "Remove these ${group.calls.size} calls with ${group.peerName} from your call history?"
                    } else {
                        "Remove this call with ${group.peerName} from your call history?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCalls(group.calls.map { it.id })
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_call_group_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // All | Missed underline tab row matching showcase
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                    CallUnderlineTab(
                        label = "All",
                        selected = filterTab == CallFilterTab.ALL,
                        onClick = { filterTab = CallFilterTab.ALL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calls_tab_all")
                    )
                    CallUnderlineTab(
                        label = "Missed",
                        selected = filterTab == CallFilterTab.MISSED,
                        onClick = { filterTab = CallFilterTab.MISSED },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calls_tab_missed")
                    )
                }
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
            }
        }

        AnimatedVisibility(
            visible = isSearchOpen,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            SmoothSearchPill(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search calls…",
                inputTestTag = "calls_search_input",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }

        when (callHistoryState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = callHistoryState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            is UiState.Success -> {
                val query = searchQuery.trim().lowercase()
                val groupedCalls = remember(callHistoryState.data, filterTab, query, currentUserId, directoryById) {
                    val filtered = callHistoryState.data.filter { call ->
                        val isMissed = call.status == CallStatus.MISSED.name ||
                            (call.calleeId == currentUserId && call.status == CallStatus.DECLINED.name)
                        val tabOk = filterTab == CallFilterTab.ALL || isMissed
                        val peerUid = if (call.callerId == currentUserId) call.calleeId else call.callerId
                        val peerName = directoryById[peerUid]?.displayName
                            ?: if (call.callerId == currentUserId) call.calleeName else call.callerName
                        val queryOk = query.isEmpty() || peerName.lowercase().contains(query)
                        tabOk && queryOk
                    }

                    val groups = mutableListOf<CallHistoryGroup>()
                    filtered.forEach { call ->
                        val isOutgoing = call.callerId == currentUserId
                        val peerUid = if (isOutgoing) call.calleeId else call.callerId
                        val peerFromDir = directoryById[peerUid]
                        val peerName = peerFromDir?.displayName
                            ?: (if (isOutgoing) call.calleeName else call.callerName).ifBlank { "Bolio User" }
                        val peerPhoto = peerFromDir?.photoUrl
                            ?: if (isOutgoing) call.calleePhotoUrl else call.callerPhotoUrl
                        val isMissed = call.status == CallStatus.MISSED.name ||
                            call.status == CallStatus.DECLINED.name
                        val lastGroup = groups.lastOrNull()
                        if (lastGroup != null && lastGroup.peerUid == peerUid) {
                            groups[groups.lastIndex] = lastGroup.copy(calls = lastGroup.calls + call)
                        } else {
                            groups.add(
                                CallHistoryGroup(
                                    id = call.id,
                                    calls = listOf(call),
                                    latest = call,
                                    peerUid = peerUid,
                                    peerName = peerName,
                                    peerPhotoUrl = peerPhoto,
                                    peerAvatarBase64 = peerFromDir?.avatarBase64,
                                    peerBadges = peerFromDir?.badges ?: emptyList(),
                                    isOnline = peerFromDir?.onlineNow() == true,
                                    isOutgoing = isOutgoing,
                                    isMissed = isMissed,
                                    isVideo = call.isVideo()
                                )
                            )
                        }
                    }
                    groups
                }

                if (groupedCalls.isEmpty()) {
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
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (filterTab == CallFilterTab.MISSED) "No missed calls" else "No recent calls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Start a crisp voice or video call with any friend on Bolio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onOpenStartCallPicker,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("calls_empty_start_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start a Call")
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = groupedCalls,
                            key = { it.id },
                            contentType = { "call_history_row" }
                        ) { group ->
                            val callType = if (group.isVideo) CallType.VIDEO else CallType.AUDIO
                            val callbackUser = directoryById[group.peerUid] ?: PublicUser(
                                userId = group.peerUid,
                                displayName = group.peerName,
                                photoUrl = group.peerPhotoUrl
                            )
                            val displayTitle = if (group.calls.size > 1) {
                                "${group.peerName} (${group.calls.size})"
                            } else {
                                group.peerName
                            }

                            val durationText = remember(group.latest.id, group.latest.status, group.latest.updatedAt) {
                                resolveCallDurationLabel(context, group.latest)
                            }
                            CallHistoryRow(
                                peerName = displayTitle,
                                peerBadges = group.peerBadges,
                                callActionLabel = "Call ${group.peerName}",
                                peerPhotoUrl = group.peerPhotoUrl,
                                peerAvatarBase64 = group.peerAvatarBase64,
                                isOnline = group.isOnline,
                                isOutgoing = group.isOutgoing,
                                isMissed = group.isMissed,
                                isVideo = group.isVideo,
                                timestampText = formatCallTimestamp(group.latest.updatedAt ?: group.latest.createdAt),
                                durationText = durationText,
                                onCallback = { onCallUser(callbackUser, callType) },
                                onLongPress = { deleteTarget = group },
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("call_group_${group.id}")
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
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
private fun CallUnderlineTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(2.5.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallHistoryRow(
    peerName: String,
    peerBadges: List<String> = emptyList(),
    callActionLabel: String,
    peerPhotoUrl: String?,
    peerAvatarBase64: String?,
    isOnline: Boolean,
    isOutgoing: Boolean,
    isMissed: Boolean,
    isVideo: Boolean,
    timestampText: String,
    durationText: String? = null,
    onCallback: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val directionIcon = when {
        isMissed -> Icons.AutoMirrored.Rounded.CallMissed
        isOutgoing -> Icons.AutoMirrored.Rounded.CallMade
        else -> Icons.AutoMirrored.Rounded.CallReceived
    }
    val directionColor = when {
        isMissed -> MaterialTheme.colorScheme.error
        isOutgoing -> Color(0xFF10B981)
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onCallback,
                onLongClick = onLongPress
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        UserAvatar(
            displayName = peerName,
            photoUrl = peerPhotoUrl,
            avatarBase64 = peerAvatarBase64,
            size = 48.dp,
            showOnlineDot = isOnline
        )
        Column(modifier = Modifier.weight(1f)) {
            UserNameWithBadges(
                name = peerName,
                rawBadges = peerBadges,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isMissed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                badgeSize = 15.dp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = directionIcon,
                    contentDescription = null,
                    tint = directionColor,
                    modifier = Modifier.size(15.dp)
                )
                val subtitle = buildString {
                    append(if (isVideo) "Video" else "Voice")
                    append(" • ")
                    append(timestampText)
                    if (!durationText.isNullOrBlank()) {
                        append(" • ")
                        append(durationText)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onCallback) {
            Icon(
                imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                contentDescription = callActionLabel,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartCallPickerSheet(
    friends: List<PublicUser>,
    onCallFriend: (PublicUser, CallType) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Start a Call",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (friends.isEmpty()) {
                Text(
                    text = "Add friends from the Contacts tab to start voice or video calls.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(friends, key = { it.userId }) { friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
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
                            Text(
                                text = friend.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onCallFriend(friend, CallType.AUDIO)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Voice call ${friend.displayName}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onCallFriend(friend, CallType.VIDEO)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video call ${friend.displayName}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatCallTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val date = timestamp.toDate()
    val callCal = Calendar.getInstance().apply { time = date }
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    val dateFmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    return when {
        callCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            callCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) ->
            "Today, ${timeFmt.format(date)}"
        callCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
            callCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR) ->
            "Yesterday, ${timeFmt.format(date)}"
        else -> dateFmt.format(date)
    }
}

private fun resolveCallDurationLabel(context: android.content.Context, call: CallSession): String? {
    val savedSeconds = NotificationHelper.getCallDuration(context, call.id).toLong()
    val durationSeconds: Long = when {
        savedSeconds > 0L -> savedSeconds
        call.status == CallStatus.ENDED.name && !call.answerSdp.isNullOrBlank() -> {
            val startMs = call.createdAt?.toDate()?.time ?: return null
            val endMs = call.updatedAt?.toDate()?.time ?: return null
            val diffSec = (endMs - startMs) / 1000L
            if (diffSec in 1L..14_400L) diffSec else 0L
        }
        else -> 0L
    }
    if (durationSeconds <= 0L) return null
    return formatCallDuration(durationSeconds)
}

private fun formatCallDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes.toString().padStart(2, '0')}m"
        minutes > 0L -> "${minutes}m ${seconds.toString().padStart(2, '0')}s"
        else -> "${seconds}s"
    }
}
