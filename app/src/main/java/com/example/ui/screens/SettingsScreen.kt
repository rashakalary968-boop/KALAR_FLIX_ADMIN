package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AdminSession
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.GlassCard3D
import com.example.ui.components.PrimaryCrimsonButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RubyDanger
import com.example.ui.viewmodel.AuthViewModel

@Composable
fun SettingsScreen(
    session: AdminSession,
    authViewModel: AuthViewModel,
    initialShowSql: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val pwdMessage by authViewModel.passwordChangeMessage.collectAsStateWithLifecycle()

    var newPassword by remember { mutableStateOf("") }
    var confirmSignOut by remember { mutableStateOf(false) }
    var showSqlModal by remember { mutableStateOf(initialShowSql) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = PureWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language
            item {
                GlassCard3D {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = CyanInfo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.changeLanguage, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = currentLang == lang,
                                onClick = { authViewModel.setLanguage(lang) },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }
            }

            // Change Password
            item {
                GlassCard3D {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LockReset, contentDescription = null, tint = CinemaRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.changePassword, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            authViewModel.clearPasswordMessage()
                        },
                        label = { Text("وشەی نهێنی نوێ (لانیکەم ٦ پیت)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!pwdMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(pwdMessage!!, style = MaterialTheme.typography.bodySmall, color = CyanInfo)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SecondaryGlassButton(
                        text = strings.changePassword,
                        tint = CinemaRed,
                        onClick = {
                            authViewModel.updatePassword(newPassword)
                            newPassword = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Account & Backend SQL Migration Helper
            item {
                GlassCard3D {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = CyanInfo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.sqlMigrationHelper, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "هەژماری ئەدمین: ${session.email} (${session.role})\nسێرڤەر: ${BuildConfig.SUPABASE_URL}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SecondaryGlassButton(
                        text = "بینین و کۆپیکردنی SQL Migration",
                        icon = Icons.Rounded.Code,
                        tint = CyanInfo,
                        onClick = { showSqlModal = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_sql_migration_button"
                    )
                }
            }

            // DEADCODER Creator Card
            item {
                GlassCard3D(accentCrimson = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_deadcoder_emblem),
                            contentDescription = "DEADCODER",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(strings.aboutDeadcoder, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text("DEADCODER", style = MaterialTheme.typography.titleLarge, color = CinemaRed, fontWeight = FontWeight.Bold)
                            Text(
                                text = "گەشەپێدەری سیستەمە پێشکەوتووەکانی Android و پلاتفۆرمی KALAR FLIX",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                    }
                }
            }

            // App Info & Help
            item {
                GlassCard3D {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = PureWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("زانیاری دەربارەی ئەپ", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("KALAR FLIX ADMIN • v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = MutedGray, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "بۆ یارمەتی و پشتگیری تەکنیکی پەیوەندی بە تیمی DEADCODER بکە.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    }
                }
            }

            // Sign Out
            item {
                PrimaryCrimsonButton(
                    text = strings.signOut,
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = { confirmSignOut = true },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    testTag = "sign_out_button"
                )
            }
        }
    }

    if (confirmSignOut) {
        ConfirmDangerDialog(
            title = strings.signOut,
            message = strings.signOutConfirm,
            confirmLabel = strings.signOut,
            onConfirm = {
                confirmSignOut = false
                authViewModel.signOut()
            },
            onDismiss = { confirmSignOut = false }
        )
    }

    if (showSqlModal) {
        val sqlText = remember {
            context.resources.openRawResource(R.raw.kalar_flix_migration)
                .bufferedReader().use { it.readText() }
        }
        AlertDialog(
            onDismissRequest = { showSqlModal = false },
            containerColor = GlassSurfaceElevated,
            title = { Text(strings.sqlMigrationHelper, color = PureWhite) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = sqlText,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanInfo
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(sqlText))
                    showSqlModal = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CinemaRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("کۆپیکردنی SQL", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSqlModal = false }) {
                    Text(strings.close, color = MutedGray)
                }
            }
        )
    }
}
