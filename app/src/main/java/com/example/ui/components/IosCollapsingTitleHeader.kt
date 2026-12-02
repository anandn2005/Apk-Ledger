package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IosTextStyles
import com.example.ui.theme.hairlineDividerColor
import com.example.ui.theme.isAppInDarkTheme
import kotlin.math.roundToInt

/** Default vertical height of the iOS-style Large Title row (32sp / 38sp lineHeight + vertical breathing room). */
val IosLargeTitleHeight: Dp = 46.dp

/** Default compact top navigation bar height when collapsed. */
val IosCompactTopBarHeight: Dp = 44.dp

/**
 * Computes a 0f..1f collapse progress lambda from a [LazyListState].
 * Read strictly inside `graphicsLayer` / `offset` lambdas so scrolling triggers zero recompositions.
 */
@Composable
fun rememberIosCollapseProgress(
    listState: LazyListState,
    collapseRangeDp: Dp = IosLargeTitleHeight
): () -> Float {
    val rangePx = with(LocalDensity.current) { collapseRangeDp.toPx().coerceAtLeast(1f) }
    val progressState = remember(listState, rangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
            }
        }
    }
    return remember(progressState) { { progressState.value } }
}

/**
 * Computes a 0f..1f collapse progress lambda from a [ScrollState].
 */
@Composable
fun rememberIosCollapseProgress(
    scrollState: ScrollState,
    collapseRangeDp: Dp = IosLargeTitleHeight
): () -> Float {
    val rangePx = with(LocalDensity.current) { collapseRangeDp.toPx().coerceAtLeast(1f) }
    val progressState = remember(scrollState, rangePx) {
        derivedStateOf {
            (scrollState.value / rangePx).coerceIn(0f, 1f)
        }
    }
    return remember(progressState) { { progressState.value } }
}

/**
 * Compact 44dp translucent top bar (0.90 light / 0.92 dark alpha, no blur library) that reveals
 * a centered 17sp SemiBold title purely via [graphicsLayer] as the user scrolls past the large
 * title (or immediately when [forceShowSmallTitle] is true, e.g. during search mode).
 */
@Composable
fun IosCompactTopBar(
    title: String,
    collapseProgress: () -> Float,
    modifier: Modifier = Modifier,
    forceShowSmallTitle: Boolean = false,
    showDividerWhenCollapsed: Boolean = true,
    backgroundColor: Color = getGlassSurfaceColor(isAppInDarkTheme(), MaterialTheme.colorScheme.surface),
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    dividerColor: Color = hairlineDividerColor(),
    titleHorizontalPadding: Dp = 88.dp,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val density = LocalDensity.current
    val slideOffsetPx = with(density) { 6.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IosCompactTopBarHeight)
            .background(backgroundColor)
    ) {
        if (leadingContent != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = leadingContent
            )
        }

        // Centered 17sp SemiBold title revealed on scroll via GPU graphicsLayer (0 recompositions/frame)
        Text(
            text = title,
            style = IosTextStyles.Headline,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = titleHorizontalPadding)
                .graphicsLayer {
                    val p = if (forceShowSmallTitle) 1f else collapseProgress()
                    val reveal = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    alpha = reveal
                    translationY = (1f - reveal) * slideOffsetPx
                }
        )

        if (trailingContent != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailingContent
            )
        }

        if (showDividerWhenCollapsed) {
            HairlineDivider(
                thickness = 0.5.dp,
                color = dividerColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = if (forceShowSmallTitle) 1f else collapseProgress()
                        alpha = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    }
            )
        }
    }
}

/**
 * Large 32sp / 38sp SemiBold (-0.4sp tracking) iOS-style screen title.
 * Fades and gently scales down in [graphicsLayer] as [collapseProgress] advances from 0f -> 1f.
 */
@Composable
fun IosLargeTitleRow(
    title: String,
    collapseProgress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    horizontalPadding: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IosLargeTitleHeight)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = title,
            style = IosTextStyles.LargeTitle,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                val p = collapseProgress().coerceIn(0f, 1f)
                alpha = (1f - p * 1.45f).coerceIn(0f, 1f)
                val s = 1f - (0.06f * p)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
        )
    }
}

