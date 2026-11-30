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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayCircle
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
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.ContentViewModel

@Composable
fun SeasonsManagerScreen(
    movieId: String,
    movieTitle: String,
    viewModel: ContentViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val seasons by viewModel.seasons.collectAsStateWithLifecycle()
    val episodes by viewModel.episodes.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var selectedSeasonId by remember { mutableStateOf<String?>(null) }
    var newSeasonNumber by remember { mutableStateOf("1") }
    var newSeasonTitle by remember { mutableStateOf("") }

    var epNumber by remember { mutableStateOf("1") }
    var epTitle by remember { mutableStateOf("") }
    var epVideoUrl by remember { mutableStateOf("") }
    var epDuration by remember { mutableStateOf("") }

    LaunchedEffect(movieId) {
        viewModel.loadSeasons(movieId)
    }

    LaunchedEffect(seasons) {
        if (selectedSeasonId == null || seasons.none { it.id == selectedSeasonId }) {
            selectedSeasonId = seasons.firstOrNull()?.id
            selectedSeasonId?.let { viewModel.loadEpisodes(it) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("seasons_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(strings.manageSeasons, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                Text(movieTitle, style = MaterialTheme.typography.bodySmall, color = MutedGray)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Add Season Card
            item {
                GlassCard3D(accentCrimson = true) {
                    Text("زیادکردنی وەرز", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newSeasonNumber,
                            onValueChange = { newSeasonNumber = it.filter(Char::isDigit) },
                            label = { Text("ژمارەی وەرز") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newSeasonTitle,
                            onValueChange = { newSeasonTitle = it },
                            label = { Text("ناونیشان") },
                            singleLine = true,
                            modifier = Modifier.weight(2f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    PrimaryCrimsonButton(
                        text = "زیادکردنی وەرز",
                        icon = Icons.Rounded.Add,
                        enabled = !isBusy && newSeasonNumber.toIntOrNull() != null,
                        onClick = {
                            val num = newSeasonNumber.toIntOrNull() ?: return@PrimaryCrimsonButton
                            viewModel.addSeason(movieId, num, newSeasonTitle.ifBlank { "وەرزی $num" })
                            newSeasonTitle = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Season Tabs
            if (seasons.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasons) { s ->
                            val sid = s.id ?: return@items
                            FilterChip(
                                selected = selectedSeasonId == sid,
                                onClick = {
                                    selectedSeasonId = sid
                                    viewModel.loadEpisodes(sid)
                                },
                                label = { Text(s.title ?: "وەرزی ${s.seasonNumber}") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { viewModel.deleteSeason(movieId, sid) },
                                        modifier = Modifier.padding(0.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = RubyDanger)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Add Episode Card
            val currentSid = selectedSeasonId
            if (currentSid != null) {
                item {
                    GlassCard3D {
                        Text("زیادکردنی ئەڵقەی نوێ", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = epNumber,
                                onValueChange = { epNumber = it.filter(Char::isDigit) },
                                label = { Text("ئەڵقە") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = epDuration,
                                onValueChange = { epDuration = it.filter(Char::isDigit) },
                                label = { Text("خولەک") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = epTitle,
                            onValueChange = { epTitle = it },
                            label = { Text("ناونیشانی ئەڵقە") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = epVideoUrl,
                            onValueChange = { epVideoUrl = it },
                            label = { Text(strings.videoUrlLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SecondaryGlassButton(
                            text = "زیادکردنی ئەڵقە",
                            icon = Icons.Rounded.Add,
                            tint = CinemaRed,
                            onClick = {
                                val num = epNumber.toIntOrNull() ?: return@SecondaryGlassButton
                                if (epTitle.isNotBlank() && epVideoUrl.isNotBlank()) {
                                    viewModel.addEpisode(
                                        seasonId = currentSid,
                                        episodeNumber = num,
                                        title = epTitle.trim(),
                                        videoUrl = epVideoUrl.trim(),
                                        durationMinutes = epDuration.toIntOrNull(),
                                        description = null
                                    )
                                    epTitle = ""
                                    epVideoUrl = ""
                                    epNumber = (num + 1).toString()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (episodes.isEmpty()) {
                    item {
                        KurdishEmptyView(title = "هیچ ئەڵقەیەک لەم وەرزەدا نییە", icon = Icons.Rounded.PlayCircle)
                    }
                } else {
                    items(episodes, key = { it.id ?: it.episodeNumber }) { ep ->
                        GlassCard3D(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ئەڵقەی ${ep.episodeNumber}: ${ep.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = ep.videoUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedGray,
                                        maxLines = 1
                                    )
                                }
                                IconButton(onClick = { ep.id?.let { viewModel.deleteEpisode(currentSid, it) } }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = RubyDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
