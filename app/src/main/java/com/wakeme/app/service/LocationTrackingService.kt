package com.wakeme.app.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.wakeme.app.WakeMeApplication
import com.wakeme.app.data.repository.LocationTrackingState
import com.wakeme.app.domain.model.DistanceCalculator
import com.wakeme.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LocationTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var locationManager: LocationManager? = null
    private var isListening = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            evaluateLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTrackingAndSelf("GPS Sentinel stopped")
            return START_NOT_STICKY
        }

        val perms = PermissionHelper.snapshot(this)
        if (!perms.hasAnyLocationPermission) {
            app().container.alarmRepository.updateTrackingState {
                it.copy(
                    isTracking = false,
                    statusMessage = "Location permission required for GPS Sentinel"
                )
            }
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = NotificationHelper.buildTrackingNotification(
            context = this,
            title = "WakeMe GPS Sentinel",
            content = "Acquiring GPS fix for destination alarms..."
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID_TRACKING,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID_TRACKING, initialNotification)
        }

        serviceScope.launch {
            val enabled = app().container.alarmRepository.getEnabledLocationAlarms()
            if (enabled.isEmpty()) {
                stopTrackingAndSelf("No active destination alarms")
                return@launch
            }

            app().container.alarmRepository.updateTrackingState {
                it.copy(
                    isTracking = true,
                    armedCount = enabled.size,
                    statusMessage = "Monitoring ${enabled.size} destination alarm(s)"
                )
            }

            startLocationUpdates()
        }

        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val manager = getSystemService(LocationManager::class.java) ?: return
        locationManager = manager

        if (isListening) {
            runCatching { manager.removeUpdates(locationListener) }
            isListening = false
        }

        serviceScope.launch {
            val highPrecision = runCatching {
                app().container.settingsRepository.settings.first().highPrecisionGps
            }.getOrDefault(true)

            val minTimeMs = if (highPrecision) 3_000L else 10_000L
            val minDistanceM = if (highPrecision) 5f else 25f

            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER
            ).filter { provider ->
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            }

            if (providers.isEmpty()) {
                app().container.alarmRepository.updateTrackingState {
                    it.copy(
                        isTracking = true,
                        statusMessage = "Device GPS/Location providers are turned off"
                    )
                }
                return@launch
            }

            providers.forEach { provider ->
                runCatching {
                    manager.requestLocationUpdates(
                        provider,
                        minTimeMs,
                        minDistanceM,
                        locationListener
                    )
                }
                runCatching { manager.getLastKnownLocation(provider) }
                    .getOrNull()
                    ?.let { evaluateLocation(it) }
            }
            isListening = true
        }
    }

    private fun evaluateLocation(location: Location) {
        serviceScope.launch {
            val repo = app().container.alarmRepository
            val armed = repo.getEnabledLocationAlarms()
            if (armed.isEmpty()) {
                stopTrackingAndSelf("All destination alarms inactive")
                return@launch
            }

            var nearestName: String? = null
            var nearestDistance: Double? = null

            for (alarm in armed) {
                val distance = DistanceCalculator.haversineMeters(
                    location.latitude,
                    location.longitude,
                    alarm.latitude,
                    alarm.longitude
                )
                repo.updateLocationDistance(alarm.id, distance)

                if (nearestDistance == null || distance < nearestDistance) {
                    nearestDistance = distance
                    nearestName = alarm.name
                }

                if (distance <= alarm.radiusMeters.toDouble()) {
                    repo.markLocationTriggered(alarm.id)
                    triggerDestinationAlarm(alarm.id, alarm.name, distance, alarm.vibrate, alarm.gradualVolume, alarm.challengeType.name)
                }
            }

            val remaining = repo.getEnabledLocationAlarms()
            if (remaining.isEmpty()) {
                repo.updateTrackingState {
                    LocationTrackingState(
                        isTracking = false,
                        currentLatitude = location.latitude,
                        currentLongitude = location.longitude,
                        accuracyMeters = location.accuracy,
                        armedCount = 0,
                        nearestAlarmName = nearestName,
                        nearestDistanceMeters = nearestDistance,
                        lastUpdatedMillis = System.currentTimeMillis(),
                        statusMessage = "Arrived at destination!"
                    )
                }
                stopSelf()
                return@launch
            }

            val distanceText = nearestDistance?.let { DistanceCalculator.formatDistance(it) } ?: "--"
            val summary = "Nearest: ${nearestName ?: "Destination"} ($distanceText)"
            repo.updateTrackingState {
                LocationTrackingState(
                    isTracking = true,
                    currentLatitude = location.latitude,
                    currentLongitude = location.longitude,
                    accuracyMeters = location.accuracy,
                    armedCount = remaining.size,
                    nearestAlarmName = nearestName,
                    nearestDistanceMeters = nearestDistance,
                    lastUpdatedMillis = System.currentTimeMillis(),
                    statusMessage = summary
                )
            }

            val updatedNotification = NotificationHelper.buildTrackingNotification(
                context = this@LocationTrackingService,
                title = "GPS Sentinel • ${remaining.size} armed",
                content = summary
            )
            val notificationManager = getSystemService(android.app.NotificationManager::class.java)
            notificationManager?.notify(NotificationHelper.NOTIFICATION_ID_TRACKING, updatedNotification)
        }
    }

    private fun triggerDestinationAlarm(
        alarmId: Long,
        name: String,
        distanceMeters: Double,
        vibrate: Boolean,
        gradualVolume: Boolean,
        challengeName: String
    ) {
        val formatted = DistanceCalculator.formatDistance(distanceMeters)
        val ringIntent = Intent(this, AlarmRingingService::class.java).apply {
            putExtra(AlarmRingingService.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmRingingService.EXTRA_TITLE, "Arriving: $name")
            putExtra(AlarmRingingService.EXTRA_SUBTITLE, "Within $formatted of your destination")
            putExtra(AlarmRingingService.EXTRA_IS_LOCATION, true)
            putExtra(AlarmRingingService.EXTRA_SNOOZE_MINUTES, 5)
            putExtra(AlarmRingingService.EXTRA_CHALLENGE, challengeName)
            putExtra(AlarmRingingService.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmRingingService.EXTRA_GRADUAL_VOLUME, gradualVolume)
        }
        ContextCompat.startForegroundService(this, ringIntent)
    }

    private fun stopTrackingAndSelf(message: String) {
        if (isListening) {
            runCatching { locationManager?.removeUpdates(locationListener) }
            isListening = false
        }
        app().container.alarmRepository.updateTrackingState {
            it.copy(
                isTracking = false,
                armedCount = 0,
                statusMessage = message
            )
        }
        stopSelf()
    }

    private fun app(): WakeMeApplication = application as WakeMeApplication

    override fun onDestroy() {
        if (isListening) {
            runCatching { locationManager?.removeUpdates(locationListener) }
            isListening = false
        }
        app().container.alarmRepository.updateTrackingState {
            it.copy(isTracking = false)
        }
        serviceScope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC = "com.wakeme.app.action.SYNC_LOCATION_TRACKING"
        const val ACTION_STOP = "com.wakeme.app.action.STOP_LOCATION_TRACKING"

        fun sync(context: Context, hasEnabledLocationAlarms: Boolean) {
            val perms = PermissionHelper.snapshot(context)
            if (hasEnabledLocationAlarms && perms.hasAnyLocationPermission) {
                val intent = Intent(context, LocationTrackingService::class.java).apply {
                    action = ACTION_SYNC
                }
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.stopService(Intent(context, LocationTrackingService::class.java))
            }
        }
    }
}
