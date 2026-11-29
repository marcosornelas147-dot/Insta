package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorSummary
import com.example.data.model.FeedPost
import com.example.data.model.ShowcaseCatalog
import com.example.data.model.StoryCard
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.PacificoFontFamily
import com.example.viewmodel.InstaHomeData
import com.example.viewmodel.UiState

@Composable
fun FeedScreen(
    homeState: UiState<InstaHomeData>,
    currentUserId: String,
    onOpenActivity: () -> Unit,
    onNavigateCreatePost: () -> Unit,
    onNavigateCreateStory: () -> Unit,
    onOpenStory: (Int) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onToggleSave: (FeedPost) -> Unit,
    onToggleFollow: (FeedPost) -> Unit,
    onOpenCreator: (CreatorSummary) -> Unit,
    onEditPost: (FeedPost) -> Unit,
    onDeletePost: (FeedPost) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Instagram-style Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "InstaVibe",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = PacificoFontFamily,
                            brush = Brush.horizontalGradient(
                                listOf(AmberGold, CoralPrimary, ElectricViolet)
                            ),
                        ),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNavigateCreatePost,
                            modifier = Modifier.testTag("feed_create_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddBox,
                                contentDescription = "Nova publicação",
                            )
                        }
                        IconButton(
                            onClick = onOpenActivity,
                            modifier = Modifier.testTag("feed_activity_button"),
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Atividade",
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CoralPrimary),
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            }
        }

        when (homeState) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = homeState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            is UiState.Success -> {
                val data = homeState.data
                val myStoryIndex = data.stories.indexOfFirst { it.authorId == currentUserId }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    // Stories tray
                    item(key = "stories_tray") {
                        StoriesTray(
                            myDisplayName = data.myProfile.displayName,
                            myAvatarUrl = data.myProfile.avatarUrl,
                            hasMyStory = myStoryIndex >= 0,
                            stories = data.stories,
                            onYourStoryClick = {
                                if (myStoryIndex >= 0) onOpenStory(myStoryIndex)
                                else onNavigateCreateStory()
                            },
                            onStoryClick = onOpenStory,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    }

                    items(data.posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = currentUserId,
                            onToggleLike = { onToggleLike(post) },
                            onDoubleTapLike = { onDoubleTapLike(post) },
                            onOpenComments = { onOpenComments(post) },
                            onToggleSave = { onToggleSave(post) },
                            onToggleFollow = { onToggleFollow(post) },
                            onAuthorClick = {
                                val creator = data.creators[post.authorId] ?: CreatorSummary(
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
                            onEditPost = { onEditPost(post) },
                            onDeletePost = { onDeletePost(post) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoriesTray(
    myDisplayName: String,
    myAvatarUrl: String,
    hasMyStory: Boolean,
    stories: List<StoryCard>,
    onYourStoryClick: () -> Unit,
    onStoryClick: (Int) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "your_story") {
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .clickable(onClick = onYourStoryClick)
                        .testTag("your_story_item"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CreatorAvatar(
                        avatarUrl = myAvatarUrl,
                        presetKey = "",
                        displayName = myDisplayName,
                        size = 64.dp,
                        hasStoryRing = hasMyStory,
                        seenStory = false,
                        showAddBadge = !hasMyStory,
                        onClick = onYourStoryClick,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Seu story",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            itemsIndexed(stories, key = { _, s -> s.id }) { index, story ->
                val avatarPreset = ShowcaseCatalog.creators
                    .firstOrNull { it.userId == story.authorId }
                    ?.avatarPresetKey
                    .orEmpty()
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .clickable { onStoryClick(index) }
                        .testTag("story_item_${story.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CreatorAvatar(
                        avatarUrl = story.authorAvatarUrl,
                        presetKey = avatarPreset,
                        displayName = story.authorUsername,
                        size = 64.dp,
                        hasStoryRing = true,
                        seenStory = story.seen,
                        onClick = { onStoryClick(index) },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = story.authorUsername,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
