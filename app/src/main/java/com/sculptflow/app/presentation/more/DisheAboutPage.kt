package com.sculptflow.app.presentation.more

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.brand.DisheLightSystemBarIcons
import com.sculptflow.app.designsystem.brand.DisheMark
import com.sculptflow.app.designsystem.brand.drawDisheRisingPath
import com.sculptflow.app.designsystem.theme.JakartaSans
import com.sculptflow.app.designsystem.theme.LocalReducedMotion

/**
 * More → About dishé. The same brand screen as the welcome page (carbon, the rising path,
 * the growing plates mark), with Tarush's note for Disha in a centred editorial layout.
 * The words are his, exactly as written: keep them as they are.
 */
@Composable
fun DisheAboutPage(
    versionLabel: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisheLightSystemBarIcons()
    val reducedMotion = LocalReducedMotion.current
    val pathProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            pathProgress.animateTo(1f, tween(durationMillis = 1100, delayMillis = 150, easing = FastOutSlowInEasing))
        } else {
            pathProgress.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DisheBrand.Carbon)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // The welcome page's path, a little shorter so the note sits higher on the screen.
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 44.dp)
                        .height(maxWidth * 0.52f)
                ) {
                    drawDisheRisingPath(pathProgress.value)
                }
                DisheMark(
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 32.dp, top = 20.dp)
                        .size(44.dp)
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "For Disha.",
                    style = TextStyle(
                        fontFamily = DisheBrand.Sora,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        letterSpacing = (-0.03).em,
                        color = DisheBrand.Sand,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "You are the direction behind Dishé.",
                    style = TextStyle(
                        fontFamily = DisheBrand.Sora,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        color = DisheBrand.Sand,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(Modifier.height(28.dp))
                val body = TextStyle(
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    lineHeight = 27.sp,
                    color = DisheBrand.Sand.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "A little space in this big world that belongs entirely to you. " +
                        "To celebrate your efforts, your small wins, your strength and every version " +
                        "of yourself along the way.",
                    style = body
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "You put in the work. I'll always be in your corner.",
                    style = body
                )
                Spacer(Modifier.height(32.dp))
                Text(
                    text = "ನಿನಗಾಗಿ ♡",
                    style = TextStyle(
                        fontFamily = DisheBrand.BalooTamma2,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 40.sp,
                        color = DisheBrand.Coral,
                        textAlign = TextAlign.Center,
                        localeList = LocaleList("kn")
                    )
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "For you, always.",
                    style = TextStyle(
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = DisheBrand.Stone,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(Modifier.height(48.dp))
                Text(
                    text = DisheBrand.wordmark(),
                    style = TextStyle(
                        fontFamily = DisheBrand.Sora,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        letterSpacing = (-0.04).em
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = versionLabel,
                    style = TextStyle(
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = DisheBrand.Stone
                    )
                )
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = DisheBrand.Sand
            )
        }
    }
}
