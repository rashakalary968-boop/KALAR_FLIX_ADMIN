package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SubscriptionPlan(
    val id: String? = null,
    val name: String,
    @Json(name = "duration_days") val durationDays: Int,
    val price: Double? = null,
    val currency: String? = "IQD",
    @Json(name = "max_devices") val maxDevices: Int = 2,
    @Json(name = "max_quality") val maxQuality: String = "1080p",
    @Json(name = "ad_free") val adFree: Boolean = true,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SubscriptionRecord(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    @Json(name = "plan_id") val planId: String? = null,
    @Json(name = "plan_name") val planName: String,
    @Json(name = "amount_paid") val amountPaid: Double? = null,
    val currency: String? = "IQD",
    @Json(name = "starts_at") val startsAt: String? = null,
    @Json(name = "expires_at") val expiresAt: String,
    val status: String = "active",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AppNotification(
    val id: String? = null,
    val title: String,
    val body: String,
    val category: String = "announcement",
    @Json(name = "target_user_id") val targetUserId: String? = null,
    @Json(name = "delivery_channel") val deliveryChannel: String = "in_app_db",
    @Json(name = "delivery_status") val deliveryStatus: String = "queued",
    @Json(name = "sent_by") val sentBy: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class NotificationCreatePayload(
    val title: String,
    val body: String,
    val category: String,
    @Json(name = "target_user_id") val targetUserId: String? = null,
    @Json(name = "sent_by") val sentBy: String? = null
)

@JsonClass(generateAdapter = true)
data class SendNotificationEdgePayload(
    @Json(name = "notification_id") val notificationId: String?,
    val title: String,
    val body: String,
    @Json(name = "target_user_id") val targetUserId: String? = null
)

@JsonClass(generateAdapter = true)
data class SendNotificationEdgeResponse(
    val success: Boolean = false,
    val channel: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class AuditLogItem(
    val id: String? = null,
    @Json(name = "admin_id") val adminId: String? = null,
    @Json(name = "admin_email") val adminEmail: String? = null,
    val action: String,
    @Json(name = "target_type") val targetType: String? = null,
    @Json(name = "target_id") val targetId: String? = null,
    val details: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginHistoryItem(
    val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    val email: String? = null,
    @Json(name = "device_name") val deviceName: String? = null,
    val status: String = "success",
    val reason: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class ServerHealth(
    val isConnected: Boolean,
    val latencyMs: Long,
    val statusLabel: String,
    val missingSchemaTables: List<String> = emptyList()
)

data class GrowthPoint(
    val label: String,
    val count: Int
)

data class DashboardSnapshot(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val expiredUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val totalConnectedDevices: Int = 0,
    val totalMovies: Int = 0,
    val moviesCount: Int = 0,
    val seriesCount: Int = 0,
    val animationCount: Int = 0,
    val documentaryCount: Int = 0,
    val activeAdsCount: Int = 0,
    val totalAdImpressions: Long = 0L,
    val totalAdClicks: Long = 0L,
    val adRevenueTotal: Double? = null,
    val adRevenueCurrency: String = "IQD",
    val growthPoints: List<GrowthPoint> = emptyList(),
    val recentActivities: List<AuditLogItem> = emptyList(),
    val serverHealth: ServerHealth = ServerHealth(false, 0L, "")
)
