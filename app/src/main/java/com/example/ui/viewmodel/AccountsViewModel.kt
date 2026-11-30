package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountStatusFilter
import com.example.data.model.ManagedUserWithDevices
import com.example.data.repository.AccountHistoryBundle
import com.example.data.repository.AccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

sealed interface AccountsUiState {
    data object Loading : AccountsUiState
    data class Success(val items: List<ManagedUserWithDevices>) : AccountsUiState
    data class Error(val message: String) : AccountsUiState
}

class AccountsViewModel(
    private val accountRepository: AccountRepository
) : ViewModel() {

    private val _rawState = MutableStateFlow<AccountsUiState>(AccountsUiState.Loading)
    val rawState: StateFlow<AccountsUiState> = _rawState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(AccountStatusFilter.ALL)
    val filter: StateFlow<AccountStatusFilter> = _filter.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedAccountHistory = MutableStateFlow<AccountHistoryBundle?>(null)
    val selectedAccountHistory: StateFlow<AccountHistoryBundle?> = _selectedAccountHistory.asStateFlow()

    val filteredAccounts: StateFlow<List<ManagedUserWithDevices>> = combine(
        _rawState,
        _searchQuery,
        _filter
    ) { state, query, status ->
        val list = (state as? AccountsUiState.Success)?.items ?: emptyList()
        val q = query.trim().lowercase()
        list.filter { item ->
            val matchesQuery = q.isBlank() ||
                (item.user.username?.lowercase()?.contains(q) == true) ||
                (item.user.email?.lowercase()?.contains(q) == true)
            val matchesStatus = when (status) {
                AccountStatusFilter.ALL -> true
                AccountStatusFilter.ACTIVE -> item.user.isActive && !item.isExpired
                AccountStatusFilter.EXPIRED -> item.isExpired
                AccountStatusFilter.SUSPENDED -> !item.user.isActive
            }
            matchesQuery && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun loadAccounts() {
        viewModelScope.launch {
            if (_rawState.value !is AccountsUiState.Success) {
                _rawState.value = AccountsUiState.Loading
            }
            val res = accountRepository.fetchUsersWithDevices()
            _rawState.value = res.fold(
                onSuccess = { AccountsUiState.Success(it) },
                onFailure = { AccountsUiState.Error(it.localizedMessage ?: "هەڵە لە بارکردنی ئەکاونتەکان") }
            )
        }
    }

    fun setSearch(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(status: AccountStatusFilter) {
        _filter.value = status
    }

    fun generatePassword(): String = accountRepository.generateStrongPassword()

    fun createAccount(
        email: String,
        password: String,
        username: String,
        role: String,
        durationDays: Int?,
        maxDevices: Int,
        blockExtraDevices: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val expiresIso = durationDays?.let {
                Instant.now().plusSeconds(it.toLong() * 86_400L).toString()
            }
            val res = accountRepository.createAccount(
                email = email,
                password = password,
                username = username,
                role = role,
                expiresAtIso = expiresIso,
                maxDevices = maxDevices,
                blockExtraDevices = blockExtraDevices
            )
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "ئەکاونتەکە بە سەرکەوتوویی دروستکرا"
                    loadAccounts()
                    onSuccess()
                },
                onFailure = {
                    _actionMessage.value = it.localizedMessage ?: "هەڵە لە دروستکردنی ئەکاونت"
                }
            )
        }
    }

    fun toggleActive(userId: String, active: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = accountRepository.updateAccount(userId = userId, isActive = active)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = if (active) "ئەکاونت چالاک کرا" else "ئەکاونت ڕاگیرا"
                    loadAccounts()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun extendAccount(userId: String, currentExpiryIso: String?, addDays: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            val base = try {
                val parsed = currentExpiryIso?.let { Instant.parse(it) }
                if (parsed != null && parsed.isAfter(Instant.now())) parsed else Instant.now()
            } catch (_: Exception) {
                Instant.now()
            }
            val newExpiry = base.plusSeconds(addDays.toLong() * 86_400L).toString()
            val res = accountRepository.updateAccount(
                userId = userId,
                isActive = true,
                expiresAtIso = newExpiry
            )
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "ماوەی ئەکاونت بە $addDays ڕۆژ درێژکرایەوە"
                    loadAccounts()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun updateDevicePolicy(userId: String, maxDevices: Int, blockExtra: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = accountRepository.updateAccount(
                userId = userId,
                maxDevices = maxDevices,
                blockExtraDevices = blockExtra
            )
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "سنووری مۆبایل لە سێرڤەر نوێکرایەوە"
                    loadAccounts()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun removeDevice(deviceRowId: String, userId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = accountRepository.removeDevice(deviceRowId, userId)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "مۆبایلەکە لە ئەکاونتەکە لابرا"
                    loadAccounts()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun resetDevices(userId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = accountRepository.resetDevices(userId)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "هەموو مۆبایلە پەیوەستەکان ڕیسێت کران"
                    loadAccounts()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteAccount(userId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = accountRepository.deleteAccount(userId)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "ئەکاونتەکە سڕایەوە"
                    loadAccounts()
                    onSuccess()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun loadHistory(userId: String) {
        viewModelScope.launch {
            _selectedAccountHistory.value = accountRepository.fetchAccountHistory(userId)
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    class Factory(private val repo: AccountRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AccountsViewModel(repo) as T
    }
}
