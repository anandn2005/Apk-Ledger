package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.sync.SyncStatus
import com.example.sync.SyncUiState
import com.example.ui.AppHaptics
import com.example.ui.theme.CardElevations
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.restingCardBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Calm iOS-style pull-to-refresh container backed by Material 3 [PullToRefreshBox].
 *
 * - Renders a small thin circular spinner matching [CloudSyncStatusBadge] (16 dp, 2 dp stroke)
 *   that fades and scales in cleanly as the user pulls.
 * - Fires [AppHaptics.medium] once when the pull threshold is crossed.
 * - Triggers the exact same sync callback as [CloudSyncStatusBadge].
 * - Ignores new refresh triggers while a sync is already running ([SyncStatus.SYNCING]).
 * - When offline or signed out, snaps back immediately and reports the existing status message.
 * - Offsets the indicator by [indicatorTopPadding] so it sits neatly below collapsing headers
 *   without conflicting with the header, fast scroller, or horizontal swipe rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IOSPullToRefreshBox(
    syncState: SyncUiState,
    isSignedIn: Boolean,
    onTriggerSync: () -> Unit,
    onShowStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val isDark = isAppInDarkTheme()
    val pullState = rememberPullToRefreshState()

    var pendingRefresh by remember { mutableStateOf(false) }
    val isSyncing = syncState.status == SyncStatus.SYNCING
    val isRefreshing = pendingRefresh || isSyncing

    // Clear local latch once sync finishes (or if sync returned immediately without changing state)
    LaunchedEffect(pendingRefresh, syncState.status) {
        if (pendingRefresh && !isSyncing) {
            delay(450L)
            if (syncState.status != SyncStatus.SYNCING) {
                pendingRefresh = false
            }
        }
    }

    // Fire medium haptic once whenever the pull distance crosses the refresh threshold
    LaunchedEffect(pullState, isRefreshing) {
        snapshotFlow { pullState.distanceFraction >= 1f }
            .distinctUntilChanged()
            .collect { crossed ->
                if (crossed && !isRefreshing) {
                    AppHaptics.medium(view)
                }
            }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            if (isSyncing) {
                // Already syncing: do not start a duplicate sync
                return@PullToRefreshBox
            }
            if (!isSignedIn || syncState.status == SyncStatus.NOT_AUTHENTICATED) {
                pendingRefresh = false
                onShowStatusMessage("Please sign in to sync")
                return@PullToRefreshBox
            }
            if (!syncState.isOnline || syncState.status == SyncStatus.OFFLINE) {
                pendingRefresh = false
                val msg = syncState.message?.takeIf { it.isNotBlank() }
                    ?: "Offline — unable to sync right now"
                onShowStatusMessage(msg)
                return@PullToRefreshBox
            }
            pendingRefresh = true
            onTriggerSync()
        },
        state = pullState,
        modifier = modifier,
        indicator = {
            val fraction = pullState.distanceFraction.coerceIn(0f, 1.25f)
            val isVisible = isRefreshing || fraction > 0.04f
            if (isVisible) {
                val visualProgress = if (isRefreshing) 1f else fraction.coerceIn(0f, 1f)
                val travelPx = (visualProgress * 22f)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = indicatorTopPadding + 8.dp)
                        .graphicsLayer {
                            alpha = visualProgress
                            val scale = 0.65f + (0.35f * visualProgress)
                            scaleX = scale
                            scaleY = scale
                            translationY = travelPx
                        }
                        .semantics {
                            contentDescription = if (isRefreshing) "Syncing" else "Pull to refresh"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = restingCardBorder(isDark),
                        shadowElevation = CardElevations.Hover,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                CircularProgressIndicator(
                                    progress = { (visualProgress * 0.85f).coerceIn(0.05f, 0.85f) },
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }
                }
            }
        },
        content = content
    )
}
