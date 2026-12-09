package com.wakeme.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wakeme.app.data.local.TimeAlarmEntity
import com.wakeme.app.domain.model.ChallengeType
import com.wakeme.app.domain.model.DayOfWeekMask
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeAlarmEditorSheet(
    initialAlarm: TimeAlarmEntity?,
    defaultSnoozeMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (TimeAlarmEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hour by remember { mutableIntStateOf(initialAlarm?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initialAlarm?.minute ?: 0) }
    var label by remember { mutableStateOf(initialAlarm?.label ?: "") }
    var repeatMask by remember { mutableIntStateOf(initialAlarm?.repeatDaysMask ?: DayOfWeekMask.WEEKDAYS) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: defaultSnoozeMinutes) }
    var challengeType by remember { mutableStateOf(initialAlarm?.challengeType ?: ChallengeType.NONE) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var gradualVolume by remember { mutableStateOf(initialAlarm?.gradualVolume ?: true) }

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
                text = if (initialAlarm == null) "New Time Alarm" else "Edit Time Alarm",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Hour & Minute Stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(vertical = 12.dp, horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberStepper(
                    value = hour,
                    display = String.format(Locale.US, "%02d", hour),
                    onIncrement = { hour = (hour + 1) % 24 },
                    onDecrement = { hour = (hour + 23) % 24 }
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                NumberStepper(
                    value = minute,
                    display = String.format(Locale.US, "%02d", minute),
                    onIncrement = { minute = (minute + 1) % 60 },
                    onDecrement = { minute = (minute + 59) % 60 }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick time presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(6 to 30, 7 to 0, 7 to 30, 8 to 0).forEach { (h, m) ->
                    FilterChip(
                        selected = hour == h && minute == m,
                        onClick = {
                            hour = h
                            minute = m
                        },
                        label = { Text(String.format(Locale.US, "%02d:%02d", h, m)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label (e.g., Morning Commute)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Repeat Schedule", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DayOfWeekMask.orderedDays.forEach { (day, short) ->
                    val selected = DayOfWeekMask.isSelected(repeatMask, day)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { repeatMask = DayOfWeekMask.toggle(repeatMask, day) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = short,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = repeatMask == 0,
                    onClick = { repeatMask = 0 },
                    label = { Text("Once") }
                )
                FilterChip(
                    selected = repeatMask == DayOfWeekMask.WEEKDAYS,
                    onClick = { repeatMask = DayOfWeekMask.WEEKDAYS },
                    label = { Text("Weekdays") }
                )
                FilterChip(
                    selected = repeatMask == DayOfWeekMask.EVERY_DAY,
                    onClick = { repeatMask = DayOfWeekMask.EVERY_DAY },
                    label = { Text("Every day") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Snooze Duration", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15).forEach { mins ->
                    FilterChip(
                        selected = snoozeMinutes == mins,
                        onClick = { snoozeMinutes = mins },
                        label = { Text("${mins} min") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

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

            Spacer(modifier = Modifier.height(16.dp))

            ToggleRow(
                title = "Vibration",
                subtitle = "Pulse device vibration pattern while ringing",
                checked = vibrate,
                onCheckedChange = { vibrate = it }
            )
            ToggleRow(
                title = "Gradual volume fade-in",
                subtitle = "Ramp alarm volume smoothly to full strength",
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
                        val entity = TimeAlarmEntity(
                            id = initialAlarm?.id ?: 0L,
                            hour = hour,
                            minute = minute,
                            label = label.trim(),
                            repeatDaysMask = repeatMask,
                            isEnabled = true,
                            snoozeMinutes = snoozeMinutes,
                            vibrate = vibrate,
                            gradualVolume = gradualVolume,
                            challengeType = challengeType,
                            createdAt = initialAlarm?.createdAt ?: System.currentTimeMillis()
                        )
                        onSave(entity)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Alarm")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NumberStepper(
    value: Int,
    display: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onIncrement) {
            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Increase $value")
        }
        Text(
            text = display,
            style = MaterialTheme.typography.displayLarge
        )
        IconButton(onClick = onDecrement) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Decrease $value")
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
