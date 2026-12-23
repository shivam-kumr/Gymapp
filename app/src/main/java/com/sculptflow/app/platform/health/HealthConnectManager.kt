package com.sculptflow.app.platform.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.sculptflow.domain.model.DailyActivity
import com.sculptflow.domain.model.HealthConnectStatus
import com.sculptflow.domain.model.RecoverySummary
import com.sculptflow.domain.repository.HealthActivitySource
import com.sculptflow.domain.usecase.RecoverySummarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

/**
 * Read-only link to Health Connect for daily steps and sleep.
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
            return@withContext
        }
        val days = runCatching { readDailyActivity(today.minusDays(6), today) }.getOrNull() ?: return@withContext
        _recovery.value = RecoverySummarizer.summarize(days, today)
    }

    /** Called after Health Connect's permission screen returns. */
    suspend fun onPermissionResult(granted: Set<String>) {
        if (granted.containsAll(READ_PERMISSIONS)) {
            prefs.edit().putBoolean(KEY_ENABLED, true).apply()
        }
        refresh()
    }

    /** Turns the link off here and asks Health Connect to drop this app's access. */
    suspend fun disconnect() {
        prefs.edit().putBoolean(KEY_ENABLED, false).apply()
        clientOrNull()?.let { client -> runCatching { client.permissionController.revokeAllPermissions() } }
        _recovery.value = null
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

            generateSequence(start) { it.plusDays(1) }
                .takeWhile { !it.isAfter(endInclusive) }
                .map { date ->
                    val key = date.toString()
                    DailyActivity(
                        dateIso = key,
                        steps = steps[key]?.takeIf { it > 0L },
                        sleepMinutes = sleepByDay[key]?.takeIf { it > 0L }?.toInt()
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

        /** Read access only: steps and sleep. Nothing is ever written. */
        val READ_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class)
        )
    }
}
