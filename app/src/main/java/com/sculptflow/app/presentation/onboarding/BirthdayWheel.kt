package com.sculptflow.app.presentation.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.presentation.components.rememberScaleTick
import com.sculptflow.domain.model.ProfileSetupAnswers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

private val WheelRowHeight = 44.dp
private const val WheelVisibleRows = 5

/**
 * Three wheels (day, month, year) for her birthday. The middle row is the pick: big and sand;
 * the rows around it fade away. A flick glides and settles on a row, with the same soft tick as the
 * height ruler. Tapping a row moves it to the middle.
 */
@Composable
internal fun BirthdayWheel(
    birthDate: LocalDate,
    today: LocalDate,
    onChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val years = remember(today) { ProfileSetupAnswers.birthYearRange(today).toList() }
    val months = ProfileSetupAnswers.MONTHS_SHORT
    val daysInMonth = YearMonth.of(birthDate.year, birthDate.monthValue).lengthOfMonth()
    val days = (1..daysInMonth).map { it.toString() }

    fun emit(day: Int, month: Int, year: Int) {
        val safeDay = day.coerceAtMost(YearMonth.of(year, month).lengthOfMonth())
        onChange(LocalDate.of(year, month, safeDay))
    }

    Box(modifier = modifier.fillMaxWidth().height(WheelRowHeight * WheelVisibleRows)) {
        // The band behind the middle row.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(WheelRowHeight)
                .clip(SculptShapes.InnerThumbRadius)
                .background(DisheBrand.Coral.copy(alpha = 0.14f))
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            WheelColumn(
                items = days,
                selectedIndex = birthDate.dayOfMonth - 1,
                label = "Day",
                onSelected = { emit(it + 1, birthDate.monthValue, birthDate.year) },
                modifier = Modifier.weight(0.8f)
            )
            WheelColumn(
                items = months,
                selectedIndex = birthDate.monthValue - 1,
                label = "Month",
                onSelected = { emit(birthDate.dayOfMonth, it + 1, birthDate.year) },
                modifier = Modifier.weight(1f)
            )
            WheelColumn(
                items = years.map { it.toString() },
                selectedIndex = years.indexOf(birthDate.year).coerceAtLeast(0),
                label = "Year",
                onSelected = { emit(birthDate.dayOfMonth, birthDate.monthValue, years[it]) },
                modifier = Modifier.weight(1.1f)
            )
        }
    }
}

@Composable
private fun WheelColumn(
    items: List<String>,
    selectedIndex: Int,
    label: String,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val scope = rememberCoroutineScope()
    val rowPx = with(LocalDensity.current) { WheelRowHeight.toPx() }
    val latestOnSelected by rememberUpdatedState(onSelected)
    val latestSelected by rememberUpdatedState(selectedIndex)
    val playTick = rememberScaleTick()

    // The row in the middle right now, also while it moves.
    val centerIndex by remember(items.size) {
        derivedStateOf {
            val fraction = listState.firstVisibleItemScrollOffset / rowPx
            (listState.firstVisibleItemIndex + fraction.roundToInt()).coerceIn(0, items.lastIndex)
        }
    }

    // A tick each time a new row passes the middle; the pick is saved once the wheel rests.
    LaunchedEffect(listState, items.size) {
        snapshotFlow { centerIndex }.distinctUntilChanged().collect { if (listState.isScrollInProgress) playTick() }
    }
    LaunchedEffect(listState, items.size) {
        snapshotFlow { listState.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (!moving && centerIndex != latestSelected) latestOnSelected(centerIndex)
        }
    }
    // Follows a change from outside (for example the 31st becoming the 30th in a shorter month).
    LaunchedEffect(selectedIndex, items.size) {
        if (!listState.isScrollInProgress && centerIndex != selectedIndex) {
            listState.scrollToItem(selectedIndex.coerceIn(0, items.lastIndex))
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = rememberSnapFlingBehavior(listState),
        contentPadding = PaddingValues(vertical = WheelRowHeight * (WheelVisibleRows / 2)),
        modifier = modifier
            .height(WheelRowHeight * WheelVisibleRows)
            .semantics {
                contentDescription = label
                stateDescription = items.getOrNull(selectedIndex).orEmpty()
            }
    ) {
        itemsIndexed(items) { index, text ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelRowHeight)
                    .graphicsLayer {
                        // Rows fade and shrink a little as they move away from the middle.
                        val distance = abs(index - (listState.firstVisibleItemIndex + listState.firstVisibleItemScrollOffset / rowPx))
                        alpha = (1f - distance * 0.32f).coerceIn(0.18f, 1f)
                        val scale = (1f - distance * 0.06f).coerceIn(0.85f, 1f)
                        scaleX = scale
                        scaleY = scale
                    }
                    .clickable(onClickLabel = "Choose $text") {
                        scope.launch { listState.animateScrollToItem(index) }
                        latestOnSelected(index)
                    }
            ) {
                Text(
                    text = text,
                    style = TextStyle(
                        fontFamily = DisheBrand.Sora,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DisheBrand.Sand,
                    maxLines = 1
                )
            }
        }
    }
}
