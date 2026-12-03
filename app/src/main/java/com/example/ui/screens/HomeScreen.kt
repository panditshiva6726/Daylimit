package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.formatMinutesReadable
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.LimitItUiState
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: LimitItUiState,
    onSelectFocusPreset: (Int) -> Unit,
    onStartFocusMode: () -> Unit,
    onToggleBlocking: (Boolean) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onChangePinClick: () -> Unit,
    onOpenPermissionsClick: () -> Unit,
    onNavigateToApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HomeHeader(
                    isBlockingActive = uiState.preferences.blockingEnabled || uiState.isFocusActive,
                    isScheduleActive = uiState.isAnyScheduleActiveNow,
                    isFocusActive = uiState.isFocusActive,
                )
            }

            // Permissions Warning Card if any required permission is missing
            if (!uiState.permissionStatus.allCoreGranted) {
                item {
                    PermissionWarningBanner(
                        grantedCount =
                            listOf(
                                    uiState.permissionStatus.usageAccess,
                                    uiState.permissionStatus.accessibility,
                                    uiState.permissionStatus.overlay,
                                    uiState.permissionStatus.notifications,
                                )
                                .count { it },
                        onSetupClick = onOpenPermissionsClick,
                    )
                }
            }

            // Focus Mode Hero Card
            item {
                FocusModeHeroCard(
                    uiState = uiState,
                    onSelectPreset = onSelectFocusPreset,
                    onStartFocus = onStartFocusMode,
                    onNavigateToApps = onNavigateToApps,
                )
            }

            // Today's Quick Stats Trio
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickMetricCard(
                        title = "Used Today",
                        value = formatMinutesReadable(uiState.totalTrackedMinutesToday),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    QuickMetricCard(
                        title = "Blocks Today",
                        value = uiState.todayTotalBlocks.toString(),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    QuickMetricCard(
                        title = "Limited Apps",
                        value = uiState.limitedAppsCount.toString(),
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Protection & Strict Mode Card
            item {
                ProtectionControlsCard(
                    uiState = uiState,
                    onToggleBlocking = onToggleBlocking,
                    onToggleStrictMode = onToggleStrictMode,
                    onChangePinClick = onChangePinClick,
                    onOpenPermissionsClick = onOpenPermissionsClick,
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HomeHeader(
    isBlockingActive: Boolean,
    isScheduleActive: Boolean,
    isFocusActive: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = "LimitIt",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text =
                    when {
                        isFocusActive -> "Deep Focus Session Running"
                        isScheduleActive -> "Scheduled Block Active Now"
                        isBlockingActive -> "Distraction Guard Enabled"
                        else -> "Protection Paused"
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = RoundedCornerShape(50.dp),
            color =
                if (isBlockingActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.tertiaryContainer,
            border =
                BorderStroke(
                    1.dp,
                    if (isBlockingActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.tertiary,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier =
                        Modifier.size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isBlockingActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.tertiary
                            )
                )
                Text(
                    text = if (isBlockingActive) "ACTIVE" else "PAUSED",
                    style = MaterialTheme.typography.labelMedium,
                    color =
                        if (isBlockingActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PermissionWarningBanner(
    grantedCount: Int,
    onSetupClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onSetupClick() }.testTag("permissions_banner"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Permissions needed",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Finish Permission Setup ($grantedCount/4)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Grant Usage, Accessibility & Overlay so LimitIt can block apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onSetupClick, modifier = Modifier.testTag("setup_permissions_button")) {
                Text(
                    text = "Setup",
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun FocusModeHeroCard(
    uiState: LimitItUiState,
    onSelectPreset: (Int) -> Unit,
    onStartFocus: () -> Unit,
    onNavigateToApps: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (uiState.isFocusActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
            ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_focus_hero_1796263754115),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(150.dp),
                contentScale = ContentScale.Crop,
                alpha = 0.35f,
            )
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(150.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surfaceContainer,
                                )
                            )
                        )
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "FOCUS MODE",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (uiState.isFocusActive) {
                    val mins = uiState.focusRemainingSeconds / 60L
                    val secs = uiState.focusRemainingSeconds % 60L
                    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
                    val progress =
                        (uiState.focusRemainingSeconds.toFloat() /
                                uiState.focusTotalSeconds.toFloat())
                            .coerceIn(0f, 1f)

                    Text(
                        text = formatted,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("focus_countdown_text"),
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier =
                            Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text =
                                    "All ${uiState.limitedAppsCount} selected apps are locked. No unblocking until the timer ends.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Lock out distractions instantly",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text =
                            if (uiState.limitedAppsCount > 0) {
                                "Blocks all ${uiState.limitedAppsCount} selected apps with no unblocking until the countdown reaches zero."
                            } else {
                                "Select apps in the Apps tab first, then lock them down with one tap."
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf(25, 45, 60).forEach { mins ->
                            val selected = uiState.selectedFocusPresetMinutes == mins
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(mins) },
                                label = {
                                    Text(
                                        text = "${mins}m",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                leadingIcon =
                                    if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Timer,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else null,
                                colors =
                                    FilterChipDefaults.filterChipColors(
                                        selectedContainerColor =
                                            MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        selectedLeadingIconColor =
                                            MaterialTheme.colorScheme.primary,
                                    ),
                                modifier = Modifier.testTag("focus_preset_${mins}m"),
                            )
                        }
                    }

                    if (uiState.limitedAppsCount > 0) {
                        Button(
                            onClick = onStartFocus,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("start_focus_button"),
                            shape = RoundedCornerShape(20.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                        ) {
                            Text(
                                text =
                                    "Block all selected apps for ${uiState.selectedFocusPresetMinutes} min",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Button(
                            onClick = onNavigateToApps,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("choose_apps_cta_button"),
                            shape = RoundedCornerShape(20.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                        ) {
                            Text(
                                text = "Choose Distracting Apps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMetricCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProtectionControlsCard(
    uiState: LimitItUiState,
    onToggleBlocking: (Boolean) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onChangePinClick: () -> Unit,
    onOpenPermissionsClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Guard & Strict Mode",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Master Protection Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "App Limit Protection",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text =
                                if (uiState.preferences.blockingEnabled)
                                    "Enforcing daily limits & schedules"
                                else "Daily limits & schedules paused",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = uiState.preferences.blockingEnabled,
                    onCheckedChange = onToggleBlocking,
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    modifier = Modifier.testTag("master_blocking_switch"),
                )
            }

            // Strict Mode Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column {
                        Text(text = "Strict Mode PIN", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text =
                                if (uiState.preferences.strictModeEnabled)
                                    "PIN required to relax limits or pause"
                                else "Protect your limits with a PIN",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = uiState.preferences.strictModeEnabled,
                    onCheckedChange = onToggleStrictMode,
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    modifier = Modifier.testTag("strict_mode_switch"),
                )
            }

            AnimatedVisibility(visible = uiState.preferences.strictModeEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onChangePinClick,
                        modifier = Modifier.testTag("change_pin_button"),
                    ) {
                        Text(
                            text = "Change Strict PIN",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Permission Check shortcut
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onOpenPermissionsClick() }
                        .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector =
                            if (uiState.permissionStatus.allCoreGranted)
                                Icons.Rounded.CheckCircle
                            else Icons.Rounded.Tune,
                        contentDescription = null,
                        tint =
                            if (uiState.permissionStatus.allCoreGranted)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.tertiary,
                    )
                    Column {
                        Text(
                            text = "Permissions & Background Guard",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text =
                                if (uiState.permissionStatus.allCoreGranted)
                                    "All 4 system permissions granted"
                                else "Tap to review required permissions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "Open permissions guide",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
