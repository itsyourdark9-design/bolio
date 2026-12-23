package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.icons.Logout
import com.example.ui.icons.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.ContentCopy
import com.example.ui.icons.Download
import com.example.ui.icons.Group
import com.example.ui.icons.RadioButtonUnchecked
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.PublicUser
import com.example.util.MediaImageHelper
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UserAvatar(
    displayName: String,
    photoUrl: String? = null,
    avatarBase64: String? = null,
    size: Dp = 44.dp,
    isGroup: Boolean = false,
    showOnlineDot: Boolean = false
) {
    val initials = remember(displayName) {
        displayName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "P" }
    }

    val decodedAvatar = remember(avatarBase64) {
        MediaImageHelper.decodeBase64ToImageBitmap(avatarBase64)
    }

    val containerColor = if (isGroup) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isGroup) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            if (isGroup) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = displayName,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                )
                if (decodedAvatar != null) {
                    Image(
                        bitmap = decodedAvatar,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (showOnlineDot && !isGroup) {
            Box(
                modifier = Modifier
                    .size((size * 0.28f).coerceIn(10.dp, 16.dp))
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
            )
        }
    }
}

@Composable
fun CreateGroupDialog(
    availableFriends: List<PublicUser>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, selectedFriends: List<PublicUser>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    val selectedFriendIds = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Group,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Create Group") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Only confirmed friends can be invited to your group.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text("Group name") },
                    placeholder = { Text("Weekend Plans, Study Crew…") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_name_input")
                )

                Text(
                    text = if (availableFriends.isEmpty()) {
                        "Add friends from the Friends tab to invite them anytime."
                    } else {
                        "Invite Friends (${selectedFriendIds.size} selected)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                availableFriends.forEach { friend ->
                    val isSelected = selectedFriendIds.contains(friend.userId)
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isBusy) {
                                if (isSelected) {
                                    selectedFriendIds.remove(friend.userId)
                                } else {
                                    selectedFriendIds.add(friend.userId)
                                }
                            }
                            .testTag("create_group_friend_${friend.userId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(
                                displayName = friend.displayName,
                                photoUrl = friend.photoUrl,
                                avatarBase64 = friend.avatarBase64,
                                size = 34.dp,
                                showOnlineDot = friend.onlineNow()
                            )
                            Text(
                                text = friend.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = availableFriends.filter { selectedFriendIds.contains(it.userId) }
                    onCreate(title, chosen)
                },
                enabled = !isBusy && title.trim().isNotEmpty(),
                modifier = Modifier.testTag("create_group_confirm_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Create")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    displayName: String,
    email: String?,
    photoUrl: String?,
    currentAvatarBase64: String?,
    userId: String,
    currentStatus: String,
    currentHandle: String? = null,
    isBusy: Boolean,
    onSaveProfile: (name: String, status: String, handle: String?, newAvatarBase64: String?, clearCustomAvatar: Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nameDraft by remember(displayName) { mutableStateOf(displayName) }
    var statusDraft by remember(currentStatus) { mutableStateOf(currentStatus) }
    var handleDraft by remember(currentHandle) { mutableStateOf(currentHandle ?: "") }
    var stagedAvatarBase64 by remember(currentAvatarBase64) { mutableStateOf<String?>(null) }
    var clearAvatarRequested by remember { mutableStateOf(false) }
    var isProcessingImage by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val encoded = MediaImageHelper.encodeUriToBase64(
                    context = context,
                    uri = uri,
                    maxDimension = 256,
                    maxBytes = 75_000
                )
                isProcessingImage = false
                if (encoded != null) {
                    stagedAvatarBase64 = encoded
                    clearAvatarRequested = false
                } else {
                    Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val effectiveAvatar = when {
        clearAvatarRequested -> null
        stagedAvatarBase64 != null -> stagedAvatarBase64
        else -> currentAvatarBase64
    }

    val cleanHandleDraft = handleDraft.trim().removePrefix("@").lowercase()
    val handleValid = cleanHandleDraft.isEmpty() || Regex("^[a-z0-9_]{3,20}$").matches(cleanHandleDraft)
    val handleChanged = cleanHandleDraft != (currentHandle ?: "")

    val hasChanges = nameDraft.trim().isNotEmpty() && handleValid && (
        nameDraft.trim() != displayName.trim() ||
            statusDraft.trim() != currentStatus.trim() ||
            handleChanged ||
            stagedAvatarBase64 != null ||
            clearAvatarRequested
        )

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
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isBusy && !isProcessingImage) {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("edit_avatar_button")
                ) {
                    UserAvatar(
                        displayName = nameDraft.ifBlank { displayName },
                        photoUrl = photoUrl,
                        avatarBase64 = effectiveAvatar,
                        size = 64.dp
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Change profile photo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Edit Profile",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (!email.isNullOrBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isBusy && !isProcessingImage
                        ) {
                            Text(if (isProcessingImage) "Processing…" else "Change Photo")
                        }
                        if (effectiveAvatar != null) {
                            TextButton(
                                onClick = {
                                    stagedAvatarBase64 = null
                                    clearAvatarRequested = true
                                },
                                enabled = !isBusy
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 60) nameDraft = it },
                label = { Text("Display name") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("display_name_input")
            )

            OutlinedTextField(
                value = handleDraft,
                onValueChange = { raw ->
                    val filtered = raw.removePrefix("@").lowercase().filter { it.isLetterOrDigit() || it == '_' }
                    if (filtered.length <= 20) handleDraft = filtered
                },
                label = { Text("Unique @handle") },
                prefix = { Text("@") },
                placeholder = { Text("alex_k") },
                supportingText = {
                    Text(
                        if (!handleValid) "Use 3–20 lowercase letters, numbers, or underscores"
                        else "Friends can search you by @$cleanHandleDraft"
                            .replace("by @", if (cleanHandleDraft.isBlank()) "by handle" else "by @")
                    )
                },
                isError = !handleValid,
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("handle_input")
            )

            OutlinedTextField(
                value = statusDraft,
                onValueChange = { if (it.length <= 120) statusDraft = it },
                label = { Text("Status message") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_message_input")
            )

            Button(
                onClick = {
                    onSaveProfile(
                        nameDraft,
                        statusDraft,
                        cleanHandleDraft.ifBlank { null },
                        stagedAvatarBase64,
                        clearAvatarRequested
                    )
                },
                enabled = !isBusy && !isProcessingImage && hasChanges,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Save Profile")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Account ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = userId,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            copyToClipboard(context, "Bolio User ID", userId)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy account ID"
                        )
                    }
                }
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign out of Google")
            }
        }
    }
}

