package com.example.data.repository

import com.example.data.model.AdItem
import com.example.data.model.AdUpsertPayload
import com.example.data.model.AuditLogItem
import com.example.data.remote.NetworkModule
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

class AdRepository {

    suspend fun fetchAds(): Result<List<AdItem>> {
        return try {
            val resp = NetworkModule.restApi.getAds()
            if (resp.isSuccessful) {
                Result.success(resp.body().orEmpty())
            } else {
                Result.failure(IllegalStateException("هەڵە لە بارکردنی ڕێکلامەکان: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveAd(existingId: String?, payload: AdUpsertPayload, adminEmail: String?): Result<AdItem> {
        return try {
            val resp = if (existingId == null) {
                NetworkModule.restApi.createAd(payload)
            } else {
                val map = mapOf<String, Any?>(
                    "title" to payload.title,
                    "description" to payload.description,
                    "advertiser_name" to payload.advertiserName,
                    "image_url" to payload.imageUrl,
                    "video_url" to payload.videoUrl,
                    "target_url" to payload.targetUrl,
                    "placement" to payload.placement,
                    "skip_after_seconds" to payload.skipAfterSeconds,
                    "starts_at" to payload.startsAt,
                    "ends_at" to payload.endsAt,
                    "is_active" to payload.isActive,
                    "priority" to payload.priority,
                    "revenue_amount" to payload.revenueAmount,
                    "currency" to payload.currency
                )
                NetworkModule.restApi.updateAd("eq.$existingId", map)
            }

            if (resp.isSuccessful && !resp.body().isNullOrEmpty()) {
                val saved = resp.body()!!.first()
                logAudit(
                    adminEmail = adminEmail,
                    action = if (existingId == null) "create_ad" else "update_ad",
                    targetId = saved.id,
                    details = "${payload.placement}: ${payload.title}"
                )
                Result.success(saved)
            } else {
                val err = resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("پاشەکەوتکردنی ڕێکلام سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleAdActive(ad: AdItem, active: Boolean, adminEmail: String?): Result<Unit> {
        val id = ad.id ?: return Result.failure(IllegalArgumentException("ناسنامەی ڕێکلام نییە"))
        return try {
            val resp = NetworkModule.restApi.updateAd("eq.$id", mapOf("is_active" to active))
            if (resp.isSuccessful) {
                logAudit(
                    adminEmail = adminEmail,
                    action = if (active) "enable_ad" else "disable_ad",
                    targetId = id,
                    details = ad.title
                )
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAd(ad: AdItem, adminEmail: String?): Result<Unit> {
        val id = ad.id ?: return Result.failure(IllegalArgumentException("ناسنامەی ڕێکلام نییە"))
        return try {
            val resp = NetworkModule.restApi.deleteAd("eq.$id")
            if (resp.isSuccessful) {
                logAudit(
                    adminEmail = adminEmail,
                    action = "delete_ad",
                    targetId = id,
                    details = ad.title
                )
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("سڕینەوەی ڕێکلام سەرکەوتوو نەبوو: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadMedia(bytes: ByteArray, mimeType: String, isVideo: Boolean): Result<String> {
        return try {
            val ext = when {
                isVideo && mimeType.contains("webm") -> "webm"
                isVideo -> "mp4"
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                else -> "jpg"
            }
            val folder = if (isVideo) "videos" else "images"
            val path = "$folder/ad_${UUID.randomUUID()}.$ext"
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val resp = NetworkModule.restApi.uploadStorageObject("ad-media", path, mimeType, body)
            if (resp.isSuccessful) {
                Result.success(NetworkModule.publicStorageUrl("ad-media", path))
            } else {
                val err = resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("بارکردنی میدیا سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun logAudit(adminEmail: String?, action: String, targetId: String?, details: String) {
        try {
            NetworkModule.restApi.insertAuditLog(
                AuditLogItem(
                    adminEmail = adminEmail,
                    action = action,
                    targetType = "ad",
                    targetId = targetId,
                    details = details
                )
            )
        } catch (_: Exception) {
        }
    }
}
