package com.example.ui.components

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.example.ui.AppHaptics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * CompositionLocal indicating whether the user enabled system "Remove animations"
 * (Settings.Global.ANIMATOR_DURATION_SCALE == 0f).
 */
val LocalReducedMotion = compositionLocalOf { false }

/**
 * Safely reads the system animator duration scale. Returns true when "Remove animations"
 * is enabled (scale == 0f) so motion specs immediately snap to their final state.
 */
fun isSystemReducedMotionEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
}

@Composable
fun ProvideReducedMotion(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion, content = content)
}

@Composable
fun rememberReducedMotion(): Boolean {
    val provided = LocalReducedMotion.current
    if (provided) return true
    val context = LocalContext.current
    return remember(context) { isSystemReducedMotionEnabled(context) }
}

/**
 * Unified iOS-grade Physics Motion System for LedgerMate.
 *
 * Defines a single, disciplined set of spring specs for all interactive motion:
 * - [Press]: damping 0.85f, stiffness 600f — crisp tactile press scale and tiny settle.
 * - [Standard]: damping 1.0f (no bounce), stiffness 400f — expand/collapse, toggles, content changes.
 * - [Navigation]: damping 1.0f (no bounce), stiffness 350f — screen transitions, sheets, drawers.
 *
 * Pure opacity fades use short tweens (150–200ms) via [fadeInSpec] / [fadeOutSpec].
 * All factory methods honor system "Remove animations" ([LocalReducedMotion]) by returning [snap].
 */
object AppMotion {
    const val PRESS_DAMPING = 0.85f
    const val PRESS_STIFFNESS = 600f

    const val STANDARD_DAMPING = Spring.DampingRatioNoBouncy // 1.0f
    const val STANDARD_STIFFNESS = 400f

    const val NAVIGATION_DAMPING = Spring.DampingRatioNoBouncy // 1.0f
    const val NAVIGATION_STIFFNESS = 350f

    const val FADE_IN_MS = 180
    const val FADE_OUT_MS = 150

    /** Fast tactile spring for press feedback (damping 0.85, stiffness 600). */
    val Press = spring<Float>(
        dampingRatio = PRESS_DAMPING,
        stiffness = PRESS_STIFFNESS
    )

    /** Critically damped spring for expand/collapse and content updates (damping 1.0, stiffness 400). */
    val Standard = spring<Float>(
        dampingRatio = STANDARD_DAMPING,
        stiffness = STANDARD_STIFFNESS
    )

    /** Critically damped spring for screen navigation and modal sheets (damping 1.0, stiffness 350). */
    val Navigation = spring<Float>(
        dampingRatio = NAVIGATION_DAMPING,
        stiffness = NAVIGATION_STIFFNESS
    )

    // Backward-compatible aliases mapped to the unified motion specs
    val SpringBouncy = Press
    val SpringSnappy = Standard
    val SpringFluid = Navigation

    fun <T> pressSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = PRESS_DAMPING,
            stiffness = PRESS_STIFFNESS
        )

    fun <T> standardSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = STANDARD_DAMPING,
            stiffness = STANDARD_STIFFNESS
        )

    fun <T> navigationSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = NAVIGATION_DAMPING,
            stiffness = NAVIGATION_STIFFNESS
        )

    fun standardIntSizeSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<IntSize> =
        if (reducedMotion) snap() else spring(
            dampingRatio = STANDARD_DAMPING,
            stiffness = STANDARD_STIFFNESS
        )

    fun standardIntOffsetSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) snap() else spring(
            dampingRatio = STANDARD_DAMPING,
            stiffness = STANDARD_STIFFNESS
        )

    fun navigationIntOffsetSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) snap() else spring(
            dampingRatio = NAVIGATION_DAMPING,
            stiffness = NAVIGATION_STIFFNESS
        )

    fun standardDpSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<Dp> =
        if (reducedMotion) snap() else spring(
            dampingRatio = STANDARD_DAMPING,
            stiffness = STANDARD_STIFFNESS
        )

    fun fadeInSpec(
        reducedMotion: Boolean = false,
        durationMillis: Int = FADE_IN_MS
    ): FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else tween(durationMillis = durationMillis)

    fun fadeOutSpec(
        reducedMotion: Boolean = false,
        durationMillis: Int = FADE_OUT_MS
    ): FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else tween(durationMillis = durationMillis)
}

