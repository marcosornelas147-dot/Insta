package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorSummary
import com.example.data.model.FeedPost
import com.example.ui.components.PostCard
import com.example.ui.components.PostPhoto
import com.example.viewmodel.InstaHomeData
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    homeState: UiState<InstaHomeData>,
    currentUserId: String,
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
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tudo") }
    var selectedPostId by remember { mutableStateOf<String?>(null) }

    val categories = remember { listOf("Tudo", "Viagem", "Café", "Urbano", "Natureza", "Geral") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar fotos, pessoas ou locais…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input"),
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                    )
                }
            }
        }

        if (homeState is UiState.Success) {
            val data = homeState.data
            val filtered = remember(data.posts, query, selectedCategory) {
                data.posts.filter { post ->
                    val matchesCategory = selectedCategory == "Tudo" ||
                        post.category.equals(selectedCategory, ignoreCase = true)
                    val q = query.trim()
                    val matchesQuery = q.isEmpty() ||
                        post.authorUsername.contains(q, ignoreCase = true) ||
                        post.caption.contains(q, ignoreCase = true) ||
                        post.location.contains(q, ignoreCase = true) ||
                        post.category.contains(q, ignoreCase = true)
                    matchesCategory && matchesQuery
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Nenhuma publicação encontrada para \"$query\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.id }) { post ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clickable { selectedPostId = post.id }
                                .testTag("explore_tile_${post.id}"),
                        ) {
                            PostPhoto(
                                presetKey = post.presetKey,
                                imageData = post.imageData,
                                filter = post.filter,
                                contentDescription = "Publicação de ${post.authorUsername}",
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.55f),
                            ) {
                                Text(
                                    text = post.category,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            val inspectedPost = selectedPostId?.let { id -> data.posts.firstOrNull { it.id == id } }
            if (inspectedPost != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { selectedPostId = null },
                    sheetState = sheetState,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding(),
                    ) {
                        PostCard(
                            post = inspectedPost,
                            currentUserId = currentUserId,
                            onToggleLike = { onToggleLike(inspectedPost) },
                            onDoubleTapLike = { onDoubleTapLike(inspectedPost) },
                            onOpenComments = { onOpenComments(inspectedPost) },
                            onToggleSave = { onToggleSave(inspectedPost) },
                            onToggleFollow = { onToggleFollow(inspectedPost) },
                            onAuthorClick = {
                                val creator = data.creators[inspectedPost.authorId] ?: CreatorSummary(
                                    userId = inspectedPost.authorId,
                                    username = inspectedPost.authorUsername,
                                    displayName = inspectedPost.authorDisplayName,
                                    bio = "",
                                    avatarUrl = inspectedPost.authorAvatarUrl,
                                    followersCount = 120L,
                                    followingCount = 45L,
                                )
                                selectedPostId = null
                                onOpenCreator(creator)
                            },
                            onEditPost = {
                                selectedPostId = null
                                onEditPost(inspectedPost)
                            },
                            onDeletePost = {
                                selectedPostId = null
                                onDeletePost(inspectedPost)
                            },
                        )
                    }
                }
            }
        }
    }
}
