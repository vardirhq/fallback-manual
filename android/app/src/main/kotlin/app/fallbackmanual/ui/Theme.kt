package app.fallbackmanual.ui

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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.fallbackmanual.R

/*
 * Design system (docs/DESIGN.md). Calm by default, loud only for emergencies:
 * - Color carries meaning. Red is for act-now topics and "call for help", green for the calm,
 *   preparing parts of the app, near-black for ordinary actions. Everything else is neutral.
 * - Type does the hierarchy. One typeface (Barlow), in sentence case, at a few sizes. Body text is
 *   17sp with generous line spacing, and follows the phone's own text-size setting.
 * - Surfaces, not outlines. One corner radius (12dp), one spacing scale (4, 8, 12, 16, 24, 32).
 * Fonts are bundled: the app works offline. Their licenses are in assets/licenses/.
 */

val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_bold, FontWeight.Bold),
)
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)
val Mono = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

/** The app's own colors. Material's color scheme is derived from these. */
@Immutable
data class FmColors(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val rule: Color,
    val nav: Color,
    /** The calm accent: links, preparedness, positive status. */
    val forest: Color,
    val forestBg: Color,
    /** Drafts and cautions. */
    val draftBg: Color,
    val draftInk: Color,
    /** Neutral filled surfaces: chips, secondary buttons. */
    val chipBg: Color,
    val chipInk: Color,
    /** The active tab. */
    val accentText: Color,
    val activePill: Color,
    /** Act-now topics: icons and text on [urgentSoft]. */
    val urgent: Color,
    val urgentSoft: Color,
    /** Ordinary main actions ("Step by step", "Save"). */
    val primary: Color,
    val onPrimary: Color,
    /** "Call for help": the one solid red block. */
    val emergency: Color,
    val onEmergency: Color,
    /** Step-by-step mode's progress and step number, and the brand mark. */
    val orange: Color = Color(0xFFE8551E),
    val onOrange: Color = Color(0xFF16181B),
)

val LightFm = FmColors(
    dark = false,
    bg = Color(0xFFF5F4F0), surface = Color(0xFFFFFFFF), ink = Color(0xFF1B1D1B), muted = Color(0xFF5E635D),
    rule = Color(0xFFE4E2DB), nav = Color(0xFFFBFAF7), forest = Color(0xFF2E5E4B), forestBg = Color(0xFFE3EDE6),
    draftBg = Color(0xFFFFF1CC), draftInk = Color(0xFF5C4200), chipBg = Color(0xFFECEAE4), chipInk = Color(0xFF3E423D),
    accentText = Color(0xFFB83A0B), activePill = Color(0xFFFFE2D4),
    urgent = Color(0xFFB42318), urgentSoft = Color(0xFFFCEBE7),
    primary = Color(0xFF1B1D1B), onPrimary = Color(0xFFFFFFFF),
    emergency = Color(0xFFB42318), onEmergency = Color(0xFFFFFFFF),
)

val DarkFm = FmColors(
    dark = true,
    bg = Color(0xFF000000), surface = Color(0xFF141614), ink = Color(0xFFEEECE6), muted = Color(0xFFA4A9A1),
    rule = Color(0xFF2A2D2A), nav = Color(0xFF0B0C0B), forest = Color(0xFF8CCFAE), forestBg = Color(0xFF14241C),
    draftBg = Color(0xFF2E2500), draftInk = Color(0xFFF5D06B), chipBg = Color(0xFF1F221F), chipInk = Color(0xFFC9CCC3),
    accentText = Color(0xFFFF7A45), activePill = Color(0xFF2B1408),
    urgent = Color(0xFFFF8A7A), urgentSoft = Color(0xFF2A1311),
    primary = Color(0xFFEEECE6), onPrimary = Color(0xFF111211),
    emergency = Color(0xFF9F1F17), onEmergency = Color(0xFFFFFFFF), orange = Color(0xFFFF7A45),
)

val LocalFm = staticCompositionLocalOf { LightFm }

/** Shortcut for the current colors: `fm.orange`. */
val fm: FmColors @Composable get() = LocalFm.current

