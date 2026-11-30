package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.model.AdItem
import com.example.data.model.AdPlacement
import com.example.data.model.AdUpsertPayload
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.KurdishErrorView
import com.example.ui.components.KurdishLoadingView
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatIsoDateShort
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.AdsUiState
import com.example.ui.viewmodel.AdsViewModel
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdsScreen(
    viewModel: AdsViewModel,
    adminEmail: String?
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val rawState by viewModel.rawState.collectAsStateWithLifecycle()
    val filteredAds by viewModel.filteredAds.collectAsStateWithLifecycle()
    val selectedPlacement by viewModel.selectedPlacement.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var editingAd by remember { mutableStateOf<AdItem?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var adToDelete by remember { mutableStateOf<AdItem?>(null) }
    var showViewerApiDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAds()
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
                    text = strings.adsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    IconButton(
                        onClick = { showViewerApiDialog = true },
                        modifier = Modifier.testTag("viewer_ads_api_button")
                    ) {
                        Icon(Icons.Rounded.Api, contentDescription = strings.viewerApiTitle, tint = CyanInfo)
                    }
                    IconButton(
                        onClick = { viewModel.loadAds() },
                        modifier = Modifier.testTag("ads_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.retry, tint = PureWhite)
                    }
                }
            }

            // Placement Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedPlacement == null,
                        onClick = { viewModel.setPlacementFilter(null) },
                        label = { Text(strings.all) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CinemaRed,
                            selectedLabelColor = PureWhite,
                            containerColor = GlassSurfaceElevated,
                            labelColor = MutedGray
                        )
                    )
                }
                items(AdPlacement.entries) { placement ->
                    FilterChip(
                        selected = selectedPlacement == placement,
                        onClick = { viewModel.setPlacementFilter(placement) },
                        label = { Text(if (lang.isRtl) placement.kuLabel else placement.enLabel) },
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
                is AdsUiState.Loading -> KurdishLoadingView(modifier = Modifier.weight(1f))
                is AdsUiState.Error -> KurdishErrorView(
                    message = state.message,
                    onRetry = { viewModel.loadAds() }
                )
                is AdsUiState.Success -> {
                    if (filteredAds.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            KurdishEmptyView(
                                title = strings.noData,
                                subtitle = "بۆ دروستکردنی ڕێکلامی نوێ دوگمەی + دابگرە",
                                icon = Icons.Rounded.Campaign
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredAds, key = { it.id ?: it.title }) { ad ->
                                AdCardItem(
                                    ad = ad,
                                    isRtl = lang.isRtl,
                                    onToggle = { active -> viewModel.toggleAdActive(ad, active, adminEmail) },
                                    onEdit = {
                                        editingAd = ad
                                        showEditorSheet = true
                                    },
                                    onDelete = { adToDelete = ad }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingAd = null
                showEditorSheet = true
            },
            containerColor = CinemaRed,
            contentColor = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_ad_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.createAd)
        }
    }

    if (showEditorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditorSheet = false },
            sheetState = sheetState,
            containerColor = GlassSurfaceElevated
        ) {
            AdEditorSheet(
                existing = editingAd,
                isBusy = isBusy,
                onUploadMedia = { bytes, mime, isVideo, onUrl ->
                    viewModel.uploadMedia(bytes, mime, isVideo, onUrl)
                },
                onSave = { payload ->
                    viewModel.saveAd(editingAd?.id, payload, adminEmail) {
                        showEditorSheet = false
                    }
                },
                onCancel = { showEditorSheet = false }
            )
        }
    }

    adToDelete?.let { ad ->
        ConfirmDangerDialog(
            title = strings.confirmDangerTitle,
            message = "${strings.deleteAdConfirm}\n(${ad.title})",
            confirmLabel = strings.delete,
            onConfirm = {
                viewModel.deleteAd(ad, adminEmail)
                adToDelete = null
            },
            onDismiss = { adToDelete = null }
        )
    }

    if (showViewerApiDialog) {
        ViewerAdsApiDialog(onDismiss = { showViewerApiDialog = false })
    }
}

@Composable
private fun AdCardItem(
    ad: AdItem,
    isRtl: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val placement = AdPlacement.fromApi(ad.placement)

    GlassCard3D(accentCrimson = ad.isActive) {
        if (!ad.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ad.imageUrl,
                contentDescription = ad.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassHighlight)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(
                text = if (isRtl) placement.kuLabel else placement.enLabel,
                color = CyanInfo
            )
            Switch(
                checked = ad.isActive,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldActive)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = ad.title,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        if (!ad.advertiserName.isNullOrBlank()) {
            Text(
                text = ad.advertiserName,
                style = MaterialTheme.typography.labelMedium,
                color = AmberWarning
            )
        }
        if (!ad.description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = ad.description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${formatIsoDateShort(ad.startsAt)}  ←  ${formatIsoDateShort(ad.endsAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MutedGray
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CyanInfo, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${ad.impressionsCount} ${strings.impressionsLabel}", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Mouse, contentDescription = null, tint = EmeraldActive, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${ad.clicksCount} ${strings.clicksLabel}", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_ad_button")) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = CyanInfo)
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_ad_button")) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = RubyDanger)
                }
            }
        }
    }
}

