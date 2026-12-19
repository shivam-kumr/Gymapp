package com.sculptflow.app.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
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
}

@Immutable
data class SplitAccent(
    val primary: Color,
    val softContainer: Color,
    val onSoftContainer: Color,
    val onPrimary: Color = Color.White
)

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
