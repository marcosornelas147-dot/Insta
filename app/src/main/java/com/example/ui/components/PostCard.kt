package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedPost
import com.example.data.model.ShowcaseCatalog
import com.example.ui.theme.CoralPrimary
import kotlinx.coroutines.delay

@Composable
fun PostCard(
    post: FeedPost,
    currentUserId: String,
    onToggleLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleFollow: () -> Unit,
    onAuthorClick: () -> Unit,
    onEditPost: () -> Unit,
    onDeletePost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showHeartOverlay by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val isOwnPost = post.authorId == currentUserId

    LaunchedEffect(showHeartOverlay) {
        if (showHeartOverlay) {
            delay(650L)
            showHeartOverlay = false
        }
    }

    val likeColor by animateColorAsState(
        targetValue = if (post.likedByMe) CoralPrimary else MaterialTheme.colorScheme.onSurface,
        label = "likeTint",
    )
    val likeScale by animateFloatAsState(
        targetValue = if (post.likedByMe) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeScale",
    )

    val creatorPresetKey = remember(post.authorId) {
        ShowcaseCatalog.creators.firstOrNull { it.userId == post.authorId }?.avatarPresetKey.orEmpty()
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CreatorAvatar(
                    avatarUrl = post.authorAvatarUrl,
                    presetKey = creatorPresetKey,
                    displayName = post.authorDisplayName,
                    size = 36.dp,
                    hasStoryRing = true,
                    seenStory = false,
                    onClick = onAuthorClick,
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick),
                ) {
                    Text(
                        text = post.authorUsername,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (post.location.isNotBlank()) {
                        Text(
                            text = post.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!isOwnPost && !post.followedByMe) {
                    TextButton(
                        onClick = onToggleFollow,
                        modifier = Modifier.testTag("follow_button_${post.id}"),
                    ) {
                        Text(
                            text = "Seguir",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("post_menu_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Opções da publicação",
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        if (isOwnPost && !post.showcasePost) {
                            DropdownMenuItem(
                                text = { Text("Editar legenda") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEditPost()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir publicação", color = CoralPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralPrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeletePost()
                                },
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(if (post.followedByMe) "Deixar de seguir" else "Seguir @${post.authorUsername}") },
                                onClick = {
                                    menuExpanded = false
                                    onToggleFollow()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (post.savedByMe) "Remover dos salvos" else "Salvar publicação") },
                                onClick = {
                                    menuExpanded = false
                                    onToggleSave()
                                },
                            )
                        }
                    }
                }
            }

            // Media
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .pointerInput(post.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                showHeartOverlay = true
                                onDoubleTapLike()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                PostPhoto(
                    presetKey = post.presetKey,
                    imageData = post.imageData,
                    filter = post.filter,
                    contentDescription = "Foto publicada por ${post.authorUsername}",
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                )

                if (post.filter.name != "NORMAL") {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = post.filter.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                DoubleTapHeartOverlay(visible = showHeartOverlay)
            }

            // Actions row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("like_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (post.likedByMe) "Descurtir" else "Curtir",
                            tint = likeColor,
                            modifier = Modifier
                                .size(26.dp)
                                .scale(likeScale),
                        )
                    }
                    IconButton(
                        onClick = onOpenComments,
                        modifier = Modifier.testTag("comment_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comentar",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    IconButton(
                        onClick = { sharePostText(context, post.authorUsername, post.caption) },
                        modifier = Modifier.testTag("share_button_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = "Compartilhar",
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_button_${post.id}"),
                ) {
                    Icon(
                        imageVector = if (post.savedByMe) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (post.savedByMe) "Remover dos salvos" else "Salvar publicação",
                        tint = if (post.savedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }

            // Likes & caption
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
            ) {
                Text(
                    text = "${formatCount(post.displayLikesCount)} curtidas",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (post.caption.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(post.authorUsername)
                            }
                            append("  ")
                            append(post.caption)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (post.baseCommentsCount > 0L) {
                        "Ver comentários (${post.baseCommentsCount})"
                    } else {
                        "Adicionar um comentário…"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 4.dp),
                )
                Text(
                    text = if (post.showcasePost) "em destaque" else formatRelativeTime(post.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        }
    }
}
