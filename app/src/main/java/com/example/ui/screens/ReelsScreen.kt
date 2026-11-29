package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorSummary
import com.example.data.model.FeedPost
import com.example.data.model.ShowcaseCatalog
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.PostPhoto
import com.example.ui.components.formatCount
import com.example.ui.components.sharePostText
import com.example.ui.theme.CoralPrimary
import com.example.viewmodel.InstaHomeData
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun ReelsScreen(
    homeState: UiState<InstaHomeData>,
    currentUserId: String,
    onToggleLike: (FeedPost) -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onToggleSave: (FeedPost) -> Unit,
    onToggleFollow: (FeedPost) -> Unit,
    onOpenCreator: (CreatorSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (homeState is UiState.Success) {
            val posts = homeState.data.posts
            val pagerState = rememberPagerState(pageCount = { posts.size })

            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val post = posts[page]
                val isCurrentPage = pagerState.currentPage == page
                var showHeartBurst by remember { mutableStateOf(false) }

                LaunchedEffect(showHeartBurst) {
                    if (showHeartBurst) {
                        delay(650L)
                        showHeartBurst = false
                    }
                }

                val infiniteTransition = rememberInfiniteTransition(label = "reelMotion")
                val zoomScale by infiniteTransition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = if (isCurrentPage) 1.08f else 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 8500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "reelZoom",
                )

                val avatarPreset = ShowcaseCatalog.creators
                    .firstOrNull { it.userId == post.authorId }
                    ?.avatarPresetKey
                    .orEmpty()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(post.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    showHeartBurst = true
                                    onDoubleTapLike(post)
                                }
                            )
                        },
                ) {
                    PostPhoto(
                        presetKey = post.presetKey,
                        imageData = post.imageData,
                        filter = post.filter,
                        contentDescription = "Reel de ${post.authorUsername}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                            },
                    )

                    // Top & bottom atmospheric scrims
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                                )
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                )
                            ),
                    )

                    Text(
                        text = "Reels",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    )

                    // Right action rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { onToggleLike(post) }) {
                                Icon(
                                    imageVector = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Curtir",
                                    tint = if (post.likedByMe) CoralPrimary else Color.White,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = formatCount(post.displayLikesCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { onOpenComments(post) }) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Comentar",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = post.baseCommentsCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }

                        IconButton(onClick = { onToggleSave(post) }) {
                            Icon(
                                imageVector = if (post.savedByMe) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Salvar",
                                tint = if (post.savedByMe) CoralPrimary else Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        IconButton(onClick = { sharePostText(context, post.authorUsername, post.caption) }) {
                            Icon(
                                imageVector = Icons.Outlined.Send,
                                contentDescription = "Compartilhar",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    // Bottom creator info & caption
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.78f)
                            .padding(start = 16.dp, bottom = 26.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CreatorAvatar(
                                avatarUrl = post.authorAvatarUrl,
                                presetKey = avatarPreset,
                                displayName = post.authorDisplayName,
                                size = 36.dp,
                                hasStoryRing = true,
                                onClick = {
                                    val creator = homeState.data.creators[post.authorId] ?: CreatorSummary(
                                        userId = post.authorId,
                                        username = post.authorUsername,
                                        displayName = post.authorDisplayName,
                                        bio = "",
                                        avatarUrl = post.authorAvatarUrl,
                                        followersCount = 120L,
                                        followingCount = 45L,
                                    )
                                    onOpenCreator(creator)
                                },
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = post.authorUsername,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            if (post.authorId != currentUserId) {
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleFollow(post) },
                                    color = Color.White.copy(alpha = if (post.followedByMe) 0.25f else 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = if (post.followedByMe) "Seguindo" else "Seguir",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        if (post.caption.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = post.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Áudio original • ${post.authorUsername}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    DoubleTapHeartOverlay(
                        visible = showHeartBurst,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}
