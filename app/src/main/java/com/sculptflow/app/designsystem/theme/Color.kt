package com.sculptflow.app.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.sculptflow.domain.model.WorkoutDayType

object SculptPalette {
    // Light Mode — Crisp Fittr Pure Neutral Studio
    val CanvasLight = Color(0xFFF6F7F9)
    val SurfaceLight = Color(0xFFFFFFFF)
    val SurfaceMutedLight = Color(0xFFEEF1F5)
    val InkPrimaryLight = Color(0xFF14171F)
    val InkSecondaryLight = Color(0xFF667085)
    val BorderLight = Color(0xFFE5E8F0)

    // Dark Mode — Fittr / Hevy Neutral Obsidian Slate (zero corner mud)
    val CanvasDark = Color(0xFF0D0F12)
    val SurfaceDark = Color(0xFF16191F)
    val SurfaceMutedDark = Color(0xFF20242D)
    val InkPrimaryDark = Color(0xFFF4F6FA)
    val InkSecondaryDark = Color(0xFF98A2B3)
    val BorderDark = Color(0xFF262B36)

    // Split Signature Accents
    val PullPrimary = Color(0xFF168074)
    val PullSoftLight = Color(0xFFE2F3F0)
    val PullSoftDark = Color(0xFF132D2A)

    val PushPrimary = Color(0xFFD64550)
    val PushSoftLight = Color(0xFFFBE8EA)
    val PushSoftDark = Color(0xFF33171B)

    val LegsPrimary = Color(0xFF7E4EAC)
    val LegsSoftLight = Color(0xFFF0E9F8)
    val LegsSoftDark = Color(0xFF261A34)

    val PeachPrimary = Color(0xFFE86F48)
    val PeachSoftLight = Color(0xFFFDECE6)
    val PeachSoftDark = Color(0xFF351D16)

    val CardioPrimary = Color(0xFFD99326)
    val CardioSoftLight = Color(0xFFFCF3DF)
    val CardioSoftDark = Color(0xFF332611)

    // Semantic Priority ("MUST PERFORM" bold exercises)
    val MustBadgeBgLight = Color(0xFFFFF0D9)
    val MustBadgeBgDark = Color(0xFF3A2810)
    val MustBadgeFgLight = Color(0xFFB35D00)
    val MustBadgeFgDark = Color(0xFFFFBE6B)

    val SuccessGreen = Color(0xFF1E8E5A)
    val GluteRose = Color(0xFFD65A86)
    val GoldAccent = Color(0xFFD99326)

    // One meaning each, wherever they appear
    val InfoBlue = Color(0xFF0EA5E9)
    val RestLavender = Color(0xFF8B5CF6)
    val AlertRed = Color(0xFFD9483B)
    val AlertRedDeep = Color(0xFFB3261E)
}

@Immutable
data class SplitAccent(
    val primary: Color,
    val softContainer: Color,
    val onSoftContainer: Color
) {
    /** The accent for words and icons. [primary] is for fills: as text it is too dim on dark cards. */
    val text: Color get() = onSoftContainer

    /** Words and icons on top of a [primary] fill: white, or dark ink on the light accents. */
    val onPrimary: Color get() = readableOn(primary)
}

private const val MIN_WHITE_ON_FILL = 3.5f
private const val MIN_TEXT_CONTRAST = 4.5f

private fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

/** White when it can be read on [fill], otherwise dark ink (Cardio, Peach and Freeze fills). */
fun readableOn(fill: Color): Color =
    if (contrastRatio(Color.White, fill.copy(alpha = 1f)) >= MIN_WHITE_ON_FILL) Color.White else SculptPalette.InkPrimaryLight

/** Nudges a fill colour towards white (dark mode) or black (light mode) until it reads as text. */
fun Color.asTextOn(darkTheme: Boolean): Color {
    val surface = if (darkTheme) SculptPalette.SurfaceMutedDark else SculptPalette.CanvasLight
    val towards = if (darkTheme) Color.White else Color.Black
    var result = this
    var step = 0
    while (contrastRatio(result, surface) < MIN_TEXT_CONTRAST && step < 14) {
        step += 1
        result = lerp(this, towards, step * 0.06f)
    }
    return result
}

@Composable
@ReadOnlyComposable
fun Color.asText(): Color = asTextOn(LocalDarkTheme.current)

fun WorkoutDayType.accentColors(darkTheme: Boolean): SplitAccent = when (this) {
    WorkoutDayType.STRETCH -> SplitAccent(
        primary = Color(0xFF2F8F6B),
        softContainer = if (darkTheme) Color(0xFF142F25) else Color(0xFFE2F4EC),
        onSoftContainer = if (darkTheme) Color(0xFF8BE5C1) else Color(0xFF135C41)
    )
    WorkoutDayType.PULL -> SplitAccent(
        primary = SculptPalette.PullPrimary,
        softContainer = if (darkTheme) SculptPalette.PullSoftDark else SculptPalette.PullSoftLight,
        onSoftContainer = if (darkTheme) Color(0xFF8BE2D6) else Color(0xFF0E5A51)
    )
    WorkoutDayType.PUSH -> SplitAccent(
        primary = SculptPalette.PushPrimary,
        softContainer = if (darkTheme) SculptPalette.PushSoftDark else SculptPalette.PushSoftLight,
        onSoftContainer = if (darkTheme) Color(0xFFFFA9B0) else Color(0xFF9C222C)
    )
    WorkoutDayType.LEGS -> SplitAccent(
        primary = SculptPalette.LegsPrimary,
        softContainer = if (darkTheme) SculptPalette.LegsSoftDark else SculptPalette.LegsSoftLight,
        onSoftContainer = if (darkTheme) Color(0xFFD6B9F5) else Color(0xFF572D82)
    )
    WorkoutDayType.PEACH_A,
    WorkoutDayType.PEACH_B -> SplitAccent(
        primary = SculptPalette.PeachPrimary,
        softContainer = if (darkTheme) SculptPalette.PeachSoftDark else SculptPalette.PeachSoftLight,
        onSoftContainer = if (darkTheme) Color(0xFFFFB59D) else Color(0xFFB04320)
    )
    WorkoutDayType.REST_CARDIO -> SplitAccent(
        primary = SculptPalette.CardioPrimary,
        softContainer = if (darkTheme) SculptPalette.CardioSoftDark else SculptPalette.CardioSoftLight,
        onSoftContainer = if (darkTheme) Color(0xFFFFD385) else Color(0xFF8C5A08)
    )
}
