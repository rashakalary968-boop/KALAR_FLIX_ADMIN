package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AccountStatusFilter
import com.example.data.model.ManagedUserWithDevices
import com.example.ui.components.GlassCard3D
import com.example.ui.components.KurdishEmptyView
import com.example.ui.components.KurdishErrorView
import com.example.ui.components.KurdishLoadingView
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatIsoDateShort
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
import com.example.ui.viewmodel.AccountsUiState
import com.example.ui.viewmodel.AccountsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    viewModel: AccountsViewModel,
    onOpenAccountDetail: (ManagedUserWithDevices) -> Unit
) {
    val strings = LocalAppStrings.current
    val rawState by viewModel.rawState.collectAsStateWithLifecycle()
    val filtered by viewModel.filteredAccounts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val currentFilter by viewModel.filter.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAccounts()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.accountsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { viewModel.loadAccounts() },
                    modifier = Modifier.testTag("accounts_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = strings.retry, tint = PureWhite)
                }
            }

            // Search Field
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
                    .testTag("accounts_search_input")
            )

            // Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(
                    AccountStatusFilter.ALL to strings.all,
                    AccountStatusFilter.ACTIVE to strings.active,
                    AccountStatusFilter.EXPIRED to strings.expired,
                    AccountStatusFilter.SUSPENDED to strings.suspended
                )
                items(chips) { (filter, label) ->
                    FilterChip(
                        selected = currentFilter == filter,
                        onClick = { viewModel.setFilter(filter) },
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
                is AccountsUiState.Loading -> KurdishLoadingView(modifier = Modifier.weight(1f))
                is AccountsUiState.Error -> KurdishErrorView(
                    message = state.message,
                    onRetry = { viewModel.loadAccounts() }
                )
                is AccountsUiState.Success -> {
                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            KurdishEmptyView(
                                title = strings.noData,
                                subtitle = "هیچ ئەکاونتێک بەم فلتەرە نەدۆزرایەوە",
                                icon = Icons.Rounded.Person
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.user.id }) { item ->
                                AccountRowCard(
                                    item = item,
                                    onClick = { onOpenAccountDetail(item) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = CinemaRed,
            contentColor = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_account_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.createAccount)
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = GlassSurfaceElevated
        ) {
            CreateAccountSheet(
                isBusy = isBusy,
                onGeneratePassword = { viewModel.generatePassword() },
                onCreate = { email, pass, username, role, days, maxDev, blockExtra ->
                    viewModel.createAccount(
                        email = email,
                        password = pass,
                        username = username,
                        role = role,
                        durationDays = days,
                        maxDevices = maxDev,
                        blockExtraDevices = blockExtra
                    ) {
                        showCreateSheet = false
                    }
                },
                onCancel = { showCreateSheet = false }
            )
        }
    }
}

@Composable
private fun AccountRowCard(
    item: ManagedUserWithDevices,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val u = item.user
    val statusColor = when {
        !u.isActive -> RubyDanger
        item.isExpired -> AmberWarning
        else -> EmeraldActive
    }
    val statusText = when {
        !u.isActive -> strings.suspended
        item.isExpired -> strings.expired
        else -> strings.active
    }

    GlassCard3D(
        onClick = onClick,
        modifier = Modifier.testTag("account_card_${u.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = u.username?.ifBlank { null } ?: u.email ?: u.id.take(8),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                if (!u.email.isNullOrBlank()) {
                    Text(
                        text = u.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                }
            }
            StatusBadge(text = statusText, color = statusColor)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Devices,
                    contentDescription = null,
                    tint = CyanInfo,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${item.devices.size} / ${u.maxDevices} ئامێر",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite
                )
            }
            Text(
                text = "${strings.expiryDate}: ${formatIsoDateShort(u.expiresAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedGray
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        val progress = (item.devices.size.toFloat() / u.maxDevices.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            color = if (item.devices.size >= u.maxDevices) AmberWarning else CyanInfo,
            trackColor = GlassHighlight,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun CreateAccountSheet(
    isBusy: Boolean,
    onGeneratePassword: () -> String,
    onCreate: (String, String, String, String, Int?, Int, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf(onGeneratePassword()) }
    var selectedDays by remember { mutableStateOf<Int?>(30) }
    var maxDevices by remember { mutableIntStateOf(2) }
    var blockExtra by remember { mutableStateOf(true) }
    var isAdminRole by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = strings.createAccount,
            style = MaterialTheme.typography.headlineSmall,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text(strings.usernameLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("new_account_username")
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("ئیمەیڵ") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("new_account_email")
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(strings.passwordLabel) },
            singleLine = true,
            trailingIcon = {
                Row {
                    IconButton(onClick = { password = onGeneratePassword() }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = strings.generateStrongPass, tint = CinemaRed)
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(password)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "کۆپی", tint = MutedGray)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("new_account_password")
        )

        Text(text = strings.expiryDate, style = MaterialTheme.typography.labelLarge, color = PureWhite)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val durations = listOf(7 to "٧ ڕۆژ", 30 to "١ مانگ", 90 to "٣ مانگ", 180 to "٦ مانگ", 365 to "١ ساڵ", null to "بێ سنوور")
            items(durations) { (days, label) ->
                FilterChip(
                    selected = selectedDays == days,
                    onClick = { selectedDays = days },
                    label = { Text(label) }
                )
            }
        }

        Text(text = strings.deviceLimit, style = MaterialTheme.typography.labelLarge, color = PureWhite)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3, 5, 10).forEach { limit ->
                FilterChip(
                    selected = maxDevices == limit,
                    onClick = { maxDevices = limit },
                    label = { Text("$limit") }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.blockExtraDevices, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
            Switch(
                checked = blockExtra,
                onCheckedChange = { blockExtra = it },
                colors = SwitchDefaults.colors(checkedTrackColor = CinemaRed)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("مۆڵەتی ئەدمین (role = admin)", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
            Switch(
                checked = isAdminRole,
                onCheckedChange = { isAdminRole = it },
                colors = SwitchDefaults.colors(checkedTrackColor = CinemaRed)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(strings.cancel, color = MutedGray)
            }
            PrimaryCrimsonButton(
                text = strings.save,
                enabled = !isBusy && email.isNotBlank() && password.length >= 6,
                onClick = {
                    onCreate(
                        email,
                        password,
                        username.ifBlank { email.substringBefore("@") },
                        if (isAdminRole) "admin" else "user",
                        selectedDays,
                        maxDevices,
                        blockExtra
                    )
                },
                modifier = Modifier.weight(2f),
                testTag = "submit_create_account"
            )
        }
    }
}
