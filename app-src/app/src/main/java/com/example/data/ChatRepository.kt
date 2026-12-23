package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.AppUpdateInfo
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.IceCandidateData
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.StarredMessage
import com.example.data.model.TypingStatus
import com.example.data.model.UserPrivatePrefs
import com.example.data.model.UserSyncResult
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChatRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val usersRef = db.collection("users")
    private val publicUsersRef = db.collection("users_public")
    private val handlesRef = db.collection("handles")
    private val friendRequestsRef = db.collection("friend_requests")
    private val friendshipsRef = db.collection("friendships")
    private val roomsRef = db.collection("chat_rooms")
    private val callsRef = db.collection("calls")
    private val appConfigRef = db.collection("app_config")

    suspend fun syncSignedInUser(user: FirebaseUser, showOnline: Boolean = true): Result<UserSyncResult> {
        return try {
            val uid = user.uid
            val fallbackName = resolveDisplayName(user)
            val email = user.email?.trim()?.take(150)?.ifBlank { null }
            val photoUrl = user.photoUrl?.toString()?.trim()?.take(500)?.ifBlank { null }
            val onlineStr = if (showOnline) "ONLINE" else "OFFLINE"

            val resolvedName: String
            val needsProfileSetup: Boolean

            val privateDoc = usersRef.document(uid).get().await()
            if (!privateDoc.exists()) {
                val createPrivate = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", fallbackName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("archivedRoomIds", emptyList<String>())
                    put("mutedRoomIds", emptyList<String>())
                    put("profileCompleted", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                usersRef.document(uid).set(createPrivate).await()
                resolvedName = fallbackName
                needsProfileSetup = true
            } else {
                val existingName = privateDoc.getString("displayName")?.takeIf { it.isNotBlank() } ?: fallbackName
                val existingDob = privateDoc.getString("dateOfBirth")?.takeIf { it.isNotBlank() }
                val completed = privateDoc.getBoolean("profileCompleted") == true && existingDob != null
                val updatePrivate = buildMap<String, Any> {
                    put("displayName", existingName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                usersRef.document(uid).update(updatePrivate).await()
                resolvedName = existingName
                needsProfileSetup = !completed
            }

            val publicDoc = publicUsersRef.document(uid).get().await()
            if (!publicDoc.exists()) {
                val createPublic = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", resolvedName)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("statusMessage", "Available on Bolio")
                    put("onlineStatus", onlineStr)
                    put("lastSeenAt", FieldValue.serverTimestamp())
                    put("searchable", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                publicUsersRef.document(uid).set(createPublic).await()
            } else {
                val existingName = publicDoc.getString("displayName")?.takeIf { it.isNotBlank() } ?: resolvedName
                val updatePublic = buildMap<String, Any> {
                    put("displayName", existingName)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("onlineStatus", onlineStr)
                    put("lastSeenAt", FieldValue.serverTimestamp())
                    put("searchable", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                publicUsersRef.document(uid).update(updatePublic).await()
            }

            Result.success(UserSyncResult(displayName = resolvedName, needsProfileSetup = needsProfileSetup))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "sync_signed_in_user", user.uid))
        }
    }

    suspend fun setOnlinePresence(currentUserId: String, online: Boolean) {
        try {
            publicUsersRef.document(currentUserId).update(
                mapOf(
                    "onlineStatus" to if (online) "ONLINE" else "OFFLINE",
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun observePrivatePrefs(currentUserId: String): Flow<UserPrivatePrefs> {
        return usersRef.document(currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { doc ->
                val archived = (doc.get("archivedRoomIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val muted = (doc.get("mutedRoomIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val pinned = (doc.get("pinnedRoomIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val deleted = (doc.get("deletedRoomIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val hidden = (doc.get("hiddenUserIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val handle = doc.getString("handle")?.takeIf { it.isNotBlank() }
                val dob = doc.getString("dateOfBirth")?.takeIf { it.isNotBlank() }
                val completed = doc.getBoolean("profileCompleted") == true && dob != null
                UserPrivatePrefs(
                    archivedRoomIds = archived,
                    mutedRoomIds = muted,
                    pinnedRoomIds = pinned,
                    deletedRoomIds = deleted,
                    hiddenUserIds = hidden,
                    handle = handle,
                    dateOfBirth = dob,
                    profileCompleted = completed
                )
            }
    }

    suspend fun completeOnboardingProfile(
        currentUserId: String,
        username: String,
        dateOfBirth: String
    ): Result<Unit> {
        val cleanName = username.trim().take(32)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Username must be at least 2 characters."))
        }
        val cleanDob = dateOfBirth.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDob)) {
            return Result.failure(IllegalArgumentException("Please select a valid date of birth."))
        }
        return try {
            val privateUpdates = mapOf<String, Any>(
                "displayName" to cleanName,
                "dateOfBirth" to cleanDob,
                "profileCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicUpdates = mapOf<String, Any>(
                "displayName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.batch()
                .update(usersRef.document(currentUserId), privateUpdates)
                .update(publicUsersRef.document(currentUserId), publicUpdates)
                .commit()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "complete_onboarding_profile", currentUserId))
        }
    }

    suspend fun toggleRoomArchived(currentUserId: String, roomId: String, archive: Boolean): Result<Unit> {
        return try {
            val op = if (archive) FieldValue.arrayUnion(roomId) else FieldValue.arrayRemove(roomId)
            val updates = buildMap<String, Any> {
                put("archivedRoomIds", op)
                if (archive) {
                    put("pinnedRoomIds", FieldValue.arrayRemove(roomId))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            usersRef.document(currentUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "toggle_room_archived", currentUserId))
        }
    }

    suspend fun toggleRoomPinned(currentUserId: String, roomId: String, pin: Boolean): Result<Unit> {
        return try {
            val op = if (pin) FieldValue.arrayUnion(roomId) else FieldValue.arrayRemove(roomId)
            usersRef.document(currentUserId).update(
                mapOf(
                    "pinnedRoomIds" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "toggle_room_pinned", currentUserId))
        }
    }

    suspend fun deleteRoomForUser(currentUserId: String, roomId: String): Result<Unit> {
        return try {
            usersRef.document(currentUserId).update(
                mapOf(
                    "deletedRoomIds" to FieldValue.arrayUnion(roomId),
                    "pinnedRoomIds" to FieldValue.arrayRemove(roomId),
                    "archivedRoomIds" to FieldValue.arrayRemove(roomId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "delete_room_for_user", currentUserId))
        }
    }

    suspend fun restoreRoomForUser(currentUserId: String, roomId: String): Result<Unit> {
        return try {
            usersRef.document(currentUserId).update(
                mapOf(
                    "deletedRoomIds" to FieldValue.arrayRemove(roomId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "restore_room_for_user", currentUserId))
        }
    }

    suspend fun setUserHidden(currentUserId: String, targetUserId: String, hidden: Boolean): Result<Unit> {
        return try {
            val op = if (hidden) FieldValue.arrayUnion(targetUserId) else FieldValue.arrayRemove(targetUserId)
            usersRef.document(currentUserId).update(
                mapOf(
                    "hiddenUserIds" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "set_user_hidden", currentUserId))
        }
    }

    suspend fun updatePrivateBirthday(currentUserId: String, dateOfBirth: String): Result<Unit> {
        val cleanDob = dateOfBirth.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDob)) {
            return Result.failure(IllegalArgumentException("Please select a valid date of birth."))
        }
        return try {
            usersRef.document(currentUserId).update(
                mapOf(
                    "dateOfBirth" to cleanDob,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "update_private_birthday", currentUserId))
        }
    }

    suspend fun checkHandleAvailable(rawHandle: String, currentUserId: String): Result<Boolean> {
        val clean = normalizeHandle(rawHandle)
        if (!isValidHandle(clean)) {
            return Result.failure(IllegalArgumentException("Use 3–20 lowercase letters, numbers, or underscores."))
        }
        return try {
            val doc = handlesRef.document(clean).get().await()
            val available = !doc.exists() || doc.getString("userId") == currentUserId
            Result.success(available)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "check_handle", currentUserId))
        }
    }

    suspend fun claimHandle(
        currentUserId: String,
        rawHandle: String,
        previousHandle: String?
    ): Result<String> {
        val clean = normalizeHandle(rawHandle)
        if (!isValidHandle(clean)) {
            return Result.failure(IllegalArgumentException("Handle must be 3–20 letters, numbers, or underscores."))
        }
        val prev = previousHandle?.let(::normalizeHandle)?.takeIf { isValidHandle(it) && it != clean }
        return try {
            db.runTransaction { tx ->
                val newRef = handlesRef.document(clean)
                val newSnap = tx.get(newRef)
                if (newSnap.exists() && newSnap.getString("userId") != currentUserId) {
                    throw IllegalStateException("@$clean is already taken. Try another handle.")
                }
                if (prev != null) {
                    val prevRef = handlesRef.document(prev)
                    val prevSnap = tx.get(prevRef)
                    if (prevSnap.exists() && prevSnap.getString("userId") == currentUserId) {
                        tx.delete(prevRef)
                    }
                }
                if (!newSnap.exists()) {
                    tx.set(
                        newRef,
                        mapOf(
                            "userId" to currentUserId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    usersRef.document(currentUserId),
                    mapOf(
                        "handle" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicUsersRef.document(currentUserId),
                    mapOf(
                        "handle" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                clean
            }.await()
            Result.success(clean)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "claim_handle", currentUserId))
        }
    }

    suspend fun toggleRoomMuted(currentUserId: String, roomId: String, mute: Boolean): Result<Unit> {
        return try {
            val op = if (mute) FieldValue.arrayUnion(roomId) else FieldValue.arrayRemove(roomId)
            usersRef.document(currentUserId).update(
                mapOf(
                    "mutedRoomIds" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "toggle_room_muted", currentUserId))
        }
    }

    fun observeStarredMessages(currentUserId: String): Flow<List<StarredMessage>> {
        return usersRef.document(currentUserId)
            .collection("starred")
            .orderBy("starredAt", Query.Direction.DESCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        StarredMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    suspend fun toggleStarMessage(
        currentUserId: String,
        roomTitle: String,
        message: ChatMessage,
        currentlyStarred: Boolean
    ): Result<Boolean> {
        return try {
            val starDoc = usersRef.document(currentUserId).collection("starred").document(message.id)
            if (currentlyStarred) {
                starDoc.delete().await()
                Result.success(false)
            } else {
                val snippet = when {
                    !message.pollQuestion.isNullOrBlank() -> "Poll: ${message.pollQuestion}"
                    message.text.isNotBlank() -> message.text.take(450)
                    !message.imageBase64.isNullOrBlank() -> "Shared photo"
                    !message.videoBase64.isNullOrBlank() -> "Video clip"
                    !message.fileBase64.isNullOrBlank() -> "File: ${message.fileName ?: "attachment"}"
                    !message.audioBase64.isNullOrBlank() -> "Voice message"
                    else -> "Message"
                }
                starDoc.set(
                    mapOf(
                        "messageId" to message.id,
                        "roomId" to message.roomId,
                        "roomTitle" to roomTitle.trim().take(80).ifBlank { "Chat" },
                        "senderName" to message.senderName.trim().take(80).ifBlank { "Member" },
                        "text" to snippet,
                        "hasPhoto" to !message.imageBase64.isNullOrBlank(),
                        "hasVoice" to !message.audioBase64.isNullOrBlank(),
                        "starredAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "toggle_star_message", currentUserId))
        }
    }

    suspend fun updateUserProfile(
        currentUserId: String,
        displayName: String,
        statusMessage: String,
        newAvatarBase64: String? = null,
        clearCustomAvatar: Boolean = false
    ): Result<Unit> {
        val cleanName = displayName.trim().take(80)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        val cleanStatus = statusMessage.trim().take(120).ifBlank { "Available on Bolio" }

        return try {
            val privateUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                if (clearCustomAvatar) {
                    put("avatarBase64", FieldValue.delete())
                } else if (newAvatarBase64 != null) {
                    put("avatarBase64", newAvatarBase64)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val publicUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("statusMessage", cleanStatus)
                if (clearCustomAvatar) {
                    put("avatarBase64", FieldValue.delete())
                } else if (newAvatarBase64 != null) {
                    put("avatarBase64", newAvatarBase64)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            db.batch()
                .update(usersRef.document(currentUserId), privateUpdates)
                .update(publicUsersRef.document(currentUserId), publicUpdates)
                .commit()
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "update_user_profile", currentUserId))
        }
    }

    // --- FRIENDS & REQUESTS ---

    fun observeFriendships(currentUserId: String): Flow<List<Friendship>> {
        return friendshipsRef
            .whereArrayContains("userIds", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        Friendship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    fun observeIncomingFriendRequests(currentUserId: String): Flow<List<FriendRequest>> {
        return friendRequestsRef
            .whereEqualTo("toUid", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            FriendRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .filter { it.status == "PENDING" }
            }
    }

    fun observeOutgoingFriendRequests(currentUserId: String): Flow<List<FriendRequest>> {
        return friendRequestsRef
            .whereEqualTo("fromUid", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            FriendRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .filter { it.status == "PENDING" }
            }
    }

    suspend fun sendFriendRequest(
        fromUid: String,
        fromName: String,
        fromPhotoUrl: String?,
        target: PublicUser
    ): Result<String> {
        if (fromUid == target.userId) {
            return Result.failure(IllegalArgumentException("You cannot add yourself as a friend."))
        }
        val cleanFromName = fromName.trim().take(80).ifBlank { "Bolio User" }
        val cleanToName = target.displayName.trim().take(80).ifBlank { "Bolio User" }

        return try {
            val pairId = friendshipId(fromUid, target.userId)
            val existingFriendship = friendshipsRef.document(pairId).get().await()
            if (existingFriendship.exists()) {
                return Result.success("Already friends with $cleanToName")
            }

            // If target already sent us a request, auto-accept it
            val reverseReqId = "${target.userId}_$fromUid"
            val reverseDoc = friendRequestsRef.document(reverseReqId).get().await()
            if (reverseDoc.exists()) {
                val sorted = listOf(fromUid, target.userId).sorted()
                db.batch()
                    .set(
                        friendshipsRef.document(pairId),
                        mapOf(
                            "userIds" to sorted,
                            "createdBy" to fromUid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .delete(friendRequestsRef.document(reverseReqId))
                    .commit()
                    .await()
                return Result.success("You and $cleanToName are now friends!")
            }

            val reqId = "${fromUid}_${target.userId}"
            val payload = buildMap<String, Any> {
                put("fromUid", fromUid)
                put("fromName", cleanFromName)
                if (!fromPhotoUrl.isNullOrBlank()) {
                    put("fromPhotoUrl", fromPhotoUrl.take(500))
                }
                put("toUid", target.userId)
                put("toName", cleanToName)
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
            }
            friendRequestsRef.document(reqId).set(payload).await()
            Result.success("Friend request sent to $cleanToName")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "send_friend_request", fromUid))
        }
    }

    suspend fun acceptFriendRequest(request: FriendRequest, currentUserId: String): Result<Unit> {
        return try {
            val pairId = friendshipId(request.fromUid, request.toUid)
            val sorted = listOf(request.fromUid, request.toUid).sorted()
            val reqId = request.id.ifBlank { "${request.fromUid}_${request.toUid}" }

            db.batch()
                .set(
                    friendshipsRef.document(pairId),
                    mapOf(
                        "userIds" to sorted,
                        "createdBy" to currentUserId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .delete(friendRequestsRef.document(reqId))
                .commit()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "accept_friend_request", currentUserId))
        }
    }

    suspend fun deleteFriendRequest(requestId: String, currentUserId: String): Result<Unit> {
        return try {
            friendRequestsRef.document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "delete_friend_request", currentUserId))
        }
    }

    suspend fun removeFriend(currentUserId: String, friendUid: String): Result<Unit> {
        return try {
            friendshipsRef.document(friendshipId(currentUserId, friendUid)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "remove_friend", currentUserId))
        }
    }

    // --- ROOMS & MESSAGES ---

    fun observeRooms(currentUserId: String): Flow<List<ChatRoom>> {
        return roomsRef
            .whereArrayContains("memberUids", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            ChatRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .filter { room ->
                        val isSelfDm = room.id == "dm_${currentUserId}_self" ||
                            (room.roomType == RoomType.DIRECT.name &&
                                room.memberUids.none { it != currentUserId })
                        !isSelfDm
                    }
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    }

    fun observeDirectoryUsers(): Flow<List<PublicUser>> {
        return publicUsersRef
            .whereEqualTo("searchable", true)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            PublicUser::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .sortedBy { it.displayName.lowercase() }
            }
    }

    fun observeMessages(roomId: String): Flow<List<ChatMessage>> {
        return roomsRef
            .document(roomId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    fun observeTypingUsers(roomId: String, currentUserId: String): Flow<List<TypingStatus>> {
        return roomsRef
            .document(roomId)
            .collection("typing")
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                val cutoff = System.currentTimeMillis() - 12_000L
                snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            TypingStatus::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .filter { status ->
                        status.userId != currentUserId &&
                            (status.typingAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoff
                    }
            }
    }

    suspend fun setTypingStatus(
        roomId: String,
        currentUserId: String,
        displayName: String,
        typing: Boolean
    ) {
        try {
            val typingDoc = roomsRef.document(roomId).collection("typing").document(currentUserId)
            if (typing) {
                typingDoc.set(
                    mapOf(
                        "userId" to currentUserId,
                        "displayName" to displayName.trim().take(80).ifBlank { "Bolio User" },
                        "typingAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                typingDoc.delete().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun markRoomAsRead(roomId: String, currentUserId: String, messageCount: Long) {
        try {
            roomsRef.document(roomId)
                .update("readCounts.$currentUserId", messageCount)
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun createGroupRoom(
        title: String,
        currentUserId: String,
        currentUserName: String,
        initialFriends: List<PublicUser> = emptyList()
    ): Result<ChatRoom> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a room name."))
        }
        val cleanName = currentUserName.trim().take(80).ifBlank { "Bolio User" }

        return try {
            val roomDocRef = roomsRef.document()
            val roomPayload = mapOf(
                "title" to cleanTitle,
                "roomType" to RoomType.GROUP.name,
                "createdBy" to currentUserId,
                "memberUids" to listOf(currentUserId),
                "memberNames" to mapOf(currentUserId to cleanName),
                "messageCount" to 0L,
                "readCounts" to mapOf(currentUserId to 0L),
                "lastMessageText" to "Group created",
                "lastMessageSender" to cleanName,
                "lastMessageSenderId" to currentUserId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomDocRef.set(roomPayload).await()

            val addedUids = mutableListOf(currentUserId)
            val addedNames = mutableMapOf(currentUserId to cleanName)
            val addedReads = mutableMapOf(currentUserId to 0L)

            initialFriends
                .filter { it.userId != currentUserId }
                .distinctBy { it.userId }
                .forEach { friend ->
                    val addRes = addFriendToGroup(roomDocRef.id, currentUserId, friend)
                    if (addRes.isSuccess) {
                        addedUids.add(friend.userId)
                        addedNames[friend.userId] = friend.displayName.trim().take(80).ifBlank { "Friend" }
                        addedReads[friend.userId] = 0L
                    }
                }

            Result.success(
                ChatRoom(
                    id = roomDocRef.id,
                    title = cleanTitle,
                    roomType = RoomType.GROUP.name,
                    createdBy = currentUserId,
                    memberUids = addedUids,
                    memberNames = addedNames,
                    messageCount = 0L,
                    readCounts = addedReads,
                    lastMessageText = "Group created",
                    lastMessageSender = cleanName,
                    lastMessageSenderId = currentUserId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "create_group_room", currentUserId))
        }
    }

    suspend fun addFriendToGroup(
        roomId: String,
        currentUserId: String,
        friend: PublicUser
    ): Result<Unit> {
        val cleanFriendName = friend.displayName.trim().take(80).ifBlank { "Friend" }
        return try {
            roomsRef.document(roomId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(friend.userId),
                    "memberNames.${friend.userId}" to cleanFriendName,
                    "readCounts.${friend.userId}" to 0L,
                    "lastInvitedUid" to friend.userId,
                    "lastInvitedBy" to currentUserId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "add_friend_to_group", currentUserId))
        }
    }

    suspend fun openOrCreateDirectChat(
        currentUserId: String,
        currentUserName: String,
        peer: PublicUser,
        existingRooms: List<ChatRoom>
    ): Result<String> {
        if (currentUserId == peer.userId) {
            return Result.failure(IllegalArgumentException("You cannot message yourself."))
        }
        val sorted = listOf(currentUserId, peer.userId).sorted()
        val dmId = "dm_${sorted[0]}_${sorted[1]}"

        existingRooms.firstOrNull { it.id == dmId }?.let {
            return Result.success(it.id)
        }

        val cleanMe = currentUserName.trim().take(80).ifBlank { "Bolio User" }
        val cleanPeer = peer.displayName.trim().take(80).ifBlank { "Bolio User" }

        return try {
            val existingSnapshot = roomsRef.document(dmId).get().await()
            if (existingSnapshot.exists()) {
                return Result.success(dmId)
            }

            val members = listOf(currentUserId, peer.userId).distinct()
            val names = buildMap {
                put(currentUserId, cleanMe)
                put(peer.userId, cleanPeer)
            }
            val readCounts = members.associateWith { 0L }
            val payload = mapOf(
                "title" to cleanPeer,
                "roomType" to RoomType.DIRECT.name,
                "createdBy" to currentUserId,
                "memberUids" to members,
                "memberNames" to names,
                "messageCount" to 0L,
                "readCounts" to readCounts,
                "lastMessageText" to "Say hello!",
                "lastMessageSender" to cleanMe,
                "lastMessageSenderId" to currentUserId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomsRef.document(dmId).set(payload).await()
            Result.success(dmId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "open_or_create_direct_chat", currentUserId))
        }
    }

    suspend fun sendMessage(
        roomId: String,
        currentUserId: String,
        currentUserName: String,
        text: String,
        imageBase64: String? = null,
        audioBase64: String? = null,
        audioDurationMs: Long = 0L,
        fileBase64: String? = null,
        fileName: String? = null,
        fileMimeType: String? = null,
        fileSizeBytes: Long = 0L,
        videoBase64: String? = null,
        videoMimeType: String? = null,
        replyTo: ChatMessage? = null,
        currentMessageCount: Long = 0L
    ): Result<Unit> {
        val cleanText = text.trim().take(2000)
        if (cleanText.isEmpty() && imageBase64.isNullOrBlank() && audioBase64.isNullOrBlank() &&
            fileBase64.isNullOrBlank() && videoBase64.isNullOrBlank()
        ) {
            return Result.success(Unit)
        }
        val cleanName = currentUserName.trim().take(80).ifBlank { "Bolio User" }

        return try {
            val roomDoc = roomsRef.document(roomId)
            val messageDoc = roomDoc.collection("messages").document()

            val messagePayload = buildMap<String, Any> {
                put("roomId", roomId)
                put("senderId", currentUserId)
                put("senderName", cleanName)
                put("text", cleanText)
                if (!imageBase64.isNullOrBlank()) {
                    put("imageBase64", imageBase64)
                }
                if (!audioBase64.isNullOrBlank()) {
                    put("audioBase64", audioBase64)
                    put("audioDurationMs", audioDurationMs.coerceIn(0L, 60_000L))
                }
                if (!fileBase64.isNullOrBlank()) {
                    put("fileBase64", fileBase64)
                    put("fileName", (fileName ?: "attachment").trim().take(140).ifBlank { "attachment" })
                    put("fileMimeType", (fileMimeType ?: "application/octet-stream").take(120))
                    put("fileSizeBytes", fileSizeBytes.coerceIn(0L, 200_000L))
                }
                if (!videoBase64.isNullOrBlank()) {
                    put("videoBase64", videoBase64)
                    put("videoMimeType", (videoMimeType ?: "video/mp4").take(80))
                }
                if (replyTo != null && replyTo.id.isNotBlank()) {
                    put("replyToMessageId", replyTo.id)
                    put("replyToSenderName", replyTo.senderName.take(80).ifBlank { "Member" })
                    val snippet = when {
                        !replyTo.pollQuestion.isNullOrBlank() -> "Poll: ${replyTo.pollQuestion}"
                        replyTo.text.isNotBlank() -> replyTo.text
                        !replyTo.audioBase64.isNullOrBlank() -> "Voice message"
                        !replyTo.videoBase64.isNullOrBlank() -> "Video clip"
                        !replyTo.fileBase64.isNullOrBlank() -> "File: ${replyTo.fileName ?: "attachment"}"
                        else -> "Photo"
                    }.take(200)
                    put("replyToText", snippet)
                }
                put("createdAt", FieldValue.serverTimestamp())
            }

            val previewText = when {
                !audioBase64.isNullOrBlank() -> "Voice message"
                !videoBase64.isNullOrBlank() && cleanText.isBlank() -> "Video clip"
                !videoBase64.isNullOrBlank() -> "Video: ${cleanText.take(180)}"
                !fileBase64.isNullOrBlank() && cleanText.isBlank() -> "File: ${(fileName ?: "attachment").take(80)}"
                !fileBase64.isNullOrBlank() -> "File: ${cleanText.take(180)}"
                !imageBase64.isNullOrBlank() && cleanText.isBlank() -> "Photo"
                !imageBase64.isNullOrBlank() -> "Photo: ${cleanText.take(180)}"
                else -> cleanText.take(240)
            }

            val nextCount = currentMessageCount + 1L
            val previewUpdate = mapOf(
                "lastMessageText" to previewText,
                "lastMessageSender" to cleanName,
                "lastMessageSenderId" to currentUserId,
                "messageCount" to nextCount,
                "readCounts.$currentUserId" to nextCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .set(messageDoc, messagePayload)
                .update(roomDoc, previewUpdate)
                .commit()
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "send_message", currentUserId))
        }
    }

    suspend fun createPollMessage(
        roomId: String,
        roomType: String,
        currentUserId: String,
        currentUserName: String,
        question: String,
        options: List<String>,
        currentMessageCount: Long
    ): Result<Unit> {
        if (roomType != RoomType.GROUP.name) {
            return Result.failure(IllegalStateException("Polls can only be created inside group chats."))
        }
        val cleanQuestion = question.trim().take(200)
        val cleanOptions = options.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(6)
        if (cleanQuestion.isEmpty() || cleanOptions.size < 2) {
            return Result.failure(IllegalArgumentException("Enter a question and at least 2 options."))
        }
        val cleanName = currentUserName.trim().take(80).ifBlank { "Bolio User" }

        return try {
            val roomDoc = roomsRef.document(roomId)
            val messageDoc = roomDoc.collection("messages").document()

            val messagePayload = mapOf(
                "roomId" to roomId,
                "senderId" to currentUserId,
                "senderName" to cleanName,
                "text" to "Poll: $cleanQuestion",
                "pollQuestion" to cleanQuestion,
                "pollOptions" to cleanOptions,
                "pollVotes" to emptyMap<String, Int>(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val nextCount = currentMessageCount + 1L
            val previewUpdate = mapOf(
                "lastMessageText" to "Poll: ${cleanQuestion.take(200)}",
                "lastMessageSender" to cleanName,
                "lastMessageSenderId" to currentUserId,
                "messageCount" to nextCount,
                "readCounts.$currentUserId" to nextCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .set(messageDoc, messagePayload)
                .update(roomDoc, previewUpdate)
                .commit()
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "create_poll_message", currentUserId))
        }
    }

    suspend fun votePoll(
        roomId: String,
        messageId: String,
        currentUserId: String,
        optionIndex: Int,
        currentVotes: Map<String, Int>
    ): Result<Unit> {
        return try {
            val value: Any = if (currentVotes[currentUserId] == optionIndex) {
                FieldValue.delete()
            } else {
                optionIndex
            }
            roomsRef.document(roomId)
                .collection("messages")
                .document(messageId)
                .update("pollVotes.$currentUserId", value)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "vote_poll", currentUserId))
        }
    }

    suspend fun editMessage(
        roomId: String,
        messageId: String,
        newText: String,
        currentUserId: String
    ): Result<Unit> {
        val cleanText = newText.trim().take(2000)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        return try {
            roomsRef.document(roomId)
                .collection("messages")
                .document(messageId)
                .update(
                    mapOf(
                        "text" to cleanText,
                        "edited" to true,
                        "editedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "edit_message", currentUserId))
        }
    }

    suspend fun deleteMessage(
        roomId: String,
        messageId: String,
        currentUserId: String
    ): Result<Unit> {
        return try {
            roomsRef.document(roomId)
                .collection("messages")
                .document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "delete_message", currentUserId))
        }
    }

    suspend fun toggleReaction(
        roomId: String,
        messageId: String,
        currentUserId: String,
        emoji: String,
        currentReactions: Map<String, String>
    ): Result<Unit> {
        return try {
            val value: Any = if (currentReactions[currentUserId] == emoji) {
                FieldValue.delete()
            } else {
                emoji
            }
            roomsRef.document(roomId)
                .collection("messages")
                .document(messageId)
                .update("reactions.$currentUserId", value)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "toggle_reaction", currentUserId))
        }
    }

    suspend fun pinMessage(
        roomId: String,
        message: ChatMessage,
        currentUserId: String
    ): Result<Unit> {
        return try {
            val snippet = when {
                !message.pollQuestion.isNullOrBlank() -> "Poll: ${message.pollQuestion}"
                message.text.isNotBlank() -> message.text
                !message.audioBase64.isNullOrBlank() -> "Voice message"
                !message.videoBase64.isNullOrBlank() -> "Video clip"
                !message.fileBase64.isNullOrBlank() -> "File: ${message.fileName ?: "attachment"}"
                else -> "Photo"
            }.take(240)
            roomsRef.document(roomId)
                .update(
                    mapOf(
                        "pinnedMessageId" to message.id,
                        "pinnedMessageText" to snippet,
                        "pinnedMessageSender" to message.senderName.take(80),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "pin_message", currentUserId))
        }
    }

    suspend fun unpinMessage(roomId: String, currentUserId: String): Result<Unit> {
        return try {
            roomsRef.document(roomId)
                .update(
                    mapOf(
                        "pinnedMessageId" to FieldValue.delete(),
                        "pinnedMessageText" to FieldValue.delete(),
                        "pinnedMessageSender" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "unpin_message", currentUserId))
        }
    }

    suspend fun renameGroupRoom(
        roomId: String,
        newTitle: String,
        currentUserId: String
    ): Result<Unit> {
        val cleanTitle = newTitle.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Group name cannot be empty."))
        }
        return try {
            roomsRef.document(roomId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "rename_group_room", currentUserId))
        }
    }

    suspend fun removeMemberFromGroup(
        roomId: String,
        targetUserId: String,
        currentUserId: String
    ): Result<Unit> {
        return try {
            roomsRef.document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(targetUserId),
                        "memberNames.$targetUserId" to FieldValue.delete(),
                        "readCounts.$targetUserId" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "remove_group_member", currentUserId))
        }
    }

    suspend fun leaveGroupRoom(roomId: String, currentUserId: String): Result<Unit> {
        return try {
            roomsRef.document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(currentUserId),
                        "memberNames.$currentUserId" to FieldValue.delete(),
                        "readCounts.$currentUserId" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "leave_group_room", currentUserId))
        }
    }

    suspend fun deleteGroupRoom(roomId: String, currentUserId: String): Result<Unit> {
        return try {
            roomsRef.document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "delete_group_room", currentUserId))
        }
    }

    // --- WEBRTC CALL SIGNALING ---

    fun observeCallHistory(currentUserId: String): Flow<List<CallSession>> {
        val outgoing = callsRef
            .whereEqualTo("callerId", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CallSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
        val incoming = callsRef
            .whereEqualTo("calleeId", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CallSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
        return combine(outgoing, incoming) { outList, inList ->
            (outList + inList)
                .distinctBy { it.id }
                .sortedByDescending { call ->
                    call.updatedAt?.toDate()?.time
                        ?: call.createdAt?.toDate()?.time
                        ?: 0L
                }
        }
    }

    fun observeIncomingCalls(currentUserId: String): Flow<List<CallSession>> {
        return callsRef
            .whereEqualTo("calleeId", currentUserId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                val cutoff = System.currentTimeMillis() - 60_000L
                snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            CallSession::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .filter { call ->
                        call.callerId != currentUserId &&
                            call.status == CallStatus.RINGING.name &&
                            !call.offerSdp.isNullOrBlank() &&
                            (call.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoff
                    }
            }
    }

    suspend fun fetchCallSessionOnce(callId: String): CallSession? {
        return try {
            val doc = callsRef.document(callId).get().await()
            if (!doc.exists()) null
            else doc.toObject(
                CallSession::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun observeCallSession(callId: String): Flow<CallSession?> {
        return callsRef.document(callId)
            .snapshots(MetadataChanges.INCLUDE)
            .map { doc ->
                if (!doc.exists()) null
                else doc.toObject(
                    CallSession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    suspend fun createCallSession(
        roomId: String,
        callerId: String,
        callerName: String,
        callerPhotoUrl: String?,
        callee: PublicUser,
        callType: CallType,
        offerSdp: String? = null
    ): Result<CallSession> {
        val cleanCaller = callerName.trim().take(80).ifBlank { "Bolio User" }
        val cleanCallee = callee.displayName.trim().take(80).ifBlank { "Bolio User" }
        return try {
            val callDoc = callsRef.document()
            val payload = buildMap<String, Any> {
                put("roomId", roomId)
                put("callerId", callerId)
                put("callerName", cleanCaller)
                if (!callerPhotoUrl.isNullOrBlank()) {
                    put("callerPhotoUrl", callerPhotoUrl.take(500))
                }
                put("calleeId", callee.userId)
                put("calleeName", cleanCallee)
                if (!callee.photoUrl.isNullOrBlank()) {
                    put("calleePhotoUrl", callee.photoUrl.take(500))
                }
                put("callType", callType.name)
                put("status", CallStatus.RINGING.name)
                if (!offerSdp.isNullOrBlank()) {
                    put("offerSdp", offerSdp.take(40_000))
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            callDoc.set(payload).await()
            Result.success(
                CallSession(
                    id = callDoc.id,
                    roomId = roomId,
                    callerId = callerId,
                    callerName = cleanCaller,
                    callerPhotoUrl = callerPhotoUrl,
                    calleeId = callee.userId,
                    calleeName = cleanCallee,
                    calleePhotoUrl = callee.photoUrl,
                    callType = callType.name,
                    status = CallStatus.RINGING.name,
                    offerSdp = offerSdp
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "create_call_session", callerId))
        }
    }

    suspend fun updateCallOffer(callId: String, offerSdp: String): Result<Unit> {
        return try {
            callsRef.document(callId).update(
                mapOf(
                    "offerSdp" to offerSdp.take(40_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "update_call_offer", null))
        }
    }

    suspend fun answerCallSession(callId: String, answerSdp: String): Result<Unit> {
        return try {
            callsRef.document(callId).update(
                mapOf(
                    "status" to CallStatus.ACTIVE.name,
                    "answerSdp" to answerSdp.take(40_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "answer_call_session", null))
        }
    }

    suspend fun updateCallStatus(callId: String, status: CallStatus) {
        try {
            callsRef.document(callId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun deleteCalls(callIds: List<String>, currentUserId: String): Result<Unit> {
        val uniqueIds = callIds.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) return Result.success(Unit)
        return try {
            uniqueIds.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { callId ->
                    batch.delete(callsRef.document(callId))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "delete_calls", currentUserId))
        }
    }

    suspend fun addIceCandidate(
        callId: String,
        isCaller: Boolean,
        sdp: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        try {
            val sub = if (isCaller) "caller_candidates" else "callee_candidates"
            callsRef.document(callId).collection(sub).document().set(
                mapOf(
                    "sdp" to sdp.take(2000),
                    "sdpMid" to sdpMid.take(64),
                    "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun observeRemoteIceCandidates(callId: String, observeCallerCandidates: Boolean): Flow<List<IceCandidateData>> {
        val sub = if (observeCallerCandidates) "caller_candidates" else "callee_candidates"
        return callsRef.document(callId).collection(sub)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        IceCandidateData::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    // --- APP UPDATES ---

    suspend fun fetchLatestAppRelease(): Result<AppUpdateInfo?> {
        return try {
            val doc = appConfigRef.document("latest").get().await()
            if (!doc.exists()) {
                return Result.success(null)
            }
            val code = (doc.getLong("versionCode") ?: 0L).toInt()
            val name = doc.getString("versionName").orEmpty()
            val url = doc.getString("downloadUrl").orEmpty()
            val notes = doc.getString("releaseNotes").orEmpty()
            val mandatory = doc.getBoolean("mandatory") ?: false
            if (code <= 0 || name.isBlank()) {
                Result.success(null)
            } else {
                Result.success(
                    AppUpdateInfo(
                        versionCode = code,
                        versionName = name,
                        downloadUrl = url,
                        releaseNotes = notes,
                        mandatory = mandatory
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(handleFirestoreError(e, "fetch_latest_app_release", null))
        }
    }

    companion object {
        private val HANDLE_REGEX = Regex("^[a-z0-9_]{3,20}$")

        fun normalizeHandle(raw: String): String =
            raw.trim().removePrefix("@").lowercase()

        fun isValidHandle(handle: String): Boolean =
            HANDLE_REGEX.matches(handle)

        fun friendshipId(uidA: String, uidB: String): String {
            return if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"
        }

        fun resolveDisplayName(user: FirebaseUser): String {
            return user.displayName?.trim()?.take(80)?.ifBlank { null }
                ?: user.email?.substringBefore("@")?.trim()?.take(80)?.ifBlank { null }
                ?: "Bolio User"
        }
    }
}
