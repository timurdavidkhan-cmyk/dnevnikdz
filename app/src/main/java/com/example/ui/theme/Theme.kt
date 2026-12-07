package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkChalkboardScheme = darkColorScheme(
    primary = ChalkboardPrimaryDark,
    onPrimary = ChalkboardOnPrimaryDark,
    primaryContainer = ChalkboardPrimaryContainerDark,
    onPrimaryContainer = ChalkboardOnPrimaryContainerDark,
    secondary = ChalkMintSecondaryDark,
    onSecondary = ChalkMintOnSecondaryDark,
    secondaryContainer = ChalkMintSecondaryContainerDark,
    onSecondaryContainer = ChalkMintOnSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = AmberOnTertiaryContainerDark,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightSurfaceContainerLowest,
    surfaceContainerLow = NightSurfaceContainerLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val LightChalkboardScheme = lightColorScheme(
    primary = ChalkboardPrimary,
    onPrimary = ChalkboardOnPrimary,
    primaryContainer = ChalkboardPrimaryContainer,
    onPrimaryContainer = ChalkboardOnPrimaryContainer,
    secondary = ChalkMintSecondary,
    onSecondary = ChalkMintOnSecondary,
    secondaryContainer = ChalkMintSecondaryContainer,
    onSecondaryContainer = ChalkMintOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = PaperBackground,
    onBackground = InkOnBackground,
    surface = PaperSurface,
    onSurface = InkOnSurface,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkOnSurfaceVariant,
    surfaceContainerLowest = PaperSurfaceContainerLowest,
    surfaceContainerLow = PaperSurfaceContainerLow,
    surfaceContainer = PaperSurfaceContainer,
    surfaceContainerHigh = PaperSurfaceContainerHigh,
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val CosmosScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0B1F3A),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF28174A),
    secondaryContainer = Color(0xFF34235E),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF422006),
    tertiaryContainer = Color(0xFF6B3A0E),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF111B30),
    surfaceContainerLow = Color(0xFF18243D),
    surfaceContainer = Color(0xFF1F2D49),
    surfaceContainerHigh = Color(0xFF283857),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFF334155)
)

private val ParchmentScheme = lightColorScheme(
    primary = Color(0xFF7C2D12),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFED7AA),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF9A3412),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF431407),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Color(0xFFFDF8F1),
    onBackground = Color(0xFF291D16),
    surface = Color(0xFFFDF8F1),
    onSurface = Color(0xFF291D16),
    surfaceVariant = Color(0xFFF2E6D8),
    onSurfaceVariant = Color(0xFF5A4638),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9EFE3),
    surfaceContainer = Color(0xFFF4E6D6),
    surfaceContainerHigh = Color(0xFFEDD9C4)
)

private val SakuraScheme = lightColorScheme(
    primary = Color(0xFF9D174D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE7F3),
    onPrimaryContainer = Color(0xFF500724),
    secondary = Color(0xFFBE185D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBCFE8),
    onSecondaryContainer = Color(0xFF500724),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = Color(0xFFFFF8FA),
    onBackground = Color(0xFF27141D),
    surface = Color(0xFFFFF8FA),
    onSurface = Color(0xFF27141D),
    surfaceVariant = Color(0xFFF6E4EC),
    onSurfaceVariant = Color(0xFF634150),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF0F5),
    surfaceContainer = Color(0xFFF9E5EE),
    surfaceContainerHigh = Color(0xFFF3D5E3)
)

private val CyberScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFFFB7185),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Color(0xFF881337),
    onTertiaryContainer = Color(0xFFFFE4E6),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF090D16),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF172033),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0F1624),
    surfaceContainerLow = Color(0xFF151E30),
    surfaceContainer = Color(0xFF1C273D),
    surfaceContainerHigh = Color(0xFF24314B)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DoskaDzTheme(
    themeId: String = "chalkboard",
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme = when (themeId) {
        "cosmos" -> CosmosScheme
        "parchment" -> ParchmentScheme
        "sakura" -> SakuraScheme
        "cyber" -> CyberScheme
        else -> when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkChalkboardScheme
            else -> LightChalkboardScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
