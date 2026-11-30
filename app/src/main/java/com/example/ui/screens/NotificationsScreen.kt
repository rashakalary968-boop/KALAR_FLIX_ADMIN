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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatIsoDateShort
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AccountsViewModel
import com.example.ui.viewmodel.OperationsViewModel

@Composable
fun NotificationsScreen(
    operationsViewModel: OperationsViewModel,
    accountsViewModel: AccountsViewModel,
    adminId: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val notifications by operationsViewModel.notifications.collectAsStateWithLifecycle()
    val users by accountsViewModel.filteredAccounts.collectAsStateWithLifecycle()
    val isBusy by operationsViewModel.isBusy.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("new_content") }
    var targetUserId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        operationsViewModel.loadNotifications()
        accountsViewModel.loadAccounts()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard3D(accentCrimson = true) {
                    Text(strings.sendNotification, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ئاگادارکردنەوەکان لە خشتەی notifications تۆمار دەکرێن و لە ڕێگەی Edge Function (send-notification) دەگەن بە خزمەتگوزاریی Push.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val cats = listOf(
                            "new_content" to "ناوەڕۆکی نوێ",
                            "expiry" to "بەسەرچوونی ئەکاونت",
                            "message" to "پەیام بۆ بەکارهێنەر",
                            "announcement" to "ڕاگەیاندنی گشتی"
                        )
                        items(cats) { (c, label) ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("وەرگر:", style = MaterialTheme.typography.labelMedium, color = MutedGray)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = targetUserId == null,
                                onClick = { targetUserId = null },
                                label = { Text("هەموو بەکارهێنەران") }
                            )
                        }
                        items(users.take(15)) { u ->
                            FilterChip(
                                selected = targetUserId == u.user.id,
                                onClick = { targetUserId = u.user.id },
                                label = { Text(u.user.username ?: u.user.email ?: u.user.id.take(6)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("سەردێڕ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("notification_title_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("ناوەڕۆکی پەیام") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("notification_body_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PrimaryCrimsonButton(
                        text = strings.sendNotification,
                        icon = Icons.AutoMirrored.Rounded.Send,
                        enabled = !isBusy && title.isNotBlank() && body.isNotBlank(),
                        onClick = {
                            operationsViewModel.sendNotification(
                                title = title.trim(),
                                body = body.trim(),
                                category = category,
                                targetUserId = targetUserId,
                                adminId = adminId
                            )
                            title = ""
                            body = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "send_notification_button"
                    )
                }
            }

            item {
                Text("مێژووی ئاگادارکردنەوەکان", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }

            if (notifications.isEmpty()) {
                item {
                    KurdishEmptyView(title = strings.noData, icon = Icons.Rounded.Notifications)
                }
            } else {
                items(notifications) { item ->
                    GlassCard3D(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                text = item.deliveryStatus,
                                color = if (item.deliveryStatus.contains("sent") || item.deliveryStatus.contains("delivered"))
                                    EmeraldActive else AmberWarning
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.body, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.deliveryChannel, style = MaterialTheme.typography.labelSmall, color = CyanInfo)
                            Text(formatIsoDateShort(item.createdAt), style = MaterialTheme.typography.labelSmall, color = MutedGray)
                        }
                    }
                }
            }
        }
    }
}
