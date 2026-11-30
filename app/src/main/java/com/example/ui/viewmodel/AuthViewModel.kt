package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.AuthState
import com.example.data.repository.AuthOutcome
import com.example.data.repository.AuthRepository
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferences: SessionPreferences
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.CheckingSession)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    val language: StateFlow<AppLanguage> = preferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.KURDISH_SORANI)

    private val _passwordChangeMessage = MutableStateFlow<String?>(null)
    val passwordChangeMessage: StateFlow<String?> = _passwordChangeMessage.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _authState.value = AuthState.CheckingSession
            val restored = authRepository.restoreSession()
            _authState.value = if (restored != null) {
                AuthState.Authenticated(restored)
            } else {
                AuthState.Unauthenticated
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("تکایە ئیمەیڵ و وشەی نهێنی بنووسە.")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthState.VerifyingAdmin
            when (val res = authRepository.signIn(email, password)) {
                is AuthOutcome.Success -> _authState.value = AuthState.Authenticated(res.session)
                is AuthOutcome.Failure -> _authState.value = AuthState.Error(res.message)
            }
        }
    }

    fun clearError() {
        if (_authState.value is AuthState.Error) {
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(lang)
        }
    }

    fun updatePassword(newPassword: String) {
        if (newPassword.length < 6) {
            _passwordChangeMessage.value = "وشەی نهێنی دەبێت لانیکەم ٦ پیت بێت"
            return
        }
        viewModelScope.launch {
            val res = authRepository.updatePassword(newPassword)
            _passwordChangeMessage.value = if (res.isSuccess) {
                "وشەی نهێنی بە سەرکەوتوویی نوێکرایەوە"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "هەڵە لە گۆڕینی وشەی نهێنی"
            }
        }
    }

    fun clearPasswordMessage() {
        _passwordChangeMessage.value = null
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _authState.value = AuthState.Unauthenticated
        }
    }

    class Factory(
        private val repo: AuthRepository,
        private val prefs: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repo, prefs) as T
    }
}
