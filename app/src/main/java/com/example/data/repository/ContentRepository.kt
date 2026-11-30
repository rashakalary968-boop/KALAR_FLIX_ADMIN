package com.example.data.repository

import com.example.data.model.AuditLogItem
import com.example.data.model.EpisodeItem
import com.example.data.model.LinkCheckResult
import com.example.data.model.MovieItem
import com.example.data.model.MovieUpsertPayload
import com.example.data.model.SeasonItem
import com.example.data.remote.NetworkModule
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

class ContentRepository {

    suspend fun fetchMovies(): Result<List<MovieItem>> {
        return try {
            val resp = NetworkModule.restApi.getMovies()
            if (resp.isSuccessful) {
                Result.success(resp.body().orEmpty())
            } else {
                Result.failure(IllegalStateException("هەڵە لە بارکردنی ناوەڕۆک: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveMovie(existingId: String?, payload: MovieUpsertPayload, adminEmail: String?): Result<MovieItem> {
        return try {
            val resp = if (existingId == null) {
                NetworkModule.restApi.createMovie(payload)
            } else {
                NetworkModule.restApi.updateMovie("eq.$existingId", payload)
            }
            if (resp.isSuccessful) {
                val saved = resp.body()?.firstOrNull()
                    ?: return Result.failure(IllegalStateException("پاشەکەوتکرا بەڵام وەڵام بەتاڵە"))
                logAudit(
                    adminEmail = adminEmail,
                    action = if (existingId == null) "create_content" else "update_content",
                    targetId = saved.id,
                    details = "${payload.contentType}: ${payload.title}"
                )
                Result.success(saved)
            } else {
                val err = resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("پاشەکەوتکردن سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMovie(movie: MovieItem, adminEmail: String?): Result<Unit> {
        val id = movie.id ?: return Result.failure(IllegalArgumentException("ناسنامەی ناوەڕۆک بوونی نییە"))
        return try {
            val resp = NetworkModule.restApi.deleteMovie("eq.$id")
            if (resp.isSuccessful) {
                logAudit(
                    adminEmail = adminEmail,
                    action = "delete_content",
                    targetId = id,
                    details = "Deleted ${movie.title}"
                )
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("سڕینەوە سەرکەوتوو نەبوو: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSeasons(movieId: String): Result<List<SeasonItem>> {
        return try {
            val resp = NetworkModule.restApi.getSeasons("eq.$movieId")
            if (resp.isSuccessful) Result.success(resp.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${resp.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSeason(movieId: String, seasonNumber: Int, title: String?): Result<SeasonItem> {
        return try {
            val resp = NetworkModule.restApi.createSeason(
                SeasonItem(movieId = movieId, seasonNumber = seasonNumber, title = title)
            )
            if (resp.isSuccessful && !resp.body().isNullOrEmpty()) {
                Result.success(resp.body()!!.first())
            } else {
                Result.failure(IllegalStateException(resp.errorBody()?.string() ?: "HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSeason(seasonId: String): Result<Unit> {
        return try {
            val resp = NetworkModule.restApi.deleteSeason("eq.$seasonId")
            if (resp.isSuccessful) Result.success(Unit)
            else Result.failure(IllegalStateException("HTTP ${resp.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchEpisodes(seasonId: String): Result<List<EpisodeItem>> {
        return try {
            val resp = NetworkModule.restApi.getEpisodes("eq.$seasonId")
            if (resp.isSuccessful) Result.success(resp.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${resp.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addEpisode(
        seasonId: String,
        episodeNumber: Int,
        title: String,
        videoUrl: String,
        durationMinutes: Int?,
        description: String?
    ): Result<EpisodeItem> {
        return try {
            val resp = NetworkModule.restApi.createEpisode(
                EpisodeItem(
                    seasonId = seasonId,
                    episodeNumber = episodeNumber,
                    title = title,
                    videoUrl = videoUrl,
                    durationMinutes = durationMinutes,
                    description = description
                )
            )
            if (resp.isSuccessful && !resp.body().isNullOrEmpty()) {
                Result.success(resp.body()!!.first())
            } else {
                Result.failure(IllegalStateException(resp.errorBody()?.string() ?: "HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(episodeId: String): Result<Unit> {
        return try {
            val resp = NetworkModule.restApi.deleteEpisode("eq.$episodeId")
            if (resp.isSuccessful) Result.success(Unit)
            else Result.failure(IllegalStateException("HTTP ${resp.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPoster(bytes: ByteArray, mimeType: String): Result<String> {
        return try {
            val ext = if (mimeType.contains("png")) "png" else "jpg"
            val path = "poster_${UUID.randomUUID()}.$ext"
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val resp = NetworkModule.restApi.uploadStorageObject("posters", path, mimeType, body)
            if (resp.isSuccessful) {
                Result.success(NetworkModule.publicStorageUrl("posters", path))
            } else {
                Result.failure(IllegalStateException("بارکردنی پۆستەر سەرکەوتوو نەبوو: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkVideoLink(url: String): LinkCheckResult {
        return NetworkModule.probeVideoLink(url)
    }

    private suspend fun logAudit(adminEmail: String?, action: String, targetId: String?, details: String) {
        try {
            NetworkModule.restApi.insertAuditLog(
                AuditLogItem(
                    adminEmail = adminEmail,
                    action = action,
                    targetType = "content",
                    targetId = targetId,
                    details = details
                )
            )
        } catch (_: Exception) {
        }
    }
}
