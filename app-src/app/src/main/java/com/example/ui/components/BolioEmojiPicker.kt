package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack

private data class EmojiCategory(
    val icon: String,
    val label: String,
    val emojis: List<String>
)

private val BolioEmojiCategories = listOf(
    EmojiCategory(
        icon = "😀",
        label = "Smileys",
        emojis = listOf(
            "😀", "😃", "😄", "😁", "😆", "🥹", "😅", "😂",
            "🤣", "🥲", "☺️", "😊", "😇", "🙂", "🙃", "😉",
            "😌", "😍", "🥰", "😘", "😗", "😙", "😚", "😋",
            "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎",
            "🥸", "🤩", "🥳", "😏", "😒", "😞", "😔", "😟",
            "😕", "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺",
            "😢", "😭", "😤", "😠", "😡", "🤬", "🤯", "😳",
            "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🤗",
            "🤔", "🫣", "🤭", "🫡", "🤫", "🫠", "🤥", "😶",
            "😐", "😑", "😬", "🙄", "😮", "😦", "😧", "🥱",
            "😴", "🤤", "😪", "😵", "🤐", "🥴", "🤢", "🤧"
        )
    ),
    EmojiCategory(
        icon = "👍",
        label = "Hands",
        emojis = listOf(
            "👋", "🤚", "🖐️", "✋", "🖖", "👌", "🤌", "🤏",
            "✌️", "🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉",
            "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎", "✊",
            "👊", "🤛", "🤜", "👏", "🙌", "🫶", "👐", "🤲",
            "🤝", "🙏", "💪", "🫂", "👀", "👁️", "🧠", "🫀"
        )
    ),
    EmojiCategory(
        icon = "❤️",
        label = "Hearts",
        emojis = listOf(
            "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜",
            "🤎", "🖤", "🩶", "🤍", "💔", "❤️‍🔥", "❤️‍🩹", "❣️",
            "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
            "💋", "💯", "💢", "💥", "💫", "✨", "🌟", "⭐"
        )
    ),
    EmojiCategory(
        icon = "🎉",
        label = "Fun",
        emojis = listOf(
            "🔥", "🎉", "🎊", "🎈", "🎁", "🎂", "🍰", "🧁",
            "🍕", "🍔", "🍟", "🌮", "🍿", "☕", "🧋", "🥤",
            "🎮", "🎧", "🎵", "🎶", "🎬", "📸", "⚽", "🏀",
            "🏆", "🥇", "🚀", "✈️", "🌙", "☀️", "🌈", "⚡",
            "🐶", "🐱", "🐼", "🦊", "🦁", "🐸", "🦋", "🌸"
        )
    ),
    EmojiCategory(
        icon = "✅",
        label = "Symbols",
        emojis = listOf(
            "✅", "❌", "⭕", "❓", "❗", "‼️", "⁉️", "💬",
            "💭", "🔔", "🔕", "📌", "📍", "🔗", "📎", "📝",
            "🔒", "🔓", "🔑", "🛡️", "⏰", "📅", "💡", "🎯",
            "➕", "➖", "✖️", "➗", "♾️", "🔝", "🆕", "🆒"
        )
    )
)

@Composable
fun BolioEmojiPicker(
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryIdx by rememberSaveable { mutableIntStateOf(0) }
    val activeCategory = BolioEmojiCategories[selectedCategoryIdx.coerceIn(0, BolioEmojiCategories.lastIndex)]

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bolio_emoji_picker")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top rounded iOS-style category selector bar + backspace
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = CircleShape,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BolioEmojiCategories.forEachIndexed { idx, cat ->
                            val selected = idx == selectedCategoryIdx
                            val bg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "emojiCatBg_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .clickable { selectedCategoryIdx = idx }
                                    .testTag("emoji_cat_${cat.label.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = cat.icon, fontSize = 18.sp)
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onBackspace,
                    modifier = Modifier.testTag("emoji_backspace_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Delete character",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = activeCategory.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 44.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                items(activeCategory.emojis, key = { "${activeCategory.label}_$it" }) { emoji ->
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .springPressScale(interaction, pressedScale = 0.84f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(interactionSource = interaction, indication = null) {
                                onEmojiSelected(emoji)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 26.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