@Composable
fun PhotoPreviewDialog(
    imageBase64: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bitmap = remember(imageBase64) {
        MediaImageHelper.decodeBase64ToImageBitmap(imageBase64)
    }
    if (bitmap == null) {
        onDismiss()
        return
    }

    var scale by remember(imageBase64) { mutableFloatStateOf(1f) }
    var offset by remember(imageBase64) { mutableStateOf(Offset.Zero) }
    var isSaving by remember(imageBase64) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f)),
            contentAlignment = Alignment.Center
        ) {
            val maxW = constraints.maxWidth.toFloat()
            val maxH = constraints.maxHeight.toFloat()

            val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                val maxX = ((newScale - 1f) * maxW) / 2f
                val maxY = ((newScale - 1f) * maxH) / 2f
                scale = newScale
                offset = if (newScale <= 1.01f) {
                    Offset.Zero
                } else {
                    Offset(
                        x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                        y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                    )
                }
            }

            Image(
                bitmap = bitmap,
                contentDescription = "Full photo preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .pointerInput(imageBase64) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .transformable(state = transformState)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(enabled = !isSaving) {
                                isSaving = true
                                scope.launch {
                                    val ok = MediaImageHelper.saveBase64ImageToGallery(context, imageBase64)
                                    isSaving = false
                                    Toast.makeText(
                                        context,
                                        if (ok) "Saved to Gallery" else "Could not save photo",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Save photo to gallery",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (isSaving) "Saving…" else "Save",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("photo_preview_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

fun copyToClipboard(context: Context, label: String, value: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    manager?.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

fun formatMessageTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Sending…"
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(timestamp.toDate())
}

fun formatRoomPreviewTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Now"
    val date = timestamp.toDate()
    val now = Date()
    val diffHours = (now.time - date.time) / (1000 * 60 * 60)
    val pattern = if (diffHours < 20) "h:mm a" else "MMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

fun formatLastSeen(user: PublicUser?): String {
    if (user == null) return "Direct chat"
    if (user.onlineNow()) return "Active now"
    val ts = user.lastSeenAt ?: user.updatedAt ?: return "Direct chat"
    val date = ts.toDate()
    val diffHours = (System.currentTimeMillis() - date.time) / (1000 * 60 * 60)
    val pattern = if (diffHours < 20) "h:mm a" else "MMM d, h:mm a"
    return "Last seen ${SimpleDateFormat(pattern, Locale.getDefault()).format(date)}"
}
