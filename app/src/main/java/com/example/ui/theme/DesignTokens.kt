package com.example.ui.theme

import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppHaptics
import kotlin.math.roundToInt

// ============================================================
// 1) 4PX / 8PX SPACING GRID TOKENS
// ============================================================
object Spacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp
}

// ============================================================
// 2) SPRING MOTION SYSTEM TOKENS (Unified with AppMotion)
// ============================================================
object SpringMotion {
    val Default = com.example.ui.components.AppMotion.Standard
    val Bouncy = com.example.ui.components.AppMotion.Press
    val Snappy = com.example.ui.components.AppMotion.Press
    val DpDefault = spring<Dp>(
        dampingRatio = com.example.ui.components.AppMotion.STANDARD_DAMPING,
        stiffness = com.example.ui.components.AppMotion.STANDARD_STIFFNESS
    )
}

// ============================================================
// 3) REUSABLE SPRING PRESSABLE MODIFIER
// Scales down on press (0.97f) with subtle alpha dim (0.85f) and springs
// back to 1.0f on release in GPU graphicsLayer (zero recomposition per frame)
// ============================================================
fun Modifier.springPressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    pressedAlpha: Float = 0.85f,
    hapticFeedback: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = com.example.ui.components.LocalReducedMotion.current
    val view = LocalView.current

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1.0f,
        animationSpec = com.example.ui.components.AppMotion.pressSpec(reducedMotion),
        label = "springPressScale"
    )
    val alphaState = animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedAlpha else 1.0f,
        animationSpec = com.example.ui.components.AppMotion.pressSpec(reducedMotion),
        label = "springPressAlpha"
    )

    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
            alpha = alphaState.value
        }
        .then(
            if (onClick != null && enabled) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    if (hapticFeedback) {
                        AppHaptics.light(view)
                    }
                    onClick()
                }
            } else Modifier
        )
}

// ============================================================
// 3B) UNIFIED CORNER RADIUS SCALE (AppShapes)
// ============================================================
object AppShapes {
    val Small: RoundedCornerShape = RoundedCornerShape(8.dp)                         // chips, badges
    val Medium: RoundedCornerShape = RoundedCornerShape(12.dp)                       // inputs, buttons, small cards
    val Large: RoundedCornerShape = RoundedCornerShape(16.dp)                        // cards, grouped lists
    val XLarge: RoundedCornerShape = RoundedCornerShape(24.dp)                       // sheets, dialogs
    val Pill: RoundedCornerShape = CircleShape                                       // full pill (50%)
    val SheetTop: RoundedCornerShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp) // bottom sheets
}

// ============================================================
// 4) CARD ELEVATION & SOFT SHADOW SYSTEM
// Resting cards use 0dp shadow + subtle hairline border/fill contrast.
// Floating elements (nav pill, FAB, speed dial, toasts, sheets/dialogs)
// use one soft, low-opacity shadow in light mode and surface + faint border in dark mode.
// ============================================================
object CardElevations {
    val Resting: Dp = 0.dp
    val Hover: Dp = 2.dp
    val Floating: Dp = 12.dp
    val Modal: Dp = 18.dp
}

fun Modifier.softCardShadow(
    isDark: Boolean = false,
    shape: Shape = AppShapes.Large,
    elevation: Dp = CardElevations.Floating
): Modifier = if (isDark || elevation <= 0.dp) {
    this
} else {
    this.shadow(
        elevation = elevation,
        shape = shape,
        spotColor = Color.Black.copy(alpha = 0.08f),
        ambientColor = Color.Black.copy(alpha = 0.04f)
    )
}

