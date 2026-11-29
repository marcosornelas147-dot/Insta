package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.InstaRepository
import com.example.data.model.CreatorSummary
import com.example.data.model.FeedPost
import com.example.ui.components.ActivitySheet
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.CreatorProfileSheet
import com.example.ui.components.EditPostDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.StoryViewerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.viewmodel.InstaViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_FEED = "feed"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_CREATE = "create"
const val ROUTE_REELS = "reels"
const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val InstaTabs = listOf(
    NavTab(ROUTE_FEED, "Início", Icons.Rounded.Home, Icons.Outlined.Home, "tab_feed"),
    NavTab(ROUTE_EXPLORE, "Explorar", Icons.Rounded.Explore, Icons.Outlined.Explore, "tab_explore"),
    NavTab(ROUTE_CREATE, "Publicar", Icons.Rounded.AddBox, Icons.Outlined.AddBox, "tab_create"),
    NavTab(ROUTE_REELS, "Reels", Icons.Rounded.Movie, Icons.Outlined.Movie, "tab_reels"),
    NavTab(ROUTE_PROFILE, "Perfil", Icons.Rounded.Person, Icons.Outlined.Person, "tab_profile"),
)

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope,
        )
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        key(user.uid) {
            MainShell(
                currentUserId = user.uid,
                currentUser = user,
                onSignOut = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun MainShell(
    currentUserId: String,
    currentUser: FirebaseUser,
    onSignOut: () -> Unit,
) {
    val viewModel: InstaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY ausente em CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                InstaViewModel(
                    repository = InstaRepository(db),
                    currentUserId = currentUserId,
                    currentUser = currentUser,
                )
            }
        },
    )

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val activeCommentPost by viewModel.activeCommentPost.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    var createStoryInitial by remember { mutableStateOf(false) }
    var storyStartIndex by remember { mutableStateOf<Int?>(null) }
    var inspectedCreator by remember { mutableStateOf<CreatorSummary?>(null) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var postBeingEdited by remember { mutableStateOf<FeedPost?>(null) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    fun navigateToTab(route: String, storyMode: Boolean = false) {
        createStoryInitial = storyMode
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        InstaTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        InstaTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FEED,
                    ) {
                        composable(ROUTE_FEED) {
                            FeedScreen(
                                homeState = homeState,
                                currentUserId = currentUserId,
                                onOpenActivity = { showActivitySheet = true },
                                onNavigateCreatePost = { navigateToTab(ROUTE_CREATE, storyMode = false) },
                                onNavigateCreateStory = { navigateToTab(ROUTE_CREATE, storyMode = true) },
                                onOpenStory = { idx -> storyStartIndex = idx },
                                onToggleLike = viewModel::toggleLike,
                                onDoubleTapLike = viewModel::ensureLiked,
                                onOpenComments = viewModel::openComments,
                                onToggleSave = viewModel::toggleSave,
                                onToggleFollow = { post ->
                                    viewModel.toggleFollow(post.authorId, post.authorUsername, post.followedByMe)
                                },
                                onOpenCreator = { creator -> inspectedCreator = creator },
                                onEditPost = { post -> postBeingEdited = post },
                                onDeletePost = { post -> viewModel.deletePost(post.id) },
                            )
                        }

                        composable(ROUTE_EXPLORE) {
                            ExploreScreen(
                                homeState = homeState,
                                currentUserId = currentUserId,
                                onToggleLike = viewModel::toggleLike,
                                onDoubleTapLike = viewModel::ensureLiked,
                                onOpenComments = viewModel::openComments,
                                onToggleSave = viewModel::toggleSave,
                                onToggleFollow = { post ->
                                    viewModel.toggleFollow(post.authorId, post.authorUsername, post.followedByMe)
                                },
                                onOpenCreator = { creator -> inspectedCreator = creator },
                                onEditPost = { post -> postBeingEdited = post },
                                onDeletePost = { post -> viewModel.deletePost(post.id) },
                            )
                        }

                        composable(ROUTE_CREATE) {
                            CreatePostScreen(
                                isStoryInitialMode = createStoryInitial,
                                isPublishing = isPublishing,
                                onPublishPost = { caption, location, category, presetKey, imageData, filter ->
                                    viewModel.publishPost(
                                        caption = caption,
                                        location = location,
                                        category = category,
                                        presetKey = presetKey,
                                        imageData = imageData,
                                        filter = filter,
                                        onComplete = { navigateToTab(ROUTE_FEED) },
                                    )
                                },
                                onPublishStory = { caption, presetKey, imageData ->
                                    viewModel.publishStory(
                                        caption = caption,
                                        presetKey = presetKey,
                                        imageData = imageData,
                                        onComplete = { navigateToTab(ROUTE_FEED) },
                                    )
                                },
                            )
                        }

                        composable(ROUTE_REELS) {
                            ReelsScreen(
                                homeState = homeState,
                                currentUserId = currentUserId,
                                onToggleLike = viewModel::toggleLike,
                                onDoubleTapLike = viewModel::ensureLiked,
                                onOpenComments = viewModel::openComments,
                                onToggleSave = viewModel::toggleSave,
                                onToggleFollow = { post ->
                                    viewModel.toggleFollow(post.authorId, post.authorUsername, post.followedByMe)
                                },
                                onOpenCreator = { creator -> inspectedCreator = creator },
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                homeState = homeState,
                                currentUserId = currentUserId,
                                onNavigateCreatePost = { navigateToTab(ROUTE_CREATE, storyMode = false) },
                                onOpenEditProfile = { showEditProfileDialog = true },
                                onSignOut = onSignOut,
                                onToggleLike = viewModel::toggleLike,
                                onDoubleTapLike = viewModel::ensureLiked,
                                onOpenComments = viewModel::openComments,
                                onToggleSave = viewModel::toggleSave,
                                onToggleFollow = { post ->
                                    viewModel.toggleFollow(post.authorId, post.authorUsername, post.followedByMe)
                                },
                                onOpenCreator = { creator -> inspectedCreator = creator },
                                onEditPost = { post -> postBeingEdited = post },
                                onDeletePost = { post -> viewModel.deletePost(post.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    // Overlays & Modal Sheets
    val commentPost = activeCommentPost
    if (commentPost != null) {
        CommentsBottomSheet(
            post = commentPost,
            comments = commentsState,
            onDismiss = viewModel::closeComments,
            onSendComment = { text -> viewModel.addComment(commentPost, text) },
        )
    }

    val successData = (homeState as? UiState.Success)?.data
    val sIndex = storyStartIndex
    if (sIndex != null && successData != null && successData.stories.isNotEmpty()) {
        StoryViewerDialog(
            stories = successData.stories,
            initialIndex = sIndex,
            onStorySeen = viewModel::markStorySeen,
            onDismiss = { storyStartIndex = null },
        )
    }

    val creatorModal = inspectedCreator
    if (creatorModal != null && successData != null) {
        val creatorPosts = successData.posts.filter { it.authorId == creatorModal.userId }
        val isFollowing = creatorModal.userId in successData.followingIds
        CreatorProfileSheet(
            creator = creatorModal,
            creatorPosts = creatorPosts,
            isFollowing = isFollowing,
            isSelf = creatorModal.userId == currentUserId,
            onToggleFollow = {
                viewModel.toggleFollow(creatorModal.userId, creatorModal.username, isFollowing)
            },
            onSelectPost = { post ->
                inspectedCreator = null
                viewModel.openComments(post)
            },
            onDismiss = { inspectedCreator = null },
        )
    }

    if (showActivitySheet && successData != null) {
        ActivitySheet(
            likedPosts = successData.posts.filter { it.likedByMe },
            savedPosts = successData.posts.filter { it.savedByMe },
            followingCreators = successData.followingIds.mapNotNull { successData.creators[it] },
            onSelectPost = { post ->
                showActivitySheet = false
                viewModel.openComments(post)
            },
            onDismiss = { showActivitySheet = false },
        )
    }

    if (showEditProfileDialog && successData != null) {
        EditProfileDialog(
            profile = successData.myProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, username, bio ->
                showEditProfileDialog = false
                viewModel.updateProfile(name, username, bio)
            },
        )
    }

    val editingPost = postBeingEdited
    if (editingPost != null) {
        EditPostDialog(
            post = editingPost,
            onDismiss = { postBeingEdited = null },
            onSave = { newCaption, newLocation ->
                postBeingEdited = null
                viewModel.updatePostCaption(editingPost.id, newCaption, newLocation)
            },
        )
    }
}
