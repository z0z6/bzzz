package pl.pszczelistraznik.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Kolory systemowe macOS / iOS. */
object Mac {
    val Red = Color(0xFFFF3B30)
    val Orange = Color(0xFFFF9500)
    val Yellow = Color(0xFFFFCC00)
    val Green = Color(0xFF34C759)
    val Mint = Color(0xFF00C7BE)
    val Teal = Color(0xFF30B0C7)
    val Cyan = Color(0xFF32ADE6)
    val Blue = Color(0xFF007AFF)
    val Indigo = Color(0xFF5856D6)
    val Purple = Color(0xFFAF52DE)
    val Pink = Color(0xFFFF2D55)
    val Brown = Color(0xFFA2845E)
    val Gray = Color(0xFF8E8E93)

    // „światła” okna
    val LightRed = Color(0xFFFF5F57)
    val LightYellow = Color(0xFFFEBC2E)
    val LightGreen = Color(0xFF28C840)

    val Honey = Color(0xFFF6A623)
    val HoneyDeep = Color(0xFFE07B0A)
    val HoneyLight = Color(0xFFFFD36B)
}

@Immutable
data class Palette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val card: Color,
    val cardStrong: Color,
    val border: Color,
    val separator: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val field: Color,
    val dock: Color,
    val accent: Color
)

val LightPalette = Palette(
    isDark = false,
    bgTop = Color(0xFFFFF4DF),
    bgBottom = Color(0xFFF2EFEA),
    card = Color(0xC7FFFFFF),
    cardStrong = Color(0xF2FFFFFF),
    border = Color(0x14000000),
    separator = Color(0x1F3C3C43),
    text = Color(0xFF1D1D1F),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFFAEAEB2),
    field = Color(0x0F767680),
    dock = Color(0xD9FFFFFF),
    accent = Mac.HoneyDeep
)

val DarkPalette = Palette(
    isDark = true,
    bgTop = Color(0xFF2A2115),
    bgBottom = Color(0xFF141312),
    card = Color(0xB82C2C2E),
    cardStrong = Color(0xF22C2C2E),
    border = Color(0x1FFFFFFF),
    separator = Color(0x33545458),
    text = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFA1A1A6),
    textTertiary = Color(0xFF636366),
    field = Color(0x3D767680),
    dock = Color(0xD92C2C2E),
    accent = Mac.Honey
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

object BeeType {
    private val family = FontFamily.Default
    val LargeTitle = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.6).sp, lineHeight = 36.sp)
    val Title = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, letterSpacing = (-0.3).sp, lineHeight = 26.sp)
    val Headline = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = (-0.2).sp, lineHeight = 21.sp)
    val Body = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 15.sp, letterSpacing = (-0.1).sp, lineHeight = 21.sp)
    val Callout = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp)
    val Caption = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val Section = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.6.sp)
    val Huge = TextStyle(fontFamily = family, fontWeight = FontWeight.Light, fontSize = 56.sp, letterSpacing = (-2).sp, lineHeight = 60.sp)
}

@Composable
fun BeeTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = Mac.Honey, onPrimary = Color.Black,
            secondary = Mac.Blue,
            background = p.bgBottom, surface = Color(0xFF2C2C2E), onSurface = p.text,
            surfaceContainerLow = Color(0xFF2C2C2E), surfaceContainer = Color(0xFF2C2C2E),
            surfaceContainerHigh = Color(0xFF3A3A3C),
            onSurfaceVariant = p.textSecondary, outline = p.separator, error = Mac.Red
        )
    } else {
        lightColorScheme(
            primary = Mac.HoneyDeep, onPrimary = Color.White,
            secondary = Mac.Blue,
            background = p.bgBottom, surface = Color.White, onSurface = p.text,
            surfaceContainerLow = Color(0xFFF7F5F2), surfaceContainer = Color(0xFFF7F5F2),
            surfaceContainerHigh = Color(0xFFF2F0ED),
            onSurfaceVariant = p.textSecondary, outline = p.separator, error = Mac.Red
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(bodyLarge = BeeType.Body, bodyMedium = BeeType.Callout, labelLarge = BeeType.Headline),
            content = content
        )
    }
}
