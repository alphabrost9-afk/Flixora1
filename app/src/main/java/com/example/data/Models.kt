package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "hbpoint9@gmail.com"

object ContentCategories {
    const val MOVIES = "Movies"
    const val ANIME = "Anime"
    const val WEB_SERIES = "Web Series"
    const val BOLLYWOOD = "Bollywood"
    const val HOLLYWOOD = "Hollywood"
    const val SOUTH_INDIAN = "South Indian"
    const val KOREAN_SERIES = "Korean Series"
    const val ANIMATED_MOVIES = "Animated Movies"
    const val OTHER_CONTENT = "Other Content"

    val ALL = listOf(
        MOVIES,
        ANIME,
        WEB_SERIES,
        BOLLYWOOD,
        HOLLYWOOD,
        SOUTH_INDIAN,
        KOREAN_SERIES,
        ANIMATED_MOVIES,
        OTHER_CONTENT
    )
}

object ContentTypes {
    const val MOVIE = "movie"
    const val ANIME = "anime"
    const val WEB_SERIES = "web_series"

    fun displayLabel(type: String): String = when (type) {
        ANIME -> "Anime"
        WEB_SERIES -> "Web Series"
        else -> "Movie"
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val profilePic: String = "",
    val bio: String = "",
    val instagramLink: String = "",
    val telegramLink: String = "",
    val blocked: Boolean = false,
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaContent(
    @DocumentId val contentId: String = "",
    val title: String = "",
    val type: String = ContentTypes.MOVIE,
    val posterUrl: String = "",
    val bannerUrl: String = "",
    val description: String = "",
    val releaseYear: Long = 2025L,
    val genre: String = "",
    val duration: String = "",
    val category: String = ContentCategories.MOVIES,
    val streamUrl: String = "",
    val downloadUrl: String = "",
    val featured: Boolean = false,
    val trending: Boolean = false,
    val popular: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Season(
    @DocumentId val seasonId: String = "",
    val contentId: String = "",
    val seasonNumber: Long = 1L,
    val seasonTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Episode(
    @DocumentId val episodeId: String = "",
    val contentId: String = "",
    val seasonId: String = "",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val episodeTitle: String = "",
    val episodePoster: String = "",
    val episodeDescription: String = "",
    val streamUrl: String = "",
    val downloadUrl: String = "",
    val duration: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialSettings(
    val instagramLink: String = "",
    val telegramLink: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchProgress(
    @DocumentId val contentId: String = "",
    val userId: String = "",
    val title: String = "",
    val posterUrl: String = "",
    val type: String = ContentTypes.MOVIE,
    val episodeId: String = "",
    val episodeLabel: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DownloadStatus(
    val isDownloading: Boolean = false,
    val progressPercent: Int = 0,
    val isCompleted: Boolean = false,
    val failed: Boolean = false,
    val message: String = ""
)