/**
 * Universal press scale (+ optional subtle alpha dim) feedback for buttons, cards, and list rows.
 *
 * Reads animated State<Float> strictly inside the GPU [graphicsLayer] draw lambda so
 * press transitions never trigger recomposition per frame and never interfere with
 * LazyColumn scrolling or long-press gestures.
 *
 * Guidelines:
 * - Large cards & list rows: targetScale = 0.97f, pressedAlpha = 0.85f (with indication = null).
 * - Small buttons & pills: targetScale = 0.93f, pressedAlpha = 1f.
 */
@Composable
fun Modifier.pressScale(
    targetScale: Float = 0.97f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    pressedAlpha: Float = 1f
): Modifier {
    if (!enabled) return this
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = AppMotion.pressSpec(reducedMotion),
        label = "press_scale_anim"
    )
    val alphaState = if (pressedAlpha < 1f) {
        animateFloatAsState(
            targetValue = if (isPressed) pressedAlpha else 1f,
            animationSpec = AppMotion.pressSpec(reducedMotion),
            label = "press_alpha_anim"
        )
    } else {
        null
    }

    return this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
        if (alphaState != null) {
            alpha = alphaState.value
        }
    }
}

/**
 * iOS-style card & row press feedback: scales to 0.97f and softly dims to 0.85f alpha
 * while pressed, with zero recomposition per frame and no Material ripple.
 */
@Composable
fun Modifier.cardPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    targetScale: Float = 0.97f,
    pressedAlpha: Float = 0.85f
): Modifier = pressScale(
    targetScale = targetScale,
    interactionSource = interactionSource,
    enabled = enabled,
    pressedAlpha = pressedAlpha
)

/**
 * Reusable spring press-click modifier combining physics press scale and haptic tick.
 * Uses [indication = null] + soft alpha dim by default for cards/rows, or bounded ripple
 * when [useRipple] is true (small icon buttons).
 */
@Composable
fun Modifier.bounceClick(
    targetScale: Float = 0.93f,
    enableHaptics: Boolean = true,
    enabled: Boolean = true,
    pressedAlpha: Float = 0.88f,
    useRipple: Boolean = false,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val view = LocalView.current

    return this
        .pressScale(
            targetScale = targetScale,
            interactionSource = interactionSource,
            enabled = enabled,
            pressedAlpha = if (useRipple) 1f else pressedAlpha
        )
        .clickable(
            interactionSource = interactionSource,
            indication = if (useRipple) ripple(bounded = true) else null,
            enabled = enabled
        ) {
            if (enableHaptics) AppHaptics.light(view)
            onClick()
        }
}

/**
 * API 31+ (Android 12+) Safe Hardware-Cached Blur modifier with graceful fallback on older Android versions.
 * Isolated inside CompositingStrategy.Offscreen so it never recalculates against active scroll containers.
 */
fun Modifier.blurCompat(radius: Dp): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) {
        this
            .graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
            }
            .blur(radius)
    } else {
        this
    }
}

/**
 * Smooth Odometer / Vertical Rolling Text transition for counters, badges, and summary totals.
 *
 * Behavior:
 * - Tabular digits by default so widths stay stable during roll.
 * - Never animates on first display or when scrolling into view.
 * - Debounces rapid changes (e.g. bursts during cloud sync) before rolling.
 * - Rolls UP for increases and DOWN for decreases (using [numericValue] when provided,
 *   or extracting the leading numeric value from the string).
 * - Uses unified [AppMotion.standardIntOffsetSpec] spring + short fade, and honors [LocalReducedMotion].
 */
