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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.model.SubscriptionPlan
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
import com.example.ui.viewmodel.OperationsViewModel

@Composable
fun SubscriptionsScreen(
    operationsViewModel: OperationsViewModel,
    accountsViewModel: AccountsViewModel,
    adminId: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val plans by operationsViewModel.plans.collectAsStateWithLifecycle()
    val subscriptions by operationsViewModel.subscriptions.collectAsStateWithLifecycle()
    val users by accountsViewModel.filteredAccounts.collectAsStateWithLifecycle()
    val isBusy by operationsViewModel.isBusy.collectAsStateWithLifecycle()

    var planName by remember { mutableStateOf("") }
    var planDays by remember { mutableStateOf("30") }
    var planPrice by remember { mutableStateOf("") }
    var planDevices by remember { mutableStateOf("2") }
    var planQuality by remember { mutableStateOf("1080p") }
    var adFree by remember { mutableStateOf(true) }

    var selectedUserForRenew by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        operationsViewModel.loadSubscriptions()
        accountsViewModel.loadAccounts()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("subscriptions_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.subscriptionsTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Create Subscription Plan
            item {
                GlassCard3D(accentCrimson = true) {
                    Text("دروستکردنی پلانی بەشداریکردن", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = planName,
                        onValueChange = { planName = it },
                        label = { Text("ناوی پلان (نموونە: VIP مانگانە)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = planDays,
                            onValueChange = { planDays = it.filter(Char::isDigit) },
                            label = { Text("ڕۆژ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = planDevices,
                            onValueChange = { planDevices = it.filter(Char::isDigit) },
                            label = { Text("مۆبایل") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = planPrice,
                            onValueChange = { planPrice = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("نرخ (IQD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p", "4K").forEach { q ->
                            FilterChip(
                                selected = planQuality == q,
                                onClick = { planQuality = q },
                                label = { Text(q) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("بێ ڕێکلام (Ad-Free)", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        Switch(
                            checked = adFree,
                            onCheckedChange = { adFree = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldActive)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    PrimaryCrimsonButton(
                        text = "زیادکردنی پلان",
                        icon = Icons.Rounded.Add,
                        enabled = !isBusy && planName.isNotBlank() && (planDays.toIntOrNull() ?: 0) > 0,
                        onClick = {
                            operationsViewModel.createPlan(
                                name = planName.trim(),
                                durationDays = planDays.toIntOrNull() ?: 30,
                                price = planPrice.toDoubleOrNull(),
                                maxDevices = planDevices.toIntOrNull() ?: 2,
                                maxQuality = planQuality,
                                adFree = adFree
                            )
                            planName = ""
                            planPrice = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Plans List
            item {
                Text("پلانە بەردەستەکان", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
            if (plans.isEmpty()) {
                item {
                    KurdishEmptyView(title = "هیچ پلانێک تۆمار نەکراوە", icon = Icons.Rounded.CardMembership)
                }
            } else {
                items(plans, key = { it.id ?: it.name }) { plan ->
                    PlanCard(
                        plan = plan,
                        onDelete = { plan.id?.let { operationsViewModel.deletePlan(it) } }
                    )
                }
            }

            // Quick Renew User Subscription
            if (plans.isNotEmpty() && users.isNotEmpty()) {
                item {
                    GlassCard3D {
                        Text("نوێکردنەوەی خێرای بەشداریکردنی ئەکاونت", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(users.take(20)) { u ->
                                FilterChip(
                                    selected = selectedUserForRenew == u.user.id,
                                    onClick = { selectedUserForRenew = u.user.id },
                                    label = { Text(u.user.username ?: u.user.email ?: u.user.id.take(6)) }
                                )
                            }
                        }
                        selectedUserForRenew?.let { uid ->
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(plans) { p ->
                                    SecondaryGlassButton(
                                        text = "نوێکردنەوە: ${p.name}",
                                        icon = Icons.Rounded.Autorenew,
                                        tint = EmeraldActive,
                                        onClick = { operationsViewModel.renewUserWithPlan(uid, p, adminId) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subscription History
            item {
                Text("مێژووی بەشداریکردنەکان", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }
            if (subscriptions.isEmpty()) {
                item {
                    KurdishEmptyView(title = strings.noData)
                }
            } else {
                items(subscriptions.take(25)) { sub ->
                    GlassCard3D(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(sub.planName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text(
                                    text = "کۆتایی: ${formatIsoDateShort(sub.expiresAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedGray
                                )
                            }
                            StatusBadge(
                                text = sub.status,
                                color = if (sub.status == "active") EmeraldActive else AmberWarning
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(plan: SubscriptionPlan, onDelete: () -> Unit) {
    GlassCard3D(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(plan.name, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                Text(
                    text = "${plan.durationDays} ڕۆژ • ${plan.maxDevices} ئامێر • ${plan.maxQuality}" +
                        (plan.price?.let { " • ${it.toLong()} ${plan.currency ?: "IQD"}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                    text = if (plan.adFree) "بێ ڕێکلام" else "بە ڕێکلام",
                    color = if (plan.adFree) CyanInfo else AmberWarning
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = RubyDanger)
                }
            }
        }
    }
}
