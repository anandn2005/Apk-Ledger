package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.ui.AppHaptics
import kotlin.math.abs

/**
 * Shared iOS-styled ModalBottomSheet wrapper used across all LedgerMate bottom sheets.
 *
 * Guarantees consistent motion and chrome:
 * - Standard iOS-style pill drag handle (36dp x 4dp)
 * - 26dp top corner radius
 * - Soft scrim fade (respecting reduced motion)
 * - Critically damped spring open/settle via [AppMotion.navigationSpec]
 * - Interactive drag-to-dismiss where content follows the finger smoothly
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipPartiallyExpanded: Boolean = true,
    confirmValueChange: (SheetValue) -> Boolean = { true },
    sheetState: SheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = skipPartiallyExpanded,
        confirmValueChange = confirmValueChange
    ),
    shape: Shape = com.example.ui.theme.AppShapes.SheetTop,
    containerColor: Color = com.example.ui.theme.elevatedSurfaceColor(),
    scrimAlphaTarget: Float = 0.40f,
    properties: ModalBottomSheetProperties = ModalBottomSheetDefaults.properties,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val initialSlidePx = remember(density) { with(density) { 28.dp.toPx() } }

    var appeared by remember { mutableStateOf(reducedMotion) }
    val contentOffsetY = remember { Animatable(if (reducedMotion) 0f else initialSlidePx) }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (appeared) scrimAlphaTarget else 0f,
        animationSpec = AppMotion.fadeInSpec(reducedMotion, durationMillis = 180),
        label = "ledger_sheet_scrim_alpha"
    )

    LaunchedEffect(Unit) {
        appeared = true
        if (reducedMotion) {
            contentOffsetY.snapTo(0f)
        } else {
            contentOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = AppMotion.navigationSpec(reducedMotion = false)
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        containerColor = containerColor,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = scrimAlpha),
        properties = properties,
        dragHandle = {
            LedgerSheetDragHandle()
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = contentOffsetY.value
                }
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
fun LedgerSheetDragHandle(
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(view) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var fired = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!fired && abs(change.position.y - down.position.y) >= slop) {
                            fired = true
                            AppHaptics.light(view)
                        }
                    }
                }
            }
            .padding(top = 10.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
            shape = CircleShape
        ) {
            Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
        }
    }
}
