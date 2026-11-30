package com.example.data.repository

import com.example.data.model.AdItem
import com.example.data.model.AppNotification
import com.example.data.model.AuditLogItem
import com.example.data.model.ContentType
import com.example.data.model.DashboardSnapshot
import com.example.data.model.GrowthPoint
import com.example.data.model.LoginHistoryItem
import com.example.data.model.ManagedUserWithDevices
import com.example.data.model.MovieItem
import com.example.data.model.NotificationCreatePayload
import com.example.data.model.SendNotificationEdgePayload
import com.example.data.model.ServerHealth
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.data.remote.NetworkModule
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class OperationsRepository(
    private val accountRepo: AccountRepository,
    private val contentRepo: ContentRepository,
    private val adRepo: AdRepository
) {

    suspend fun loadDashboardSnapshot(): Result<DashboardSnapshot> {
        return try {
            val pingStart = System.currentTimeMillis()
            val pingResp = NetworkModule.restApi.getMovies(select = "id", limit = 1)
            val latency = System.currentTimeMillis() - pingStart
            val missingTables = mutableListOf<String>()

            val usersResult = accountRepo.fetchUsersWithDevices()
            val usersList: List<ManagedUserWithDevices> = usersResult.getOrElse { emptyList() }

            val moviesResult = contentRepo.fetchMovies()
            val moviesList: List<MovieItem> = moviesResult.getOrElse { emptyList() }

            val adsResp = NetworkModule.restApi.getAds()
            if (adsResp.code() == 404) missingTables.add("ads")
            val adsList: List<AdItem> = if (adsResp.isSuccessful) adsResp.body().orEmpty() else emptyList()

            val auditResp = NetworkModule.restApi.getAuditLogs(limit = 12)
            if (auditResp.code() == 404) missingTables.add("admin_audit_logs")
            val recentLogs: List<AuditLogItem> = if (auditResp.isSuccessful) auditResp.body().orEmpty() else emptyList()

            val activeUsers = usersList.count { it.user.isActive && !it.isExpired }
            val expiredUsers = usersList.count { it.isExpired }
            val suspendedUsers = usersList.count { !it.user.isActive }
            val totalDevices = usersList.sumOf { it.devices.size }

            val moviesCount = moviesList.count { ContentType.fromApi(it.contentType) == ContentType.MOVIE }
            val seriesCount = moviesList.count { ContentType.fromApi(it.contentType) == ContentType.SERIES }
            val animCount = moviesList.count { ContentType.fromApi(it.contentType) == ContentType.ANIMATION }
            val docCount = moviesList.count { ContentType.fromApi(it.contentType) == ContentType.DOCUMENTARY }

            val activeAds = adsList.count { it.isActive }
            val totalImpressions = adsList.sumOf { it.impressionsCount }
            val totalClicks = adsList.sumOf { it.clicksCount }

            val revenueValues = adsList.mapNotNull { it.revenueAmount }
            val totalRevenue = if (revenueValues.isNotEmpty()) revenueValues.sum() else null
            val currency = adsList.firstOrNull { it.revenueAmount != null }?.currency ?: "IQD"

            val growthPoints = computeMonthlyGrowth(usersList)

            val health = ServerHealth(
                isConnected = pingResp.isSuccessful,
                latencyMs = latency,
                statusLabel = if (pingResp.isSuccessful) "${latency}ms" else "HTTP ${pingResp.code()}",
                missingSchemaTables = missingTables
            )

            Result.success(
                DashboardSnapshot(
                    totalUsers = usersList.size,
                    activeUsers = activeUsers,
                    expiredUsers = expiredUsers,
                    suspendedUsers = suspendedUsers,
                    totalConnectedDevices = totalDevices,
                    totalMovies = moviesList.size,
                    moviesCount = moviesCount,
                    seriesCount = seriesCount,
                    animationCount = animCount,
                    documentaryCount = docCount,
                    activeAdsCount = activeAds,
                    totalAdImpressions = totalImpressions,
                    totalAdClicks = totalClicks,
                    adRevenueTotal = totalRevenue,
                    adRevenueCurrency = currency,
                    growthPoints = growthPoints,
                    recentActivities = recentLogs,
                    serverHealth = health
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun computeMonthlyGrowth(users: List<ManagedUserWithDevices>): List<GrowthPoint> {
        if (users.isEmpty()) return emptyList()
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneId.systemDefault())
        val grouped = users.mapNotNull { u ->
            u.user.createdAt?.let { raw ->
                try {
                    formatter.format(Instant.parse(raw))
                } catch (_: Exception) {
                    null
                }
            }
        }.groupingBy { it }.eachCount()

        return grouped.entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { GrowthPoint(label = it.key.takeLast(5), count = it.value) }
    }

    // Subscriptions & Plans
    suspend fun fetchSubscriptionPlans(): Result<List<SubscriptionPlan>> {
        return try {
            val r = NetworkModule.restApi.getSubscriptionPlans()
            if (r.isSuccessful) Result.success(r.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createPlan(plan: SubscriptionPlan): Result<SubscriptionPlan> {
        return try {
            val r = NetworkModule.restApi.createSubscriptionPlan(plan)
            if (r.isSuccessful && !r.body().isNullOrEmpty()) Result.success(r.body()!!.first())
            else Result.failure(IllegalStateException(r.errorBody()?.string() ?: "HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePlan(planId: String): Result<Unit> {
        return try {
            val r = NetworkModule.restApi.deleteSubscriptionPlan("eq.$planId")
            if (r.isSuccessful) Result.success(Unit)
            else Result.failure(IllegalStateException("HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSubscriptions(): Result<List<SubscriptionRecord>> {
        return try {
            val r = NetworkModule.restApi.getSubscriptions()
            if (r.isSuccessful) Result.success(r.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renewUserSubscription(
        userId: String,
        plan: SubscriptionPlan,
        adminId: String?
    ): Result<Unit> {
        return try {
            val now = Instant.now()
            val expiresIso = now.plusSeconds(plan.durationDays.toLong() * 86_400L).toString()

            val updateRes = accountRepo.updateAccount(
                userId = userId,
                isActive = true,
                expiresAtIso = expiresIso,
                maxDevices = plan.maxDevices
            )
            if (updateRes.isFailure) return updateRes

            NetworkModule.restApi.createSubscription(
                SubscriptionRecord(
                    userId = userId,
                    planId = plan.id,
                    planName = plan.name,
                    amountPaid = plan.price,
                    currency = plan.currency ?: "IQD",
                    startsAt = now.toString(),
                    expiresAt = expiresIso,
                    status = "active"
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Notifications
    suspend fun fetchNotifications(): Result<List<AppNotification>> {
        return try {
            val r = NetworkModule.restApi.getNotifications()
            if (r.isSuccessful) Result.success(r.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        title: String,
        body: String,
        category: String,
        targetUserId: String?,
        adminId: String?
    ): Result<AppNotification> {
        return try {
            val insertRes = NetworkModule.restApi.createNotification(
                NotificationCreatePayload(
                    title = title,
                    body = body,
                    category = category,
                    targetUserId = targetUserId,
                    sentBy = adminId
                )
            )
            if (!insertRes.isSuccessful || insertRes.body().isNullOrEmpty()) {
                return Result.failure(
                    IllegalStateException(insertRes.errorBody()?.string() ?: "HTTP ${insertRes.code()}")
                )
            }
            val created = insertRes.body()!!.first()
            // Invoke Edge Function for real push service if configured
            try {
                val pushResp = NetworkModule.edgeApi.sendNotification(
                    SendNotificationEdgePayload(
                        notificationId = created.id,
                        title = title,
                        body = body,
                        targetUserId = targetUserId
                    )
                )
                if (pushResp.isSuccessful && pushResp.body() != null) {
                    val edge = pushResp.body()!!
                    return Result.success(
                        created.copy(
                            deliveryChannel = edge.channel ?: created.deliveryChannel,
                            deliveryStatus = edge.status ?: created.deliveryStatus
                        )
                    )
                }
            } catch (_: Exception) {
            }
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Security & Audit
    suspend fun fetchAuditLogs(): Result<List<AuditLogItem>> {
        return try {
            val r = NetworkModule.restApi.getAuditLogs(limit = 100)
            if (r.isSuccessful) Result.success(r.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLoginHistory(): Result<List<LoginHistoryItem>> {
        return try {
            val r = NetworkModule.restApi.getLoginHistory(limit = 100)
            if (r.isSuccessful) Result.success(r.body().orEmpty())
            else Result.failure(IllegalStateException("HTTP ${r.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Export CSV Report
    suspend fun buildCsvReport(): String {
        val snapshot = loadDashboardSnapshot().getOrNull()
        val users = accountRepo.fetchUsersWithDevices().getOrDefault(emptyList())
        val movies = contentRepo.fetchMovies().getOrDefault(emptyList())
        val ads = adRepo.fetchAds().getOrDefault(emptyList())

        return buildString {
            appendLine("KALAR FLIX ADMIN - REPORT EXPORT")
            appendLine("Generated At,${Instant.now()}")
            appendLine()
            appendLine("Metric,Value")
            appendLine("Total Users,${snapshot?.totalUsers ?: users.size}")
            appendLine("Active Users,${snapshot?.activeUsers ?: 0}")
            appendLine("Expired Users,${snapshot?.expiredUsers ?: 0}")
            appendLine("Suspended Users,${snapshot?.suspendedUsers ?: 0}")
            appendLine("Connected Devices,${snapshot?.totalConnectedDevices ?: 0}")
            appendLine("Total Content,${movies.size}")
            appendLine("Active Ads,${snapshot?.activeAdsCount ?: 0}")
            appendLine("Total Ad Impressions,${snapshot?.totalAdImpressions ?: 0}")
            appendLine("Total Ad Clicks,${snapshot?.totalAdClicks ?: 0}")
            appendLine()
            appendLine("CONTENT CATALOG")
            appendLine("Title,Type,Year,Featured,Recommended,Views")
            movies.forEach { m ->
                appendLine("\"${m.title.replace("\"", "\"\"")}\",${m.contentType ?: "movie"},${m.releaseYear ?: ""},${m.isFeatured ?: false},${m.isRecommended ?: false},${m.viewsCount ?: 0}")
            }
            appendLine()
            appendLine("ADVERTISEMENTS")
            appendLine("Title,Placement,Active,Impressions,Clicks")
            ads.forEach { a ->
                appendLine("\"${a.title.replace("\"", "\"\"")}\",${a.placement},${a.isActive},${a.impressionsCount},${a.clicksCount}")
            }
        }
    }
}
