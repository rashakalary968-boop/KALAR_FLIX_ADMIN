package com.example.data.repository

import com.example.data.model.AuditLogItem
import com.example.data.model.CreateAccountPayload
import com.example.data.model.LoginHistoryItem
import com.example.data.model.ManagedUserWithDevices
import com.example.data.model.RemoveDevicePayload
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UpdateUserPayload
import com.example.data.model.UserDevice
import com.example.data.model.UserIdActionPayload
import com.example.data.remote.NetworkModule
import java.security.SecureRandom
import java.time.Instant

data class AccountHistoryBundle(
    val auditLogs: List<AuditLogItem>,
    val loginHistory: List<LoginHistoryItem>,
    val subscriptions: List<SubscriptionRecord>
)

class AccountRepository {

    suspend fun fetchUsersWithDevices(): Result<List<ManagedUserWithDevices>> {
        return try {
            val edgeResp = NetworkModule.edgeApi.listUsers()
            val users = if (edgeResp.isSuccessful && edgeResp.body() != null) {
                val payload = edgeResp.body()!!
                val deviceMap = payload.devices.groupBy { it.userId }
                return Result.success(
                    payload.users.map { u ->
                        ManagedUserWithDevices(
                            user = u,
                            devices = deviceMap[u.id].orEmpty(),
                            isExpired = isTimestampExpired(u.expiresAt)
                        )
                    }
                )
            } else {
                // Fallback to direct PostgREST profiles + user_devices if Edge Function not yet deployed
                val pResp = NetworkModule.restApi.getManagedUsersFallback()
                if (!pResp.isSuccessful) {
                    val err = edgeResp.errorBody()?.string() ?: pResp.errorBody()?.string()
                    return Result.failure(
                        IllegalStateException("هەڵە لە هێنانی ئەکاونتەکان: ${err ?: "HTTP ${edgeResp.code()}"}")
                    )
                }
                pResp.body().orEmpty()
            }

            val dResp = NetworkModule.restApi.getUserDevices()
            val devices: List<UserDevice> = if (dResp.isSuccessful) dResp.body().orEmpty() else emptyList()
            val deviceMap = devices.groupBy { it.userId }
            Result.success(
                users.map { u ->
                    ManagedUserWithDevices(
                        user = u,
                        devices = deviceMap[u.id].orEmpty(),
                        isExpired = isTimestampExpired(u.expiresAt)
                    )
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createAccount(
        email: String,
        password: String,
        username: String,
        role: String,
        expiresAtIso: String?,
        maxDevices: Int,
        blockExtraDevices: Boolean
    ): Result<Unit> {
        return try {
            val resp = NetworkModule.edgeApi.createUser(
                CreateAccountPayload(
                    email = email.trim(),
                    password = password,
                    username = username.trim(),
                    role = role,
                    expiresAt = expiresAtIso,
                    maxDevices = maxDevices,
                    blockExtraDevices = blockExtraDevices
                )
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(Unit)
            } else {
                val err = resp.body()?.error ?: resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("دروستکردنی ئەکاونت سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAccount(
        userId: String,
        isActive: Boolean? = null,
        expiresAtIso: String? = null,
        maxDevices: Int? = null,
        blockExtraDevices: Boolean? = null,
        newPassword: String? = null,
        role: String? = null
    ): Result<Unit> {
        return try {
            val resp = NetworkModule.edgeApi.updateUser(
                UpdateUserPayload(
                    userId = userId,
                    isActive = isActive,
                    expiresAt = expiresAtIso,
                    maxDevices = maxDevices,
                    blockExtraDevices = blockExtraDevices,
                    password = newPassword?.takeIf { it.isNotBlank() },
                    role = role
                )
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(Unit)
            } else {
                val err = resp.body()?.error ?: resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("نوێکردنەوە سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(userId: String): Result<Unit> {
        return try {
            val resp = NetworkModule.edgeApi.userAction(
                UserIdActionPayload(action = "delete_user", userId = userId)
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(Unit)
            } else {
                val err = resp.body()?.error ?: resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("سڕینەوەی ئەکاونت سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetDevices(userId: String): Result<Unit> {
        return try {
            val resp = NetworkModule.edgeApi.userAction(
                UserIdActionPayload(action = "reset_devices", userId = userId)
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(Unit)
            } else {
                val err = resp.body()?.error ?: resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("ڕیسێتکردنی ئامێرەکان سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeDevice(deviceRowId: String, userId: String): Result<Unit> {
        return try {
            val resp = NetworkModule.edgeApi.removeDevice(
                RemoveDevicePayload(deviceRowId = deviceRowId, userId = userId)
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(Unit)
            } else {
                val err = resp.body()?.error ?: resp.errorBody()?.string() ?: "HTTP ${resp.code()}"
                Result.failure(IllegalStateException("لابردنی ئامێر سەرکەوتوو نەبوو: $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchAccountHistory(userId: String): AccountHistoryBundle {
        val audit = try {
            val r = NetworkModule.restApi.getAuditLogs(targetIdEq = "eq.$userId", limit = 50)
            if (r.isSuccessful) r.body().orEmpty() else emptyList()
        } catch (_: Exception) { emptyList() }

        val logins = try {
            val r = NetworkModule.restApi.getLoginHistory(userIdEq = "eq.$userId", limit = 50)
            if (r.isSuccessful) r.body().orEmpty() else emptyList()
        } catch (_: Exception) { emptyList() }

        val subs = try {
            val r = NetworkModule.restApi.getSubscriptions(userIdEq = "eq.$userId")
            if (r.isSuccessful) r.body().orEmpty() else emptyList()
        } catch (_: Exception) { emptyList() }

        return AccountHistoryBundle(audit, logins, subs)
    }

    fun generateStrongPassword(length: Int = 14): String {
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "@#\$%&*!"
        val all = upper + lower + digits + symbols
        val rng = SecureRandom()
        val chars = mutableListOf(
            upper[rng.nextInt(upper.length)],
            lower[rng.nextInt(lower.length)],
            digits[rng.nextInt(digits.length)],
            symbols[rng.nextInt(symbols.length)]
        )
        repeat(length - 4) {
            chars.add(all[rng.nextInt(all.length)])
        }
        chars.shuffle(rng)
        return chars.joinToString("")
    }

    companion object {
        fun isTimestampExpired(iso: String?): Boolean {
            if (iso.isNullOrBlank()) return false
            return try {
                Instant.parse(iso).isBefore(Instant.now())
            } catch (_: Exception) {
                false
            }
        }
    }
}
