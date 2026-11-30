package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ContentType
import com.example.data.model.MovieItem
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.KurdishErrorView
import com.example.ui.components.KurdishLoadingView
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.ContentUiState
import com.example.ui.viewmodel.ContentViewModel

@Composable
fun ContentScreen(
    viewModel: ContentViewModel,
    adminEmail: String?,
    onAddContent: () -> Unit,
    onEditContent: (MovieItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val rawState by viewModel.rawState.collectAsStateWithLifecycle()
    val filtered by viewModel.filteredContent.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var itemToDelete by remember { mutableStateOf<MovieItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadContent()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.contentTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { viewModel.loadContent() },
                    modifier = Modifier.testTag("content_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = strings.retry, tint = PureWhite)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearch(it) },
                placeholder = { Text(strings.search, color = MutedGray) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CinemaRed) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaRed,
                    unfocusedBorderColor = SubtleBorder,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    focusedContainerColor = GlassSurfaceElevated.copy(alpha = 0.45f),
                    unfocusedContainerColor = GlassSurfaceElevated.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("content_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    null to strings.all,
                    ContentType.MOVIE to strings.typeMovie,
                    ContentType.SERIES to strings.typeSeries,
                    ContentType.ANIMATION to strings.typeAnimation,
                    ContentType.DOCUMENTARY to strings.typeDocumentary
                )
                items(tabs) { (type, label) ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { viewModel.setTypeFilter(type) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaRed,
                            selectedLabelColor = PureWhite,
                            containerColor = GlassSurfaceElevated,
                            labelColor = MutedGray
                        )
                    )
                }
            }

            when (val state = rawState) {
                is ContentUiState.Loading -> KurdishLoadingView(modifier = Modifier.weight(1f))
                is ContentUiState.Error -> KurdishErrorView(
                    message = state.message,
                    onRetry = { viewModel.loadContent() }
                )
                is ContentUiState.Success -> {
                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            KurdishEmptyView(
                                title = strings.noData,
                                subtitle = "بۆ زیادکردنی فیلم یان زنجیرە دوگمەی + دابگرە",
                                icon = Icons.Rounded.Movie
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id ?: it.title }) { movie ->
                                ContentRowCard(
                                    movie = movie,
                                    onEdit = { onEditContent(movie) },
                                    onDelete = { itemToDelete = movie }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddContent,
            containerColor = CinemaRed,
            contentColor = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_content_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addContent)
        }
    }

    itemToDelete?.let { movie ->
        ConfirmDangerDialog(
            title = strings.confirmDangerTitle,
            message = "${strings.deleteContentConfirm}\n(${movie.title})",
            confirmLabel = strings.delete,
            onConfirm = {
                viewModel.deleteMovie(movie, adminEmail)
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }
}

@Composable
private fun ContentRowCard(
    movie: MovieItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val type = ContentType.fromApi(movie.contentType)
    val typeLabel = when (type) {
        ContentType.MOVIE -> strings.typeMovie
        ContentType.SERIES -> strings.typeSeries
        ContentType.ANIMATION -> strings.typeAnimation
        ContentType.DOCUMENTARY -> strings.typeDocumentary
    }

    GlassCard3D(
        onClick = onEdit,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(102.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassHighlight),
                contentAlignment = Alignment.Center
            ) {
                if (!movie.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = movie.posterUrl,
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = MutedGray)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        text = typeLabel,
                        color = when (type) {
                            ContentType.MOVIE -> CinemaRed
                            ContentType.SERIES -> CyanInfo
                            ContentType.ANIMATION -> AmberWarning
                            ContentType.DOCUMENTARY -> EmeraldActive
                        }
                    )
                    if (movie.isFeatured == true) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.Star, contentDescription = strings.featuredLabel, tint = AmberWarning, modifier = Modifier.size(16.dp))
                    }
                    if (movie.isRecommended == true) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.ThumbUp, contentDescription = strings.recommendedLabel, tint = EmeraldActive, modifier = Modifier.size(15.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        movie.releaseYear?.toString(),
                        movie.genre?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (movie.qualities ?: emptyList()).take(4).forEach { q ->
                        Surface(
                            color = GlassHighlight,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = q,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Column {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_content_button")) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = CyanInfo)
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_content_button")) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = RubyDanger)
                }
            }
        }
    }
}
