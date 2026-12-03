package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.LimitItUiState
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.util.Locale

@Composable
fun ScheduleScreen(
    uiState: LimitItUiState,
    onSaveSchedule: (ScheduleEntity) -> Unit,
    onToggleSchedule: (ScheduleEntity, Boolean) -> Unit,
    onDeleteSchedule: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Blocking Schedules",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text =
                                "Selected apps are fully blocked during these recurring time windows.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (uiState.schedules.isEmpty()) {
                    item {
                        EmptyScheduleCard(
                            onAddStudyTemplate = {
                                onSaveSchedule(
                                    ScheduleEntity(
                                        name = "Study Hours",
                                        startHour = 18,
                                        startMinute = 0,
                                        endHour = 21,
                                        endMinute = 0,
                                        daysMask = ScheduleEntity.WEEKDAYS_MASK,
                                        isEnabled = true,
                                    )
                                )
                            },
                            onAddSleepTemplate = {
                                onSaveSchedule(
                                    ScheduleEntity(
                                        name = "Sleep Wind-Down",
                                        startHour = 22,
                                        startMinute = 0,
                                        endHour = 7,
                                        endMinute = 0,
                                        daysMask = ScheduleEntity.ALL_DAYS_MASK,
                                        isEnabled = true,
                                    )
                                )
                            },
                        )
                    }
                } else {
                    items(items = uiState.schedules, key = { it.id }) { schedule ->
                        ScheduleCard(
                            schedule = schedule,
                            onEdit = {
                                editingSchedule = schedule
                                showEditor = true
                            },
                            onToggle = { enabled -> onToggleSchedule(schedule, enabled) },
                            onDelete = { onDeleteSchedule(schedule.id) },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(84.dp)) }
            }

            FloatingActionButton(
                onClick = {
                    editingSchedule = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier =
                    Modifier.align(Alignment.BottomEnd)
                        .padding(20.dp)
                        .testTag("add_schedule_fab"),
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add schedule")
            }
        }
    }

    if (showEditor) {
        ScheduleEditorDialog(
            initial = editingSchedule,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                onSaveSchedule(saved)
                showEditor = false
            },
        )
    }
}

@Composable
private fun EmptyScheduleCard(
    onAddStudyTemplate: () -> Unit,
    onAddSleepTemplate: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = "No schedules yet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Tap + to build a custom window, or add a quick preset below:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onAddStudyTemplate,
                modifier = Modifier.fillMaxWidth().testTag("preset_study_schedule"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Add Study Hours (18:00 – 21:00, Mon–Fri)")
            }
            OutlinedButton(
                onClick = onAddSleepTemplate,
                modifier = Modifier.fillMaxWidth().testTag("preset_sleep_schedule"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Add Sleep Wind-Down (22:00 – 07:00, Daily)")
            }
        }
    }
}

@Composable
private fun ScheduleCard(
    schedule: ScheduleEntity,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val now = LocalDateTime.now()
    val isActiveNow = schedule.isActiveAt(now.dayOfWeek, now.toLocalTime())
    val timeWindow =
        String.format(
            Locale.US,
            "%02d:%02d – %02d:%02d",
            schedule.startHour,
            schedule.startMinute,
            schedule.endHour,
            schedule.endMinute,
        )

    Card(
        modifier =
            Modifier.fillMaxWidth()
                .clickable { onEdit() }
                .testTag("schedule_card_${schedule.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (isActiveNow) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = schedule.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isActiveNow) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeWindow,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        color =
                            if (schedule.isEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_schedule_${schedule.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete schedule",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = schedule.isEnabled,
                        onCheckedChange = onToggle,
                        colors =
                            SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        modifier = Modifier.testTag("toggle_schedule_${schedule.id}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val labels = listOf("M", "T", "W", "T", "F", "S", "S")
                DayOfWeek.entries.forEachIndexed { idx, day ->
                    val included = schedule.containsDay(day)
                    Box(
                        modifier =
                            Modifier.size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (included && schedule.isEnabled)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = labels[idx],
                            style = MaterialTheme.typography.labelMedium,
                            color =
                                if (included && schedule.isEnabled)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (included) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleEditorDialog(
    initial: ScheduleEntity?,
    onDismiss: () -> Unit,
    onSave: (ScheduleEntity) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "Focus Block") }
    var startHour by remember { mutableIntStateOf(initial?.startHour ?: 18) }
    var startMinute by remember { mutableIntStateOf(initial?.startMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(initial?.endHour ?: 21) }
    var endMinute by remember { mutableIntStateOf(initial?.endMinute ?: 0) }
    var selectedDays by remember {
        mutableStateOf(
            DayOfWeek.entries.filter { initial?.containsDay(it) ?: true }.toSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = if (initial == null) "New Schedule" else "Edit Schedule",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Schedule Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_name_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TimeStepperBox(
                        label = "Start",
                        hour = startHour,
                        minute = startMinute,
                        onAdjustMinutes = { delta ->
                            val total = (startHour * 60 + startMinute + delta + 1440) % 1440
                            startHour = total / 60
                            startMinute = total % 60
                        },
                        modifier = Modifier.weight(1f),
                    )
                    TimeStepperBox(
                        label = "End",
                        hour = endHour,
                        minute = endMinute,
                        onAdjustMinutes = { delta ->
                            val total = (endHour * 60 + endMinute + delta + 1440) % 1440
                            endHour = total / 60
                            endMinute = total % 60
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = "Repeat on days",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
                    DayOfWeek.entries.forEachIndexed { idx, day ->
                        val active = day in selectedDays
                        Box(
                            modifier =
                                Modifier.size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        selectedDays =
                                            if (active && selectedDays.size > 1) selectedDays - day
                                            else selectedDays + day
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = labels[idx],
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color =
                                    if (active) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim().ifEmpty { "Focus Block" }
                    onSave(
                        ScheduleEntity(
                            id = initial?.id ?: 0,
                            name = trimmed,
                            startHour = startHour,
                            startMinute = startMinute,
                            endHour = endHour,
                            endMinute = endMinute,
                            daysMask = ScheduleEntity.maskForDays(selectedDays),
                            isEnabled = initial?.isEnabled ?: true,
                        )
                    )
                },
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                modifier = Modifier.testTag("save_schedule_button"),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TimeStepperBox(
    label: String,
    hour: Int,
    minute: Int,
    onAdjustMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = { onAdjustMinutes(15) }) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Increase $label time",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", hour, minute),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(onClick = { onAdjustMinutes(-15) }) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Decrease $label time",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
