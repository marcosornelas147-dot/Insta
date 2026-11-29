package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InstaRepository
import com.example.data.model.CreatorSummary
import com.example.data.model.FeedPost
import com.example.data.model.FirestoreComment
import com.example.data.model.FirestorePost
import com.example.data.model.FirestoreStory
import com.example.data.model.PhotoFilter
import com.example.data.model.PublicProfile
import com.example.data.model.ShowcaseCatalog
import com.example.data.model.StoryCard
import com.example.data.model.UserPrivateProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class InstaHomeData(
    val myProfile: UserPrivateProfile,
    val posts: List<FeedPost>,
    val stories: List<StoryCard>,
    val creators: Map<String, CreatorSummary>,
    val likedPostIds: Set<String>,
    val savedPostIds: Set<String>,
    val followingIds: Set<String>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class InstaViewModel(
    private val repository: InstaRepository,
    private val currentUserId: String,
    currentUser: FirebaseUser?,
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _activeCommentPost = MutableStateFlow<FeedPost?>(null)
    val activeCommentPost: StateFlow<FeedPost?> = _activeCommentPost.asStateFlow()

    private val _seenStoryIds = MutableStateFlow<Set<String>>(emptySet())

    init {
        if (currentUser != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(currentUser)
            }
        }
    }

    private fun <T> Flow<T>.unwrapFirestoreErrors(errorMsg: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorMsg, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: errorMsg))
            }

    private val rawFeedBundle = combine(
        repository.observeMyProfile(currentUserId),
        repository.observePublicPosts(),
        repository.observePublicStories(),
        repository.observePublicProfiles(),
        repository.observeLikedPostIds(currentUserId),
    ) { profile, posts, stories, publicProfiles, likedIds ->
        RawBundleA(profile, posts, stories, publicProfiles, likedIds)
    }

    private val rawPrefBundle = combine(
        repository.observeSavedPostIds(currentUserId),
        repository.observeFollowingIds(currentUserId),
        _seenStoryIds,
    ) { savedIds, followingIds, seenStories ->
        RawBundleB(savedIds, followingIds, seenStories)
    }

    val homeState: StateFlow<UiState<InstaHomeData>> =
        combine(rawFeedBundle, rawPrefBundle) { a, b ->
            val fallbackProfile = UserPrivateProfile(
                id = currentUserId,
                userId = currentUserId,
                username = "voce_${currentUserId.take(5).lowercase()}",
                displayName = "Você",
                bio = "Compartilhando momentos no InstaVibe ✨",
            )
            val resolvedProfile = a.profile ?: fallbackProfile

            val creatorMap = buildMap<String, CreatorSummary> {
                ShowcaseCatalog.creators.forEach { put(it.userId, it) }
                a.publicProfiles.forEach { pub ->
                    put(
                        pub.userId,
                        CreatorSummary(
                            userId = pub.userId,
                            username = pub.username,
                            displayName = pub.displayName,
                            bio = pub.bio,
                            avatarUrl = pub.avatarUrl,
                            followersCount = pub.followersCount,
                            followingCount = pub.followingCount,
                        )
                    )
                }
                put(
                    currentUserId,
                    CreatorSummary(
                        userId = currentUserId,
                        username = resolvedProfile.username,
                        displayName = resolvedProfile.displayName,
                        bio = resolvedProfile.bio,
                        avatarUrl = resolvedProfile.avatarUrl,
                        followersCount = 128L,
                        followingCount = b.followingIds.size.toLong(),
                    )
                )
            }

            val livePosts = a.posts.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                .map { it.toFeedPost(showcase = false, a.likedIds, b.savedIds, b.followingIds) }
            val curatedPosts = ShowcaseCatalog.showcasePosts
                .map { it.toFeedPost(showcase = true, a.likedIds, b.savedIds, b.followingIds) }

            val liveStories = a.stories.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                .map { s ->
                    StoryCard(
                        id = s.id,
                        authorId = s.authorId,
                        authorUsername = s.authorUsername,
                        authorAvatarUrl = s.authorAvatarUrl,
                        caption = s.caption,
                        presetKey = s.presetKey,
                        imageData = s.imageData,
                        createdAt = s.createdAt,
                        showcaseStory = false,
                        seen = s.id in b.seenStories,
                    )
                }
            val curatedStories = ShowcaseCatalog.showcaseStories.map { s ->
                s.copy(seen = s.id in b.seenStories)
            }

            InstaHomeData(
                myProfile = resolvedProfile,
                posts = livePosts + curatedPosts,
                stories = liveStories + curatedStories,
                creators = creatorMap,
                likedPostIds = a.likedIds,
                savedPostIds = b.savedIds,
                followingIds = b.followingIds,
            )
        }
            .unwrapFirestoreErrors("Não foi possível carregar o feed")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val commentsState: StateFlow<List<FirestoreComment>> =
        _activeCommentPost.flatMapLatest { post ->
            if (post == null) {
                flowOf(emptyList())
            } else {
                repository.observeComments(post.id, post.showcasePost, currentUserId)
                    .map { comments ->
                        val seed = if (post.showcasePost) {
                            ShowcaseCatalog.showcaseSeedComments[post.id].orEmpty()
                        } else {
                            emptyList()
                        }
                        seed + comments.sortedBy { it.createdAt ?: Timestamp(0, 0) }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Failed to observe comments", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    fun openComments(post: FeedPost) {
        _activeCommentPost.value = post
    }

    fun closeComments() {
        _activeCommentPost.value = null
    }

    fun markStorySeen(storyId: String) {
        _seenStoryIds.value = _seenStoryIds.value + storyId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleLike(post: FeedPost) {
        viewModelScope.launch {
            val result = repository.toggleLike(post, shouldLike = !post.likedByMe)
            result.onFailure {
                _statusMessage.value = "Não foi possível atualizar a curtida."
            }
        }
    }

    fun ensureLiked(post: FeedPost) {
        if (!post.likedByMe) {
            toggleLike(post)
        }
    }

    fun toggleSave(post: FeedPost) {
        viewModelScope.launch {
            val shouldSave = !post.savedByMe
            val result = repository.toggleSave(post.id, shouldSave = shouldSave)
            result.onSuccess {
                _statusMessage.value = if (shouldSave) "Salvo na sua coleção" else "Removido dos salvos"
            }.onFailure {
                _statusMessage.value = "Erro ao salvar publicação."
            }
        }
    }

    fun toggleFollow(targetUserId: String, targetUsername: String, currentlyFollowing: Boolean) {
        if (targetUserId == currentUserId) return
        viewModelScope.launch {
            val shouldFollow = !currentlyFollowing
            val result = repository.toggleFollow(targetUserId, targetUsername, shouldFollow)
            result.onSuccess {
                _statusMessage.value = if (shouldFollow) {
                    "Você começou a seguir @$targetUsername"
                } else {
                    "Você deixou de seguir @$targetUsername"
                }
            }.onFailure {
                _statusMessage.value = "Não foi possível atualizar o perfil seguido."
            }
        }
    }

    fun addComment(post: FeedPost, text: String) {
        val currentData = (homeState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.addComment(
                post = post,
                authorUsername = currentData.myProfile.username,
                authorAvatarUrl = currentData.myProfile.avatarUrl,
                text = text,
            )
            result.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Erro ao enviar comentário."
            }
        }
    }

    fun publishPost(
        caption: String,
        location: String,
        category: String,
        presetKey: String?,
        imageData: String?,
        filter: PhotoFilter,
        onComplete: () -> Unit,
    ) {
        val currentData = (homeState.value as? UiState.Success)?.data ?: return
        if (_isPublishing.value) return
        viewModelScope.launch {
            _isPublishing.value = true
            val result = repository.createPost(
                authorUsername = currentData.myProfile.username,
                authorDisplayName = currentData.myProfile.displayName,
                authorAvatarUrl = currentData.myProfile.avatarUrl,
                caption = caption,
                location = location,
                category = category,
                presetKey = presetKey,
                imageData = imageData,
                filter = filter,
            )
            _isPublishing.value = false
            result.onSuccess {
                _statusMessage.value = "Publicação compartilhada no feed!"
                onComplete()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Não foi possível publicar."
            }
        }
    }

    fun publishStory(
        caption: String,
        presetKey: String?,
        imageData: String?,
        onComplete: () -> Unit,
    ) {
        val currentData = (homeState.value as? UiState.Success)?.data ?: return
        if (_isPublishing.value) return
        viewModelScope.launch {
            _isPublishing.value = true
            val result = repository.createStory(
                authorUsername = currentData.myProfile.username,
                authorAvatarUrl = currentData.myProfile.avatarUrl,
                caption = caption,
                presetKey = presetKey,
                imageData = imageData,
            )
            _isPublishing.value = false
            result.onSuccess {
                _statusMessage.value = "Story publicado!"
                onComplete()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Não foi possível publicar o story."
            }
        }
    }

    fun updatePostCaption(postId: String, caption: String, location: String) {
        viewModelScope.launch {
            repository.updatePostCaption(postId, caption, location)
                .onSuccess { _statusMessage.value = "Publicação atualizada." }
                .onFailure { _statusMessage.value = "Erro ao editar publicação." }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _statusMessage.value = "Publicação excluída." }
                .onFailure { _statusMessage.value = "Erro ao excluir publicação." }
        }
    }

    fun updateProfile(displayName: String, username: String, bio: String) {
        viewModelScope.launch {
            repository.updateMyProfile(displayName, username, bio)
                .onSuccess { _statusMessage.value = "Perfil atualizado!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Erro ao atualizar perfil." }
        }
    }

    private fun FirestorePost.toFeedPost(
        showcase: Boolean,
        likedIds: Set<String>,
        savedIds: Set<String>,
        followingIds: Set<String>,
    ): FeedPost = FeedPost(
        id = id,
        authorId = authorId,
        authorUsername = authorUsername,
        authorDisplayName = authorDisplayName,
        authorAvatarUrl = authorAvatarUrl,
        caption = caption,
        location = location,
        category = category,
        presetKey = presetKey,
        imageData = imageData,
        filter = PhotoFilter.fromRaw(filterName),
        baseLikesCount = likesCount,
        baseCommentsCount = commentsCount,
        createdAt = createdAt,
        showcasePost = showcase,
        likedByMe = id in likedIds,
        savedByMe = id in savedIds,
        followedByMe = authorId in followingIds,
    )

    private data class RawBundleA(
        val profile: UserPrivateProfile?,
        val posts: List<FirestorePost>,
        val stories: List<FirestoreStory>,
        val publicProfiles: List<PublicProfile>,
        val likedIds: Set<String>,
    )

    private data class RawBundleB(
        val savedIds: Set<String>,
        val followingIds: Set<String>,
        val seenStories: Set<String>,
    )

    private companion object {
        const val TAG = "InstaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
