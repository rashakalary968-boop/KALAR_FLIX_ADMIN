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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminSession
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatIsoDateShort
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.OperationsViewModel

@Composable
fun SecurityScreen(
    session: AdminSession,
    operationsViewModel: OperationsViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val auditLogs by operationsViewModel.auditLogs.collectAsStateWithLifecycle()
    val loginHistory by operationsViewModel.loginHistory.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        operationsViewModel.loadSecurityLogs()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("security_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.securityTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard3D(accentCrimson = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldActive)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("پاراستنی دانیشتن و داتا", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("• چوونەژوورەوە: Supabase Auth JWT + پشکنینی role=admin و is_active=true", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    Text("• مۆڵەتی ئەدمینی ئێستا: ${session.role}", style = MaterialTheme.typography.bodySmall, color = CyanInfo)
                    Text("• کلیلە نهێنییەکان: service_role key لە ئەپەکەدا بوونی نییە (تەنها لە Edge Function)", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    Text("• پاراستنی RLS: چالاک لەسەر هەموو خشتەکان", style = MaterialTheme.typography.bodySmall, color = EmeraldActive)
                }
            }

            item {
                GlassCard3D {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CinemaRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ئاستەکانی مۆڵەتی ئەدمین", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• super_admin / admin: کۆنترۆڵی تەواو (ئەکاونت، ناوەڕۆک، ڕێکلام، ئاسایش)", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    Text("• content_admin: بەڕێوەبردنی فیلم و زنجیرە", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    Text("• ads_admin: بەڕێوەبردنی ڕێکلام و بانگەشە", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Login, contentDescription = null, tint = CyanInfo)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مێژووی چوونەژوورەوە", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
            }

            if (loginHistory.isEmpty()) {
                item { KurdishEmptyView(title = strings.noData) }
            } else {
                items(loginHistory.take(15)) { item ->
                    GlassCard3D(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.email ?: "—", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text(
                                    text = "${item.deviceName ?: ""} • ${formatIsoDateShort(item.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedGray
                                )
                            }
                            StatusBadge(
                                text = item.status,
                                color = if (item.status == "success") EmeraldActive else RubyDanger
                            )
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = CinemaRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مێژووی کردارەکانی ئەدمین", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
            }

            if (auditLogs.isEmpty()) {
                item { KurdishEmptyView(title = strings.noData) }
            } else {
                items(auditLogs.take(25)) { log ->
                    GlassCard3D(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(log.action, style = MaterialTheme.typography.titleSmall, color = CinemaRed)
                            Text(formatIsoDateShort(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                        }
                        if (!log.details.isNullOrBlank()) {
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                        }
                        if (!log.adminEmail.isNullOrBlank()) {
                            Text(log.adminEmail, style = MaterialTheme.typography.labelSmall, color = MutedGray)
                        }
                    }
                }
            }
        }
    }
}