@Composable
fun AnimatedRollingText(
    text: String,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    tabularDigits: Boolean = true,
    numericValue: Double? = null,
    debounceMillis: Long = 120L
) {
    val reducedMotion = LocalReducedMotion.current
    val resolvedStyle = remember(style, tabularDigits) {
        if (tabularDigits) {
            style.copy(fontFeatureSettings = com.example.ui.theme.TabularFiguresFeature)
        } else {
            style
        }
    }

    val currentNumeric = remember(text, numericValue) {
        numericValue ?: parseNumericForDirection(text)
    }

    var displayedText by remember { androidx.compose.runtime.mutableStateOf(text) }
    var displayedNumeric by remember { androidx.compose.runtime.mutableStateOf(currentNumeric) }
    var rollUpDirection by remember { androidx.compose.runtime.mutableStateOf(true) }
    var hasRenderedFirst by remember { androidx.compose.runtime.mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(text, currentNumeric) {
        if (!hasRenderedFirst) {
            displayedText = text
            displayedNumeric = currentNumeric
            hasRenderedFirst = true
            return@LaunchedEffect
        }
        if (text == displayedText) return@LaunchedEffect
        if (debounceMillis > 0L && !reducedMotion) {
            kotlinx.coroutines.delay(debounceMillis)
        }
        val prevNum = displayedNumeric
        val nextNum = currentNumeric
        rollUpDirection = if (prevNum != null && nextNum != null && prevNum != nextNum) {
            nextNum > prevNum
        } else {
            text > displayedText
        }
        displayedNumeric = nextNum
        displayedText = text
    }

    AnimatedContent(
        targetState = displayedText,
        transitionSpec = {
            if (reducedMotion || !hasRenderedFirst || targetState == initialState) {
                fadeIn(snap()).togetherWith(fadeOut(snap()))
            } else if (rollUpDirection) {
                (slideInVertically(
                    initialOffsetY = { height -> height / 2 },
                    animationSpec = AppMotion.standardIntOffsetSpec(false)
                ) + fadeIn(AppMotion.fadeInSpec(false, 160))).togetherWith(
                    slideOutVertically(
                        targetOffsetY = { height -> -height / 2 },
                        animationSpec = AppMotion.standardIntOffsetSpec(false)
                    ) + fadeOut(AppMotion.fadeOutSpec(false, 150))
                )
            } else {
                (slideInVertically(
                    initialOffsetY = { height -> -height / 2 },
                    animationSpec = AppMotion.standardIntOffsetSpec(false)
                ) + fadeIn(AppMotion.fadeInSpec(false, 160))).togetherWith(
                    slideOutVertically(
                        targetOffsetY = { height -> height / 2 },
                        animationSpec = AppMotion.standardIntOffsetSpec(false)
                    ) + fadeOut(AppMotion.fadeOutSpec(false, 150))
                )
            }
        },
        label = "animatedRollingText",
        modifier = modifier
    ) { targetText ->
        Text(
            text = targetText,
            style = resolvedStyle,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

private fun parseNumericForDirection(text: String): Double? {
    val cleaned = buildString(text.length) {
        var hasSign = false
        var hasDot = false
        for (ch in text) {
            when {
                ch.isDigit() -> append(ch)
                ch == '-' && isEmpty() && !hasSign -> {
                    hasSign = true
                    append(ch)
                }
                ch == '.' && !hasDot -> {
                    hasDot = true
                    append(ch)
                }
            }
        }
    }
    return cleaned.toDoubleOrNull()
}

/**
 * Breathing live status indicator dot with a soft pulsing halo.
 * Only allocates/runs infinite transition when actively pulsing and reduced motion is off.
 */
@Composable
fun PulsingStatusDot(
    color: Color = com.example.ui.theme.Green500,
    dotSize: Dp = 8.dp,
    isPulsing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val shouldAnimate = isPulsing && !reducedMotion

    Box(
        modifier = modifier.size(dotSize * 2f),
        contentAlignment = Alignment.Center
    ) {
        if (shouldAnimate) {
            val infiniteTransition = rememberInfiniteTransition(label = "statusPulse")
            val haloScale = infiniteTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = 1.85f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "haloScale"
            )
            val haloAlpha = infiniteTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "haloAlpha"
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        val s = haloScale.value
                        scaleX = s
                        scaleY = s
                        alpha = haloAlpha.value
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Vector-drawn official 4-color Google "G" emblem for Sign in with Google buttons.
 */
@Composable
fun GoogleLogoIcon(
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = Size(diameter, diameter)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -12f,
            sweepAngle = 57f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.92f, size.height * 0.50f),
            strokeWidth = strokeWidth * 0.92f,
            cap = StrokeCap.Butt
        )
    }
}
