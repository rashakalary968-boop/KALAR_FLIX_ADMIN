package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.data.model.DashboardSnapshot
import com.example.ui.components.BreakdownSegment
import com.example.ui.components.DistributionBreakdownBar
import com.example.ui.components.GlassCard3D
import com.example.ui.components.GrowthLineChart
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.KurdishErrorView
import com.example.ui.components.KurdishLoadingView
import com.example.ui.components.StatTile3D
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatIsoDateShort
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.theme.SilverText
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.DashboardViewModel

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateAccounts: () -> Unit,
    onNavigateContent: () -> Unit,
    onNavigateAds: () -> Unit,
    onOpenSqlMigration: () -> Unit
) {
    val strings = LocalAppStrings.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Executive Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = strings.dashboardTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaRed
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val health = (uiState as? DashboardUiState.Success)?.snapshot?.serverHealth
                if (health != null) {
                    StatusBadge(
                        text = if (health.isConnected) "${strings.serverOnline} • ${health.latencyMs}ms"
                        else strings.serverOffline,
                        color = if (health.isConnected) EmeraldActive else RubyDanger
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                IconButton(
                    onClick = { viewModel.load(showLoadingSpinner = false) },
                    modifier = Modifier.testTag("dashboard_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.retry,
                        tint = if (isRefreshing) CinemaRed else PureWhite
                    )
                }
            }
        }

        when (val state = uiState) {
            is DashboardUiState.Loading -> {
                KurdishLoadingView(modifier = Modifier.weight(1f))
            }
            is DashboardUiState.Error -> {
                KurdishErrorView(
                    message = state.message,
                    onRetry = { viewModel.load() }
                )
            }
            is DashboardUiState.Success -> {
                DashboardContent(
                    snapshot = state.snapshot,
                    onNavigateAccounts = onNavigateAccounts,
                    onNavigateContent = onNavigateContent,
                    onNavigateAds = onNavigateAds,
                    onOpenSqlMigration = onOpenSqlMigration
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    snapshot: DashboardSnapshot,
    onNavigateAccounts: () -> Unit,
    onNavigateContent: () -> Unit,
    onNavigateAds: () -> Unit,
    onOpenSqlMigration: () -> Unit
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (snapshot.serverHealth.missingSchemaTables.isNotEmpty()) {
            item {
                GlassCard3D(
                    accentCrimson = true,
                    onClick = onOpenSqlMigration
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = AmberWarning
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "هەندێک خشتەی داتابەیس هێشتا دروست نەکراون",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "خشتەکان: ${snapshot.serverHealth.missingSchemaTables.joinToString()} • کلیک بکە بۆ بینینی Migration SQL",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverText
                            )
                        }
                    }
                }
            }
        }

        // Responsive KPI Grid (2 cols compact, 4 cols expanded)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 600.dp
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile3D(strings.totalUsers, snapshot.totalUsers.toString(), Icons.Rounded.Group, CyanInfo, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.activeAccounts, snapshot.activeUsers.toString(), Icons.Rounded.CheckCircle, EmeraldActive, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.expiredAccounts, snapshot.expiredUsers.toString(), Icons.Rounded.HourglassEmpty, AmberWarning, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.suspendedAccounts, snapshot.suspendedUsers.toString(), Icons.Rounded.Block, RubyDanger, Modifier.weight(1f), onClick = onNavigateAccounts)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile3D(strings.connectedDevices, snapshot.totalConnectedDevices.toString(), Icons.Rounded.Devices, CyanInfo, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.totalContent, snapshot.totalMovies.toString(), Icons.Rounded.Movie, CinemaRed, Modifier.weight(1f), onClick = onNavigateContent)
                            StatTile3D(strings.activeAds, snapshot.activeAdsCount.toString(), Icons.Rounded.Campaign, AmberWarning, Modifier.weight(1f), onClick = onNavigateAds)
                            StatTile3D(
                                title = strings.adRevenue,
                                value = snapshot.adRevenueTotal?.let { "${it.toLong()} ${snapshot.adRevenueCurrency}" } ?: "—",
                                icon = Icons.Rounded.Payments,
                                accentColor = EmeraldActive,
                                modifier = Modifier.weight(1f),
                                subtitle = if (snapshot.adRevenueTotal == null) strings.noRevenueRecorded else null,
                                onClick = onNavigateAds
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile3D(strings.totalUsers, snapshot.totalUsers.toString(), Icons.Rounded.Group, CyanInfo, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.activeAccounts, snapshot.activeUsers.toString(), Icons.Rounded.CheckCircle, EmeraldActive, Modifier.weight(1f), onClick = onNavigateAccounts)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile3D(strings.expiredAccounts, snapshot.expiredUsers.toString(), Icons.Rounded.HourglassEmpty, AmberWarning, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.suspendedAccounts, snapshot.suspendedUsers.toString(), Icons.Rounded.Block, RubyDanger, Modifier.weight(1f), onClick = onNavigateAccounts)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile3D(strings.connectedDevices, snapshot.totalConnectedDevices.toString(), Icons.Rounded.Devices, CyanInfo, Modifier.weight(1f), onClick = onNavigateAccounts)
                            StatTile3D(strings.totalContent, snapshot.totalMovies.toString(), Icons.Rounded.Movie, CinemaRed, Modifier.weight(1f), onClick = onNavigateContent)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile3D(strings.activeAds, snapshot.activeAdsCount.toString(), Icons.Rounded.Campaign, AmberWarning, Modifier.weight(1f), onClick = onNavigateAds)
                            StatTile3D(
                                title = strings.adRevenue,
                                value = snapshot.adRevenueTotal?.let { "${it.toLong()} ${snapshot.adRevenueCurrency}" } ?: "—",
                                icon = Icons.Rounded.Payments,
                                accentColor = EmeraldActive,
                                modifier = Modifier.weight(1f),
                                subtitle = if (snapshot.adRevenueTotal == null) "تۆمار نەکراوە" else null,
                                onClick = onNavigateAds
                            )
                        }
                    }
                }
            }
        }

        // Content Catalog Breakdown Card
        item {
            GlassCard3D(onClick = onNavigateContent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.totalContent,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "${snapshot.totalMovies}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaRed,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                DistributionBreakdownBar(
                    segments = listOf(
                        BreakdownSegment(strings.moviesCount, snapshot.moviesCount, CinemaRed),
                        BreakdownSegment(strings.seriesCount, snapshot.seriesCount, CyanInfo),
                        BreakdownSegment(strings.animationCount, snapshot.animationCount, AmberWarning),
                        BreakdownSegment(strings.docCount, snapshot.documentaryCount, EmeraldActive)
                    )
                )
            }
        }

        // Account Growth Chart & Usage Stats
        item {
            GlassCard3D(accentCrimson = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = CinemaRed
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.accountGrowthChart,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                    }
                    StatusBadge(
                        text = strings.usageStats,
                        color = CyanInfo
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                GrowthLineChart(points = snapshot.growthPoints)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    UsageMiniStat("پیشاندانی ڕێکلام", snapshot.totalAdImpressions.toString())
                    UsageMiniStat("کلیکی ڕێکلام", snapshot.totalAdClicks.toString())
                    val ctr = if (snapshot.totalAdImpressions > 0) {
                        String.format("%.1f%%", (snapshot.totalAdClicks * 100.0) / snapshot.totalAdImpressions)
                    } else "0%"
                    UsageMiniStat("ڕێژەی CTR", ctr)
                }
            }
        }

        // Server Status & Recent Activities
        item {
            GlassCard3D {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = CinemaRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.recentActivities,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (snapshot.serverHealth.isConnected) Icons.Rounded.CloudDone
                            else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (snapshot.serverHealth.isConnected) EmeraldActive else RubyDanger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = snapshot.serverHealth.statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGray
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (snapshot.recentActivities.isEmpty()) {
                    KurdishEmptyView(
                        title = strings.noData,
                        subtitle = "چالاکییەکانی ئەدمین لێرە دەردەکەون"
                    )
                } else {
                    snapshot.recentActivities.take(6).forEach { log ->
                        Surface(
                            color = DeepCrimson.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.action,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PureWhite
                                    )
                                    if (!log.details.isNullOrBlank()) {
                                        Text(
                                            text = log.details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedGray
                                        )
                                    }
                                }
                                Text(
                                    text = formatIsoDateShort(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedGray
        )
    }
}
