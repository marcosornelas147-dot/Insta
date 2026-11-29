package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.FeedPost
import com.example.data.model.FirestoreComment
import com.example.data.model.FirestorePost
import com.example.data.model.FirestoreStory
import com.example.data.model.PhotoFilter
import com.example.data.model.PublicProfile
import com.example.data.model.UserFollowRef
import com.example.data.model.UserPostRef
import com.example.data.model.UserPrivateProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class InstaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")

    private fun sanitizeHandle(raw: String, fallbackUid: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(24)
        return if (cleaned.length >= 3) cleaned else "user_${fallbackUid.take(6).lowercase()}"
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val privatePath = "users/$uid"
        return try {
            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val existingPrivate = privateRef.get().await()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Explorador")
                .take(60)
            val defaultHandle = sanitizeHandle(
                user.email?.substringBefore("@") ?: displayName,
                uid
            )
            val avatarUrl = user.photoUrl?.toString()?.take(500).orEmpty()

            if (!existingPrivate.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "username" to defaultHandle,
                    "displayName" to displayName,
                    "bio" to "Compartilhando momentos no InstaVibe ✨",
                    "avatarUrl" to avatarUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                privateRef.set(privatePayload).await()
            }

            val existingPublic = publicRef.get().await()
            if (!existingPublic.exists()) {
                val existingUsername = existingPrivate.getString("username") ?: defaultHandle
                val existingDisplay = existingPrivate.getString("displayName") ?: displayName
                val existingBio = existingPrivate.getString("bio") ?: "Compartilhando momentos no InstaVibe ✨"
                val publicPayload = mapOf(
                    "userId" to uid,
                    "username" to existingUsername,
                    "displayName" to existingDisplay,
                    "bio" to existingBio,
                    "avatarUrl" to avatarUrl,
                    "visibility" to "public",
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "postsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                publicRef.set(publicPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, privatePath)
            Result.failure(e)
        }
    }

    suspend fun updateMyProfile(
        displayName: String,
        username: String,
        bio: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanDisplay = displayName.trim().take(60)
            val cleanHandle = sanitizeHandle(username.trim(), activeUid).take(30)
            val cleanBio = bio.trim().take(200)
            require(cleanDisplay.isNotEmpty()) { "O nome não pode ficar vazio." }
            require(cleanHandle.length >= 2) { "O @usuário precisa ter ao menos 2 caracteres." }

            val batch = db.batch()
            batch.update(
                db.collection("users").document(activeUid),
                mapOf(
                    "displayName" to cleanDisplay,
                    "username" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("public_profiles").document(activeUid),
                mapOf(
                    "displayName" to cleanDisplay,
                    "username" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(userId: String): Flow<UserPrivateProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserPrivateProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "public_profiles", uid)
                    throw error
                }
        )
    }

    fun observePublicPosts(): Flow<List<FirestorePost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FirestorePost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "posts", uid)
                    throw error
                }
        )
    }

    fun observePublicStories(): Flow<List<FirestoreStory>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FirestoreStory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "stories", uid)
                    throw error
                }
        )
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("liked_posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserPostRef::class.java).map { it.postId.ifBlank { it.id } }.toSet()
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, "users/$userId/liked_posts", userId)
                throw error
            }

    fun observeSavedPostIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("saved_posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserPostRef::class.java).map { it.postId.ifBlank { it.id } }.toSet()
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, "users/$userId/saved_posts", userId)
                throw error
            }

    fun observeFollowingIds(userId: String): Flow<Set<String>> =
        db.collection("users").document(userId).collection("following")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserFollowRef::class.java)
                    .map { it.targetUserId.ifBlank { it.id } }
                    .toSet()
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, "users/$userId/following", userId)
                throw error
            }

    fun observeComments(postId: String, showcasePost: Boolean, userId: String): Flow<List<FirestoreComment>> =
        if (showcasePost) {
            db.collection("users").document(userId).collection("showcase_comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FirestoreComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.postId == postId }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "users/$userId/showcase_comments", userId)
                    throw error
                }
        } else {
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FirestoreComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, "posts/$postId/comments", userId)
                    throw error
                }
        }

    suspend fun createPost(
        authorUsername: String,
        authorDisplayName: String,
        authorAvatarUrl: String,
        caption: String,
        location: String,
        category: String,
        presetKey: String?,
        imageData: String?,
        filter: PhotoFilter,
    ): Result<Unit> {
        var docPath = "posts"
        return try {
            val uid = requireUserId()
            require(!presetKey.isNullOrBlank() || !imageData.isNullOrBlank()) {
                "Selecione uma foto ou imagem da galeria."
            }
            val docRef = db.collection("posts").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorUsername" to authorUsername.take(30).ifBlank { "user_${uid.take(6)}" },
                "authorDisplayName" to authorDisplayName.take(60).ifBlank { "Explorador" },
                "caption" to caption.trim().take(500),
                "category" to category.trim().take(40).ifBlank { "Geral" },
                "filterName" to filter.name,
                "visibility" to "public",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (authorAvatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = authorAvatarUrl.take(500)
            }
            if (location.trim().isNotEmpty()) {
                payload["location"] = location.trim().take(80)
            }
            if (!presetKey.isNullOrBlank()) {
                payload["presetKey"] = presetKey.take(60)
            }
            if (!imageData.isNullOrBlank()) {
                require(imageData.length <= 400_000) { "A imagem excede o limite permitido." }
                payload["imageData"] = imageData
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePostCaption(postId: String, caption: String, location: String): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "ID da publicação inválido." }
            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "caption" to caption.trim().take(500),
                        "location" to location.trim().take(80),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "ID da publicação inválido." }
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        authorUsername: String,
        authorAvatarUrl: String,
        caption: String,
        presetKey: String?,
        imageData: String?,
    ): Result<Unit> {
        var docPath = "stories"
        return try {
            val uid = requireUserId()
            require(!presetKey.isNullOrBlank() || !imageData.isNullOrBlank()) {
                "Escolha uma imagem para o seu story."
            }
            val docRef = db.collection("stories").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorUsername" to authorUsername.take(30).ifBlank { "user_${uid.take(6)}" },
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (authorAvatarUrl.isNotBlank()) {
                payload["authorAvatarUrl"] = authorAvatarUrl.take(500)
            }
            if (caption.trim().isNotEmpty()) {
                payload["caption"] = caption.trim().take(200)
            }
            if (!presetKey.isNullOrBlank()) {
                payload["presetKey"] = presetKey.take(60)
            }
            if (!imageData.isNullOrBlank()) {
                require(imageData.length <= 400_000) { "A imagem excede o limite permitido." }
                payload["imageData"] = imageData
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: FeedPost, shouldLike: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = if (post.showcasePost) {
            "users/${uid ?: "unauthenticated"}/liked_posts/${post.id}"
        } else {
            "posts/${post.id}"
        }
        return try {
            val activeUid = requireUserId()
            val userLikedRef = db.collection("users").document(activeUid)
                .collection("liked_posts").document(post.id)

            if (post.showcasePost) {
                if (shouldLike) {
                    userLikedRef.set(
                        mapOf("postId" to post.id, "createdAt" to FieldValue.serverTimestamp())
                    ).await()
                } else {
                    userLikedRef.delete().await()
                }
            } else {
                val postRef = db.collection("posts").document(post.id)
                val postLikeRef = postRef.collection("likes").document(activeUid)
                val batch = db.batch()
                if (shouldLike) {
                    batch.set(
                        postLikeRef,
                        mapOf("userId" to activeUid, "createdAt" to FieldValue.serverTimestamp())
                    )
                    batch.set(
                        userLikedRef,
                        mapOf("postId" to post.id, "createdAt" to FieldValue.serverTimestamp())
                    )
                    batch.update(
                        postRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    batch.delete(postLikeRef)
                    batch.delete(userLikedRef)
                    batch.update(
                        postRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(postId: String, shouldSave: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/saved_posts/$postId"
        return try {
            val activeUid = requireUserId()
            val ref = db.collection("users").document(activeUid)
                .collection("saved_posts").document(postId)
            if (shouldSave) {
                ref.set(
                    mapOf("postId" to postId, "createdAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        targetUserId: String,
        targetUsername: String,
        shouldFollow: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/following/$targetUserId"
        return try {
            val activeUid = requireUserId()
            val ref = db.collection("users").document(activeUid)
                .collection("following").document(targetUserId)
            if (shouldFollow) {
                ref.set(
                    mapOf(
                        "targetUserId" to targetUserId,
                        "targetUsername" to targetUsername.take(30).ifBlank { "usuario" },
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: FeedPost,
        authorUsername: String,
        authorAvatarUrl: String,
        text: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = if (post.showcasePost) {
            "users/${uid ?: "unauthenticated"}/showcase_comments"
        } else {
            "posts/${post.id}/comments"
        }
        return try {
            val activeUid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Escreva um comentário antes de enviar." }

            val basePayload = mutableMapOf<String, Any>(
                "postId" to post.id,
                "authorId" to activeUid,
                "authorUsername" to authorUsername.take(30).ifBlank { "user_${activeUid.take(6)}" },
                "text" to cleanText,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (authorAvatarUrl.isNotBlank()) {
                basePayload["authorAvatarUrl"] = authorAvatarUrl.take(500)
            }

            if (post.showcasePost) {
                db.collection("users").document(activeUid)
                    .collection("showcase_comments")
                    .document()
                    .set(basePayload)
                    .await()
            } else {
                val postRef = db.collection("posts").document(post.id)
                val commentRef = postRef.collection("comments").document()
                val batch = db.batch()
                batch.set(commentRef, basePayload)
                batch.update(
                    postRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }
}
