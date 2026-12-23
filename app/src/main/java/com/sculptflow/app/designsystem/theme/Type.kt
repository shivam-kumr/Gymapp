package com.sculptflow.app.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sculptflow.app.R
import com.sculptflow.app.designsystem.brand.DisheBrand

/**
 * Plus Jakarta Sans (SIL Open Font License, see third_party/plus-jakarta-sans/OFL.txt) is the
 * display + UI face named in DESIGN.md. It is bundled so it renders identically offline on every
 * device, and it ships a real `tnum` feature, so timers, weights and streak counters stay
 * perfectly still while digits change.
 */
val JakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

private const val TABULAR = "tnum"

/**
 * Complete Material 3 type scale. Every role is defined so no Text ever falls back to the
 * platform default face (previously bodyLarge, bodySmall, titleSmall, headlineSmall and the
 * display roles silently rendered in Roboto with Material's default tracking).
 */
val SculptTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = TABULAR
    ),
    displayMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = TABULAR
    ),
    displaySmall = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = TABULAR
    ),
    headlineLarge = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.35).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TABULAR
    ),
    labelMedium = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = TABULAR
    ),
    labelSmall = TextStyle(
        fontFamily = JakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = TABULAR
    )
)

val TabularDisplayStyle = TextStyle(
    fontFamily = JakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 24.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.4).sp,
    fontFeatureSettings = TABULAR
)

/**
 * What a text is for, so the same thing looks the same on every screen. Use these for titles and
 * row names instead of picking a size.
 */
object SculptText {
    /**
     * The name of a screen ("Push Day", "Progress", "More"...). Set in Sora, the dishé brand face,
     * so the brand carries through the app; everything else stays Plus Jakarta Sans (DESIGN.md).
     */
    val ScreenTitle = SculptTypography.headlineLarge.copy(
        fontFamily = DisheBrand.Sora,
        letterSpacing = (-0.5).sp
    )
    /** The first line of a bottom sheet. */
    val SheetTitle = SculptTypography.headlineSmall.copy(fontWeight = FontWeight.Bold)
    /** A heading above a group of cards. */
    val SectionTitle = SculptTypography.titleLarge.copy(fontWeight = FontWeight.Bold)
    /** The heading inside a card. */
    val CardTitle = SculptTypography.titleMedium.copy(fontWeight = FontWeight.Bold)
    /** A name in a list: an exercise, a record, a milestone. */
    val RowTitle = SculptTypography.titleSmall.copy(fontWeight = FontWeight.Bold)
    /** The label of a settings row. */
    val SettingLabel = SculptTypography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium)
}
