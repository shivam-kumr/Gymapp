package com.sculptflow.app.platform.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.sculptflow.app.MainActivity
import com.sculptflow.app.R
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.accentColors
import com.sculptflow.app.designsystem.theme.readableOn
import com.sculptflow.app.di.AppContainer
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.usecase.TodayWidgetPlanner
import com.sculptflow.domain.usecase.TodayWidgetSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * "Today" home screen widget: today's split, how far along she is, and a Start button that opens
 * straight into the live workout. Three layouts follow the widget's size: a compact square, the
 * standard 4×2 card, and a tall card that also lists what's up next.
 *
 * Colours come from the app's own palette (the split's accent on the warm neutral surfaces), in
 * light and dark. The widget never shows cycle data, body measurements or anything from Health
 * Connect.
 */
class TodayWorkoutWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Make sure there is a fresh snapshot before the first frame, even after a process restart
        // or past midnight.
        TodayWidgetData.ensureFresh(context)
        provideContent {
            val snapshot by TodayWidgetData.snapshot.collectAsState()
            WidgetContent(snapshot)
        }
    }

    companion object {
        val SMALL = DpSize(110.dp, 110.dp)
        val MEDIUM = DpSize(250.dp, 110.dp)
        val LARGE = DpSize(250.dp, 200.dp)

        const val ACTION_START_TODAY = "com.sculptflow.app.action.START_TODAY_WORKOUT"
        const val ACTION_OPEN_TODAY = "com.sculptflow.app.action.OPEN_TODAY"
    }
}

class TodayWorkoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWorkoutWidget()
}

/** Holds the widget's snapshot in memory and rebuilds it from the database when asked. */
object TodayWidgetData {
    private val _snapshot = MutableStateFlow<TodayWidgetSnapshot?>(null)
    val snapshot: StateFlow<TodayWidgetSnapshot?> = _snapshot.asStateFlow()

    suspend fun ensureFresh(context: Context) {
        val current = _snapshot.value
        if (current == null || current.dateIso != LocalDate.now().toString()) {
            reload(context)
        }
    }

    /** Recomputes the snapshot. Safe to call from anywhere; work runs on the IO dispatcher. */
    suspend fun reload(context: Context) {
        val container = (context.applicationContext as? SculptFlowApp)?.container ?: return
        _snapshot.value = withContext(Dispatchers.IO) { runCatching { build(container) }.getOrNull() }
            ?: _snapshot.value
    }

    /** Rebuilds the snapshot and redraws every placed "Today" widget. */
    suspend fun refreshWidgets(context: Context) {
        reload(context)
        runCatching { TodayWorkoutWidget().updateAll(context.applicationContext) }
    }

    internal suspend fun build(container: AppContainer): TodayWidgetSnapshot {
        val logs = container.workoutLogRepository.getAllLogsOnce()
        val today = LocalDate.now()
        val todayIso = today.toString()
        val stats = container.observeAttendanceStats.computeStats(logs, today)
        val prefs = container.preferencesStore.state.value
        val additions = container.workoutLogRepository.getRoutineAdditionsOnce()
        val repo = container.exerciseRepository
        return TodayWidgetPlanner.plan(
            todayIso = todayIso,
            todayLog = logs.firstOrNull { it.dateIso == todayIso },
            suggested = container.suggestTodayWorkout(logs, today),
            exercisesFor = { day ->
                val base = repo.getExercisesForDay(day)
                val baseIds = base.map { it.id }.toSet()
                val added = additions
                    .filter { normalize(it.dayType) == day && it.exerciseId !in baseIds }
                    .mapNotNull { repo.getExerciseById(it.exerciseId) }
                (base + added).distinctBy { it.id }
            },
            streakDays = stats.currentStreakDays,
            defaultRestSeconds = prefs.defaultRestSeconds,
            liveSessionRunning = container.liveWorkout.session.value?.dateIso == todayIso,
            nameOf = { id -> repo.getExerciseById(id)?.name }
        )
    }

    private fun normalize(type: WorkoutDayType): WorkoutDayType = when (type) {
        WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
        else -> type
    }
}

// ---- Design --------------------------------------------------------------------------------

