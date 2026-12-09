package com.wakeme.app.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wakeme.app.WakeMeApplication
import com.wakeme.app.data.local.LocationAlarmEntity
import com.wakeme.app.data.local.TimeAlarmEntity
import com.wakeme.app.domain.model.AlarmScheduleCalculator
import com.wakeme.app.domain.model.ChallengeType
import com.wakeme.app.service.AlarmRingingService
import com.wakeme.app.service.LocationTrackingService
import com.wakeme.app.ui.state.NextAlarmSummary
import com.wakeme.app.ui.state.WakeMeTab
import com.wakeme.app.ui.state.WakeMeUiState
import com.wakeme.app.util.PermissionHelper
import com.wakeme.app.util.PermissionSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class WakeMeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WakeMeApplication
    private val alarmRepo = app.container.alarmRepository
    private val settingsRepo = app.container.settingsRepository
    private val scheduler = app.container.alarmScheduler

    private val activeTab = MutableStateFlow(WakeMeTab.TIME_ALARMS)
    private val permissionSnapshot = MutableStateFlow(PermissionHelper.snapshot(application))
    private val statusMessage = MutableStateFlow<String?>(null)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(20_000L)
        }
    }

    val uiState: StateFlow<WakeMeUiState> = combine(
        alarmRepo.timeAlarms,
        alarmRepo.locationAlarms,
        settingsRepo.settings,
        alarmRepo.trackingState,
        permissionSnapshot,
        activeTab,
        tickerFlow,
        statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val timeAlarms = values[0] as List<TimeAlarmEntity>
        @Suppress("UNCHECKED_CAST")
        val locationAlarms = values[1] as List<LocationAlarmEntity>
        val settings = values[2] as com.wakeme.app.data.preferences.UserSettings
        val tracking = values[3] as com.wakeme.app.data.repository.LocationTrackingState
        val perms = values[4] as PermissionSnapshot
        val tab = values[5] as WakeMeTab
        val nowMillis = values[6] as Long
        val banner = values[7] as String?

        val nextSummary = computeNextAlarmSummary(timeAlarms, nowMillis)

        WakeMeUiState(
            activeTab = tab,
            timeAlarms = timeAlarms,
            locationAlarms = locationAlarms,
            settings = settings,
            trackingState = tracking,
            permissions = perms,
            nextAlarmSummary = nextSummary,
            statusBannerMessage = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WakeMeUiState(permissions = permissionSnapshot.value)
    )

    fun selectTab(tab: WakeMeTab) {
        activeTab.value = tab
    }

    fun refreshPermissions() {
        permissionSnapshot.value = PermissionHelper.snapshot(app)
        syncLocationTracking()
    }

    fun clearBanner() {
        statusMessage.value = null
    }

    fun saveTimeAlarm(alarm: TimeAlarmEntity) {
        viewModelScope.launch {
            val savedId = alarmRepo.saveTimeAlarm(alarm)
            val saved = alarm.copy(id = savedId)
            val triggerAt = scheduler.scheduleTimeAlarm(saved)
            statusMessage.value = if (saved.isEnabled && triggerAt != null) {
                AlarmScheduleCalculator.formatCountdown(triggerAt)
            } else {
                "Alarm saved"
            }
        }
    }

    fun toggleTimeAlarm(alarm: TimeAlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            alarmRepo.setTimeAlarmEnabled(alarm.id, enabled)
            val updated = alarm.copy(isEnabled = enabled)
            val triggerAt = scheduler.scheduleTimeAlarm(updated)
            statusMessage.value = if (enabled && triggerAt != null) {
                AlarmScheduleCalculator.formatCountdown(triggerAt)
            } else {
                "Alarm turned off"
            }
        }
    }

    fun deleteTimeAlarm(alarm: TimeAlarmEntity) {
        viewModelScope.launch {
            scheduler.cancelTimeAlarm(alarm.id)
            alarmRepo.deleteTimeAlarm(alarm)
            statusMessage.value = "Alarm deleted"
        }
    }

    fun saveLocationAlarm(alarm: LocationAlarmEntity) {
        viewModelScope.launch {
            alarmRepo.saveLocationAlarm(alarm)
            syncLocationTracking()
            statusMessage.value = if (alarm.isEnabled) {
                "GPS Sentinel armed for ${alarm.name}"
            } else {
                "Destination alarm saved"
            }
        }
    }

    fun toggleLocationAlarm(alarm: LocationAlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            alarmRepo.setLocationAlarmEnabled(alarm.id, enabled)
            syncLocationTracking()
            statusMessage.value = if (enabled) {
                "GPS Sentinel armed for ${alarm.name}"
            } else {
                "${alarm.name} paused"
            }
        }
    }

    fun deleteLocationAlarm(alarm: LocationAlarmEntity) {
        viewModelScope.launch {
            alarmRepo.deleteLocationAlarm(alarm)
            syncLocationTracking()
            statusMessage.value = "Destination alarm deleted"
        }
    }

    fun syncLocationTracking() {
        viewModelScope.launch {
            val hasArmed = alarmRepo.getEnabledLocationAlarms().isNotEmpty()
            LocationTrackingService.sync(app, hasArmed)
        }
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setUse24HourFormat(enabled) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepo.setDefaultSnoozeMinutes(minutes) }
    }

    fun setDefaultRadiusMeters(meters: Int) {
        viewModelScope.launch { settingsRepo.setDefaultRadiusMeters(meters) }
    }

    fun setGradualFadeSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepo.setGradualFadeSeconds(seconds) }
    }

    fun setHighPrecisionGps(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setHighPrecisionGps(enabled)
            syncLocationTracking()
        }
    }

    fun triggerTestAlarm(challengeType: ChallengeType = ChallengeType.NONE) {
        val intent = Intent(app, AlarmRingingService::class.java).apply {
            putExtra(AlarmRingingService.EXTRA_ALARM_ID, 9999L)
            putExtra(AlarmRingingService.EXTRA_TITLE, "WakeMe Preview")
            putExtra(AlarmRingingService.EXTRA_SUBTITLE, "Testing wake-up audio, vibration & screen")
            putExtra(AlarmRingingService.EXTRA_IS_LOCATION, false)
            putExtra(AlarmRingingService.EXTRA_SNOOZE_MINUTES, 5)
            putExtra(AlarmRingingService.EXTRA_CHALLENGE, challengeType.name)
            putExtra(AlarmRingingService.EXTRA_VIBRATE, true)
            putExtra(AlarmRingingService.EXTRA_GRADUAL_VOLUME, true)
        }
        ContextCompat.startForegroundService(app, intent)
    }

    @SuppressLint("MissingPermission")
    fun resolveCurrentCoordinates(onResult: (Pair<Double, Double>?, String?) -> Unit) {
        val perms = PermissionHelper.snapshot(app)
        if (!perms.hasAnyLocationPermission) {
            onResult(null, "Grant Location permission first to read current GPS.")
            return
        }
        val manager = app.getSystemService(LocationManager::class.java)
        if (manager == null) {
            onResult(null, "Location service unavailable on this device.")
            return
        }
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }
        val best: Location? = candidates.minByOrNull { it.accuracy }
        if (best != null) {
            onResult(best.latitude to best.longitude, null)
        } else {
            onResult(null, "No recent GPS fix yet. Enable GPS or enter coordinates manually.")
        }
    }

    fun geocodeAddress(query: String, onResult: (Pair<Double, Double>?, String?) -> Unit) {
        if (query.isBlank()) {
            onResult(null, "Enter a place or address first.")
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    val geocoder = Geocoder(app, Locale.getDefault())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        var found: Pair<Double, Double>? = null
                        val latch = java.util.concurrent.CountDownLatch(1)
                        geocoder.getFromLocationName(query, 1) { addresses ->
                            val first = addresses.firstOrNull()
                            if (first != null) {
                                found = first.latitude to first.longitude
                            }
                            latch.countDown()
                        }
                        latch.await(4, java.util.concurrent.TimeUnit.SECONDS)
                        found
                    } else {
                        @Suppress("DEPRECATION")
                        val first = geocoder.getFromLocationName(query, 1)?.firstOrNull()
                        first?.let { it.latitude to it.longitude }
                    }
                }.getOrNull()
            }
            if (result != null) {
                onResult(result, null)
            } else {
                onResult(null, "Could not resolve address. Try coordinates like 37.7749, -122.4194.")
            }
        }
    }

    private fun computeNextAlarmSummary(
        alarms: List<TimeAlarmEntity>,
        nowMillis: Long
    ): NextAlarmSummary? {
        val enabled = alarms.filter { it.isEnabled }
        if (enabled.isEmpty()) return null
        val earliest = enabled.map { alarm ->
            val nextMillis = AlarmScheduleCalculator.nextTriggerMillis(
                hour = alarm.hour,
                minute = alarm.minute,
                repeatDaysMask = alarm.repeatDaysMask,
                nowMillis = nowMillis
            )
            alarm to nextMillis
        }.minByOrNull { it.second } ?: return null

        return NextAlarmSummary(
            label = earliest.first.label.ifBlank { "Upcoming Alarm" },
            countdownText = AlarmScheduleCalculator.formatCountdown(earliest.second, nowMillis)
        )
    }
}
