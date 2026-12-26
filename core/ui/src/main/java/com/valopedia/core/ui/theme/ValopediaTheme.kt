package com.valopedia.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.valopedia.core.model.ThemeMode

// Light palette: crisp off-white canvas with Valorant-inspired crimson accent
private val LightColors = lightColorScheme(
    primary = Color(0xFFD62839),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE4E6),
    onPrimaryContainer = Color(0xFF4C0519),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF0F1118),
    surface = Color(0xFFF6F7FB),
    onSurface = Color(0xFF0F1118),
    surfaceVariant = Color(0xFFEBEEF5),
    onSurfaceVariant = Color(0xFF434A5E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F4FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE7EAF3),
    surfaceContainerHighest = Color(0xFFDBE0EC),
    outline = Color(0xFFB9C1D4),
    outlineVariant = Color(0xFFD7DCEA),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF)
)

// True #000000 Dark palette with boosted WCAG AA+ contrast for text, accents, and frosted glass cards
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7582),
    onPrimary = Color(0xFF2B0308),
    primaryContainer = Color(0xFF5E1723),
    onPrimaryContainer = Color(0xFFFFE9EC),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042623),
    secondaryContainer = Color(0xFF0F3D39),
    onSecondaryContainer = Color(0xFFDCFFF9),
    tertiary = Color(0xFF7CB8FF),
    onTertiary = Color(0xFF062044),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF9FAFD),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF9FAFD),
    surfaceVariant = Color(0xFF222430),
    onSurfaceVariant = Color(0xFFD0D5E4),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF101118),
    surfaceContainer = Color(0xFF181A24),
    surfaceContainerHigh = Color(0xFF242634),
    surfaceContainerHighest = Color(0xFF303344),
    outline = Color(0xFF555870),
    outlineVariant = Color(0xFF333648),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF2E0707)
)

private val ValopediaTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun ValopediaTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) {
                dynamicDarkColorScheme(context).copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0C0C12),
                    surfaceContainer = Color(0xFF14151E),
                    surfaceContainerHigh = Color(0xFF1F202D),
                    outline = Color(0xFF3A3C4E),
                    outlineVariant = Color(0xFF252734)
                )
            } else {
                dynamicLightColorScheme(context)
            }
        }
        useDark -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = ValopediaTypography,
        content = content
    )
}