private object WidgetColors {
    val surface = ColorProvider(SculptPalette.SurfaceLight, SculptPalette.SurfaceDark)
    val ink = ColorProvider(SculptPalette.InkPrimaryLight, SculptPalette.InkPrimaryDark)
    val inkSoft = ColorProvider(SculptPalette.InkSecondaryLight, SculptPalette.InkSecondaryDark)
    val hairline = ColorProvider(SculptPalette.BorderLight, SculptPalette.BorderDark)
    val muted = ColorProvider(SculptPalette.SurfaceMutedLight, SculptPalette.SurfaceMutedDark)
}

private data class DayColors(
    val primary: Color,
    val onPrimary: Color,
    val text: androidx.glance.unit.ColorProvider,
    val soft: androidx.glance.unit.ColorProvider,
    val textLight: Color,
    val textDark: Color
)

private fun dayColors(dayType: WorkoutDayType): DayColors {
    val light = dayType.accentColors(darkTheme = false)
    val dark = dayType.accentColors(darkTheme = true)
    return DayColors(
        primary = light.primary,
        onPrimary = readableOn(light.primary),
        text = ColorProvider(light.onSoftContainer, dark.onSoftContainer),
        soft = ColorProvider(light.softContainer, dark.softContainer),
        textLight = light.onSoftContainer,
        textDark = dark.onSoftContainer
    )
}

private fun Context.isNight(): Boolean =
    (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

private fun startIntent(context: Context, snapshot: TodayWidgetSnapshot?): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = when (snapshot?.state) {
            TodayWidgetSnapshot.State.READY,
            TodayWidgetSnapshot.State.IN_PROGRESS -> TodayWorkoutWidget.ACTION_START_TODAY
            else -> TodayWorkoutWidget.ACTION_OPEN_TODAY
        }
        snapshot?.let { putExtra(MainActivity.EXTRA_DAY_TYPE, it.dayType.name) }
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

private fun openIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = TodayWorkoutWidget.ACTION_OPEN_TODAY
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

@Composable
private fun WidgetContent(snapshot: TodayWidgetSnapshot?) {
    val context = LocalContext.current
    val size = LocalSize.current
    val dayType = snapshot?.dayType ?: WorkoutDayType.PULL
    val colors = dayColors(dayType)
    val openApp = actionStartActivity(openIntent(context))
    val mainAction = actionStartActivity(startIntent(context, snapshot))

    // Android 12+ clips the widget to its corner radius; older launchers get a rounded drawable.
    val surface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceModifier.cornerRadius(24.dp).background(WidgetColors.surface)
    } else {
        GlanceModifier.background(ImageProvider(R.drawable.widget_today_bg))
    }
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .then(surface)
            .clickable(openApp)
            .padding(14.dp)
    ) {
        if (snapshot == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Sculpt & Peach",
                    style = TextStyle(color = WidgetColors.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Tap to open today's workout",
                    style = TextStyle(color = WidgetColors.inkSoft, fontSize = 12.sp)
                )
            }
            return@Box
        }
        when {
            size.width < TodayWorkoutWidget.MEDIUM.width -> SmallLayout(snapshot, colors, mainAction)
            size.height >= TodayWorkoutWidget.LARGE.height -> LargeLayout(snapshot, colors, mainAction)
            else -> MediumLayout(snapshot, colors, mainAction)
        }
    }
}

@Composable
private fun SmallLayout(snapshot: TodayWidgetSnapshot, colors: DayColors, action: Action) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(snapshot, colors, sizeDp = 44)
            Spacer(modifier = GlanceModifier.defaultWeight())
            StreakBadge(snapshot.streakDays, colors)
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = snapshot.title,
            maxLines = 1,
            style = TextStyle(color = WidgetColors.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        ActionPill(snapshot, colors, action, fillWidth = true)
    }
}

