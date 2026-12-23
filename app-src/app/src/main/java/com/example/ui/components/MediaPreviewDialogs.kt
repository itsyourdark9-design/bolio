package com.example.ui.components

import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChatMessage
import com.example.ui.icons.Download
import com.example.ui.icons.Videocam
import com.example.util.MediaAttachmentHelper
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileAttachmentBubbleCard(
    message: ChatMessage,
    isMine: Boolean,
    onOpenFile: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = if (isMine) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val iconBg = if (isMine) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val tint = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    val titleColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subColor = if (isMine) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val ext = remember(message.fileName) {
        message.fileName?.substringAfterLast('.', "")?.uppercase()?.take(4)?.ifBlank { "FILE" } ?: "FILE"
    }

    Surface(
        color = surfaceColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            0.7.dp,
            if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onOpenFile,
                onLongClick = onLongClick
            )
            .testTag("file_bubble_${message.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ext,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = tint
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message.fileName?.ifBlank { "Attachment" } ?: "Attachment",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${MediaAttachmentHelper.formatFileSize(message.fileSizeBytes)} • Tap to open",
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = "Open file",
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoAttachmentBubbleCard(
    message: ChatMessage,
    onPlayVideo: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var thumb by remember(message.id, message.videoBase64) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(message.id, message.videoBase64) {
        val b64 = message.videoBase64 ?: return@LaunchedEffect
        thumb = MediaAttachmentHelper.extractVideoThumbnail(
            context = context,
            cacheKey = message.id.ifBlank { b64.hashCode().toString() },
            base64 = b64,
            mimeType = message.videoMimeType
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0F172A))
            .combinedClickable(
                onClick = onPlayVideo,
                onLongClick = onLongClick
            )
            .testTag("video_bubble_${message.id}"),
        contentAlignment = Alignment.Center
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!,
                contentDescription = "Video clip from ${message.senderName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }
        Surface(
            color = Color.Black.copy(alpha = 0.62f),
            shape = CircleShape,
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.75f)),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.58f),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Video",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun VideoPreviewDialog(
    cacheKey: String,
    videoBase64: String,
    videoMimeType: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var videoFile by remember(cacheKey) { mutableStateOf<File?>(null) }
    var failed by remember(cacheKey) { mutableStateOf(false) }

    LaunchedEffect(cacheKey, videoBase64) {
        val ext = when {
            videoMimeType?.contains("webm") == true -> "webm"
            videoMimeType?.contains("3gpp") == true -> "3gp"
            else -> "mp4"
        }
        val written = MediaAttachmentHelper.writeBase64ToCacheFile(
            context = context,
            cacheKey = cacheKey,
            fileName = "clip.$ext",
            base64 = videoBase64
        )
        if (written != null) {
            videoFile = written
        } else {
            failed = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            when {
                failed -> {
                    Text(
                        text = "Unable to play this video clip.",
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                videoFile == null -> {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    val file = videoFile!!
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoPath(file.absolutePath)
                                setOnErrorListener { _, _, _ ->
                                    Toast.makeText(ctx, "Playback failed for this format", Toast.LENGTH_SHORT).show()
                                    true
                                }
                                setOnPreparedListener { mp ->
                                    mp.isLooping = false
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .testTag("close_video_preview_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close video",
                    tint = Color.White
                )
            }
        }
    }
}
