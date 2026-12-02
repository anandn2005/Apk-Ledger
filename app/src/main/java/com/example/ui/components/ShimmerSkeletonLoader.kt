package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppShapes
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InsetGroup
import com.example.ui.theme.Spacing
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.restingCardBorder
import kotlinx.coroutines.delay

/**
 * Anti-flicker skeleton visibility state:
 * - Waits [delayMs] (~150 ms) before revealing a skeleton so fast local loads never flash.
 * - Once shown, keeps the skeleton visible for at least [minVisibleMs] (~300 ms) so
 *   content transitions feel calm and intentional.
 */
@Composable
fun rememberDelayedSkeletonVisible(
    isLoading: Boolean,
    delayMs: Long = 150L,
    minVisibleMs: Long = 300L
): Boolean {
    var visible by remember { mutableStateOf(false) }
    var shownAtMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            if (!visible) {
                delay(delayMs)
                visible = true
                shownAtMs = SystemClock.elapsedRealtime()
            }
        } else {
            if (visible) {
                val elapsed = SystemClock.elapsedRealtime() - shownAtMs
                val remaining = minVisibleMs - elapsed
                if (remaining > 0L) {
                    delay(remaining)
                }
                visible = false
            }
        }
    }

    return visible
}

/**
 * Single shared theme-aware shimmer brush for an entire screen's skeleton placeholders.
 * Call once at the top of a skeleton container and share the returned [Brush] across all rows.
 * Automatically uses a static subtle tint when [LocalReducedMotion] is enabled.
 */
@Composable
fun rememberShimmerBrush(
    targetValue: Float = 1100f,
    durationMillis: Int = 1350
): Brush {
    val reducedMotion = LocalReducedMotion.current
    val isDark = isAppInDarkTheme()
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val subtleAlpha = if (isDark) 0.34f else 0.48f
    val highlightAlpha = if (isDark) 0.62f else 0.85f

    if (reducedMotion) {
        return remember(baseColor, subtleAlpha) {
            SolidColor(baseColor.copy(alpha = subtleAlpha))
        }
    }

    val shimmerColors = remember(baseColor, subtleAlpha, highlightAlpha) {
        listOf(
            baseColor.copy(alpha = subtleAlpha),
            baseColor.copy(alpha = highlightAlpha),
            baseColor.copy(alpha = subtleAlpha)
        )
    }

    val transition = rememberInfiniteTransition(label = "shimmerTransition")
    val translateAnimation by transition.animateFloat(
        initialValue = 0f,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(x = translateAnimation - 320f, y = 0f),
        end = Offset(x = translateAnimation, y = translateAnimation * 0.35f)
    )
}

/**
 * Skeleton Loader matching CustomerCardItem rows (74 dp height, AppShapes.Large, Spacing rhythm).
 */
@Composable
fun CustomerListSkeleton(
    count: Int = 6,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val isDark = isAppInDarkTheme()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        repeat(count) { index ->
            Surface(
                shape = AppShapes.Large,
                color = MaterialTheme.colorScheme.surface,
                border = restingCardBorder(isDark),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )

                    Spacer(modifier = Modifier.width(Spacing.md))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (index % 2 == 0) 0.62f else 0.50f)
                                .height(15.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.38f)
                                .height(12.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }

                    Spacer(modifier = Modifier.width(Spacing.md))

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(16.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(10.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Skeleton Loader matching Date-wise transaction rows (74 dp height, AppShapes.Large).
 */
@Composable
fun DateWiseListSkeleton(
    count: Int = 5,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val isDark = isAppInDarkTheme()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        repeat(count) { index ->
            Surface(
                shape = AppShapes.Large,
                color = MaterialTheme.colorScheme.surface,
                border = restingCardBorder(isDark),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )

                    Spacer(modifier = Modifier.width(Spacing.md))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (index % 2 == 0) 0.56f else 0.44f)
                                .height(14.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.32f)
                                .height(11.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }

                    Spacer(modifier = Modifier.width(Spacing.md))

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(60.dp)
                                .height(15.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(10.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Skeleton Loader matching Rate Item table rows (ITEM NAME | BUY | SELL) with hairline dividers.
 */
@Composable
fun ItemRateSkeletonList(
    count: Int = 8,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        repeat(count) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.5f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (index % 3 == 0) 0.82f else 0.66f)
                            .height(15.dp)
                            .clip(AppShapes.Small)
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.42f)
                            .height(10.dp)
                            .clip(AppShapes.Small)
                            .background(brush)
                    )
                }

                Spacer(modifier = Modifier.width(Spacing.sm))

                Box(
                    modifier = Modifier.weight(0.85f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(15.dp)
                            .clip(AppShapes.Small)
                            .background(brush)
                    )
                }

                Spacer(modifier = Modifier.width(Spacing.md))

                Box(
                    modifier = Modifier.weight(1.0f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(16.dp)
                            .clip(AppShapes.Small)
                            .background(brush)
                    )
                }
            }
            if (index < count - 1) {
                HairlineDivider(startIndent = Spacing.lg)
            }
        }
    }
}