@Composable
private fun MediumLayout(snapshot: TodayWidgetSnapshot, colors: DayColors, action: Action) {
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        ProgressRing(snapshot, colors, sizeDp = 68)
        Spacer(modifier = GlanceModifier.width(14.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Eyebrow(snapshot, colors)
            Text(
                text = snapshot.title,
                maxLines = 1,
                style = TextStyle(color = WidgetColors.ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = snapshot.subtitle,
                maxLines = 1,
                style = TextStyle(color = WidgetColors.inkSoft, fontSize = 13.sp)
            )
            Spacer(modifier = GlanceModifier.height(10.dp))
            ActionPill(snapshot, colors, action, fillWidth = false)
        }
    }
}

@Composable
private fun LargeLayout(snapshot: TodayWidgetSnapshot, colors: DayColors, action: Action) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(snapshot, colors, sizeDp = 64)
            Spacer(modifier = GlanceModifier.width(14.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Eyebrow(snapshot, colors)
                Text(
                    text = snapshot.title,
                    maxLines = 1,
                    style = TextStyle(color = WidgetColors.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = snapshot.subtitle,
                    maxLines = 1,
                    style = TextStyle(color = WidgetColors.inkSoft, fontSize = 13.sp)
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(12.dp))
        Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(WidgetColors.hairline)) {}
        Spacer(modifier = GlanceModifier.height(10.dp))
        if (snapshot.upNext.isNotEmpty()) {
            Text(
                text = if (snapshot.state == TodayWidgetSnapshot.State.READY) "FIRST UP" else "UP NEXT",
                style = TextStyle(color = WidgetColors.inkSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = GlanceModifier.height(6.dp))
            snapshot.upNext.forEachIndexed { index, name ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(20.dp)
                            .cornerRadius(10.dp)
                            .background(if (index == 0) colors.soft else WidgetColors.muted),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${snapshot.doneCount + index + 1}",
                            style = TextStyle(
                                color = if (index == 0) colors.text else WidgetColors.inkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Text(
                        text = name,
                        maxLines = 1,
                        style = TextStyle(
                            color = if (index == 0) WidgetColors.ink else WidgetColors.inkSoft,
                            fontSize = 14.sp,
                            fontWeight = if (index == 0) FontWeight.Medium else FontWeight.Normal
                        )
                    )
                }
            }
        } else {
            Text(
                text = when (snapshot.state) {
                    TodayWidgetSnapshot.State.DONE -> "Everything for today is logged."
                    TodayWidgetSnapshot.State.REST_DAY -> "Stretching still counts if you feel like it."
                    TodayWidgetSnapshot.State.FROZEN -> "Pick it back up tomorrow."
                    else -> "Open the app to plan today."
                },
                maxLines = 2,
                style = TextStyle(color = WidgetColors.inkSoft, fontSize = 13.sp)
            )
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ActionPill(snapshot, colors, action, fillWidth = false)
            Spacer(modifier = GlanceModifier.defaultWeight())
            StreakBadge(snapshot.streakDays, colors)
        }
    }
}

@Composable
private fun Eyebrow(snapshot: TodayWidgetSnapshot, colors: DayColors) {
    val label = when (snapshot.state) {
        TodayWidgetSnapshot.State.IN_PROGRESS -> "IN PROGRESS"
        TodayWidgetSnapshot.State.DONE -> "DONE TODAY"
        TodayWidgetSnapshot.State.REST_DAY, TodayWidgetSnapshot.State.FROZEN -> "TODAY"
        TodayWidgetSnapshot.State.READY -> if (snapshot.streakDays > 0) "TODAY · ${snapshot.streakDays}-DAY STREAK" else "TODAY"
    }
    Text(
        text = label,
        maxLines = 1,
        style = TextStyle(color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    )
}

@Composable
private fun ActionPill(snapshot: TodayWidgetSnapshot, colors: DayColors, action: Action, fillWidth: Boolean) {
    val isPrimary = snapshot.state == TodayWidgetSnapshot.State.READY ||
        snapshot.state == TodayWidgetSnapshot.State.IN_PROGRESS
    val background = if (isPrimary) ColorProvider(colors.primary, colors.primary) else colors.soft
    val content = if (isPrimary) ColorProvider(colors.onPrimary, colors.onPrimary) else colors.text
    val icon = when (snapshot.state) {
        TodayWidgetSnapshot.State.READY, TodayWidgetSnapshot.State.IN_PROGRESS -> R.drawable.ic_widget_play
        TodayWidgetSnapshot.State.DONE -> R.drawable.ic_widget_check
        else -> R.drawable.ic_widget_arrow
    }
    val base = GlanceModifier
        .height(36.dp)
        .cornerRadius(18.dp)
        .background(background)
        .clickable(action)
        .padding(horizontal = 14.dp)
    Row(
        modifier = if (fillWidth) base.fillMaxWidth() else base,
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(content),
            modifier = GlanceModifier.size(16.dp)
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = snapshot.actionLabel,
            maxLines = 1,
            style = TextStyle(color = content, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun StreakBadge(streakDays: Int, colors: DayColors) {
    if (streakDays <= 0) return
    Row(
        modifier = GlanceModifier
            .height(26.dp)
            .cornerRadius(13.dp)
            .background(colors.soft)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_flame),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.text),
            modifier = GlanceModifier.size(13.dp)
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(
            text = "$streakDays",
            style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        )
    }
}

/**
 * Glance has no determinate circular indicator, so the ring is drawn into a bitmap: the split's
 * accent arc over a soft track, with "3/6" (or a tick) in the middle. Redrawn only when the
 * numbers, the split or light/dark change.
 */
@Composable
private fun ProgressRing(snapshot: TodayWidgetSnapshot, colors: DayColors, sizeDp: Int) {
    val context = LocalContext.current
    val night = context.isNight()
    val density = context.resources.displayMetrics.density
    val bitmap = remember(snapshot.doneCount, snapshot.exerciseCount, snapshot.state, snapshot.dayType, night, sizeDp) {
        drawRing(
            sizePx = (sizeDp * density).toInt().coerceAtLeast(24),
            progress = when (snapshot.state) {
                TodayWidgetSnapshot.State.DONE -> 1f
                TodayWidgetSnapshot.State.REST_DAY, TodayWidgetSnapshot.State.FROZEN -> 0f
                else -> snapshot.progress
            },
            accent = colors.primary,
            track = if (night) SculptPalette.SurfaceMutedDark else SculptPalette.SurfaceMutedLight,
            textColor = if (night) colors.textDark else colors.textLight,
            secondaryText = if (night) SculptPalette.InkSecondaryDark else SculptPalette.InkSecondaryLight,
            center = when (snapshot.state) {
                TodayWidgetSnapshot.State.DONE -> "✓"
                TodayWidgetSnapshot.State.REST_DAY, TodayWidgetSnapshot.State.FROZEN -> "–"
                TodayWidgetSnapshot.State.READY -> "${snapshot.exerciseCount}"
                TodayWidgetSnapshot.State.IN_PROGRESS -> "${snapshot.doneCount}/${snapshot.exerciseCount}"
            },
            caption = if (snapshot.state == TodayWidgetSnapshot.State.READY && sizeDp >= 56) "moves" else null
        )
    }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = when (snapshot.state) {
            TodayWidgetSnapshot.State.DONE -> "All exercises done"
            TodayWidgetSnapshot.State.IN_PROGRESS -> "${snapshot.doneCount} of ${snapshot.exerciseCount} exercises done"
            TodayWidgetSnapshot.State.READY -> "${snapshot.exerciseCount} exercises today"
            else -> null
        },
        modifier = GlanceModifier.size(sizeDp.dp)
    )
}

private fun drawRing(
    sizePx: Int,
    progress: Float,
    accent: Color,
    track: Color,
    textColor: Color,
    secondaryText: Color,
    center: String,
    caption: String?
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val stroke = sizePx * 0.105f
    val inset = stroke / 2f + 1f
    val oval = RectF(inset, inset, sizePx - inset, sizePx - inset)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        strokeCap = Paint.Cap.ROUND
    }
    paint.color = track.toArgb()
    canvas.drawArc(oval, 0f, 360f, false, paint)
    if (progress > 0f) {
        paint.color = accent.toArgb()
        val sweep = (360f * progress.coerceIn(0f, 1f)).coerceAtLeast(8f)
        canvas.drawArc(oval, -90f, sweep, false, paint)
    }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor.toArgb()
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        textSize = sizePx * if (center.length > 3) 0.24f else 0.30f
    }
    val cx = sizePx / 2f
    if (caption == null) {
        val cy = sizePx / 2f - (text.descent() + text.ascent()) / 2f
        canvas.drawText(center, cx, cy, text)
    } else {
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryText.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.14f
        }
        val gap = sizePx * 0.02f
        val bigHeight = -(text.ascent()) * 0.78f
        val smallHeight = -(small.ascent())
        val top = sizePx / 2f - (bigHeight + gap + smallHeight) / 2f
        canvas.drawText(center, cx, top + bigHeight, text)
        canvas.drawText(caption, cx, top + bigHeight + gap + smallHeight, small)
    }
    return bitmap
}
