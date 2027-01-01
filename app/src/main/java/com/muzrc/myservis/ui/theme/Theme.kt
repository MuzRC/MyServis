package com.muzrc.myservis.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.muzrc.myservis.data.prefs.AppLanguage
import com.muzrc.myservis.data.prefs.ThemeMode
import com.muzrc.myservis.ui.i18n.AppStringsProvider
import com.muzrc.myservis.ui.i18n.LocalAppLanguage
import com.muzrc.myservis.ui.i18n.LocalAppStrings

// AMOLED Dark Tonal Minimalism Universal Tokens
val AmoledBlack = Color(0xFF000000)
val AmoledSurface = Color(0xFF0D1117)
val AmoledSurfaceVariant = Color(0xFF161B22)
val AmoledOutline = Color(0xFF262C36)
val AccentPrimary = Color(0xFF00E5FF)
val SemanticSuccess = Color(0xFF00E676)
val SemanticWarning = Color(0xFFFFAB00)
val SemanticDanger = Color(0xFFFF5252)
val ClassicViolet = Color(0xFFBB86FC)
val TextPrimaryDark = Color(0xFFF0F6FC)
val TextSecondaryDark = Color(0xFF8B949E)

// Legacy compatibility tokens harmonized with AMOLED Tonal palette
val BrandBlue = Color(0xFF00779E)
val BrandBlueLight = AccentPrimary
val BrandTeal = SemanticSuccess
val HeroOverdueStart = Color(0xFF3A0D14)
val HeroOverdueEnd = SemanticDanger
val WarnAmber = SemanticWarning
val DangerRed = SemanticDanger
val OkGreen = SemanticSuccess

val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val LightColors = lightColorScheme(
    primary = Color(0xFF00779E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7FF),
    onPrimaryContainer = Color(0xFF002635),
    secondary = Color(0xFF008F4C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF002914),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF0D1117),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D1117),
    surfaceVariant = Color(0xFFE9EFF5),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFDCE3EC),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val AmoledDarkColors = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = AmoledBlack,
    primaryContainer = Color(0xFF072B36),
    onPrimaryContainer = Color(0xFFE0FCFF),
    secondary = SemanticSuccess,
    onSecondary = AmoledBlack,
    secondaryContainer = Color(0xFF082E1C),
    onSecondaryContainer = Color(0xFFD6FDE8),
    tertiary = SemanticWarning,
    onTertiary = AmoledBlack,
    tertiaryContainer = Color(0xFF332200),
    onTertiaryContainer = Color(0xFFFFE7B3),
    background = AmoledBlack,
    onBackground = TextPrimaryDark,
    surface = AmoledSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = AmoledOutline,
    outlineVariant = AmoledOutline,
    error = SemanticDanger,
    onError = AmoledBlack,
    errorContainer = Color(0xFF331114),
    onErrorContainer = Color(0xFFFFDADA)
)

private val ModernShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private val ModernTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun MyServisTheme(
    themeMode: ThemeMode,
    appLanguage: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (dark) AmoledDarkColors else LightColors
    val strings = AppStringsProvider.forLanguage(appLanguage)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides strings,
        LocalIsDarkTheme provides dark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = ModernShapes,
            typography = ModernTypography,
            content = content
        )
    }
}
