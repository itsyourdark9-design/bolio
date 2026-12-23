package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import com.example.ui.icons.Poll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.util.formatDurationMs

@Composable
fun CreatePollDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }

    val validOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
    val canCreate = !isBusy && question.trim().isNotEmpty() && validOptions.size >= 2

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(26.dp),
        icon = {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Poll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        title = { Text("Create Group Poll") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { if (it.length <= 200) question = it },
                    label = { Text("Question") },
                    placeholder = { Text("Where should we meet?") },
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 2,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input")
                )

                options.forEachIndexed { idx, value ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { if (it.length <= 80) options[idx] = it },
                            label = { Text("Option ${idx + 1}") },
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("poll_option_input_$idx")
                        )
                        if (options.size > 2) {
                            IconButton(
                                onClick = { options.removeAt(idx) },
                                enabled = !isBusy
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove option")
                            }
                        }
                    }
                }

                if (options.size < 6) {
                    TextButton(
                        onClick = { options.add("") },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("add_poll_option_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Option")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreatePoll(question.trim(), validOptions) },
                enabled = canCreate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("create_poll_confirm_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Send Poll")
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

@Composable
fun PollCardContent(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    onVoteOption: (Int) -> Unit
) {
    val question = message.pollQuestion ?: return
    val options = message.pollOptions
    if (options.isEmpty()) return

    val totalVotes = message.pollVotes.size
    val myVote = message.pollVotes[currentUserId]

    val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subColor = if (isMine) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Poll,
                        contentDescription = null,
                        tint = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = question,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        options.forEachIndexed { index, optionText ->
            val votesForOption = message.pollVotes.values.count { it == index }
            val rawFraction = if (totalVotes > 0) votesForOption.toFloat() / totalVotes.toFloat() else 0f
            val animatedFraction by animateFloatAsState(
                targetValue = rawFraction,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
                label = "pollBar_$index"
            )
            val isSelected = myVote == index
            val optionInteraction = remember { MutableInteractionSource() }

            val trackColor = if (isMine) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            }
            val fillColor = if (isMine) {
                MaterialTheme.colorScheme.onPrimary.copy(alpha = if (isSelected) 0.34f else 0.20f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 0.24f else 0.12f)
            }

            Surface(
                color = trackColor,
                shape = RoundedCornerShape(14.dp),
                border = if (isSelected) {
                    BorderStroke(
                        1.dp,
                        if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.primary
                    )
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .springPressScale(optionInteraction, pressedScale = 0.98f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(interactionSource = optionInteraction, indication = null) {
                        onVoteOption(index)
                    }
                    .testTag("poll_option_${message.id}_$index")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (animatedFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction.coerceIn(0.03f, 1f))
                                .matchParentSize()
                                .background(fillColor)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Your vote",
                                tint = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (totalVotes > 0) {
                            val pct = ((votesForOption * 100f) / totalVotes).toInt()
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "$totalVotes ${if (totalVotes == 1) "vote" else "votes"} • Tap an option to vote",
            style = MaterialTheme.typography.labelSmall,
            color = subColor
        )
    }
}

private val WaveformHeights = listOf(
    0.35f, 0.70f, 0.50f, 0.95f, 0.60f, 0.85f, 0.40f, 0.75f, 1.0f, 0.55f,
    0.80f, 0.45f, 0.90f, 0.65f, 0.50f, 0.85f, 0.35f, 0.70f, 0.55f, 0.40f
)

@Composable
fun VoiceNoteContent(
    message: ChatMessage,
    isPlaying: Boolean,
    progress: Float,
    isMine: Boolean,
    onTogglePlay: () -> Unit
) {
    val contentColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val btnContainer = if (isMine) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val btnContent = if (isMine) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val animatedProgress by animateFloatAsState(
        targetValue = if (isPlaying) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "voiceProgress"
    )
    val pulseTransition = rememberInfiniteTransition(label = "voiceWave")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voicePulse"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilledIconButton(
            onClick = onTogglePlay,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = btnContainer,
                contentColor = btnContent
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag("play_voice_${message.id}")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note"
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaveformHeights.forEachIndexed { idx, baseFrac ->
                    val barPos = idx.toFloat() / WaveformHeights.size.toFloat()
                    val isPlayed = isPlaying && barPos <= animatedProgress
                    val barHeightScale = if (isPlaying && idx % 2 == 0) baseFrac * pulsePhase else baseFrac
                    val barColor = when {
                        isMine && isPlayed -> MaterialTheme.colorScheme.onPrimary
                        isMine -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)
                        isPlayed -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((22f * barHeightScale.coerceIn(0.25f, 1f)).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(barColor)
                    )
                }
            }
            Text(
                text = formatDurationMs(message.audioDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}
