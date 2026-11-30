package com.example.data.remote

import com.example.data.model.AdItem
import com.example.data.model.AdUpsertPayload
import com.example.data.model.AdminProfile
import com.example.data.model.AdminUsersActionResponse
import com.example.data.model.AdminUsersGetResponse
import com.example.data.model.AppNotification
import com.example.data.model.AuditLogItem
import com.example.data.model.AuthResponse
import com.example.data.model.AuthUser
import com.example.data.model.CreateAccountPayload
import com.example.data.model.EpisodeItem
import com.example.data.model.LoginHistoryItem
import com.example.data.model.LoginRequest
import com.example.data.model.ManagedUser
import com.example.data.model.MovieItem
import com.example.data.model.MovieUpsertPayload
import com.example.data.model.NotificationCreatePayload
import com.example.data.model.RefreshRequest
import com.example.data.model.RemoveDevicePayload
import com.example.data.model.SeasonItem
import com.example.data.model.SendNotificationEdgePayload
import com.example.data.model.SendNotificationEdgeResponse
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UpdatePasswordRequest
import com.example.data.model.UpdateUserPayload
import com.example.data.model.UserDevice
import com.example.data.model.UserIdActionPayload
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseAuthApi {
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(@Body request: RefreshRequest): Response<AuthResponse>

    @GET("auth/v1/user")
    suspend fun getCurrentUser(): Response<AuthUser>

    @PUT("auth/v1/user")
    suspend fun updatePassword(@Body request: UpdatePasswordRequest): Response<AuthUser>

    @POST("auth/v1/logout")
    suspend fun signOut(): Response<Unit>
}

interface SupabaseRestApi {
    // Profiles
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Query("select") select: String = "*",
        @Query("id") idFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<AdminProfile>>

    @GET("rest/v1/profiles")
    suspend fun getManagedUsersFallback(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ManagedUser>>

    // Devices
    @GET("rest/v1/user_devices")
    suspend fun getUserDevices(
        @Query("select") select: String = "*",
        @Query("user_id") userIdFilter: String? = null,
        @Query("order") order: String = "last_active_at.desc"
    ): Response<List<UserDevice>>

    // Movies & Content
    @GET("rest/v1/movies")
    suspend fun getMovies(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int? = null
    ): Response<List<MovieItem>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/movies")
    suspend fun createMovie(@Body payload: MovieUpsertPayload): Response<List<MovieItem>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/movies")
    suspend fun updateMovie(
        @Query("id") idEq: String,
        @Body payload: MovieUpsertPayload
    ): Response<List<MovieItem>>

    @DELETE("rest/v1/movies")
    suspend fun deleteMovie(@Query("id") idEq: String): Response<Unit>

    // Seasons & Episodes
    @GET("rest/v1/seasons")
    suspend fun getSeasons(
        @Query("movie_id") movieIdEq: String,
        @Query("order") order: String = "season_number.asc"
    ): Response<List<SeasonItem>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/seasons")
    suspend fun createSeason(@Body season: SeasonItem): Response<List<SeasonItem>>

    @DELETE("rest/v1/seasons")
    suspend fun deleteSeason(@Query("id") idEq: String): Response<Unit>

    @GET("rest/v1/episodes")
    suspend fun getEpisodes(
        @Query("season_id") seasonIdEq: String,
        @Query("order") order: String = "episode_number.asc"
    ): Response<List<EpisodeItem>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/episodes")
    suspend fun createEpisode(@Body episode: EpisodeItem): Response<List<EpisodeItem>>

    @DELETE("rest/v1/episodes")
    suspend fun deleteEpisode(@Query("id") idEq: String): Response<Unit>

    // Ads
    @GET("rest/v1/ads")
    suspend fun getAds(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<AdItem>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/ads")
    suspend fun createAd(@Body payload: AdUpsertPayload): Response<List<AdItem>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/ads")
    suspend fun updateAd(
        @Query("id") idEq: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<AdItem>>

    @DELETE("rest/v1/ads")
    suspend fun deleteAd(@Query("id") idEq: String): Response<Unit>

    // Subscriptions & Plans
    @GET("rest/v1/subscription_plans")
    suspend fun getSubscriptionPlans(
        @Query("order") order: String = "duration_days.asc"
    ): Response<List<SubscriptionPlan>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/subscription_plans")
    suspend fun createSubscriptionPlan(@Body plan: SubscriptionPlan): Response<List<SubscriptionPlan>>

    @DELETE("rest/v1/subscription_plans")
    suspend fun deleteSubscriptionPlan(@Query("id") idEq: String): Response<Unit>

    @GET("rest/v1/subscriptions")
    suspend fun getSubscriptions(
        @Query("user_id") userIdEq: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<SubscriptionRecord>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/subscriptions")
    suspend fun createSubscription(@Body record: SubscriptionRecord): Response<List<SubscriptionRecord>>

    // Notifications
    @GET("rest/v1/notifications")
    suspend fun getNotifications(
        @Query("order") order: String = "created_at.desc"
    ): Response<List<AppNotification>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/notifications")
    suspend fun createNotification(@Body payload: NotificationCreatePayload): Response<List<AppNotification>>

    // Audit Logs & Login History
    @GET("rest/v1/admin_audit_logs")
    suspend fun getAuditLogs(
        @Query("target_id") targetIdEq: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100
    ): Response<List<AuditLogItem>>

    @POST("rest/v1/admin_audit_logs")
    suspend fun insertAuditLog(@Body log: AuditLogItem): Response<Unit>

    @GET("rest/v1/login_history")
    suspend fun getLoginHistory(
        @Query("user_id") userIdEq: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100
    ): Response<List<LoginHistoryItem>>

    @POST("rest/v1/login_history")
    suspend fun insertLoginHistory(@Body item: LoginHistoryItem): Response<Unit>

    // Storage Upload
    @Headers("x-upsert: true")
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadStorageObject(
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) path: String,
        @Header("Content-Type") contentType: String,
        @Body body: RequestBody
    ): Response<ResponseBody>
}

interface SupabaseEdgeApi {
    @GET("functions/v1/admin-users")
    suspend fun listUsers(): Response<AdminUsersGetResponse>

    @POST("functions/v1/admin-users")
    suspend fun createUser(@Body payload: CreateAccountPayload): Response<AdminUsersActionResponse>

    @POST("functions/v1/admin-users")
    suspend fun updateUser(@Body payload: UpdateUserPayload): Response<AdminUsersActionResponse>

    @POST("functions/v1/admin-users")
    suspend fun userAction(@Body payload: UserIdActionPayload): Response<AdminUsersActionResponse>

    @POST("functions/v1/admin-users")
    suspend fun removeDevice(@Body payload: RemoveDevicePayload): Response<AdminUsersActionResponse>

    @POST("functions/v1/send-notification")
    suspend fun sendNotification(@Body payload: SendNotificationEdgePayload): Response<SendNotificationEdgeResponse>
}