// ============================================================
// 5) PER-DIGIT ROLLING ODOMETER BALANCE DISPLAY TEXT
// ============================================================
@Composable
fun AnimatedBalanceText(
    amount: Double,
    currencySymbol: String = "₹",
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    debounceMillis: Long = 120L
) {
    var committedAmount by remember { mutableDoubleStateOf(amount) }
    var isIncreasing by remember { mutableStateOf(true) }
    var hasRenderedFirst by remember { mutableStateOf(false) }
    val reducedMotion = com.example.ui.components.LocalReducedMotion.current

    LaunchedEffect(amount) {
        if (!hasRenderedFirst) {
            committedAmount = amount
            hasRenderedFirst = true
            return@LaunchedEffect
        }
        if (amount == committedAmount) return@LaunchedEffect
        if (debounceMillis > 0L && !reducedMotion) {
            kotlinx.coroutines.delay(debounceMillis)
        }
        isIncreasing = amount >= committedAmount
        committedAmount = amount
    }

    val formatted = remember(committedAmount, currencySymbol) {
        com.example.ui.Formatters.formatCurrency(committedAmount, currencySymbol)
    }
    val tabularStyle = remember(style) { style.tabularNumbers() }

    Row(
        modifier = modifier.animateContentSize(
            animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(reducedMotion)
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        formatted.forEachIndexed { index, ch ->
            val reverseKey = formatted.length - 1 - index
            key(reverseKey) {
                if (ch.isDigit()) {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            if (reducedMotion || !hasRenderedFirst || targetState == initialState) {
                                fadeIn(snap()).togetherWith(fadeOut(snap()))
                            } else {
                                val enterOffset: (Int) -> Int = { h -> if (isIncreasing) h / 2 else -h / 2 }
                                val exitOffset: (Int) -> Int = { h -> if (isIncreasing) -h / 2 else h / 2 }
                                (slideInVertically(
                                    initialOffsetY = enterOffset,
                                    animationSpec = com.example.ui.components.AppMotion.standardIntOffsetSpec(false)
                                ) + fadeIn(animationSpec = com.example.ui.components.AppMotion.fadeInSpec(false, 160))).togetherWith(
                                    slideOutVertically(
                                        targetOffsetY = exitOffset,
                                        animationSpec = com.example.ui.components.AppMotion.standardIntOffsetSpec(false)
                                    ) + fadeOut(animationSpec = com.example.ui.components.AppMotion.fadeOutSpec(false, 150))
                                )
                            }
                        },
                        modifier = Modifier.clipToBounds(),
                        label = "odometer_digit_$reverseKey"
                    ) { digitChar ->
                        Text(
                            text = digitChar.toString(),
                            style = tabularStyle,
                            color = color,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Text(
                        text = ch.toString(),
                        style = tabularStyle,
                        color = color,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// ============================================================
// 6) SWIPE-TO-REVEAL COMPONENT (Density-Aware iOS Mail-Style)
// Properly calculates Dp-to-Px widths so all action buttons
// (Delete, Edit, Remind on right; Pin, + Sale, + Got on left)
// are 100% visible and never hidden behind the cell.
// ============================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeRevealRow(
    modifier: Modifier = Modifier,
    swipeThreshold: Float = 140f,
    maxSwipeOffset: Float = 195f,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onRemind: (() -> Unit)? = null,
    onPin: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onQuickSale: (() -> Unit)? = null,
    onQuickDeposit: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val isDark = LocalIsDarkMode.current
    val view = LocalView.current

    // Calculate exact Dp width required to reveal ALL buttons on the right (swipe left)
    val rightTrayWidthDp = remember(onRemind != null, onEdit != null) {
        var width = 12.dp + 44.dp + 8.dp // end padding + Delete button + leading gap
        if (onEdit != null) width += 52.dp + 8.dp // Edit button + gap
        if (onRemind != null) width += 68.dp + 8.dp // Remind button + gap
        width
    }

    // Calculate exact Dp width required to reveal ALL buttons on the left (swipe right)
    val canSwipeRight = onQuickSale != null || onQuickDeposit != null || onPin != null
    val leftTrayWidthDp = remember(onPin != null, onQuickSale != null, onQuickDeposit != null) {
        var width = 12.dp // start padding
        if (onPin != null) width += 44.dp + 8.dp
        if (onQuickSale != null) width += 64.dp + 8.dp
        if (onQuickDeposit != null) width += 62.dp + 8.dp
        width
    }

    val rightSnapPx = with(density) { rightTrayWidthDp.toPx() }
    val leftSnapPx = with(density) { leftTrayWidthDp.toPx() }
    val maxRightOverscrollPx = with(density) { (rightTrayWidthDp + 28.dp).toPx() }
    val maxLeftOverscrollPx = with(density) { (leftTrayWidthDp + 28.dp).toPx() }
    val triggerThresholdPx = with(density) { 52.dp.toPx() }

    val reducedMotion = com.example.ui.components.LocalReducedMotion.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = com.example.ui.components.AppMotion.standardSpec(reducedMotion),
        label = "swipeRevealSpring"
    )
    var hasTriggeredHaptic by remember { mutableStateOf(false) }

    val ledgerColors = LocalLedgerColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppShapes.Large)
    ) {
        // Revealed Left-Side Actions Backdrop (Swipe Right Action Tray: Pin / + Sale / + Got)
        if (animatedOffsetX > 4f && canSwipeRight) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        ledgerColors.creditContainer,
                        AppShapes.Large
                    )
                    .padding(start = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onPin != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 42.dp)
                                .clip(AppShapes.Medium)
                                .background(if (isPinned) ledgerColors.warning else MaterialTheme.colorScheme.primary)
                                .clickable {
                                    AppHaptics.light(view)
                                    offsetX = 0f
                                    onPin()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "Unpin" else "Pin",
                                tint = if (isPinned) Color.White else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (onQuickSale != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 42.dp)
                                .clip(AppShapes.Medium)
                                .background(DebitRed)
                                .clickable {
                                    AppHaptics.light(view)
                                    offsetX = 0f
                                    onQuickSale()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+ Sale", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, softWrap = false)
                        }
                    }

                    if (onQuickDeposit != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 42.dp)
                                .clip(AppShapes.Medium)
                                .background(CreditGreen)
                                .clickable {
                                    AppHaptics.light(view)
                                    offsetX = 0f
                                    onQuickDeposit()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+ Got", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Revealed Right-Side Actions Backdrop (Swipe Left Action Tray: Remind / Edit / Delete)
        if (animatedOffsetX < -4f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        ledgerColors.debitContainer,
                        AppShapes.Large
                    )
                    .padding(end = 10.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onRemind != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 68.dp, height = 42.dp)
                                .clip(AppShapes.Medium)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable {
                                    AppHaptics.light(view)
                                    offsetX = 0f
                                    onRemind()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = "Remind",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text("Remind", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    if (onEdit != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 42.dp)
                                .clip(AppShapes.Medium)
                                .background(ledgerColors.creditContainer)
                                .clickable {
                                    AppHaptics.light(view)
                                    offsetX = 0f
                                    onEdit()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    tint = ledgerColors.creditStrong,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    "Edit",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ledgerColors.creditStrong,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 42.dp)
                            .clip(AppShapes.Medium)
                            .background(DebitRed)
                            .clickable {
                                AppHaptics.medium(view)
                                offsetX = 0f
                                onDelete()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Foreground Content Card with Density-Aware Drag Gestures
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .draggable(
                    state = rememberDraggableState { delta ->
                        val minBound = -maxRightOverscrollPx
                        val maxBound = if (canSwipeRight) maxLeftOverscrollPx else 0f
                        val newOffset = (offsetX + delta).coerceIn(minBound, maxBound)
                        offsetX = newOffset
                        if ((newOffset <= -triggerThresholdPx || (canSwipeRight && newOffset >= triggerThresholdPx)) && !hasTriggeredHaptic) {
                            AppHaptics.medium(view)
                            hasTriggeredHaptic = true
                        } else if (newOffset > -triggerThresholdPx && newOffset < triggerThresholdPx && hasTriggeredHaptic) {
                            hasTriggeredHaptic = false
                        }
                    },
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        when {
                            offsetX <= -triggerThresholdPx -> {
                                offsetX = -rightSnapPx
                            }
                            canSwipeRight && offsetX >= triggerThresholdPx -> {
                                offsetX = leftSnapPx
                            }
                            else -> {
                                offsetX = 0f
                                hasTriggeredHaptic = false
                            }
                        }
                    }
                )
        ) {
            content()
            // When swipe tray is open, tapping anywhere on the shifted card closes the tray cleanly
            if (offsetX != 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            offsetX = 0f
                            hasTriggeredHaptic = false
                        }
                )
            }
        }
    }
}

// ============================================================
// 7) UNIFIED BALANCED TOAST / NOTIFICATION BANNER
// Ensures every toast, snackbar, and undo bar in the entire app
// has identical, fixed proportions, symmetry, and visual polish.
// ============================================================
@Composable
fun UnifiedToastBanner(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    accentColor: Color? = null
) {
    val isDark = LocalIsDarkMode.current
    val view = LocalView.current

    val lowerMsg = remember(message) { message.lowercase() }
    val resolvedAccent = accentColor ?: remember(lowerMsg) {
        when {
            lowerMsg.contains("error") || lowerMsg.contains("fail") || lowerMsg.contains("invalid") || lowerMsg.contains("cannot") -> DebitRedStrongDark
            lowerMsg.contains("delet") || lowerMsg.contains("remov") || lowerMsg.contains("trash") -> WarningAmberStrongDark
            else -> Green300
        }
    }

    val resolvedIcon = leadingIcon ?: remember(lowerMsg) {
        when {
            lowerMsg.contains("error") || lowerMsg.contains("fail") || lowerMsg.contains("invalid") || lowerMsg.contains("cannot") -> Icons.Outlined.ErrorOutline
            lowerMsg.contains("pin") -> Icons.Outlined.PushPin
            lowerMsg.contains("sync") || lowerMsg.contains("cloud") || lowerMsg.contains("backup") -> Icons.Outlined.CloudDone
            lowerMsg.contains("delet") || lowerMsg.contains("remov") -> Icons.Outlined.Info
            else -> Icons.Outlined.CheckCircle
        }
    }

    val containerBg = if (isDark) DarkSurfaceVariant else DarkSurface
    val borderColor = Color.White.copy(alpha = 0.08f)

    Surface(
        modifier = modifier
            .widthIn(min = 280.dp, max = 420.dp)
            .fillMaxWidth()
            .softCardShadow(
                isDark = isDark,
                shape = AppShapes.Large,
                elevation = CardElevations.Floating
            ),
        shape = AppShapes.Large,
        color = containerBg,
        border = BorderStroke(0.5.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Balanced Left Icon Badge
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(resolvedAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = resolvedIcon,
                    contentDescription = null,
                    tint = resolvedAccent,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Balanced Center Message
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Optional Right Action Pill Button (e.g., Undo)
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Surface(
                    shape = AppShapes.Small,
                    color = resolvedAccent.copy(alpha = 0.18f),
                    border = BorderStroke(0.5.dp, resolvedAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .clip(AppShapes.Small)
                        .clickable {
                            AppHaptics.light(view)
                            onActionClick()
                        }
                ) {
                    Text(
                        text = actionLabel,
                        color = resolvedAccent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

