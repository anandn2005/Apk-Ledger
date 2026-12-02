package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.ui.AppHaptics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.AuthUser
import com.example.sync.SyncStatus
import com.example.sync.SyncUiState
import com.example.ui.theme.AmountTextStyle
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CloudSyncStatusBadge(
    syncState: SyncUiState,
    authUser: AuthUser?,
    onTriggerSync: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val view = LocalView.current

    val ledgerColors = com.example.ui.theme.LocalLedgerColors.current
    val (iconColor, bgColor) = when (syncState.status) {
        SyncStatus.SYNCING -> MaterialTheme.colorScheme.primary to ledgerColors.creditContainer
        SyncStatus.SYNCED -> ledgerColors.creditStrong to ledgerColors.creditContainer
        SyncStatus.OFFLINE -> ledgerColors.warningStrong to ledgerColors.warningContainer
        SyncStatus.NOT_AUTHENTICATED -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
        SyncStatus.ERROR -> ledgerColors.debitStrong to ledgerColors.debitContainer
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = {
                    AppHaptics.light(view)
                    onTriggerSync()
                },
                onLongClick = {
                    showDialog = true
                }
            )
            .testTag("cloud_sync_badge")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = syncState.status,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180))
                        .togetherWith(fadeOut(animationSpec = tween(140)))
                        .using(SizeTransform(clip = false))
                },
                contentAlignment = Alignment.Center,
                label = "syncStatusBadgeTransition"
            ) { targetStatus ->
                when (targetStatus) {
                    SyncStatus.SYNCING -> {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("cloud_sync_spinner"),
                            color = iconColor,
                            strokeWidth = 2.dp
                        )
                    }
                    SyncStatus.SYNCED -> {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Cloud synced",
                            tint = iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SyncStatus.OFFLINE -> {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = "Offline - Local active",
                            tint = iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SyncStatus.NOT_AUTHENTICATED -> {
                        Icon(
                            imageVector = Icons.Outlined.CloudQueue,
                            contentDescription = "Sign in to sync",
                            tint = iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SyncStatus.ERROR -> {
                        Icon(
                            imageVector = Icons.Default.SyncProblem,
                            contentDescription = "Sync warning",
                            tint = iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = com.example.ui.theme.elevatedSurfaceColor(),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (syncState.status == SyncStatus.SYNCED) Icons.Default.CloudDone else Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Cloud Sync", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Account card
                    if (authUser != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (authUser.displayName?.firstOrNull() ?: authUser.email?.firstOrNull() ?: 'G').uppercase(),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    )
                                }
                                Column {
                                    Text(
                                        text = authUser.displayName ?: "Google User",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = authUser.email ?: "Connected",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Column {
                                    Text(
                                        text = "Offline Mode",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Local storage active.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Sync details
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Status:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = when (syncState.status) {
                                    SyncStatus.SYNCING -> "Synchronizing..."
                                    SyncStatus.SYNCED -> "Up to date"
                                    SyncStatus.OFFLINE -> "Offline"
                                    SyncStatus.NOT_AUTHENTICATED -> "Signed out"
                                    SyncStatus.ERROR -> "Sync Warning"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = iconColor
                            )
                        }

                        if (syncState.lastSyncTimestamp > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Last sync:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val df = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                Text(
                                    text = df.format(Date(syncState.lastSyncTimestamp)),
                                    style = AmountTextStyle.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }

                        if (syncState.message != null) {
                            Text(
                                text = syncState.message,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (authUser != null) {
                    Button(
                        onClick = {
                            onTriggerSync()
                            showDialog = false
                        },
                        modifier = Modifier.testTag("dialog_sync_now_button")
                    ) {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Now")
                    }
                } else {
                    Button(
                        onClick = {
                            showDialog = false
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("dialog_go_to_settings_button")
                    ) {
                        Text("Sign In")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
