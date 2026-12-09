package com.wakeme.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wakeme.app.data.local.LocationAlarmEntity
import com.wakeme.app.domain.model.ChallengeType
import com.wakeme.app.domain.model.DistanceCalculator
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationAlarmEditorSheet(
    initialAlarm: LocationAlarmEntity?,
    defaultRadiusMeters: Int,
    onResolveCurrentGps: (onResult: (Pair<Double, Double>?, String?) -> Unit) -> Unit,
    onGeocodeAddress: (String, onResult: (Pair<Double, Double>?, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (LocationAlarmEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initialAlarm?.name ?: "") }
    var address by remember { mutableStateOf(initialAlarm?.address ?: "") }
    var coordinatesText by remember {
        mutableStateOf(
            if (initialAlarm != null) {
                String.format(Locale.US, "%.5f, %.5f", initialAlarm.latitude, initialAlarm.longitude)
            } else {
                ""
            }
        )
    }
    var radiusMeters by remember {
        mutableFloatStateOf((initialAlarm?.radiusMeters ?: defaultRadiusMeters).toFloat())
    }
    var challengeType by remember { mutableStateOf(initialAlarm?.challengeType ?: ChallengeType.NONE) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var gradualVolume by remember { mutableStateOf(initialAlarm?.gradualVolume ?: true) }
    var helperError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (initialAlarm == null) "New Destination Alarm" else "Edit Destination Alarm",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Stop / Destination Name") },
                placeholder = { Text("e.g., Union Station") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address or Landmark (optional)") },
                placeholder = { Text("Search address to fill coordinates") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        helperError = null
                        onResolveCurrentGps { coords, err ->
                            if (coords != null) {
                                coordinatesText = String.format(
                                    Locale.US,
                                    "%.5f, %.5f",
                                    coords.first,
                                    coords.second
                                )
                            } else {
                                helperError = err
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Current GPS")
                }

                OutlinedButton(
                    onClick = {
                        helperError = null
                        onGeocodeAddress(address.ifBlank { name }) { coords, err ->
                            if (coords != null) {
                                coordinatesText = String.format(
                                    Locale.US,
                                    "%.5f, %.5f",
                                    coords.first,
                                    coords.second
                                )
                            } else {
                                helperError = err
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Find Place")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = coordinatesText,
                onValueChange = {
                    coordinatesText = it
                    helperError = null
                },
                label = { Text("Coordinates (lat, lng)") },
                placeholder = { Text("e.g., 37.7749, -122.4194") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (helperError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = helperError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val roundedRadius = ((radiusMeters / 50f).roundToInt() * 50).coerceIn(100, 5000)
            Text(
                text = "Wake-Up Radius: ${DistanceCalculator.formatDistance(roundedRadius.toDouble())}",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = radiusMeters,
                onValueChange = { radiusMeters = it },
                valueRange = 100f..5000f
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Dismiss Challenge", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChallengeType.entries.forEach { type ->
                    FilterChip(
                        selected = challengeType == type,
                        onClick = { challengeType = type },
                        label = { Text(type.displayName) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ToggleRow(
                title = "Vibration",
                subtitle = "Vibrate continuously upon entering destination radius",
                checked = vibrate,
                onCheckedChange = { vibrate = it }
            )
            ToggleRow(
                title = "Gradual volume fade-in",
                subtitle = "Ramp alarm audio smoothly on arrival",
                checked = gradualVolume,
                onCheckedChange = { gradualVolume = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val parsed = DistanceCalculator.parseCoordinates(coordinatesText)
                        if (parsed == null) {
                            helperError = "Enter valid latitude, longitude (e.g., 37.7749, -122.4194)."
                            return@Button
                        }
                        val cleanName = name.trim().ifBlank {
                            address.trim().ifBlank { "Destination Stop" }
                        }
                        val entity = LocationAlarmEntity(
                            id = initialAlarm?.id ?: 0L,
                            name = cleanName,
                            address = address.trim(),
                            latitude = parsed.first,
                            longitude = parsed.second,
                            radiusMeters = roundedRadius,
                            isEnabled = true,
                            vibrate = vibrate,
                            gradualVolume = gradualVolume,
                            challengeType = challengeType,
                            lastDistanceMeters = initialAlarm?.lastDistanceMeters,
                            triggeredAt = null,
                            createdAt = initialAlarm?.createdAt ?: System.currentTimeMillis()
                        )
                        onSave(entity)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Arm Stop")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
