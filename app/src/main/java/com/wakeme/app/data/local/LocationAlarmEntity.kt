package com.wakeme.app.data.local

import com.wakeme.app.domain.model.ChallengeType

data class LocationAlarmEntity(
    val id: Long = 0L,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val isEnabled: Boolean,
    val vibrate: Boolean,
    val gradualVolume: Boolean,
    val challengeType: ChallengeType,
    val lastDistanceMeters: Double? = null,
    val triggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
