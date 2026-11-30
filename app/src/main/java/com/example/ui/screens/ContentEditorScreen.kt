package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ContentType
import com.example.data.model.MovieItem
import com.example.data.model.MovieUpsertPayload
import com.example.ui.components.GlassCard3D
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyContainer
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.ContentViewModel

@Composable
fun ContentEditorScreen(
    existingMovie: MovieItem?,
    viewModel: ContentViewModel,
    adminEmail: String?,
    onOpenSeasonsManager: (MovieItem) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearLinkCheck() }
    }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val linkCheck by viewModel.linkCheckResult.collectAsStateWithLifecycle()
    val isCheckingLink by viewModel.isCheckingLink.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf(existingMovie?.title ?: "") }
    var description by remember { mutableStateOf(existingMovie?.description ?: "") }
    var posterUrl by remember { mutableStateOf(existingMovie?.posterUrl ?: "") }
    var videoUrl by remember { mutableStateOf(existingMovie?.videoUrl ?: "") }
    var trailerUrl by remember { mutableStateOf(existingMovie?.trailerUrl ?: "") }
    var releaseYear by remember { mutableStateOf(existingMovie?.releaseYear?.toString() ?: "") }
    var genre by remember { mutableStateOf(existingMovie?.genre ?: "") }
    var contentType by remember { mutableStateOf(ContentType.fromApi(existingMovie?.contentType)) }
    val selectedQualities = remember {
        mutableStateListOf<String>().apply {
            addAll(existingMovie?.qualities ?: listOf("720p", "1080p"))
        }
    }
    var subtitlesText by remember { mutableStateOf((existingMovie?.subtitles ?: listOf("کوردی")).joinToString(", ")) }
    var languagesText by remember { mutableStateOf((existingMovie?.audioLanguages ?: listOf("ئینگلیزی")).joinToString(", ")) }
    var isFeatured by remember { mutableStateOf(existingMovie?.isFeatured ?: false) }
    var isRecommended by remember { mutableStateOf(existingMovie?.isRecommended ?: false) }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                viewModel.uploadPoster(bytes, mime) { uploadedUrl ->
                    posterUrl = uploadedUrl
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("content_editor_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (existingMovie == null) strings.addContent else strings.editContent,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Content Type Selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val types = listOf(
                    ContentType.MOVIE to strings.typeMovie,
                    ContentType.SERIES to strings.typeSeries,
                    ContentType.ANIMATION to strings.typeAnimation,
                    ContentType.DOCUMENTARY to strings.typeDocumentary
                )
                items(types) { (t, label) ->
                    FilterChip(
                        selected = contentType == t,
                        onClick = { contentType = t },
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

            if (posterUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GlassHighlight)
                ) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.titleLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("content_title_input")
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = posterUrl,
                    onValueChange = { posterUrl = it },
                    label = { Text(strings.posterUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SecondaryGlassButton(
                    text = "وێنە",
                    icon = Icons.Rounded.Image,
                    onClick = {
                        posterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    testTag = "pick_poster_button"
                )
            }

            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = { Text(strings.videoUrlLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("content_video_url_input")
            )

            // Real Video Link Checker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryGlassButton(
                    text = if (isCheckingLink) "پشکنین..." else strings.checkVideoLink,
                    icon = Icons.Rounded.Link,
                    tint = CyanInfo,
                    onClick = { if (!isCheckingLink && videoUrl.isNotBlank()) viewModel.checkVideoLink(videoUrl) },
                    testTag = "check_video_link_button"
                )
                if (isCheckingLink) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CyanInfo, strokeWidth = 2.dp)
                }
            }

            AnimatedVisibility(visible = linkCheck != null) {
                linkCheck?.let { res ->
                    Surface(
                        color = if (res.isReachable) EmeraldContainer else RubyContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (res.isReachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (res.isReachable) EmeraldActive else RubyDanger
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(res.message, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                if (!res.contentType.isNullOrBlank()) {
                                    Text("جۆری فایل: ${res.contentType}", style = MaterialTheme.typography.labelSmall, color = MutedGray)
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = trailerUrl,
                onValueChange = { trailerUrl = it },
                label = { Text(strings.trailerUrlLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = releaseYear,
                    onValueChange = { releaseYear = it.filter(Char::isDigit).take(4) },
                    label = { Text(strings.yearLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text(strings.genreLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.descriptionLabel) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Text(strings.qualitiesLabel, style = MaterialTheme.typography.labelLarge, color = PureWhite)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("480p", "720p", "1080p", "4K").forEach { q ->
                    val selected = q in selectedQualities
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) selectedQualities.remove(q) else selectedQualities.add(q)
                        },
                        label = { Text(q) }
                    )
                }
            }

            OutlinedTextField(
                value = subtitlesText,
                onValueChange = { subtitlesText = it },
                label = { Text(strings.subtitlesLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = languagesText,
                onValueChange = { languagesText = it },
                label = { Text(strings.languagesLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            GlassCard3D {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.featuredLabel, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    Switch(
                        checked = isFeatured,
                        onCheckedChange = { isFeatured = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = CinemaRed)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.recommendedLabel, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    Switch(
                        checked = isRecommended,
                        onCheckedChange = { isRecommended = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = CinemaRed)
                    )
                }
            }

            if (existingMovie != null && (contentType == ContentType.SERIES || contentType == ContentType.ANIMATION)) {
                SecondaryGlassButton(
                    text = strings.manageSeasons,
                    icon = Icons.Rounded.PlaylistPlay,
                    tint = CyanInfo,
                    onClick = { onOpenSeasonsManager(existingMovie) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "open_seasons_manager_button"
                )
            }

            PrimaryCrimsonButton(
                text = strings.save,
                icon = Icons.Rounded.Save,
                enabled = !isBusy && title.isNotBlank(),
                onClick = {
                    val payload = MovieUpsertPayload(
                        title = title.trim(),
                        description = description.trim().ifBlank { null },
                        posterUrl = posterUrl.trim().ifBlank { null },
                        videoUrl = videoUrl.trim().ifBlank { null },
                        trailerUrl = trailerUrl.trim().ifBlank { null },
                        releaseYear = releaseYear.toIntOrNull(),
                        genre = genre.trim().ifBlank { null },
                        contentType = contentType.apiValue,
                        qualities = selectedQualities.ifEmpty { listOf("720p") },
                        subtitles = subtitlesText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                        audioLanguages = languagesText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                        isFeatured = isFeatured,
                        isRecommended = isRecommended
                    )
                    viewModel.saveMovie(existingMovie?.id, payload, adminEmail) {
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                testTag = "save_content_button"
            )
        }
    }
}
