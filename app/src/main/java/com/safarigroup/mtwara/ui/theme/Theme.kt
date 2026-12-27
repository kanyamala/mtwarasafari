package com.safarigroup.mtwara.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safarigroup.mtwara.data.model.PlaceType
import com.safarigroup.mtwara.data.repo.ThemeMode


val Ocean = Color(0xFF0E7C86)
val OceanDark = Color(0xFF4FD1DB)
val Sand = Color(0xFFF8F1E7)
val Palm = Color(0xFF2E7D32)
val Sunset = Color(0xFFF08A24)
val Coral = Color(0xFFE5533D)

private val LightColors = lightColorScheme(
    primary = Ocean,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB6ECEF),
    onPrimaryContainer = Color(0xFF002022),
    secondary = Sunset,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDCC0),
    onSecondaryContainer = Color(0xFF2D1600),
    tertiary = Palm,
    tertiaryContainer = Color(0xFFC8E6C9),
    background = Sand,
    onBackground = Color(0xFF1C1B19),
    surface = Color(0xFFFFFBF6),
    onSurface = Color(0xFF1C1B19),
    surfaceVariant = Color(0xFFEDE3D6),
    onSurfaceVariant = Color(0xFF4F463B),
    surfaceContainer = Color(0xFFF3EADF),
    surfaceContainerHigh = Color(0xFFEDE3D6),
    error = Coral,
)

private val DarkColors = darkColorScheme(
    primary = OceanDark,
    onPrimary = Color(0xFF00363A),
    primaryContainer = Color(0xFF004F54),
    onPrimaryContainer = Color(0xFFB6ECEF),
    secondary = Color(0xFFFFB77C),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF6A3B00),
    onSecondaryContainer = Color(0xFFFFDCC0),
    tertiary = Color(0xFF8BD18F),
    tertiaryContainer = Color(0xFF1B5E20),
    background = Color(0xFF0F1416),
    onBackground = Color(0xFFE1E3E3),
    surface = Color(0xFF151B1D),
    onSurface = Color(0xFFE1E3E3),
    surfaceVariant = Color(0xFF2A3133),
    onSurfaceVariant = Color(0xFFBFC8C9),
    surfaceContainer = Color(0xFF1B2224),
    surfaceContainerHigh = Color(0xFF242C2E),
    error = Color(0xFFFFB4A9),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun SafariTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

fun PlaceType.color(): Color = when (this) {
    PlaceType.BEACH -> Color(0xFF1E88E5)
    PlaceType.HISTORICAL -> Color(0xFF8D6E63)
    PlaceType.NATURE -> Color(0xFF2E7D32)
    PlaceType.CITY -> Color(0xFF6A1B9A)
}

fun PlaceType.placeIcon(): ImageVector = when (this) {
    PlaceType.BEACH -> Icons.Default.BeachAccess
    PlaceType.HISTORICAL -> Icons.Default.AccountBalance
    PlaceType.NATURE -> Icons.Default.Forest
    PlaceType.CITY -> Icons.Default.LocationCity
}


fun avatarColor(seed: String): Color {
    val palette = listOf(
        Color(0xFF0E7C86), Color(0xFFF08A24), Color(0xFF2E7D32), Color(0xFF6A1B9A),
        Color(0xFFD81B60), Color(0xFF1E88E5), Color(0xFF8D6E63), Color(0xFF00897B),
    )
    return palette[(seed.hashCode() and Int.MAX_VALUE) % palette.size]
}
