package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorSummary
import com.example.data.model.FeedPost
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostCard
import com.example.ui.components.PostPhoto
import com.example.ui.components.StatColumn
import com.example.ui.theme.CoralPrimary
import com.example.viewmodel.InstaHomeData
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    homeState: UiState<InstaHomeData>,
    currentUserId: String,
    onNavigateCreatePost: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onSignOut: () -> Unit,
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
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var inspectedPostId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (homeState is UiState.Success) {
            val data = homeState.data
            val profile = data.myProfile
            val myPosts = remember(data.posts, currentUserId) {
                data.posts.filter { it.authorId == currentUserId }
            }
            val savedPosts = remember(data.posts) { data.posts.filter { it.savedByMe } }
            val likedPosts = remember(data.posts) { data.posts.filter { it.likedByMe } }

            // Top bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateCreatePost) {
                            Icon(Icons.Outlined.AddBox, contentDescription = "Nova publicação")
                        }
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("profile_menu_button"),
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Menu do perfil")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar perfil") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenEditProfile()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Sair da conta", color = CoralPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = null,
                                            tint = CoralPrimary,
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSignOut()
                                    },
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize(),
            ) {
                // Header info
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CreatorAvatar(
                            avatarUrl = profile.avatarUrl,
                            presetKey = "",
                            displayName = profile.displayName,
                            size = 80.dp,
                            hasStoryRing = true,
                        )
                        Spacer(Modifier.width(20.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StatColumn(label = "Publicações", value = myPosts.size.toString())
                            StatColumn(label = "Seguidores", value = "128")
                            StatColumn(label = "Seguindo", value = data.followingIds.size.toString())
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    if (profile.bio.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenEditProfile,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("edit_profile_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Editar perfil", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Siga @${profile.username} (${profile.displayName}) no InstaVibe!",
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "Compartilhar perfil"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("share_profile_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Compartilhar perfil", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Tabs
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Outlined.GridOn, contentDescription = "Suas publicações") },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Salvos") },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Curtidos") },
                    )
                }

                val activeList = when (selectedTab) {
                    0 -> myPosts
                    1 -> savedPosts
                    else -> likedPosts
                }

                if (activeList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val emptyText = when (selectedTab) {
                            0 -> "Você ainda não publicou fotos. Toque em Publicar para começar!"
                            1 -> "Nenhuma publicação salva ainda. Toque no marcador em qualquer foto do feed."
                            else -> "Nenhuma foto curtida ainda. Dê dois cliques nas fotos para curtir!"
                        }
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(activeList, key = { "${selectedTab}_${it.id}" }) { post ->
                            PostPhoto(
                                presetKey = post.presetKey,
                                imageData = post.imageData,
                                filter = post.filter,
                                contentDescription = post.caption,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clickable { inspectedPostId = post.id },
                            )
                        }
                    }
                }
            }

            val inspectedPost = inspectedPostId?.let { id -> data.posts.firstOrNull { it.id == id } }
            if (inspectedPost != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { inspectedPostId = null },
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
                                inspectedPostId = null
                                onOpenCreator(creator)
                            },
                            onEditPost = {
                                inspectedPostId = null
                                onEditPost(inspectedPost)
                            },
                            onDeletePost = {
                                inspectedPostId = null
                                onDeletePost(inspectedPost)
                            },
                        )
                    }
                }
            }
        }
    }
}
