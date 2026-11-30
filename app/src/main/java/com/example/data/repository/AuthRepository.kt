package com.example.data.repository

import android.os.Build
import com.example.data.local.SessionPreferences
import com.example.data.model.AdminProfile
import com.example.data.model.AdminSession
import com.example.data.model.AuthUser
import com.example.data.model.LoginHistoryItem
import com.example.data.model.LoginRequest
import com.example.data.model.RefreshRequest
import com.example.data.model.UpdatePasswordRequest
import com.example.data.remote.NetworkModule
import org.json.JSONObject

sealed interface AuthOutcome {
    data class Success(val session: AdminSession) : AuthOutcome
    data class Failure(val message: String) : AuthOutcome
}

class AuthRepository(private val prefs: SessionPreferences) {

    private val adminRoles = setOf("admin", "super_admin", "content_admin", "ads_admin")

    suspend fun signIn(email: String, password: String): AuthOutcome {
        return try {
            NetworkModule.tokenHolder.setToken(null)
            val resp = NetworkModule.authApi.signInWithPassword(
                LoginRequest(email = email.trim(), password = password)
            )
            if (!resp.isSuccessful || resp.body() == null) {
                val errBody = resp.errorBody()?.string()
                val msg = parseSupabaseError(errBody)
                    ?: "ئیمەیڵ یان وشەی نهێنی هەڵەیە (${resp.code()})"
                return AuthOutcome.Failure(msg)
            }

            val auth = resp.body()!!
            NetworkModule.tokenHolder.setToken(auth.accessToken)

            val verifyResult = verifyAdminProfile(auth.user, auth.accessToken, auth.refreshToken)
            if (verifyResult is AuthOutcome.Success) {
                prefs.saveSession(verifyResult.session)
                recordLoginAttempt(
                    userId = verifyResult.session.userId,
                    email = verifyResult.session.email,
                    status = "success",
                    reason = "Admin login verified"
                )
            } else if (verifyResult is AuthOutcome.Failure) {
                recordLoginAttempt(
                    userId = auth.user.id,
                    email = auth.user.email ?: email,
                    status = "blocked",
                    reason = verifyResult.message
                )
                NetworkModule.tokenHolder.setToken(null)
            }
            verifyResult
        } catch (e: Exception) {
            NetworkModule.tokenHolder.setToken(null)
            AuthOutcome.Failure(e.localizedMessage ?: "هەڵەی پەیوەندی بە سێرڤەرەوە")
        }
    }

    suspend fun restoreSession(): AdminSession? {
        val saved = prefs.loadSession() ?: return null
        NetworkModule.tokenHolder.setToken(saved.accessToken)

        return try {
            val userResp = NetworkModule.authApi.getCurrentUser()
            val validAuthUser: AuthUser?
            var activeAccessToken = saved.accessToken
            var activeRefreshToken = saved.refreshToken

            if (userResp.isSuccessful && userResp.body() != null) {
                validAuthUser = userResp.body()
            } else {
                val refreshResp = NetworkModule.authApi.refreshToken(RefreshRequest(saved.refreshToken))
                if (refreshResp.isSuccessful && refreshResp.body() != null) {
                    val refreshed = refreshResp.body()!!
                    activeAccessToken = refreshed.accessToken
                    activeRefreshToken = refreshed.refreshToken
                    NetworkModule.tokenHolder.setToken(activeAccessToken)
                    validAuthUser = refreshed.user
                } else {
                    prefs.clearSession()
                    NetworkModule.tokenHolder.setToken(null)
                    return null
                }
            }

            if (validAuthUser == null) return null
            when (val verified = verifyAdminProfile(validAuthUser, activeAccessToken, activeRefreshToken)) {
                is AuthOutcome.Success -> {
                    prefs.saveSession(verified.session)
                    verified.session
                }
                is AuthOutcome.Failure -> {
                    prefs.clearSession()
                    NetworkModule.tokenHolder.setToken(null)
                    null
                }
            }
        } catch (_: Exception) {
            // Keep token if offline temporarily? Better to require server verification on restore if unreachable
            saved
        }
    }

    private suspend fun verifyAdminProfile(
        user: AuthUser,
        accessToken: String,
        refreshToken: String
    ): AuthOutcome {
        val profileResp = NetworkModule.restApi.getProfiles(
            idFilter = "eq.${user.id}"
        )
        if (!profileResp.isSuccessful) {
            val errMsg = parseSupabaseError(profileResp.errorBody()?.string())
            return AuthOutcome.Failure(
                errMsg ?: "نەتوانرا پشکنینی خشتەی profiles بکرێت (HTTP ${profileResp.code()})"
            )
        }

        val profile: AdminProfile? = profileResp.body()?.firstOrNull()
        if (profile == null) {
            return AuthOutcome.Failure("پڕۆفایلی ئەدمین لە خشتەی profiles نەدۆزرایەوە.")
        }
        if (profile.role.lowercase() !in adminRoles) {
            return AuthOutcome.Failure("ئەم هەژمارە مۆڵەتی ئەدمینی نییە (role=${profile.role}).")
        }
        if (!profile.isActive) {
            return AuthOutcome.Failure("ئەم هەژمارەی ئەدمینە ناچالاک کراوە (is_active = false).")
        }

        val session = AdminSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = user.id,
            email = profile.email ?: user.email.orEmpty(),
            username = profile.username ?: profile.email ?: user.email ?: "Admin",
            role = profile.role,
            isActive = profile.isActive
        )
        return AuthOutcome.Success(session)
    }

    suspend fun updatePassword(newPassword: String): Result<Unit> {
        return try {
            val resp = NetworkModule.authApi.updatePassword(UpdatePasswordRequest(newPassword))
            if (resp.isSuccessful) {
                Result.success(Unit)
            } else {
                val msg = parseSupabaseError(resp.errorBody()?.string())
                    ?: "نەتوانرا وشەی نهێنی بگۆڕدرێت (${resp.code()})"
                Result.failure(IllegalStateException(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        try {
            NetworkModule.authApi.signOut()
        } catch (_: Exception) {
        } finally {
            prefs.clearSession()
            NetworkModule.tokenHolder.setToken(null)
        }
    }

    private suspend fun recordLoginAttempt(
        userId: String,
        email: String,
        status: String,
        reason: String
    ) {
        try {
            NetworkModule.restApi.insertLoginHistory(
                LoginHistoryItem(
                    userId = userId,
                    email = email,
                    deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                    status = status,
                    reason = reason
                )
            )
        } catch (_: Exception) {
        }
    }

    private fun parseSupabaseError(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val json = JSONObject(raw)
            json.optString("error_description")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error") }
                .ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }
}
