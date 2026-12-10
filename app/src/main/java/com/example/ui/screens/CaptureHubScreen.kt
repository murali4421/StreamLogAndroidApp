package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OttPlatform
import com.example.data.parser.DetectedOttApp
import com.example.service.CaptureEngineStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaptureSetupScreen(
    engineStatus: CaptureEngineStatus,
    installedApps: List<DetectedOttApp>,
    totalEntriesCount: Int,
    onOpenNotificationSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onLaunchOttApp: (OttPlatform) -> Unit,
    onRefreshStatus: () -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshStatus,
                    modifier = Modifier.testTag("refresh_capture_status_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh service status"
                    )
                }
            }
        }

        // Service 1: Notification & MediaSession Listener
        item {
            ServiceSetupCard(
                icon = Icons.Default.NotificationsActive,
                title = "1. Notification & MediaSession Listener",
                description = "Automatically captures video titles, episode metadata, duration, and playback progress from Android MediaSessions and OTT playback notifications whenever you watch.",
                isPermissionEnabled = engineStatus.isNotificationPermissionEnabled,
                isServiceBound = engineStatus.isNotificationServiceConnected,
                actionLabel = if (engineStatus.isNotificationPermissionEnabled) {
                    "Manage Notification Access"
                } else {
                    "Enable Notification Access"
                },
                testTag = "enable_notification_listener_button",
                onActionClick = onOpenNotificationSettings
            )
        }

        // Service 2: Accessibility Screen Reader
        item {
            ServiceSetupCard(
                icon = Icons.Default.Visibility,
                title = "2. Accessibility OTT Player Reader",
                description = "Reads active video player titles, episode labels, and seekbar timestamps inside supported OTT apps even when media notifications are hidden. Strictly on-device; only monitors OTT packages.",
                isPermissionEnabled = engineStatus.isAccessibilityPermissionEnabled,
                isServiceBound = engineStatus.isAccessibilityServiceConnected,
                actionLabel = if (engineStatus.isAccessibilityPermissionEnabled) {
                    "Manage Accessibility Service"
                } else {
                    "Enable Accessibility Service"
                },
                testTag = "enable_accessibility_service_button",
                onActionClick = onOpenAccessibilitySettings
            )
        }

        // Live Diagnostics Card
        item {
            DiagnosticsCard(
                engineStatus = engineStatus,
                totalEntriesCount = totalEntriesCount,
                onClearAllHistory = onClearAllHistory
            )
        }

        // Detected Installed OTT Apps
        item {
            Column {
                Text(
                    text = "Monitored OTT Apps",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Play any video in these apps to capture watch history automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(installedApps, key = { it.platform.name }) { app ->
            MonitoredOttAppRow(
                app = app,
                onLaunch = { onLaunchOttApp(app.platform) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ServiceSetupCard(
    icon: ImageVector,
    title: String,
    description: String,
    isPermissionEnabled: Boolean,
    isServiceBound: Boolean,
    actionLabel: String,
    testTag: String,
    onActionClick: () -> Unit
) {
    val active = isPermissionEnabled || isServiceBound
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Surface(
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (active) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isServiceBound -> "CONNECTED"
                                isPermissionEnabled -> "ENABLED"
                                else -> "OFF"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onActionClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(
    engineStatus: CaptureEngineStatus,
    totalEntriesCount: Int,
    onClearAllHistory: () -> Unit
) {
    val lastTime = remember(engineStatus.lastCapturedAtMillis) {
        engineStatus.lastCapturedAtMillis?.let {
            SimpleDateFormat("MMM d · HH:mm:ss", Locale.getDefault()).format(Date(it))
        } ?: "None in current session"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Live Engine Status",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Last Captured: ${engineStatus.lastCapturedTitle ?: "Waiting for playback"}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Last Event Time: $lastTime · Stored Records: $totalEntriesCount",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (totalEntriesCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onClearAllHistory,
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Local Watch Log")
                }
            }
        }
    }
}

@Composable
private fun MonitoredOttAppRow(
    app: DetectedOttApp,
    onLaunch: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(app.platform.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.platform.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = app.platform.accentColor
                    )
                }
                Column {
                    Text(
                        text = app.platform.displayName,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (app.isInstalled) "Installed · Auto-monitored" else "Not installed on device",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (app.isInstalled) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            if (app.isInstalled) {
                IconButton(onClick = onLaunch) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Launch ${app.platform.displayName}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
