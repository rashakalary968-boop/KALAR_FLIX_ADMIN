package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ManagedUser(
    val id: String,
    val email: String? = null,
    val username: String? = null,
    val role: String = "user",
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "max_devices") val maxDevices: Int = 2,
    @Json(name = "block_extra_devices") val blockExtraDevices: Boolean = true,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class UserDevice(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "device_name") val deviceName: String = "Android Device",
    @Json(name = "os_type") val osType: String = "Android",
    @Json(name = "app_version") val appVersion: String? = null,
    @Json(name = "last_active_at") val lastActiveAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminUsersGetResponse(
    val users: List<ManagedUser> = emptyList(),
    val devices: List<UserDevice> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdminUsersActionResponse(
    val success: Boolean = false,
    @Json(name = "user_id") val userId: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateAccountPayload(
    val action: String = "create",
    val email: String,
    val password: String,
    val username: String,
    val role: String = "user",
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "max_devices") val maxDevices: Int = 2,
    @Json(name = "block_extra_devices") val blockExtraDevices: Boolean = true
)

@JsonClass(generateAdapter = true)
data class UpdateUserPayload(
    val action: String = "update_user",
    @Json(name = "user_id") val userId: String,
    @Json(name = "is_active") val isActive: Boolean? = null,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "max_devices") val maxDevices: Int? = null,
    @Json(name = "block_extra_devices") val blockExtraDevices: Boolean? = null,
    val password: String? = null,
    val role: String? = null
)

@JsonClass(generateAdapter = true)
data class UserIdActionPayload(
    val action: String,
    @Json(name = "user_id") val userId: String
)

@JsonClass(generateAdapter = true)
data class RemoveDevicePayload(
    val action: String = "remove_device",
    @Json(name = "device_row_id") val deviceRowId: String,
    @Json(name = "user_id") val userId: String
)

enum class AccountStatusFilter {
    ALL, ACTIVE, EXPIRED, SUSPENDED
}

data class ManagedUserWithDevices(
    val user: ManagedUser,
    val devices: List<UserDevice>,
    val isExpired: Boolean
)
