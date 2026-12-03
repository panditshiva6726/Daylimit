package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.util.PermissionHelper
import com.example.util.PermissionStatus

/**
 * Step-by-step Permission Onboarding guide to grant Usage Access, Accessibility Service,
 * Display over other apps, and Notifications, opening each system Settings screen directly.
 */
@Composable
fun OnboardingScreen(
    permissionStatus: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Automatically re-check special permissions when user returns from System Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = { onRefreshPermissions() },
        )

    val grantedCount =
        listOf(
                permissionStatus.usageAccess,
                permissionStatus.accessibility,
                permissionStatus.overlay,
                permissionStatus.notifications,
            )
            .count { it }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_focus_hero_1796263754115),
                    contentDescription = "LimitIt focus shield banner",
                    modifier =
                        Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(22.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Setup LimitIt Guard",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text =
                            "Grant these 4 Android permissions so LimitIt can track daily time limits and block distracting apps instantaneously.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { grantedCount / 4f },
                        modifier =
                            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Text(
                        text = "$grantedCount of 4 permissions enabled",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item {
                PermissionStepCard(
                    stepNumber = 1,
                    title = "Usage Access",
                    description =
                        "Allows LimitIt to read how many minutes you spent today in each app via UsageStatsManager.",
                    icon = Icons.Rounded.QueryStats,
                    isGranted = permissionStatus.usageAccess,
                    buttonLabel = "Open Usage Settings",
                    testTag = "perm_usage_button",
                    onAction = {
                        runCatching { context.startActivity(PermissionHelper.usageAccessIntent()) }
                    },
                )
            }

            item {
                PermissionStepCard(
                    stepNumber = 2,
                    title = "Accessibility Service",
                    description =
                        "Detects when a blocked app opens in the foreground. Enable \"LimitIt\" under Downloaded/Installed Services.",
                    icon = Icons.Rounded.AccessibilityNew,
                    isGranted = permissionStatus.accessibility,
                    buttonLabel = "Open Accessibility",
                    testTag = "perm_accessibility_button",
                    onAction = {
                        runCatching {
                            context.startActivity(PermissionHelper.accessibilitySettingsIntent())
                        }
                    },
                )
            }

            item {
                PermissionStepCard(
                    stepNumber = 3,
                    title = "Display Over Other Apps",
                    description =
                        "Shows the full-screen \"Time's up! Go study\" block screen immediately over distracting apps.",
                    icon = Icons.Rounded.Layers,
                    isGranted = permissionStatus.overlay,
                    buttonLabel = "Open Overlay Settings",
                    testTag = "perm_overlay_button",
                    onAction = {
                        runCatching {
                            context.startActivity(PermissionHelper.overlaySettingsIntent(context))
                        }
                    },
                )
            }

            item {
                PermissionStepCard(
                    stepNumber = 4,
                    title = "Notifications",
                    description =
                        "Keeps the persistent Guard & Focus Mode countdown alive in the background.",
                    icon = Icons.Rounded.Notifications,
                    isGranted = permissionStatus.notifications,
                    buttonLabel = "Enable Notifications",
                    testTag = "perm_notifications_button",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            runCatching {
                                context.startActivity(
                                    PermissionHelper.notificationSettingsIntent(context)
                                )
                            }
                        }
                    },
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onContinue,
                    modifier =
                        Modifier.fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_continue_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                ) {
                    Text(
                        text =
                            if (permissionStatus.allCoreGranted) "Start Using LimitIt"
                            else "Continue to Dashboard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (!permissionStatus.allCoreGranted) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(onClick = onContinue) {
                            Text(
                                text = "I'll finish permissions later",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    buttonLabel: String,
    testTag: String,
    onAction: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (isGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.outline,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color =
                        if (isGranted) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
                            contentDescription = title,
                            tint =
                                if (isGranted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$stepNumber. $title",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isGranted) "Granted" else "Action needed",
                        style = MaterialTheme.typography.labelSmall,
                        color =
                            if (isGranted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!isGranted) {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth().testTag(testTag),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Text(
                        text = buttonLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
