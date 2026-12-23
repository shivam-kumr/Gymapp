package com.sculptflow.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "body_metrics",
    indices = [Index(value = ["dateIso"])]
)
data class BodyMetricEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipGlutesCm: Double? = null,
    val thighCm: Double? = null,
    val armCm: Double? = null,
    val neckCm: Double? = null,
    val notes: String = "",
    val loggedAtEpochMs: Long = System.currentTimeMillis(),
    val photoUri: String? = null
)

@Entity(tableName = "boyfriend_perks")
data class BoyfriendPerkEntity(
    @PrimaryKey val perkId: String,
    val customTitle: String? = null,
    val customSubtitle: String? = null,
    val unlockedDateIso: String? = null,
    val isScratched: Boolean = false,
    val isClaimed: Boolean = false,
    val claimedDateIso: String? = null
)
