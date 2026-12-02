package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppHaptics
import com.example.ui.theme.AppShapes
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A trailing action button revealed by [SwipeActionRow].
 */
data class SwipeActionItem(
    val label: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color = Color.White,
    val onClick: () -> Unit,
    val testTag: String? = null
)

/**
 * Shared state holder ensuring only one [SwipeActionRow] stays open at a time per list.
 */
@Stable
class SwipeActionController {
    var openItemKey by mutableStateOf<Any?>(null)
        private set

    fun open(key: Any) {
        openItemKey = key
    }

    fun close() {
        openItemKey = null
    }

    fun closeIfOpen(key: Any) {
        if (openItemKey == key) {
            openItemKey = null
        }
    }

    fun isOpen(key: Any): Boolean = openItemKey == key
}

/**
 * Creates and remembers a [SwipeActionController] that automatically closes any open row
 * whenever the associated [LazyListState] begins scrolling.
 */
@Composable
fun rememberSwipeActionController(
    listState: LazyListState? = null
): SwipeActionController {
    val controller = remember { SwipeActionController() }
    LaunchedEffect(listState) {
        if (listState != null) {
            snapshotFlow { listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { scrolling ->
                    if (scrolling && controller.openItemKey != null) {
                        controller.close()
                    }
                }
        }
    }
    return controller
}

/**
 * iOS-style right-to-left swipe row that reveals rounded trailing action buttons.
 *
 * - Follows finger smoothly and snaps open/closed with [AppMotion.standardSpec].
 * - Coordinates with [SwipeActionController] so only one row in a list is open at a time.
 * - Fires [AppHaptics.medium] once when snapping open.
 * - Never executes destructive actions directly on full swipe — users tap the revealed button.
 * - Guards the left screen edge (28 dp) and enforces a strict horizontal-intent ratio so
 *   vertical scrolling and system/app edge swipe-back are never affected.
 * - Registers every action as a TalkBack [CustomAccessibilityAction] for full accessibility.
 */
@Composable
fun SwipeActionRow(
    itemKey: Any,
    controller: SwipeActionController,
    actions: List<SwipeActionItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = AppShapes.Large,
    actionWidth: Dp = 74.dp,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val viewConfiguration = LocalViewConfiguration.current
    val reducedMotion = LocalReducedMotion.current
    val coroutineScope = rememberCoroutineScope()

    val actionSpacing = 6.dp
    val leadingGap = 8.dp
    val totalActionsWidthDp = if (actions.isEmpty()) 0.dp else {
        leadingGap + (actionWidth * actions.size) + (actionSpacing * (actions.size - 1))
    }
    val maxRevealPx = with(density) { totalActionsWidthDp.toPx() }
    val overscrollMaxPx = with(density) { 28.dp.toPx() }
    val leftEdgeGuardPx = with(density) { 28.dp.toPx() }
    val touchSlop = viewConfiguration.touchSlop

    val offsetX = remember(itemKey) { Animatable(0f) }
    val isCurrentlyOpen = controller.openItemKey == itemKey

    // Keep row closed when disabled, when another row opens, or when controller closes
    LaunchedEffect(controller.openItemKey, enabled, actions.size) {
        if (!enabled || actions.isEmpty() || controller.openItemKey != itemKey) {
            if (offsetX.value != 0f) {
                offsetX.animateTo(0f, animationSpec = AppMotion.standardSpec(reducedMotion))
            }
        }
    }

    val revealProgress = if (maxRevealPx > 0f) {
        (-offsetX.value / maxRevealPx).coerceIn(0f, 1.15f)
    } else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .semantics {
                if (enabled && actions.isNotEmpty()) {
                    customActions = actions.map { action ->
                        CustomAccessibilityAction(label = action.label) {
                            controller.close()
                            action.onClick()
                            true
                        }
                    }
                }
            }
    ) {
        // Trailing rounded action buttons revealed behind foreground content
        if (actions.isNotEmpty() && revealProgress > 0.01f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(start = leadingGap)
                    .graphicsLayer {
                        val clamped = revealProgress.coerceIn(0f, 1f)
                        alpha = (clamped * 1.25f).coerceIn(0f, 1f)
                        val scale = 0.88f + (0.12f * clamped)
                        scaleX = scale
                        scaleY = scale
                    },
                horizontalArrangement = Arrangement.spacedBy(actionSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { action ->
                    val buttonInteraction = remember(itemKey, action.label) { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            AppHaptics.light(view)
                            controller.close()
                            coroutineScope.launch {
                                offsetX.animateTo(0f, animationSpec = AppMotion.standardSpec(reducedMotion))
                            }
                            action.onClick()
                        },
                        interactionSource = buttonInteraction,
                        shape = AppShapes.Medium,
                        color = action.containerColor,
                        contentColor = action.contentColor,
                        modifier = Modifier
                            .width(actionWidth)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 48.dp)
                            .minimumInteractiveComponentSize()
                            .pressScale(targetScale = 0.94f, interactionSource = buttonInteraction)
                            .then(action.testTag?.let { Modifier.testTag(it) } ?: Modifier)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                tint = action.contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = action.contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Foreground row content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(shape)
                .then(
                    if (enabled && actions.isNotEmpty() && maxRevealPx > 0f) {
                        Modifier.pointerInput(itemKey, maxRevealPx, reducedMotion) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                // Leave left screen edge free for swipe-back gestures
                                if (down.position.x < leftEdgeGuardPx) return@awaitEachGesture

                                var totalDx = 0f
                                var totalDy = 0f
                                var lockedHorizontal = false
                                var lastDragDeltaX = 0f
                                val wasOpenAtStart = offsetX.value < -(maxRevealPx * 0.5f)
                                val startOffset = offsetX.value

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break

                                    val delta = change.positionChange()
                                    if (!lockedHorizontal) {
                                        totalDx += delta.x
                                        totalDy += delta.y

                                        if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                                            // Vertical scroll intent: bail immediately so LazyColumn scrolls smoothly
                                            return@awaitEachGesture
                                        }

                                        if (abs(totalDx) > touchSlop * 1.15f && abs(totalDx) > abs(totalDy) * 1.6f) {
                                            // Only lock horizontal swipe if dragging left from closed, or dragging either way while open
                                            if (!wasOpenAtStart && totalDx > 0f) {
                                                return@awaitEachGesture
                                            }
                                            lockedHorizontal = true
                                            // Close any other open row as soon as user starts swiping this row
                                            if (controller.openItemKey != null && controller.openItemKey != itemKey) {
                                                controller.close()
                                            }
                                            change.consume()
                                            val rawTarget = startOffset + totalDx
                                            val dampedTarget = applySwipeRubberBand(rawTarget, maxRevealPx, overscrollMaxPx)
                                            coroutineScope.launch { offsetX.snapTo(dampedTarget) }
                                        }
                                    } else {
                                        change.consume()
                                        lastDragDeltaX = delta.x
                                        val rawTarget = offsetX.value + delta.x
                                        val dampedTarget = applySwipeRubberBand(rawTarget, maxRevealPx, overscrollMaxPx)
                                        coroutineScope.launch { offsetX.snapTo(dampedTarget) }
                                    }
                                }

                                if (lockedHorizontal) {
                                    val current = offsetX.value
                                    val shouldOpen = when {
                                        lastDragDeltaX < -10f -> true
                                        lastDragDeltaX > 10f -> false
                                        wasOpenAtStart -> -current > maxRevealPx * 0.65f
                                        else -> -current > maxRevealPx * 0.35f
                                    }
                                    if (shouldOpen) {
                                        if (!wasOpenAtStart) {
                                            AppHaptics.medium(view)
                                        }
                                        controller.open(itemKey)
                                        coroutineScope.launch {
                                            offsetX.animateTo(
                                                targetValue = -maxRevealPx,
                                                animationSpec = AppMotion.standardSpec(reducedMotion)
                                            )
                                        }
                                    } else {
                                        controller.closeIfOpen(itemKey)
                                        coroutineScope.launch {
                                            offsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = AppMotion.standardSpec(reducedMotion)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            content()

            // Tap on the foreground card while swiped open closes it instead of triggering card click
            if (isCurrentlyOpen || offsetX.value < -8f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            controller.close()
                            coroutineScope.launch {
                                offsetX.animateTo(0f, animationSpec = AppMotion.standardSpec(reducedMotion))
                            }
                        }
                )
            }
        }
    }
}

private fun applySwipeRubberBand(raw: Float, maxRevealPx: Float, overscrollMaxPx: Float): Float {
    if (raw >= 0f) return 0f
    if (raw >= -maxRevealPx) return raw
    val excess = (-raw - maxRevealPx)
    val dampedExcess = (excess * 0.25f).coerceAtMost(overscrollMaxPx)
    return -(maxRevealPx + dampedExcess)
}
