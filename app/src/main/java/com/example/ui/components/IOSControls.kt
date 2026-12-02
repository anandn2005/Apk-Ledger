package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.AppHaptics
import com.example.ui.theme.*

/**
 * Native iOS-style toggle switch.
 *
 * - 51 dp × 31 dp rounded pill track.
 * - 27 dp pure-white circular thumb with soft drop shadow.
 * - Theme primary green when on; light/dark neutral gray when off.
 * - Spring thumb motion ([AppMotion.standardDpSpec]) and smooth track color crossfade.
 * - Semantic haptics ([AppHaptics.toggleOn] / [AppHaptics.toggleOff]).
 * - Full accessibility: [Role.Switch], state description, and 48 dp minimum touch target.
 */
@Composable
fun IOSSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    playHaptic: Boolean = true
) {
    val view = LocalView.current
    val isDark = isAppInDarkTheme()
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }

    val trackWidth = 51.dp
    val trackHeight = 31.dp
    val thumbSize = 27.dp
    val thumbInset = 2.dp
    val checkedOffset = trackWidth - thumbSize - thumbInset

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) checkedOffset else thumbInset,
        animationSpec = AppMotion.standardDpSpec(reducedMotion),
        label = "IOSSwitchThumbOffset"
    )

    val offTrackColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    }

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            !enabled -> offTrackColor.copy(alpha = 0.45f)
            checked -> MaterialTheme.colorScheme.primary
            else -> offTrackColor
        },
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "IOSSwitchTrackColor"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics(mergeDescendants = true) {
                stateDescription = if (checked) "On" else "Off"
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = { next ->
                    if (playHaptic) {
                        if (next) AppHaptics.toggleOn(view) else AppHaptics.toggleOff(view)
                    }
                    onCheckedChange(next)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .shadow(
                        elevation = if (enabled) 2.5.dp else 0.5.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.24f)
                    )
                    .clip(CircleShape)
                    .background(if (enabled) Color.White else Color.White.copy(alpha = 0.85f))
            )
        }
    }
}

/**
 * Native iOS-style segmented control for 2 to 4 fixed, mutually exclusive options.
 *
 * - Neutral rounded track ([AppShapes.Medium]) with equal-width segments.
 * - Elevated sliding pill animated with [AppMotion.standardDpSpec].
 * - [IosTextStyles.Subhead] typography (SemiBold when selected, Medium when unselected).
 * - [AppHaptics.selection] on option change.
 */
@Composable
fun IOSSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionTestTags: List<String> = emptyList()
) {
    if (options.isEmpty()) return

    val view = LocalView.current
    val isDark = isAppInDarkTheme()
    val reducedMotion = LocalReducedMotion.current
    val safeSelectedIndex = selectedIndex.coerceIn(0, options.lastIndex)

    val trackColor = if (isDark) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val pillColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }
    val trackBorderColor = restingCardBorderColor(isDark)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(AppShapes.Medium)
            .background(trackColor)
            .border(0.5.dp, trackBorderColor, AppShapes.Medium)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / options.size.toFloat()
        val pillOffset by animateDpAsState(
            targetValue = segmentWidth * safeSelectedIndex,
            animationSpec = AppMotion.standardDpSpec(reducedMotion),
            label = "IOSSegmentedPillOffset"
        )

        // Sliding white/elevated selection pill
        Surface(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(segmentWidth)
                .height(34.dp)
                .softCardShadow(
                    isDark = isDark,
                    shape = AppShapes.Small,
                    elevation = CardElevations.Hover
                ),
            shape = AppShapes.Small,
            color = pillColor,
            border = restingCardBorder(isDark)
        ) {}

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == safeSelectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = if (reducedMotion) snap() else tween(durationMillis = 160),
                    label = "IOSSegmentTextColor_$index"
                )
                val tagModifier = optionTestTags.getOrNull(index)?.let {
                    Modifier.testTag(it)
                } ?: Modifier

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .minimumInteractiveComponentSize()
                        .clip(AppShapes.Small)
                        .semantics { selected = isSelected }
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.Tab,
                            interactionSource = remember(index) { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!isSelected) {
                                    AppHaptics.selection(view)
                                    onOptionSelected(index)
                                }
                            }
                        )
                        .then(tagModifier)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = IosTextStyles.Subhead.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * iOS-style bottom confirmation action sheet for destructive actions.
 *
 * Built on [LedgerSheet] so it slides up smoothly with [AppMotion] springs, triggers
 * [AppHaptics.warning] when opened, and presents a clear title, concise explanation,
 * full-width red destructive action button, and a separate Cancel button below.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmActionSheet(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    cancelLabel: String = "Cancel",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmTestTag: String? = null,
    cancelTestTag: String? = null
) {
    val view = LocalView.current
    val ledgerColors = LocalLedgerColors.current

    LaunchedEffect(Unit) {
        AppHaptics.warning(view)
    }

    LedgerSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            val confirmInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    AppHaptics.medium(view)
                    onConfirm()
                },
                interactionSource = confirmInteraction,
                shape = AppShapes.Large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ledgerColors.debit,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .pressScale(targetScale = 0.97f, interactionSource = confirmInteraction)
                    .then(confirmTestTag?.let { Modifier.testTag(it) } ?: Modifier)
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.bodyLarge.tabularNumbers(),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val cancelInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    AppHaptics.light(view)
                    onDismiss()
                },
                interactionSource = cancelInteraction,
                shape = AppShapes.Large,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .pressScale(targetScale = 0.97f, interactionSource = cancelInteraction)
                    .then(cancelTestTag?.let { Modifier.testTag(it) } ?: Modifier)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cancelLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
