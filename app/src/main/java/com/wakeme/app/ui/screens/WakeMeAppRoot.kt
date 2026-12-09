package com.wakeme.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakeme.app.data.local.LocationAlarmEntity
import com.wakeme.app.data.local.TimeAlarmEntity
import com.wakeme.app.ui.state.WakeMeTab
import com.wakeme.app.ui.theme.AmberGlow
import com.wakeme.app.ui.theme.EmeraldOnline
import com.wakeme.app.ui.viewmodel.WakeMeViewModel
import com.wakeme.app.util.PermissionHelper

@Composable
fun WakeMeAppRoot(viewModel: WakeMeViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingTimeAlarm by remember { mutableStateOf<TimeAlarmEntity?>(null) }
    var showTimeEditor by remember { mutableStateOf(false) }

    var editingLocationAlarm by remember { mutableStateOf<LocationAlarmEntity?>(null) }
    var showLocationEditor by remember { mutableStateOf(false) }

    var showBackgroundLocationRationale by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val foregroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !state.permissions.postNotificationsGranted
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val requestExactAlarm: () -> Unit = {
        settingsLauncher.launch(PermissionHelper.exactAlarmSettingsIntent(context))
    }

    val requestForegroundLocation: () -> Unit = {
        foregroundLocationLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val requestBackgroundLocation: () -> Unit = {
        if (!state.permissions.hasAnyLocationPermission) {
            requestForegroundLocation()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            showBackgroundLocationRationale = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            when (state.activeTab) {
                WakeMeTab.TIME_ALARMS -> {
                    FloatingActionButton(
                        onClick = {
                            editingTimeAlarm = null
                            showTimeEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Time Alarm")
                    }
                }

                WakeMeTab.LOCATION_ALARMS -> {
                    FloatingActionButton(
                        onClick = {
                            if (!state.permissions.hasAnyLocationPermission) {
                                requestForegroundLocation()
                            }
                            editingLocationAlarm = null
                            showLocationEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Destination Alarm")
                    }
                }

                WakeMeTab.SETTINGS -> Unit
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = state.activeTab == WakeMeTab.TIME_ALARMS,
                    onClick = { viewModel.selectTab(WakeMeTab.TIME_ALARMS) },
                    icon = { Icon(Icons.Outlined.Alarm, contentDescription = "Alarms") },
                    label = { Text("Alarms") }
                )
                NavigationBarItem(
                    selected = state.activeTab == WakeMeTab.LOCATION_ALARMS,
                    onClick = { viewModel.selectTab(WakeMeTab.LOCATION_ALARMS) },
                    icon = { Icon(Icons.Outlined.LocationOn, contentDescription = "GPS Stops") },
                    label = { Text("GPS Stops") }
                )
                NavigationBarItem(
                    selected = state.activeTab == WakeMeTab.SETTINGS,
                    onClick = { viewModel.selectTab(WakeMeTab.SETTINGS) },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HeaderStatusSection(
                nextAlarmText = state.nextAlarmSummary?.let {
                    "${it.label} • ${it.countdownText}"
                } ?: "No upcoming time alarms",
                gpsActive = state.trackingState.isTracking,
                gpsArmedCount = state.trackingState.armedCount
            )

            val missingCritical = when {
                !state.permissions.postNotificationsGranted ->
                    "Notifications disabled — wake alerts may not appear" to requestNotifications

                !state.permissions.exactAlarmGranted && state.timeAlarms.any { it.isEnabled } ->
                    "Exact alarm permission needed for on-time ringing" to requestExactAlarm

                state.activeTab == WakeMeTab.LOCATION_ALARMS && !state.permissions.hasAnyLocationPermission ->
                    "Location permission required to monitor GPS stops" to requestForegroundLocation

                else -> null
            }

            if (missingCritical != null) {
                PermissionWarningBanner(
                    message = missingCritical.first,
                    onFixClick = missingCritical.second
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (state.activeTab) {
                    WakeMeTab.TIME_ALARMS -> TimeAlarmsScreen(
                        alarms = state.timeAlarms,
                        use24HourFormat = state.settings.use24HourFormat,
                        onToggleAlarm = { alarm, enabled ->
                            viewModel.toggleTimeAlarm(alarm, enabled)
                        },
                        onEditAlarm = { alarm ->
                            editingTimeAlarm = alarm
                            showTimeEditor = true
                        },
                        onDeleteAlarm = { alarm ->
                            viewModel.deleteTimeAlarm(alarm)
                        }
                    )

                    WakeMeTab.LOCATION_ALARMS -> LocationAlarmsScreen(
                        alarms = state.locationAlarms,
                        trackingState = state.trackingState,
                        onToggleAlarm = { alarm, enabled ->
                            if (enabled && !state.permissions.hasAnyLocationPermission) {
                                requestForegroundLocation()
                            }
                            viewModel.toggleLocationAlarm(alarm, enabled)
                        },
                        onEditAlarm = { alarm ->
                            editingLocationAlarm = alarm
                            showLocationEditor = true
                        },
                        onDeleteAlarm = { alarm ->
                            viewModel.deleteLocationAlarm(alarm)
                        }
                    )

                    WakeMeTab.SETTINGS -> SettingsScreen(
                        settings = state.settings,
                        permissions = state.permissions,
                        onSetUse24Hour = viewModel::setUse24HourFormat,
                        onSetDefaultSnooze = viewModel::setDefaultSnoozeMinutes,
                        onSetDefaultRadius = viewModel::setDefaultRadiusMeters,
                        onSetGradualFadeSeconds = viewModel::setGradualFadeSeconds,
                        onSetHighPrecisionGps = viewModel::setHighPrecisionGps,
                        onRequestNotifications = requestNotifications,
                        onRequestExactAlarm = requestExactAlarm,
                        onRequestForegroundLocation = requestForegroundLocation,
                        onRequestBackgroundLocation = requestBackgroundLocation,
                        onRequestFullScreenIntent = {
                            settingsLauncher.launch(
                                PermissionHelper.fullScreenIntentSettingsIntent(context)
                            )
                        },
                        onOpenAppSettings = {
                            settingsLauncher.launch(PermissionHelper.appDetailsIntent(context))
                        },
                        onTestAlarm = { challenge -> viewModel.triggerTestAlarm(challenge) }
                    )
                }
            }
        }
    }

    if (showTimeEditor) {
        TimeAlarmEditorSheet(
            initialAlarm = editingTimeAlarm,
            defaultSnoozeMinutes = state.settings.defaultSnoozeMinutes,
            onDismiss = { showTimeEditor = false },
            onSave = { alarm ->
                viewModel.saveTimeAlarm(alarm)
                showTimeEditor = false
            }
        )
    }

    if (showLocationEditor) {
        LocationAlarmEditorSheet(
            initialAlarm = editingLocationAlarm,
            defaultRadiusMeters = state.settings.defaultRadiusMeters,
            onResolveCurrentGps = viewModel::resolveCurrentCoordinates,
            onGeocodeAddress = viewModel::geocodeAddress,
            onDismiss = { showLocationEditor = false },
            onSave = { alarm ->
                viewModel.saveLocationAlarm(alarm)
                showLocationEditor = false
            }
        )
    }

    if (showBackgroundLocationRationale) {
        AlertDialog(
            onDismissRequest = { showBackgroundLocationRationale = false },
            title = { Text("Allow Background Location") },
            text = {
                Text(
                    "To wake you reliably when your screen is locked or WakeMe is minimized during a commute, select \"Allow all the time\" on the next permission screen."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBackgroundLocationRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        }
                    }
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundLocationRationale = false }) {
                    Text("Not now")
                }
            }
        )
    }
}

@Composable
private fun HeaderStatusSection(
    nextAlarmText: String,
    gpsActive: Boolean,
    gpsArmedCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WakeMe",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            if (gpsActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            color = EmeraldOnline.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "GPS Sentinel ($gpsArmedCount)",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldOnline
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = nextAlarmText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PermissionWarningBanner(
    message: String,
    onFixClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = AmberGlow.copy(alpha = 0.14f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = AmberGlow
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(onClick = onFixClick) {
                Text("Fix", color = AmberGlow, fontWeight = FontWeight.Bold)
            }
        }
    }
}
