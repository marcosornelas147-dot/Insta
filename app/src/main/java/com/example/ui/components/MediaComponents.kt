package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ImageUtils
import com.example.data.model.PhotoFilter
import com.example.data.model.ShowcaseCatalog
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StoryRingBrush
import com.example.ui.theme.SunsetOrange
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max

@Composable
fun PostPhoto(
    presetKey: String?,
    imageData: String?,
    filter: PhotoFilter,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val colorFilter = remember(filter) { filter.toColorFilter() }
    val decodedBitmap = remember(imageData) {
        if (!imageData.isNullOrBlank()) ImageUtils.decodeBase64ToImageBitmap(imageData) else null
    }
    val drawableRes = remember(presetKey) { ShowcaseCatalog.drawableForKey(presetKey) }

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                colorFilter = colorFilter,
            )
        }
        drawableRes != null -> {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                colorFilter = colorFilter,
            )
        }
        else -> {
            Box(
                modifier = modifier.background(
                    Brush.linearGradient(listOf(SunsetOrange, CoralPrimary, ElectricViolet))
                )
            )
        }
    }
}

@Composable
fun CreatorAvatar(
    avatarUrl: String,
    presetKey: String,
    displayName: String,
    size: Dp = 40.dp,
    hasStoryRing: Boolean = false,
    seenStory: Boolean = false,
    showAddBadge: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val ringWidth = if (hasStoryRing) 2.5.dp else 0.dp
    val innerPadding = if (hasStoryRing) 4.dp else 0.dp
    val ringModifier = when {
        hasStoryRing && !seenStory -> Modifier.border(ringWidth, StoryRingBrush, CircleShape)
        hasStoryRing && seenStory -> Modifier.border(
            2.dp,
            MaterialTheme.colorScheme.outline,
            CircleShape,
        )
        else -> Modifier
    }

    Box(
        modifier = Modifier
            .size(size + innerPadding * 2)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(ringModifier)
                .padding(innerPadding)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(CoralPrimary.copy(alpha = 0.85f), ElectricViolet.copy(alpha = 0.85f))
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            val presetDrawable = remember(presetKey) { ShowcaseCatalog.drawableForKey(presetKey) }
            when {
                avatarUrl.isNotBlank() -> {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Foto de perfil de $displayName",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                presetDrawable != null -> {
                    Image(
                        painter = painterResource(id = presetDrawable),
                        contentDescription = "Foto de perfil de $displayName",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                else -> {
                    val initials = displayName
                        .trim()
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifEmpty { "IV" }
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }

        if (showAddBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Adicionar ao story",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun DoubleTapHeartOverlay(visible: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (visible) 1.15f else 0.3f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "heartBurstScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.95f else 0f,
        label = "heartBurstAlpha",
    )
    if (alpha > 0.01f) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = modifier
                .size(92.dp)
                .scale(scale)
                .alpha(alpha),
        )
    }
}

fun formatCount(count: Long): String {
    val safe = max(0L, count)
    return if (safe >= 10_000L) {
        val k = safe / 1000.0
        String.format(Locale("pt", "BR"), "%.1f mil", k)
    } else {
        NumberFormat.getIntegerInstance(Locale("pt", "BR")).format(safe)
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "recentemente"
    val diffMs = max(0L, System.currentTimeMillis() - timestamp.toDate().time)
    val minutes = diffMs / 60_000L
    return when {
        minutes < 1L -> "agora mesmo"
        minutes < 60L -> "há ${minutes} min"
        minutes < 1_440L -> "há ${minutes / 60L} h"
        else -> "há ${minutes / 1_440L} d"
    }
}

fun sharePostText(context: Context, authorUsername: String, caption: String) {
    val body = buildString {
        append("Veja a publicação de @$authorUsername no InstaVibe")
        if (caption.isNotBlank()) {
            append(":\n\n\"")
            append(caption)
            append("\"")
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Compartilhar publicação"))
}
