package com.sculptflow.app.platform.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.sculptflow.domain.model.DailyActivity
import com.sculptflow.domain.model.HealthConnectStatus
import com.sculptflow.domain.model.RecoverySummary
import com.sculptflow.domain.model.ScaleWeight
import com.sculptflow.domain.repository.HealthActivitySource
import com.sculptflow.domain.repository.ExternalCycleSource
import com.sculptflow.domain.usecase.PeriodStartDeriver
import com.sculptflow.domain.usecase.RecoverySummarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import kotlin.reflect.KClass

/**
 * Read-only link to Health Connect for daily steps and sleep. Period dates are a separate, separately
 * asked permission ([cycleSource]), so saying yes to one never says yes to the other.
 *
 * Off until she turns it on in More, and nothing is read until she grants access in Health
 * Connect's own screen. Data is read on demand, kept in memory only, never written back and never
 * put in backups, the widget or notifications. Turning it off also revokes the access.
 */
class HealthConnectManager(private val context: Context) : HealthActivitySource {

    private val prefs = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    private val _status = MutableStateFlow(HealthConnectStatus.OFF)
    val status: StateFlow<HealthConnectStatus> = _status.asStateFlow()

    private val _recovery = MutableStateFlow<RecoverySummary?>(null)
    /** Null until she is connected and the first read has finished. */
    val recovery: StateFlow<RecoverySummary?> = _recovery.asStateFlow()

    private val _bodyAccess = MutableStateFlow(false)
    /** Whether she also allowed weight, resting heart rate and HRV (asked on its own, optional). */
    val bodyAccess: StateFlow<Boolean> = _bodyAccess.asStateFlow()

    private val _scaleWeight = MutableStateFlow<ScaleWeight?>(null)
    /** Her scale's newest weight from the last [SCALE_LOOKBACK_DAYS] days, for Body check-in. */
    val scaleWeight: StateFlow<ScaleWeight?> = _scaleWeight.asStateFlow()

