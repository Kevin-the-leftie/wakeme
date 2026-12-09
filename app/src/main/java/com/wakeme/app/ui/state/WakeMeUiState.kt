package com.wakeme.app.ui.state

import com.wakeme.app.data.local.LocationAlarmEntity
import com.wakeme.app.data.local.TimeAlarmEntity
import com.wakeme.app.data.preferences.UserSettings
import com.wakeme.app.data.repository.LocationTrackingState
import com.wakeme.app.util.PermissionSnapshot

enum class WakeMeTab {
    TIME_ALARMS,
    LOCATION_ALARMS,
    SETTINGS
}

data class NextAlarmSummary(
    val label: String,
    val countdownText: String
)

data class WakeMeUiState(
    val activeTab: WakeMeTab = WakeMeTab.TIME_ALARMS,
    val timeAlarms: List<TimeAlarmEntity> = emptyList(),
    val locationAlarms: List<LocationAlarmEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val trackingState: LocationTrackingState = LocationTrackingState(),
    val permissions: PermissionSnapshot = PermissionSnapshot(
        postNotificationsGranted = true,
        exactAlarmGranted = true,
        fineLocationGranted = false,
        coarseLocationGranted = false,
        backgroundLocationGranted = false,
        fullScreenIntentGranted = true,
        ignoringBatteryOptimizations = true
    ),
    val nextAlarmSummary: NextAlarmSummary? = null,
    val statusBannerMessage: String? = null
)
