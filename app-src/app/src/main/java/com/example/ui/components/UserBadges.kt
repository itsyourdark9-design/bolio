package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val OwnerBadgeColor = Color(0xFFF59E0B)
private val StaffBadgeColor = Color(0xFF6366F1)
private val VerifiedBadgeColor = Color(0xFF0EA5E9)

enum class BolioBadgeType(val label: String, val color: Color) {
    OWNER("Owner", OwnerBadgeColor),
    STAFF("Staff", StaffBadgeColor),
    VERIFIED("Verified", VerifiedBadgeColor)
}

fun resolveBadges(rawBadges: List<String>?): List<BolioBadgeType> {
    if (rawBadges.isNullOrEmpty()) return emptyList()
    val set = rawBadges.map { it.trim().uppercase() }.toSet()
    return buildList {
        if ("OWNER" in set) add(BolioBadgeType.OWNER)
        if ("STAFF" in set) add(BolioBadgeType.STAFF)
        if ("VERIFIED" in set) add(BolioBadgeType.VERIFIED)
    }
}

@Composable
fun BolioRoleBadge(
    type: BolioBadgeType,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "${type.label} badge" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (type) {
            BolioBadgeType.VERIFIED -> {
                // Scalloped sky-blue rosette with crisp white checkmark
                val path = Path()
                val lobes = 8
                val outerR = w * 0.49f
                val innerR = w * 0.39f
                val totalSteps = lobes * 2
                for (i in 0 until totalSteps) {
                    val angle = (i * PI / lobes) - PI / 2.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = VerifiedBadgeColor)

                val check = Path().apply {
                    moveTo(w * 0.31f, h * 0.51f)
                    lineTo(w * 0.44f, h * 0.65f)
                    lineTo(w * 0.70f, h * 0.36f)
                }
                drawPath(
                    path = check,
                    color = Color.White,
                    style = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            BolioBadgeType.STAFF -> {
                // Crisp indigo shield with inner star-spark dot
                val shield = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.24f)
                    lineTo(w * 0.80f, h * 0.58f)
                    quadraticTo(w * 0.72f, h * 0.80f, cx, h * 0.93f)
                    quadraticTo(w * 0.28f, h * 0.80f, w * 0.20f, h * 0.58f)
                    lineTo(w * 0.14f, h * 0.24f)
                    close()
                }
                drawPath(path = shield, color = StaffBadgeColor)

                val check = Path().apply {
                    moveTo(w * 0.35f, h * 0.50f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.66f, h * 0.39f)
                }
                drawPath(
                    path = check,
                    color = Color.White,
                    style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            BolioBadgeType.OWNER -> {
                // Gold seal with crisp white crown
                drawCircle(color = OwnerBadgeColor, radius = w * 0.48f, center = Offset(cx, cy))
                val crown = Path().apply {
                    moveTo(w * 0.24f, h * 0.66f)
                    lineTo(w * 0.20f, h * 0.36f)
                    lineTo(w * 0.38f, h * 0.49f)
                    lineTo(cx, h * 0.28f)
                    lineTo(w * 0.62f, h * 0.49f)
                    lineTo(w * 0.80f, h * 0.36f)
                    lineTo(w * 0.76f, h * 0.66f)
                    close()
                }
                drawPath(path = crown, color = Color.White)
            }
        }
    }
}

@Composable
fun UserNameWithBadges(
    name: String,
    rawBadges: List<String>?,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    badgeSize: Dp = 15.dp,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    val badges = remember(rawBadges) { resolveBadges(rawBadges) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Text(
            text = name,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        badges.forEach { badge ->
            BolioRoleBadge(type = badge, size = badgeSize)
        }
    }
}

@Composable
fun UserBadgePillRow(
    rawBadges: List<String>?,
    modifier: Modifier = Modifier
) {
    val badges = remember(rawBadges) { resolveBadges(rawBadges) }
    if (badges.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        badges.forEach { badge ->
            Surface(
                color = badge.color.copy(alpha = 0.14f),
                shape = CircleShape
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    BolioRoleBadge(type = badge, size = 13.dp)
                    Text(
                        text = badge.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badge.color
                    )
                }
            }
        }
    }
}
