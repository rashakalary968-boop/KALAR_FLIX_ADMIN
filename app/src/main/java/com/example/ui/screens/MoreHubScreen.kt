package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdminSession
import com.example.ui.components.GlassCard3D
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite

@Composable
fun MoreHubScreen(
    session: AdminSession,
    onOpenSubscriptions: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.moreTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }

        // Admin Profile Card
        item {
            GlassCard3D(accentCrimson = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_deadcoder_emblem),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.username, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        Text(session.email, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    }
                    StatusBadge(text = session.role.uppercase(), color = EmeraldActive)
                }
            }
        }

        item {
            HubNavigationCard(
                title = strings.subscriptionsTitle,
                subtitle = "پلانەکان، ماوەی بەشداریکردن، نوێکردنەوە و سنووری دەستگەیشتن",
                icon = Icons.Rounded.CardMembership,
                accent = AmberWarning,
                testTag = "hub_subscriptions",
                onClick = onOpenSubscriptions
            )
        }

        item {
            HubNavigationCard(
                title = strings.reportsTitle,
                subtitle = "ئاماری بەکارهێنەران، گرافی مانگانە و هەناردەکردنی ڕاپۆرت",
                icon = Icons.Rounded.Analytics,
                accent = CyanInfo,
                testTag = "hub_reports",
                onClick = onOpenReports
            )
        }

        item {
            HubNavigationCard(
                title = strings.notificationsTitle,
                subtitle = "ئاگادارکردنەوەی بەسەرچوون، ناوەڕۆکی نوێ و پەیامەکان",
                icon = Icons.Rounded.NotificationsActive,
                accent = CinemaRed,
                testTag = "hub_notifications",
                onClick = onOpenNotifications
            )
        }

        item {
            HubNavigationCard(
                title = strings.securityTitle,
                subtitle = "مێژووی چوونەژوورەوە، کردارەکانی ئەدمین و پاراستنی دانیشتن",
                icon = Icons.Rounded.Security,
                accent = EmeraldActive,
                testTag = "hub_security",
                onClick = onOpenSecurity
            )
        }

        item {
            HubNavigationCard(
                title = strings.settingsTitle,
                subtitle = "زمان، وشەی نهێنی، Migration SQL و ناساندنی DEADCODER",
                icon = Icons.Rounded.Settings,
                accent = PureWhite,
                testTag = "hub_settings",
                onClick = onOpenSettings
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HubNavigationCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    GlassCard3D(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedGray)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MutedGray
            )
        }
    }
}
