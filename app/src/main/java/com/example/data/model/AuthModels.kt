package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class UpdatePasswordRequest(
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "expires_in") val expiresIn: Long = 3600L,
    val user: AuthUser
)

@JsonClass(generateAdapter = true)
data class AuthUser(
    val id: String,
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null,
    @Json(name = "app_metadata") val appMetadata: Map<String, Any?>? = null
)

@JsonClass(generateAdapter = true)
data class AdminProfile(
    val id: String,
    val email: String? = null,
    val username: String? = null,
    val role: String = "user",
    @Json(name = "is_active") val isActive: Boolean = false,
    @Json(name = "max_devices") val maxDevices: Int = 2,
    @Json(name = "expires_at") val expiresAt: String? = null
)

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object Unauthenticated : AuthState
    data object VerifyingAdmin : AuthState
    data class Authenticated(val session: AdminSession) : AuthState
    data class Error(val message: String) : AuthState
}

data class AdminSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val username: String,
    val role: String,
    val isActive: Boolean
)
