package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserPrivateProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val visibility: String = "public",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val caption: String = "",
    val location: String = "",
    val category: String = "Geral",
    val presetKey: String = "",
    val imageData: String = "",
    val filterName: String = "NORMAL",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreStory(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val caption: String = "",
    val presetKey: String = "",
    val imageData: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPostRef(
    @DocumentId val id: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserFollowRef(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class PhotoFilter(val label: String) {
    NORMAL("Normal"),
    QUENTE("Quente"),
    PB("P&B"),
    VIVIDO("Vívido"),
    RETRO("Retrô");

    fun toColorFilter(): ColorFilter? = when (this) {
        NORMAL -> null
        QUENTE -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 12f,
                    0f, 1.03f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        PB -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0f) }
        )
        VIVIDO -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.4f) }
        )
        RETRO -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.96f, 0.12f, 0.04f, 0f, 8f,
                    0.04f, 0.92f, 0.06f, 0f, 4f,
                    0.02f, 0.08f, 0.78f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
    }

    companion object {
        fun fromRaw(raw: String?): PhotoFilter =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

data class FeedPost(
    val id: String,
    val authorId: String,
    val authorUsername: String,
    val authorDisplayName: String,
    val authorAvatarUrl: String,
    val caption: String,
    val location: String,
    val category: String,
    val presetKey: String,
    val imageData: String,
    val filter: PhotoFilter,
    val baseLikesCount: Long,
    val baseCommentsCount: Long,
    val createdAt: Timestamp?,
    val showcasePost: Boolean,
    val likedByMe: Boolean,
    val savedByMe: Boolean,
    val followedByMe: Boolean,
) {
    val displayLikesCount: Long
        get() = if (showcasePost) {
            baseLikesCount + if (likedByMe) 1L else 0L
        } else {
            baseLikesCount
        }
}

data class StoryCard(
    val id: String,
    val authorId: String,
    val authorUsername: String,
    val authorAvatarUrl: String,
    val caption: String,
    val presetKey: String,
    val imageData: String,
    val createdAt: Timestamp?,
    val showcaseStory: Boolean,
    val seen: Boolean = false,
)

data class CreatorSummary(
    val userId: String,
    val username: String,
    val displayName: String,
    val bio: String,
    val avatarUrl: String,
    val followersCount: Long,
    val followingCount: Long,
    val avatarPresetKey: String = "",
)

data class PresetPhoto(
    val key: String,
    val label: String,
    @param:DrawableRes val drawableRes: Int,
)

object ShowcaseCatalog {
    val presets: List<PresetPhoto> = listOf(
        PresetPhoto("sunset_beach", "Fim de tarde", R.drawable.img_post_sunset_beach),
        PresetPhoto("coffee_studio", "Café & Arte", R.drawable.img_post_coffee_studio),
        PresetPhoto("neon_street", "Noite Neon", R.drawable.img_post_neon_street),
        PresetPhoto("alpine_trail", "Montanhas", R.drawable.img_post_alpine_trail),
    )

    @DrawableRes
    fun drawableForKey(key: String?): Int? =
        presets.firstOrNull { it.key == key }?.drawableRes

    val creators: List<CreatorSummary> = listOf(
        CreatorSummary(
            userId = "marina_luz",
            username = "marina.luz",
            displayName = "Marina Luz",
            bio = "Fotógrafa de viagens • Luz natural e mar do Rio 🌊",
            avatarUrl = "",
            followersCount = 14820L,
            followingCount = 412L,
            avatarPresetKey = "sunset_beach",
        ),
        CreatorSummary(
            userId = "cafe_atelier",
            username = "cafe.atelier",
            displayName = "Ateliê do Café",
            bio = "Design, espresso artesanal e manhãs tranquilas em SP ☕️",
            avatarUrl = "",
            followersCount = 8940L,
            followingCount = 265L,
            avatarPresetKey = "coffee_studio",
        ),
        CreatorSummary(
            userId = "lucas_urbano",
            username = "lucas.urbano",
            displayName = "Lucas Urbano",
            bio = "Retratos noturnos, chuva e neon pela cidade • 50mm f/1.4",
            avatarUrl = "",
            followersCount = 21350L,
            followingCount = 530L,
            avatarPresetKey = "neon_street",
        ),
        CreatorSummary(
            userId = "serra_trilhas",
            username = "serra.trilhas",
            displayName = "Serra & Trilhas",
            bio = "Aventuras acima das nuvens • Roteiros de montanha ⛰️",
            avatarUrl = "",
            followersCount = 19400L,
            followingCount = 189L,
            avatarPresetKey = "alpine_trail",
        ),
    )

    val showcasePosts: List<FirestorePost> = listOf(
        FirestorePost(
            id = "showcase_sunset_beach",
            authorId = "marina_luz",
            authorUsername = "marina.luz",
            authorDisplayName = "Marina Luz",
            caption = "Quando o dourado do fim de tarde encontra as ondas da Joatinga. Nada supera essa luz das 17h30 ✨🌊",
            location = "Praia da Joatinga, RJ",
            category = "Viagem",
            presetKey = "sunset_beach",
            filterName = PhotoFilter.QUENTE.name,
            visibility = "public",
            likesCount = 1284L,
            commentsCount = 2L,
        ),
        FirestorePost(
            id = "showcase_coffee_studio",
            authorId = "cafe_atelier",
            authorUsername = "cafe.atelier",
            authorDisplayName = "Ateliê do Café",
            caption = "Caderno aberto, lente 35mm pronta e o primeiro latte do domingo antes de sair para fotografar ☕️📓",
            location = "Pinheiros, São Paulo",
            category = "Café",
            presetKey = "coffee_studio",
            filterName = PhotoFilter.NORMAL.name,
            visibility = "public",
            likesCount = 742L,
            commentsCount = 1L,
        ),
        FirestorePost(
            id = "showcase_neon_street",
            authorId = "lucas_urbano",
            authorUsername = "lucas.urbano",
            authorDisplayName = "Lucas Urbano",
            caption = "Depois da chuva, cada poça vira um espelho cinematográfico no centro. Qual sua cor favorita da noite? 🌧️💜",
            location = "Liberdade, São Paulo",
            category = "Urbano",
            presetKey = "neon_street",
            filterName = PhotoFilter.VIVIDO.name,
            visibility = "public",
            likesCount = 2109L,
            commentsCount = 2L,
        ),
        FirestorePost(
            id = "showcase_alpine_trail",
            authorId = "serra_trilhas",
            authorUsername = "serra.trilhas",
            authorDisplayName = "Serra & Trilhas",
            caption = "Acordar às 4h da manhã valeu cada segundo para ver o mar de nuvens ganhar cor acima dos 2.400m 🏔️☀️",
            location = "Serra da Mantiqueira",
            category = "Natureza",
            presetKey = "alpine_trail",
            filterName = PhotoFilter.NORMAL.name,
            visibility = "public",
            likesCount = 1865L,
            commentsCount = 1L,
        ),
    )

    val showcaseStories: List<StoryCard> = listOf(
        StoryCard(
            id = "story_marina",
            authorId = "marina_luz",
            authorUsername = "marina.luz",
            authorAvatarUrl = "",
            caption = "Hora dourada perfeita hoje no Rio ✨",
            presetKey = "sunset_beach",
            imageData = "",
            createdAt = null,
            showcaseStory = true,
        ),
        StoryCard(
            id = "story_cafe",
            authorId = "cafe_atelier",
            authorUsername = "cafe.atelier",
            authorAvatarUrl = "",
            caption = "Extração da manhã ☕️",
            presetKey = "coffee_studio",
            imageData = "",
            createdAt = null,
            showcaseStory = true,
        ),
        StoryCard(
            id = "story_lucas",
            authorId = "lucas_urbano",
            authorUsername = "lucas.urbano",
            authorAvatarUrl = "",
            caption = "Caminhada noturna com a 50mm",
            presetKey = "neon_street",
            imageData = "",
            createdAt = null,
            showcaseStory = true,
        ),
        StoryCard(
            id = "story_serra",
            authorId = "serra_trilhas",
            authorUsername = "serra.trilhas",
            authorAvatarUrl = "",
            caption = "Topo acima das nuvens!",
            presetKey = "alpine_trail",
            imageData = "",
            createdAt = null,
            showcaseStory = true,
        ),
    )

    val showcaseSeedComments: Map<String, List<FirestoreComment>> = mapOf(
        "showcase_sunset_beach" to listOf(
            FirestoreComment(
                id = "seed_c1",
                postId = "showcase_sunset_beach",
                authorId = "cafe_atelier",
                authorUsername = "cafe.atelier",
                text = "Essa paleta dourada está surreal! 🔥",
            ),
            FirestoreComment(
                id = "seed_c2",
                postId = "showcase_sunset_beach",
                authorId = "serra_trilhas",
                authorUsername = "serra.trilhas",
                text = "Preciso voltar para a Joatinga logo!",
            ),
        ),
        "showcase_coffee_studio" to listOf(
            FirestoreComment(
                id = "seed_c3",
                postId = "showcase_coffee_studio",
                authorId = "marina_luz",
                authorUsername = "marina.luz",
                text = "A luz da manhã na mesa ficou impecável ☕️✨",
            ),
        ),
        "showcase_neon_street" to listOf(
            FirestoreComment(
                id = "seed_c4",
                postId = "showcase_neon_street",
                authorId = "marina_luz",
                authorUsername = "marina.luz",
                text = "Os reflexos no asfalto molhado dão outro nível!",
            ),
            FirestoreComment(
                id = "seed_c5",
                postId = "showcase_neon_street",
                authorId = "cafe_atelier",
                authorUsername = "cafe.atelier",
                text = "Cinema puro! 💜🩵",
            ),
        ),
        "showcase_alpine_trail" to listOf(
            FirestoreComment(
                id = "seed_c6",
                postId = "showcase_alpine_trail",
                authorId = "lucas_urbano",
                authorUsername = "lucas.urbano",
                text = "Que vista absurda acima das nuvens!",
            ),
        ),
    )
}
