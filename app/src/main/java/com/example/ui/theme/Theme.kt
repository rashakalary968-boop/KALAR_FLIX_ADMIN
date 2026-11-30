package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val KalarDarkColorScheme = darkColorScheme(
    primary = CinemaRed,
    onPrimary = PureWhite,
    primaryContainer = DarkBurgundy,
    onPrimaryContainer = PureWhite,
    secondary = DeepCrimson,
    onSecondary = PureWhite,
    secondaryContainer = GlassSurfaceElevated,
    onSecondaryContainer = SilverText,
    tertiary = AmberWarning,
    onTertiary = MatteBlack,
    background = MatteBlack,
    onBackground = PureWhite,
    surface = DeepObsidian,
    onSurface = PureWhite,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = SilverText,
    surfaceContainerLow = DeepObsidian,
    surfaceContainer = GlassSurface,
    surfaceContainerHigh = GlassSurfaceElevated,
    outline = SubtleBorder,
    outlineVariant = GlassHighlight,
    error = RubyDanger,
    onError = PureWhite,
    errorContainer = RubyContainer,
    onErrorContainer = PureWhite
)

val KalarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KalarFlixAdminTheme(
    language: AppLanguage = AppLanguage.KURDISH_SORANI,
    content: @Composable () -> Unit
) {
    val strings = when (language) {
        AppLanguage.KURDISH_SORANI -> KurdishSoraniStrings
        AppLanguage.ENGLISH -> EnglishStrings
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = KalarDarkColorScheme,
            typography = KalarTypography,
            shapes = KalarShapes,
            content = content
        )
    }
}