/**
 * 60fps iOS Collapsing Title container with a translucent top header (0.90 light / 0.92 dark alpha
 * + 0.5dp hairline edge) so scrollable list content glides cleanly underneath the entire header.
 *
 * - Keeps the list viewport height completely stable during scroll (zero mid-fling relayout).
 * - Uses `contentPadding` via [topContentPadding] so nothing is obscured at rest.
 * - Avoids double-alpha seams by clipping the sliding header strictly below [IosCompactTopBar].
 */
@Composable
fun IosCollapsingHeaderContainer(
    title: String,
    collapseProgress: () -> Float,
    isSearchActive: Boolean,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectionTopBar: (@Composable () -> Unit)? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    titleHorizontalPadding: Dp = 88.dp,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    pinnedControls: @Composable ColumnScope.() -> Unit,
    content: @Composable BoxScope.(topContentPadding: Dp) -> Unit
) {
    val isDark = isAppInDarkTheme()
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val largeTitleHeightPx = with(density) { IosLargeTitleHeight.toPx() }
    val hideLargeTitle = isSearchActive || isSelectionMode

    var selectionBarHeightPx by remember { mutableIntStateOf(0) }
    var slidingHeaderHeightPx by remember { mutableIntStateOf(0) }

    val activeTopBarHeightDp = if (isSelectionMode && selectionTopBar != null) {
        with(density) { selectionBarHeightPx.toDp() }.coerceAtLeast(IosCompactTopBarHeight)
    } else {
        IosCompactTopBarHeight
    }
    val slidingHeaderHeightDp = with(density) { slidingHeaderHeightPx.toDp() }
    val topContentPaddingDp = activeTopBarHeightDp + slidingHeaderHeightDp

    val translucentBarColor = getGlassSurfaceColor(isDarkMode = isDark, baseColor = backgroundColor)
    val edgeDividerColor = hairlineDividerColor(isDark)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // Scrollable content spans full height and scrolls underneath the translucent header
        content(topContentPaddingDp)

        // Sliding header (Large Title + pinned controls + 0.5dp hairline bottom edge)
        // Clipped cleanly below the compact top bar so translucent layers never double-stack
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = activeTopBarHeightDp)
                .clipToBounds()
                .zIndex(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        val maxShift = if (hideLargeTitle) 0f else largeTitleHeightPx
                        IntOffset(0, (-collapseProgress().coerceIn(0f, 1f) * maxShift).roundToInt())
                    }
                    .background(translucentBarColor)
                    .onSizeChanged { size ->
                        if (size.height != slidingHeaderHeightPx) {
                            slidingHeaderHeightPx = size.height
                        }
                    }
            ) {
                AnimatedVisibility(
                    visible = !hideLargeTitle,
                    enter = expandVertically(
                        animationSpec = AppMotion.standardIntSizeSpec(reducedMotion)
                    ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 160)),
                    exit = shrinkVertically(
                        animationSpec = AppMotion.standardIntSizeSpec(reducedMotion)
                    ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 130))
                ) {
                    IosLargeTitleRow(
                        title = title,
                        collapseProgress = collapseProgress,
                        color = titleColor
                    )
                }

                pinnedControls()

                HairlineDivider(
                    thickness = 0.5.dp,
                    color = edgeDividerColor
                )
            }
        }

        // Top compact navigation bar or selection bar pinned at the very top
        if (isSelectionMode && selectionTopBar != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(2f)
                    .onSizeChanged { size ->
                        if (size.height != selectionBarHeightPx) {
                            selectionBarHeightPx = size.height
                        }
                    }
            ) {
                selectionTopBar()
            }
        } else {
            IosCompactTopBar(
                title = title,
                collapseProgress = collapseProgress,
                forceShowSmallTitle = isSearchActive,
                showDividerWhenCollapsed = false,
                backgroundColor = translucentBarColor,
                titleColor = titleColor,
                dividerColor = edgeDividerColor,
                titleHorizontalPadding = titleHorizontalPadding,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(2f)
            )
        }
    }
}
