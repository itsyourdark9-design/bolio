package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.VolumeOff
import com.example.ui.icons.VolumeUp
import androidx.compose.material.icons.rounded.Call
import com.example.ui.icons.CallEnd
import com.example.ui.icons.Cameraswitch
import com.example.ui.icons.Mic
import com.example.ui.icons.MicOff
import com.example.ui.icons.Videocam
import com.example.ui.icons.VideocamOff
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.call.WebRtcCallManager
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.PublicUser
import com.example.ui.components.UserAvatar
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import java.util.Locale

@Composable
fun IncomingCallOverlay(
    call: CallSession,
    callerProfile: PublicUser?,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val context = LocalContext.current
    val neededPermissions = if (call.isVideo()) {
        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
    } else {
        arrayOf(Manifest.permission.RECORD_AUDIO)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val audioOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (audioOk) {
            onAccept()
        } else {
            Toast.makeText(context, "Microphone permission is required for calls", Toast.LENGTH_SHORT).show()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "incomingRingPulse")
    val ringAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B1220),
                        Color(0xFF14223B),
                        Color(0xFF0A101D)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (call.isVideo()) "Incoming Video Call" else "Incoming Voice Call",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .alpha(ringAlpha)
                        .clip(CircleShape)
                        .background(Color(0xFF38BDF8).copy(alpha = 0.24f))
                )
                UserAvatar(
                    displayName = call.callerName,
                    photoUrl = callerProfile?.photoUrl ?: call.callerPhotoUrl,
                    avatarBase64 = callerProfile?.avatarBase64,
                    size = 112.dp
                )
            }

            Text(
                text = call.callerName,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "Bolio Call",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledIconButton(
                    onClick = onDecline,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("decline_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "Decline call",
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text("Decline", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledIconButton(
                    onClick = {
                        val allGranted = neededPermissions.all { perm ->
                            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                        }
                        if (allGranted) {
                            onAccept()
                        } else {
                            permissionLauncher.launch(neededPermissions)
                        }
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFF10B981),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("accept_call_button")
                ) {
                    Icon(
                        imageVector = if (call.isVideo()) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        contentDescription = "Accept call",
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text("Accept", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ActiveCallScreen(
    call: CallSession,
    currentUserId: String,
    currentUserName: String,
    currentUserPhotoUrl: String?,
    currentUserAvatarBase64: String?,
    peerProfile: PublicUser?,
    callManager: WebRtcCallManager,
    isConnected: Boolean,
    hasRemoteVideo: Boolean,
    isRemoteCameraEnabled: Boolean,
    isMicMuted: Boolean,
    isSpeakerOn: Boolean,
    isCameraEnabled: Boolean,
    elapsedSeconds: Int,
    onToggleMic: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onEndCall: () -> Unit
) {
    BackHandler(onBack = onEndCall)

    val isCaller = call.callerId == currentUserId
    val peerName = if (isCaller) call.calleeName else call.callerName
    val peerPhoto = peerProfile?.photoUrl ?: if (isCaller) call.calleePhotoUrl else call.callerPhotoUrl
    val statusText = when {
        isConnected -> String.format(Locale.getDefault(), "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
        isCaller && (call.status == "CALLING" || call.offerSdp.isNullOrBlank()) -> "Calling…"
        call.status == CallStatus.RINGING.name -> if (isCaller) "Ringing…" else "Connecting…"
        else -> "Connecting…"
    }
    val showRemoteVideoFeed = call.isVideo() && hasRemoteVideo && isRemoteCameraEnabled

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A101D),
                        Color(0xFF111C33),
                        Color(0xFF080D17)
                    )
                )
            )
    ) {
        if (showRemoteVideoFeed) {
            val eglContext = callManager.getEglContext()
            if (eglContext != null) {
                var rendererRef: SurfaceViewRenderer? = null
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).apply {
                            init(eglContext, null)
                            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                            setEnableHardwareScaler(true)
                            callManager.attachRemoteRenderer(this)
                            rendererRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                DisposableEffect(call.id, showRemoteVideoFeed) {
                    onDispose {
                        rendererRef?.let { r ->
                            callManager.detachRemoteRenderer(r)
                            runCatching { r.release() }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(bottom = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                UserAvatar(
                    displayName = peerName,
                    photoUrl = peerPhoto,
                    avatarBase64 = peerProfile?.avatarBase64,
                    size = 118.dp
                )
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF38BDF8)
                )
                if (isConnected && call.isVideo() && !isRemoteCameraEnabled) {
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Camera off",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Top bar during video/voice call
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showRemoteVideoFeed) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = peerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }

        // Local video PiP preview (shows camera feed when on, or user's PFP when camera is closed)
        if (call.isVideo()) {
            if (isCameraEnabled) {
                val eglContext = callManager.getEglContext()
                if (eglContext != null) {
                    var localRendererRef: SurfaceViewRenderer? = null
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 72.dp, end = 16.dp)
                            .size(width = 104.dp, height = 148.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceViewRenderer(ctx).apply {
                                    init(eglContext, null)
                                    setMirror(true)
                                    setZOrderMediaOverlay(true)
                                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                    callManager.attachLocalRenderer(this)
                                    localRendererRef = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    DisposableEffect(call.id, isCameraEnabled) {
                        onDispose {
                            localRendererRef?.let { r ->
                                callManager.detachLocalRenderer(r)
                                runCatching { r.release() }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 72.dp, end = 16.dp)
                        .size(width = 104.dp, height = 148.dp)
                        .testTag("local_camera_off_pfp_card")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            UserAvatar(
                                displayName = currentUserName,
                                photoUrl = currentUserPhotoUrl,
                                avatarBase64 = currentUserAvatarBase64,
                                size = 56.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "You",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VideocamOff,
                                    contentDescription = "Camera closed",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom call controls dock
        Surface(
            color = Color(0xFF0F172A).copy(alpha = 0.86f),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 22.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = onToggleMic,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isMicMuted) Color.White else Color.White.copy(alpha = 0.16f),
                        contentColor = if (isMicMuted) Color(0xFF0F172A) else Color.White
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("call_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isMicMuted) "Unmute microphone" else "Mute microphone"
                    )
                }

                FilledIconButton(
                    onClick = onToggleSpeaker,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isSpeakerOn) Color.White else Color.White.copy(alpha = 0.16f),
                        contentColor = if (isSpeakerOn) Color(0xFF0F172A) else Color.White
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("call_speaker_button")
                ) {
                    Icon(
                        imageVector = if (isSpeakerOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (isSpeakerOn) "Speaker off" else "Speaker on"
                    )
                }

                if (call.isVideo()) {
                    FilledIconButton(
                        onClick = onToggleCamera,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (!isCameraEnabled) Color.White else Color.White.copy(alpha = 0.16f),
                            contentColor = if (!isCameraEnabled) Color(0xFF0F172A) else Color.White
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("call_camera_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isCameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = if (isCameraEnabled) "Turn camera off" else "Turn camera on"
                        )
                    }

                    FilledIconButton(
                        onClick = onSwitchCamera,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("call_switch_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch camera"
                        )
                    }
                }

                FilledIconButton(
                    onClick = onEndCall,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(58.dp)
                        .testTag("call_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "End call"
                    )
                }
            }
        }
    }
}