/**
 * Skeleton Loader matching Customer Detail transaction rows.
 */
@Composable
fun TransactionListSkeleton(
    count: Int = 5,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val isDark = isAppInDarkTheme()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        repeat(count) { index ->
            Surface(
                shape = AppShapes.Large,
                color = MaterialTheme.colorScheme.surface,
                border = restingCardBorder(isDark),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )

                    Spacer(modifier = Modifier.width(Spacing.md))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (index % 2 == 0) 0.58f else 0.45f)
                                .height(14.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.35f)
                                .height(11.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }

                    Spacer(modifier = Modifier.width(Spacing.md))

                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(16.dp)
                            .clip(AppShapes.Small)
                            .background(brush)
                    )
                }
            }
        }
    }
}

/**
 * Skeleton Loader matching InvoiceCardItem cards.
 */
@Composable
fun InvoiceListSkeleton(
    count: Int = 5,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val isDark = isAppInDarkTheme()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        repeat(count) { index ->
            Surface(
                shape = AppShapes.Large,
                color = MaterialTheme.colorScheme.surface,
                border = restingCardBorder(isDark),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (index % 2 == 0) 0.48f else 0.38f)
                                .height(16.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(20.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(12.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .height(18.dp)
                                .clip(AppShapes.Small)
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Skeleton Loader matching NotesScreen grouped iOS-style note sections.
 */
@Composable
fun NotesListSkeleton(
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val isDark = isAppInDarkTheme()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        repeat(2) { sectionIdx ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Box(
                    modifier = Modifier
                        .padding(start = Spacing.xs)
                        .width(if (sectionIdx == 0) 76.dp else 96.dp)
                        .height(12.dp)
                        .clip(AppShapes.Small)
                        .background(brush)
                )

                Surface(
                    shape = AppShapes.Large,
                    color = MaterialTheme.colorScheme.surface,
                    border = restingCardBorder(isDark),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        repeat(3) { rowIdx ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (rowIdx % 2 == 0) 0.65f else 0.52f)
                                        .height(15.dp)
                                        .clip(AppShapes.Small)
                                        .background(brush)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .height(12.dp)
                                        .clip(AppShapes.Small)
                                        .background(brush)
                                )
                            }
                            if (rowIdx < 2) {
                                HairlineDivider(startIndent = Spacing.lg)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Skeleton Loader matching ReportsSettingsScreen Summary Overview InsetGroup (4 rows).
 */
@Composable
fun ReportsSummarySkeleton(
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    val isDark = isAppInDarkTheme()

    InsetGroup(
        header = "SUMMARY",
        containerColor = MaterialTheme.colorScheme.surface,
        border = restingCardBorder(isDark),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = Spacing.xs),
        modifier = modifier
    ) {
        repeat(4) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(if (index % 2 == 0) 92.dp else 116.dp)
                            .height(14.dp)
                            .clip(AppShapes.Small)
                            .background(brush)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(if (index == 0 || index == 3) 36.dp else 74.dp)
                        .height(16.dp)
                        .clip(AppShapes.Small)
                        .background(brush)
                )
            }
            if (index < 3) {
                HairlineDivider(startIndent = 60.dp)
            }
        }
    }
}

/**
 * Compact Settings Summary Card Skeleton (retained for compatibility).
 */
@Composable
fun SettingsSummarySkeleton(
    modifier: Modifier = Modifier
) {
    ReportsSummarySkeleton(modifier = modifier)
}