private fun scheme(c: FmColors) = if (c.dark) darkColorScheme(
    primary = c.accentText, onPrimary = c.onOrange, primaryContainer = c.forestBg, onPrimaryContainer = c.ink,
    secondary = c.forest, onSecondary = Color.Black, secondaryContainer = c.forestBg, onSecondaryContainer = c.ink,
    tertiaryContainer = c.draftBg, onTertiaryContainer = c.draftInk,
    background = c.bg, onBackground = c.ink, surface = c.bg, onSurface = c.ink,
    surfaceVariant = c.surface, onSurfaceVariant = c.muted, surfaceContainerLowest = c.bg,
    surfaceContainerLow = c.surface, surfaceContainer = c.surface, surfaceContainerHigh = c.surface,
    surfaceContainerHighest = c.chipBg, surfaceBright = c.surface, surfaceDim = c.bg,
    outline = c.muted, outlineVariant = c.rule, error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = c.emergency, onErrorContainer = c.onEmergency, scrim = Color.Black,
    inverseSurface = c.ink, inverseOnSurface = c.bg,
) else lightColorScheme(
    primary = c.accentText, onPrimary = Color.White, primaryContainer = c.forestBg, onPrimaryContainer = c.ink,
    secondary = c.forest, onSecondary = Color.White, secondaryContainer = c.forestBg, onSecondaryContainer = c.ink,
    tertiaryContainer = c.draftBg, onTertiaryContainer = c.draftInk,
    background = c.bg, onBackground = c.ink, surface = c.bg, onSurface = c.ink,
    surfaceVariant = c.chipBg, onSurfaceVariant = c.muted, surfaceContainerLowest = c.surface,
    surfaceContainerLow = c.nav, surfaceContainer = c.nav, surfaceContainerHigh = c.surface,
    surfaceContainerHighest = c.chipBg, surfaceBright = c.surface, surfaceDim = c.rule,
    outline = c.muted, outlineVariant = c.rule, error = c.emergency, onError = Color.White,
    errorContainer = c.emergency, onErrorContainer = c.onEmergency, scrim = Color.Black,
    inverseSurface = c.ink, inverseOnSurface = c.bg,
)

private fun barlow(weight: FontWeight, size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Barlow, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp,
)

/** One typeface, few sizes. Sizes are in sp, so they follow the phone's text-size setting. */
private val Type = Typography(
    displayLarge = barlow(FontWeight.Bold, 80, 80, -1.0),        // step number in step-by-step mode
    displaySmall = barlow(FontWeight.Bold, 30, 36, -0.3),        // article title
    headlineLarge = barlow(FontWeight.Bold, 28, 34, -0.3),       // screen title, home question
    headlineMedium = barlow(FontWeight.Bold, 24, 30, -0.2),      // key figures
    headlineSmall = barlow(FontWeight.SemiBold, 20, 26),
    titleLarge = barlow(FontWeight.SemiBold, 20, 26),
    titleMedium = barlow(FontWeight.SemiBold, 17, 24),
    titleSmall = barlow(FontWeight.SemiBold, 15, 20),
    bodyLarge = barlow(FontWeight.Normal, 17, 26),
    bodyMedium = barlow(FontWeight.Normal, 15, 22),
    bodySmall = barlow(FontWeight.Normal, 13, 18),
    labelLarge = barlow(FontWeight.SemiBold, 16, 20),
    labelMedium = barlow(FontWeight.SemiBold, 15, 20),            // section headings, sentence case
    labelSmall = barlow(FontWeight.Medium, 13, 18),               // meta lines, chips
)

/** [dark] forces a theme (step-by-step mode is always dark); null follows the system setting. */
@Composable
fun FallbackTheme(dark: Boolean? = null, content: @Composable () -> Unit) {
    val c = if (dark ?: isSystemInDarkTheme()) DarkFm else LightFm
    CompositionLocalProvider(LocalFm provides c) {
        MaterialTheme(colorScheme = scheme(c), typography = Type, content = content)
    }
}
