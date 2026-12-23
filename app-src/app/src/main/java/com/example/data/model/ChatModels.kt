package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoomType {
    DIRECT,
    GROUP
}

enum class CallType {
    AUDIO,
    VIDEO
}

enum class CallStatus {
    RINGING,
    ACTIVE,
    ENDED,
    DECLINED,
    MISSED
}

@Keep
@IgnoreExtraProperties
data class UserPrivatePrefs(
    val archivedRoomIds: List<String> = emptyList(),
    val mutedRoomIds: List<String> = emptyList(),
    val pinnedRoomIds: List<String> = emptyList(),
    val deletedRoomIds: List<String> = emptyList(),
    val hiddenUserIds: List<String> = emptyList(),
    val handle: String? = null,
    val dateOfBirth: String? = null,
    val profileCompleted: Boolean = false
)

data class UserSyncResult(
    val displayName: String,
    val needsProfileSetup: Boolean
)

@Keep
@IgnoreExtraProperties
data class StarredMessage(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val roomId: String = "",
    val roomTitle: String = "",
    val senderName: String = "",
    val text: String = "",
    val hasPhoto: Boolean = false,
    val hasVoice: Boolean = false,
    @ServerTimestamp val starredAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val avatarBase64: String? = null,
    val statusMessage: String? = null,
    val handle: String? = null,
    val badges: List<String> = emptyList(),
    val onlineStatus: String? = null,
    val lastSeenAt: Timestamp? = null,
    val searchable: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun onlineNow(): Boolean {
        if (onlineStatus != "ONLINE") return false
        val lastMs = lastSeenAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: return false
        return (System.currentTimeMillis() - lastMs) <= 4 * 60_000L
    }
}

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromPhotoUrl: String? = null,
    val toUid: String = "",
    val toName: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val userIds: List<String> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val roomType: String = RoomType.GROUP.name,
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val inviteCode: String = "",
    val lastInvitedUid: String? = null,
    val lastInvitedBy: String? = null,
    val lastMessageText: String? = null,
    val lastMessageSender: String? = null,
    val lastMessageSenderId: String? = null,
    val messageCount: Long = 0L,
    val readCounts: Map<String, Long> = emptyMap(),
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val pinnedMessageSender: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun peerUid(currentUserId: String): String? {
        if (roomType != RoomType.DIRECT.name) return null
        return memberUids.firstOrNull { it != currentUserId }
    }

    fun resolvedTitle(currentUserId: String, directoryById: Map<String, PublicUser> = emptyMap()): String {
        if (roomType == RoomType.DIRECT.name) {
            val peer = peerUid(currentUserId)
            if (peer != null) {
                val directoryName = directoryById[peer]?.displayName?.takeIf { it.isNotBlank() }
                if (directoryName != null) return directoryName
                val storedName = memberNames[peer]?.takeIf { it.isNotBlank() }
                if (storedName != null) return storedName
            }
        }
        return title.ifBlank { "Chat Room" }
    }

    fun unreadCountFor(userId: String): Long {
        if (lastMessageSenderId == userId) return 0L
        val seen = readCounts[userId] ?: 0L
        return (messageCount - seen).coerceAtLeast(0L)
    }

    fun seenByNames(currentUserId: String, directoryById: Map<String, PublicUser>): List<String> {
        if (messageCount <= 0L) return emptyList()
        return memberUids
            .filter { uid -> uid != currentUserId && (readCounts[uid] ?: 0L) >= messageCount }
            .map { uid ->
                directoryById[uid]?.displayName?.takeIf { it.isNotBlank() }
                    ?: memberNames[uid]?.takeIf { it.isNotBlank() }
                    ?: "Member"
            }
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val imageBase64: String? = null,
    val audioBase64: String? = null,
    val audioDurationMs: Long = 0L,
    val fileBase64: String? = null,
    val fileName: String? = null,
    val fileMimeType: String? = null,
    val fileSizeBytes: Long = 0L,
    val videoBase64: String? = null,
    val videoMimeType: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Int> = emptyMap(),
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToText: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val edited: Boolean = false,
    @ServerTimestamp val editedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TypingStatus(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    @ServerTimestamp val typingAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerPhotoUrl: String? = null,
    val calleeId: String = "",
    val calleeName: String = "",
    val calleePhotoUrl: String? = null,
    val callType: String = CallType.AUDIO.name,
    val status: String = CallStatus.RINGING.name,
    val offerSdp: String? = null,
    val answerSdp: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isVideo(): Boolean = callType == CallType.VIDEO.name
}

@Keep
@IgnoreExtraProperties
data class IceCandidateData(
    @DocumentId val id: String = "",
    val sdp: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppUpdateInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val downloadUrl: String = "",
    val releaseNotes: String = "",
    val mandatory: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
