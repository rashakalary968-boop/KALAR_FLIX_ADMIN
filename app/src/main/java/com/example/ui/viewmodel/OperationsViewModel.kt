package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.AuditLogItem
import com.example.data.model.LoginHistoryItem
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionRecord
import com.example.data.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OperationsViewModel(
    private val operationsRepository: OperationsRepository
) : ViewModel() {

    private val _plans = MutableStateFlow<List<SubscriptionPlan>>(emptyList())
    val plans: StateFlow<List<SubscriptionPlan>> = _plans.asStateFlow()

    private val _subscriptions = MutableStateFlow<List<SubscriptionRecord>>(emptyList())
    val subscriptions: StateFlow<List<SubscriptionRecord>> = _subscriptions.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogItem>>(emptyList())
    val auditLogs: StateFlow<List<AuditLogItem>> = _auditLogs.asStateFlow()

    private val _loginHistory = MutableStateFlow<List<LoginHistoryItem>>(emptyList())
    val loginHistory: StateFlow<List<LoginHistoryItem>> = _loginHistory.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun loadSubscriptions() {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.fetchSubscriptionPlans().onSuccess { _plans.value = it }
            operationsRepository.fetchSubscriptions().onSuccess { _subscriptions.value = it }
            _isBusy.value = false
        }
    }

    fun createPlan(
        name: String,
        durationDays: Int,
        price: Double?,
        maxDevices: Int,
        maxQuality: String,
        adFree: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.createPlan(
                SubscriptionPlan(
                    name = name,
                    durationDays = durationDays,
                    price = price,
                    maxDevices = maxDevices,
                    maxQuality = maxQuality,
                    adFree = adFree
                )
            ).fold(
                onSuccess = {
                    _message.value = "پلانی نوێ دروستکرا"
                    loadSubscriptions()
                },
                onFailure = { _message.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.deletePlan(planId).fold(
                onSuccess = {
                    _message.value = "پلان سڕایەوە"
                    loadSubscriptions()
                },
                onFailure = { _message.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun renewUserWithPlan(userId: String, plan: SubscriptionPlan, adminId: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.renewUserSubscription(userId, plan, adminId).fold(
                onSuccess = {
                    _message.value = "بەشداریکردن نوێکرایەوە (${plan.name})"
                    loadSubscriptions()
                },
                onFailure = { _message.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.fetchNotifications().fold(
                onSuccess = { _notifications.value = it },
                onFailure = { _message.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun sendNotification(
        title: String,
        body: String,
        category: String,
        targetUserId: String?,
        adminId: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.sendNotification(title, body, category, targetUserId, adminId).fold(
                onSuccess = { item ->
                    _message.value = "ئاگادارکردنەوە نێردرا (${item.deliveryChannel}: ${item.deliveryStatus})"
                    loadNotifications()
                },
                onFailure = { _message.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun loadSecurityLogs() {
        viewModelScope.launch {
            _isBusy.value = true
            operationsRepository.fetchAuditLogs().onSuccess { _auditLogs.value = it }
            operationsRepository.fetchLoginHistory().onSuccess { _loginHistory.value = it }
            _isBusy.value = false
        }
    }

    suspend fun generateCsvReport(): String = operationsRepository.buildCsvReport()

    fun clearMessage() {
        _message.value = null
    }

    class Factory(private val repo: OperationsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = OperationsViewModel(repo) as T
    }
}