@Composable
private fun AdEditorSheet(
    existing: AdItem?,
    isBusy: Boolean,
    onUploadMedia: (ByteArray, String, Boolean, (String) -> Unit) -> Unit,
    onSave: (AdUpsertPayload) -> Unit,
    onCancel: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var advertiser by remember { mutableStateOf(existing?.advertiserName ?: "") }
    var targetUrl by remember { mutableStateOf(existing?.targetUrl ?: "") }
    var imageUrl by remember { mutableStateOf(existing?.imageUrl ?: "") }
    var videoUrl by remember { mutableStateOf(existing?.videoUrl ?: "") }
    var placement by remember { mutableStateOf(AdPlacement.fromApi(existing?.placement)) }
    var skipSeconds by remember { mutableStateOf((existing?.skipAfterSeconds ?: 5).toString()) }
    var durationDays by remember { mutableIntStateOf(30) }
    var revenueText by remember { mutableStateOf(existing?.revenueAmount?.toString() ?: "") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) onUploadMedia(bytes, mime, false) { imageUrl = it }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) onUploadMedia(bytes, mime, true) { videoUrl = it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (existing == null) strings.createAd else strings.editAd,
            style = MaterialTheme.typography.headlineSmall,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(strings.adTitleLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("ad_title_input")
        )

        OutlinedTextField(
            value = advertiser,
            onValueChange = { advertiser = it },
            label = { Text(strings.advertiserLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(strings.adDescLabel) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = targetUrl,
            onValueChange = { targetUrl = it },
            label = { Text(strings.targetUrlLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("لینکی وێنەی ڕێکلام") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            SecondaryGlassButton(
                text = "وێنە",
                icon = Icons.Rounded.Image,
                onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = { Text("لینکی ڤیدیۆی ڕێکلام") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            SecondaryGlassButton(
                text = "ڤیدیۆ",
                icon = Icons.Rounded.VideoLibrary,
                onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
            )
        }

        Text(strings.placementLabel, style = MaterialTheme.typography.labelLarge, color = PureWhite)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdPlacement.entries) { p ->
                FilterChip(
                    selected = placement == p,
                    onClick = { placement = p },
                    label = { Text(if (lang.isRtl) p.kuLabel else p.enLabel) }
                )
            }
        }

        if (placement == AdPlacement.PRE_ROLL_VIDEO) {
            OutlinedTextField(
                value = skipSeconds,
                onValueChange = { skipSeconds = it.filter(Char::isDigit) },
                label = { Text("چرکەی تێپەڕاندن (Skip After Seconds)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("ماوەی پیشاندانی ڕێکلام", style = MaterialTheme.typography.labelLarge, color = PureWhite)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7 to "٧ ڕۆژ", 14 to "١٤ ڕۆژ", 30 to "١ مانگ", 90 to "٣ مانگ").forEach { (d, label) ->
                FilterChip(
                    selected = durationDays == d,
                    onClick = { durationDays = d },
                    label = { Text(label) }
                )
            }
        }

        OutlinedTextField(
            value = revenueText,
            onValueChange = { revenueText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("داهات بە دینار (ئارەزوومەندانە)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.active, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
            Switch(
                checked = isActive,
                onCheckedChange = { isActive = it },
                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldActive)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(strings.cancel, color = MutedGray)
            }
            PrimaryCrimsonButton(
                text = strings.save,
                enabled = !isBusy && title.isNotBlank(),
                onClick = {
                    val startIso = existing?.startsAt ?: Instant.now().toString()
                    val endIso = Instant.now().plusSeconds(durationDays.toLong() * 86_400L).toString()
                    onSave(
                        AdUpsertPayload(
                            title = title.trim(),
                            description = description.trim().ifBlank { null },
                            advertiserName = advertiser.trim().ifBlank { null },
                            imageUrl = imageUrl.trim().ifBlank { null },
                            videoUrl = videoUrl.trim().ifBlank { null },
                            targetUrl = targetUrl.trim().ifBlank { null },
                            placement = placement.apiValue,
                            skipAfterSeconds = skipSeconds.toIntOrNull() ?: 5,
                            startsAt = startIso,
                            endsAt = endIso,
                            isActive = isActive,
                            revenueAmount = revenueText.toDoubleOrNull()
                        )
                    )
                },
                modifier = Modifier.weight(2f),
                testTag = "save_ad_button"
            )
        }
    }
}

@Composable
private fun ViewerAdsApiDialog(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val snippet = """
        // 1) Fetch active scheduled ads in KALAR FLIX Viewer App:
        POST ${BuildConfig.SUPABASE_URL}/rest/v1/rpc/get_active_ads
        Headers: apikey: <PUBLISHABLE_KEY>, Content-Type: application/json
        Body: { "p_placement": "home_banner" }
        
        // Placements:
        // home_banner | in_feed_card | sponsor_section | pre_roll_video | movie_detail_banner
        
        // 2) Track real impression or click:
        POST ${BuildConfig.SUPABASE_URL}/rest/v1/rpc/track_ad_event
        Body: { "p_ad_id": "<UUID>", "p_event_type": "impression", "p_placement": "home_banner" }
    """.trimIndent()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceElevated,
        title = { Text(strings.viewerApiTitle, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ئەپی بینەری KALAR FLIX دەتوانێت بەم API ـیە ڕێکلامە چالاکەکان بخوێنێتەوە و ئاماری ڕاستەقینە بنێرێت:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
                GlassCard3D(contentPadding = PaddingValues(10.dp)) {
                    Text(snippet, style = MaterialTheme.typography.labelSmall, color = CyanInfo)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(snippet))
                onDismiss()
            }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CinemaRed)
                Spacer(modifier = Modifier.width(6.dp))
                Text("کۆپیکردن", color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = MutedGray)
            }
        }
    )
}
