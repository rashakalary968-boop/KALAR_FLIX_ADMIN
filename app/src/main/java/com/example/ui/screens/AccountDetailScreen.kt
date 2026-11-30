package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ManagedUserWithDevices
import com.example.data.model.UserDevice
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatIsoDateShort
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.AccountsViewModel

@Composable
fun AccountDetailScreen(
    accountId: String,
    viewModel: AccountsViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val allAccounts by viewModel.filteredAccounts.collectAsStateWithLifecycle()
    val history by viewModel.selectedAccountHistory.collectAsStateWithLifecycle()

    val item: ManagedUserWithDevices? = allAccounts.firstOrNull { it.user.id == accountId }

    LaunchedEffect(accountId) {
        viewModel.loadHistory(accountId)
    }

    var confirmDeleteUser by remember { mutableStateOf(false) }
    var confirmResetDevices by remember { mutableStateOf(false) }
    var deviceToRemove by remember { mutableStateOf<UserDevice?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("account_detail_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = item?.user?.username ?: item?.user?.email ?: strings.accountsTitle,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }

        if (item == null) {
            KurdishEmptyView(title = strings.noData)
            return
        }

        val u = item.user
        var maxDevices by remember(u.maxDevices) { mutableIntStateOf(u.maxDevices) }
        var blockExtra by remember(u.blockExtraDevices) { mutableStateOf(u.blockExtraDevices) }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account Summary & Status Controls
            item {
                GlassCard3D(accentCrimson = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.email ?: "", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                text = "ڕۆڵ: ${u.role} • بەسەرچوون: ${formatIsoDateShort(u.expiresAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                        StatusBadge(
                            text = when {
                                !u.isActive -> strings.suspended
                                item.isExpired -> strings.expired
                                else -> strings.active
                            },
                            color = when {
                                !u.isActive -> RubyDanger
                                item.isExpired -> AmberWarning
                                else -> EmeraldActive
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(strings.extendDuration, style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val ext = listOf(7 to "+٧ ڕۆژ", 30 to "+١ مانگ", 90 to "+٣ مانگ", 365 to "+١ ساڵ")
                        items(ext) { (days, label) ->
                            SecondaryGlassButton(
                                text = label,
                                icon = Icons.Rounded.Schedule,
                                onClick = { viewModel.extendAccount(u.id, u.expiresAt, days) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryGlassButton(
                            text = if (u.isActive) strings.suspendAccount else strings.activateAccount,
                            icon = if (u.isActive) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                            tint = if (u.isActive) AmberWarning else EmeraldActive,
                            onClick = { viewModel.toggleActive(u.id, !u.isActive) },
                            modifier = Modifier.weight(1f),
                            testTag = "toggle_account_active"
                        )
                        SecondaryGlassButton(
                            text = strings.delete,
                            icon = Icons.Rounded.Delete,
                            tint = RubyDanger,
                            onClick = { confirmDeleteUser = true },
                            modifier = Modifier.weight(1f),
                            testTag = "delete_account_button"
                        )
                    }
                }
            }

            // Server-Enforced Device Control
            item {
                GlassCard3D {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Devices, contentDescription = null, tint = CyanInfo)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.deviceControlTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                        StatusBadge(
                            text = "${item.devices.size} / ${u.maxDevices}",
                            color = CyanInfo
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.deviceLimit, style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 5, 10).forEach { limit ->
                            FilterChip(
                                selected = maxDevices == limit,
                                onClick = {
                                    maxDevices = limit
                                    viewModel.updateDevicePolicy(u.id, limit, blockExtra)
                                },
                                label = { Text("$limit") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.blockExtraDevices,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = blockExtra,
                            onCheckedChange = { checked ->
                                blockExtra = checked
                                viewModel.updateDevicePolicy(u.id, maxDevices, checked)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = CinemaRed)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    if (item.devices.isEmpty()) {
                        KurdishEmptyView(
                            title = strings.noDevicesConnected,
                            icon = Icons.Rounded.PhoneAndroid
                        )
                    } else {
                        item.devices.forEach { dev ->
                            GlassCard3D(
                                modifier = Modifier.padding(vertical = 4.dp),
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.deviceName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "${dev.osType} • ${formatIsoDateShort(dev.lastActiveAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedGray
                                        )
                                    }
                                    IconButton(onClick = { deviceToRemove = dev }) {
                                        Icon(
                                            Icons.Rounded.RemoveCircleOutline,
                                            contentDescription = strings.delete,
                                            tint = RubyDanger
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        PrimaryCrimsonButton(
                            text = strings.resetAllDevices,
                            icon = Icons.Rounded.DeleteSweep,
                            onClick = { confirmResetDevices = true },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "reset_devices_button"
                        )
                    }
                }
            }

            // Account History
            item {
                GlassCard3D {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = CinemaRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.accountHistory, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val logs = history?.auditLogs.orEmpty()
                    val logins = history?.loginHistory.orEmpty()
                    if (logs.isEmpty() && logins.isEmpty()) {
                        Text(
                            text = "هیچ مێژوویەک بۆ ئەم ئەکاونتە تۆمار نەکراوە",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    } else {
                        logins.take(5).forEach { lh ->
                            Text(
                                text = "• چوونەژوورەوە (${lh.status}): ${lh.deviceName ?: ""} • ${formatIsoDateShort(lh.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                        logs.take(8).forEach { al ->
                            Text(
                                text = "• ${al.action}: ${al.details ?: ""} • ${formatIsoDateShort(al.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteUser) {
        ConfirmDangerDialog(
            title = strings.confirmDangerTitle,
            message = strings.deleteAccountConfirm,
            confirmLabel = strings.delete,
            onConfirm = {
                confirmDeleteUser = false
                viewModel.deleteAccount(accountId) { onBack() }
            },
            onDismiss = { confirmDeleteUser = false }
        )
    }

    if (confirmResetDevices) {
        ConfirmDangerDialog(
            title = strings.confirmDangerTitle,
            message = strings.resetDevicesConfirm,
            confirmLabel = strings.resetAllDevices,
            onConfirm = {
                confirmResetDevices = false
                viewModel.resetDevices(accountId)
            },
            onDismiss = { confirmResetDevices = false }
        )
    }

    deviceToRemove?.let { dev ->
        ConfirmDangerDialog(
            title = strings.confirmDangerTitle,
            message = "${strings.removeDeviceConfirm} (${dev.deviceName})",
            confirmLabel = strings.delete,
            onConfirm = {
                viewModel.removeDevice(dev.id, accountId)
                deviceToRemove = null
            },
            onDismiss = { deviceToRemove = null }
        )
    }
}