    val isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)

    override fun isAvailable(): Boolean =
        HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE) == HealthConnectClient.SDK_AVAILABLE

    /** Installed but needs an update from the Play Store before it can be used. */
    fun needsProviderUpdate(): Boolean =
        HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE) ==
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    private fun clientOrNull(): HealthConnectClient? =
        if (isAvailable()) runCatching { HealthConnectClient.getOrCreate(context, PROVIDER_PACKAGE) }.getOrNull() else null

    override suspend fun hasAccess(): Boolean {
        val client = clientOrNull() ?: return false
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        return granted.containsAll(READ_PERMISSIONS)
    }

    /** Re-checks install state, her switch and the granted access, then reads the week if allowed. */
    suspend fun refresh(today: LocalDate = LocalDate.now()) = withContext(Dispatchers.Default) {
        val newStatus = when {
            !isAvailable() -> HealthConnectStatus.NOT_INSTALLED
            !isEnabled -> HealthConnectStatus.OFF
            !hasAccess() -> HealthConnectStatus.NEEDS_PERMISSION
            else -> HealthConnectStatus.CONNECTED
        }
        _status.value = newStatus
        if (newStatus != HealthConnectStatus.CONNECTED) {
            _recovery.value = null
            _bodyAccess.value = false
            _scaleWeight.value = null
            return@withContext
        }
        _bodyAccess.value = grantedPermissions().containsAll(BODY_PERMISSIONS)
        _scaleWeight.value = if (_bodyAccess.value) runCatching { readLatestWeight(today) }.getOrNull() else null
        val days = runCatching { readDailyActivity(today.minusDays(6), today) }.getOrNull() ?: return@withContext
        _recovery.value = RecoverySummarizer.summarize(days, today)
    }

    /** The newest weight a scale (or another app) saved in the last few days. */
    private suspend fun readLatestWeight(today: LocalDate): ScaleWeight? = withContext(Dispatchers.IO) {
        val client = clientOrNull() ?: return@withContext null
        val zone = ZoneId.systemDefault()
        val range = TimeRangeFilter.between(
            today.minusDays(SCALE_LOOKBACK_DAYS).atStartOfDay(zone).toInstant(),
            today.plusDays(1).atStartOfDay(zone).toInstant()
        )
        val latest = client.readAll(WeightRecord::class, range).maxByOrNull { it.time } ?: return@withContext null
        val kg = latest.weight.inKilograms.takeIf { it in 25.0..250.0 } ?: return@withContext null
        ScaleWeight(
            weightKg = kg,
            dateIso = latest.time.localDate(latest.zoneOffset, zone).toString(),
            measuredAtEpochMs = latest.time.toEpochMilli()
        )
    }

    /** Called after Health Connect's permission screen returns. */
    suspend fun onPermissionResult(granted: Set<String>) {
        if (granted.containsAll(READ_PERMISSIONS)) {
            prefs.edit().putBoolean(KEY_ENABLED, true).apply()
        }
        refresh()
    }

    /** Period dates other apps (such as Flo) put in Health Connect. Used only by [CycleSyncManager]. */
    val cycleSource: ExternalCycleSource = object : ExternalCycleSource {
        override fun isAvailable(): Boolean = this@HealthConnectManager.isAvailable()

        override suspend fun hasAccess(): Boolean = READ_PERIODS in grantedPermissions()

        override suspend fun readPeriodStarts(since: LocalDate, today: LocalDate): List<LocalDate> =
            withContext(Dispatchers.IO) {
                val client = clientOrNull() ?: error("Health Connect isn't available")
                val zone = ZoneId.systemDefault()
                // Without the history permission Health Connect only hands out about the last 30 days.
                val from = if (HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in grantedPermissions()) {
                    since
                } else {
                    maxOf(since, today.minusDays(DAYS_WITHOUT_HISTORY))
                }
                val range = TimeRangeFilter.between(
                    from.atStartOfDay(zone).toInstant(),
                    today.plusDays(1).atStartOfDay(zone).toInstant()
                )
                val days = HashSet<LocalDate>()
                client.readAll(MenstruationPeriodRecord::class, range).forEach { record ->
                    val first = record.startTime.localDate(record.startZoneOffset, zone)
                    // The end is a moment, so a period ending at midnight doesn't count the next day.
                    val last = record.endTime.minusMillis(1).localDate(record.endZoneOffset, zone)
                    generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.forEach(days::add)
                }
                client.readAll(MenstruationFlowRecord::class, range).forEach { record ->
                    days += record.time.localDate(record.zoneOffset, zone)
                }
                PeriodStartDeriver.deriveStarts(days, from, today)
            }
    }

    /** Period dates, plus older history where this version of Health Connect offers it. */
    fun periodPermissions(): Set<String> {
        val historyOffered = runCatching {
            clientOrNull()?.features?.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY) ==
                HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        }.getOrDefault(false)
        return if (historyOffered) {
            setOf(READ_PERIODS, HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)
        } else {
            setOf(READ_PERIODS)
        }
    }

    private suspend fun grantedPermissions(): Set<String> =
        runCatching { clientOrNull()?.permissionController?.getGrantedPermissions() }.getOrNull().orEmpty()

    private fun Instant.localDate(offset: ZoneOffset?, zone: ZoneId): LocalDate =
        atOffset(offset ?: zone.rules.getOffset(this)).toLocalDate()

    private suspend fun <T : Record> HealthConnectClient.readAll(type: KClass<T>, range: TimeRangeFilter): List<T> {
        val all = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val page = readRecords(ReadRecordsRequest(recordType = type, timeRangeFilter = range, pageToken = pageToken))
            all += page.records
            pageToken = page.pageToken
        } while (!pageToken.isNullOrEmpty())
        return all
    }

    /** Turns the link off here and asks Health Connect to drop this app's access. */
    suspend fun disconnect() {
        prefs.edit().putBoolean(KEY_ENABLED, false).apply()
        clientOrNull()?.let { client -> runCatching { client.permissionController.revokeAllPermissions() } }
        _recovery.value = null
        _bodyAccess.value = false
        _scaleWeight.value = null
        refresh()
    }

    override suspend fun readDailyActivity(start: LocalDate, endInclusive: LocalDate): List<DailyActivity> =
        withContext(Dispatchers.IO) {
            val client = clientOrNull() ?: return@withContext emptyList()
            val zone = ZoneId.systemDefault()

            // Steps: one bucket per local calendar day.
            val steps = runCatching {
                client.aggregateGroupByPeriod(
                    AggregateGroupByPeriodRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(
                            start.atStartOfDay(),
                            endInclusive.plusDays(1).atStartOfDay()
                        ),
                        timeRangeSlicer = Period.ofDays(1)
                    )
                ).associate { bucket ->
                    bucket.startTime.toLocalDate().toString() to bucket.result[StepsRecord.COUNT_TOTAL]
                }
            }.getOrDefault(emptyMap())

            // Sleep: each session counts for the morning it ended on.
            val sleepByDay = HashMap<String, Long>()
            runCatching {
                val from = start.minusDays(1).atTime(12, 0).atZone(zone).toInstant()
                val to = endInclusive.plusDays(1).atStartOfDay(zone).toInstant()
                var pageToken: String? = null
                do {
                    val response = client.readRecords(
                        ReadRecordsRequest(
                            recordType = SleepSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(from, to),
                            pageToken = pageToken
                        )
                    )
                    response.records.forEach { record ->
                        val endZone = record.endZoneOffset ?: zone.rules.getOffset(record.endTime)
                        val day = record.endTime.atOffset(endZone).toLocalDate()
                        if (!day.isBefore(start) && !day.isAfter(endInclusive)) {
                            val minutes = Duration.between(record.startTime, record.endTime).toMinutes()
                            sleepByDay[day.toString()] = (sleepByDay[day.toString()] ?: 0L) + minutes
                        }
                    }
                    pageToken = response.pageToken
                } while (!pageToken.isNullOrEmpty())
            }

            // Resting heart rate and HRV, only when she allowed them: the day's last reading.
            val restingByDay = HashMap<String, Int>()
            val hrvByDay = HashMap<String, Int>()
            if (grantedPermissions().containsAll(BODY_PERMISSIONS)) {
                val range = TimeRangeFilter.between(
                    start.atStartOfDay(zone).toInstant(),
                    endInclusive.plusDays(1).atStartOfDay(zone).toInstant()
                )
                runCatching {
                    client.readAll(RestingHeartRateRecord::class, range).sortedBy { it.time }.forEach { record ->
                        val bpm = record.beatsPerMinute.toInt()
                        if (bpm in 30..120) restingByDay[record.time.localDate(record.zoneOffset, zone).toString()] = bpm
                    }
                }
                runCatching {
                    client.readAll(HeartRateVariabilityRmssdRecord::class, range).sortedBy { it.time }.forEach { record ->
                        val ms = record.heartRateVariabilityMillis.toInt()
                        if (ms in 5..250) hrvByDay[record.time.localDate(record.zoneOffset, zone).toString()] = ms
                    }
                }
            }

            generateSequence(start) { it.plusDays(1) }
                .takeWhile { !it.isAfter(endInclusive) }
                .map { date ->
                    val key = date.toString()
                    DailyActivity(
                        dateIso = key,
                        steps = steps[key]?.takeIf { it > 0L },
                        sleepMinutes = sleepByDay[key]?.takeIf { it > 0L }?.toInt(),
                        restingHeartRateBpm = restingByDay[key],
                        hrvMs = hrvByDay[key]
                    )
                }
                .toList()
        }

    fun permissionContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract(PROVIDER_PACKAGE)

    /** Opens Health Connect's own settings, where she can see and change what this app reads. */
    fun settingsIntent(): Intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    /** Play Store page for Health Connect, for phones where it isn't installed or needs an update. */
    fun installIntent(): Intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
    ).apply {
        setPackage("com.android.vending")
        putExtra("overlay", true)
        putExtra("callerId", context.packageName)
    }

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        private const val PREFS_FILE = "sculpt_health_connect"
        private const val KEY_ENABLED = "enabled"
        private const val DAYS_WITHOUT_HISTORY = 30L
        private const val SCALE_LOOKBACK_DAYS = 3L

        /** Covers both period ranges and single period days. */
        val READ_PERIODS: String = HealthPermission.getReadPermission(MenstruationPeriodRecord::class)

        /** Read access only: steps and sleep. Nothing is ever written. */
        val READ_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class)
        )

        /**
         * Optional and asked beside steps and sleep: her scale's weight, resting heart rate and HRV.
         * Steps and sleep keep working if she says no to these.
         */
        val BODY_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
        )
    }
}
