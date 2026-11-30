package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class ContentType(val apiValue: String) {
    MOVIE("movie"),
    SERIES("series"),
    ANIMATION("animation"),
    DOCUMENTARY("documentary");

    companion object {
        fun fromApi(value: String?): ContentType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: MOVIE
    }
}

@JsonClass(generateAdapter = true)
data class MovieItem(
    val id: String? = null,
    val title: String,
    val description: String? = null,
    @Json(name = "poster_url") val posterUrl: String? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "trailer_url") val trailerUrl: String? = null,
    @Json(name = "release_year") val releaseYear: Int? = null,
    val genre: String? = null,
    @Json(name = "content_type") val contentType: String? = "movie",
    val qualities: List<String>? = listOf("720p", "1080p"),
    val subtitles: List<String>? = listOf("کوردی"),
    @Json(name = "audio_languages") val audioLanguages: List<String>? = listOf("ئینگلیزی"),
    @Json(name = "is_featured") val isFeatured: Boolean? = false,
    @Json(name = "is_recommended") val isRecommended: Boolean? = false,
    @Json(name = "views_count") val viewsCount: Long? = 0L,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class MovieUpsertPayload(
    val title: String,
    val description: String? = null,
    @Json(name = "poster_url") val posterUrl: String? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "trailer_url") val trailerUrl: String? = null,
    @Json(name = "release_year") val releaseYear: Int? = null,
    val genre: String? = null,
    @Json(name = "content_type") val contentType: String = "movie",
    val qualities: List<String> = listOf("720p", "1080p"),
    val subtitles: List<String> = listOf("کوردی"),
    @Json(name = "audio_languages") val audioLanguages: List<String> = listOf("ئینگلیزی"),
    @Json(name = "is_featured") val isFeatured: Boolean = false,
    @Json(name = "is_recommended") val isRecommended: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SeasonItem(
    val id: String? = null,
    @Json(name = "movie_id") val movieId: String,
    @Json(name = "season_number") val seasonNumber: Int,
    val title: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class EpisodeItem(
    val id: String? = null,
    @Json(name = "season_id") val seasonId: String,
    @Json(name = "episode_number") val episodeNumber: Int,
    val title: String,
    val description: String? = null,
    @Json(name = "video_url") val videoUrl: String,
    @Json(name = "duration_minutes") val durationMinutes: Int? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class LinkCheckResult(
    val url: String,
    val isReachable: Boolean,
    val statusCode: Int?,
    val contentType: String?,
    val latencyMs: Long,
    val message: String
)
