package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BreakdownSegment
import com.example.ui.components.DistributionBreakdownBar
import com.example.ui.components.GlassCard3D
import com.example.ui.components.GrowthLineChart
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.KurdishLoadingView
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.ContentUiState
import com.example.ui.viewmodel.ContentViewModel
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.OperationsViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReportsScreen(
    dashboardViewModel: DashboardViewModel,
    contentViewModel: ContentViewModel,
    operationsViewModel: OperationsViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dashState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val contentState by contentViewModel.rawState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        dashboardViewModel.load(showLoadingSpinner = false)
        contentViewModel.loadContent()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.reportsTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
        }

        val snapshot = (dashState as? DashboardUiState.Success)?.snapshot
        if (snapshot == null) {
            KurdishLoadingView()
            return
        }

        val topWatched = (contentState as? ContentUiState.Success)?.items
            ?.filter { (it.viewsCount ?: 0L) > 0L }
            ?.sortedByDescending { it.viewsCount ?: 0L }
            ?.take(8)
            .orEmpty()

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard3D(accentCrimson = true) {
                    Text("ئاماری بەکارهێنەران", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(10.dp))
                    DistributionBreakdownBar(
                        segments = listOf(
                            BreakdownSegment(strings.active, snapshot.activeUsers, EmeraldActive),
                            BreakdownSegment(strings.expired, snapshot.expiredUsers, AmberWarning),
                            BreakdownSegment(strings.suspended, snapshot.suspendedUsers, RubyDanger)
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("گرافی مانگانەی گەشە", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    Spacer(modifier = Modifier.height(10.dp))
                    GrowthLineChart(points = snapshot.growthPoints)
                }
            }

            item {
                GlassCard3D {
                    Text("ئاماری ناوەڕۆک", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(10.dp))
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

            item {
                GlassCard3D {
                    Text("ئاماری ڕێکلام", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ڕێکلامە چالاکەکان: ${snapshot.activeAdsCount}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    Text("کۆی پیشاندان: ${snapshot.totalAdImpressions}", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    Text("کۆی کلیک: ${snapshot.totalAdClicks}", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                }
            }

            item {
                GlassCard3D {
                    Text("زۆرترین ناوەڕۆکی بینراو", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (topWatched.isEmpty()) {
                        KurdishEmptyView(
                            title = "هێشتا داتای بینین (views_count) تۆمار نەکراوە",
                            icon = Icons.Rounded.Movie
                        )
                    } else {
                        topWatched.forEach { m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(m.title, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CyanInfo)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${m.viewsCount}", style = MaterialTheme.typography.labelMedium, color = CyanInfo)
                                }
                            }
                        }
                    }
                }
            }

            item {
                PrimaryCrimsonButton(
                    text = strings.exportReport,
                    icon = Icons.Rounded.Download,
                    onClick = {
                        scope.launch {
                            val csv = operationsViewModel.generateCsvReport()
                            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val file = File(exportDir, "kalar_flix_report_${System.currentTimeMillis()}.csv")
                            file.writeText(csv)
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "KALAR FLIX ADMIN Report")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, strings.exportReport))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    testTag = "export_report_button"
                )
            }
        }
    }
}
