package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CallMade
import androidx.compose.material.icons.outlined.CallReceived
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.ui.AppHaptics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.ui.theme.AppShapes
import com.example.ui.theme.CardElevations
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.restingCardBorder
import com.example.ui.theme.softCardShadow
import com.example.ui.theme.elevatedSurfaceColor

/**
 * Expandable Speed-Dial FAB for LedgerMate.
 * Animates 3 mini-FABs upward with label chips on tap.
 */
@Composable
fun ExpandableSpeedDialFab(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddCustomerClick: () -> Unit,
    onAddSaleClick: () -> Unit,
    onAddDepositClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // System Back Handler to collapse menu
    if (isExpanded) {
        BackHandler {
            onToggleExpand()
        }
    }

    // Staggered visibility for mini-FAB items
    var item1Visible by remember { mutableStateOf(false) } // Add Customer
    var item2Visible by remember { mutableStateOf(false) } // Add Sale
    var item3Visible by remember { mutableStateOf(false) } // Add Deposit

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            item3Visible = true // Add Deposit pops up first (closest to main FAB)
            delay(45)
            item2Visible = true // Add Sale
            delay(45)
            item1Visible = true // Add Customer (topmost)
        } else {
            item1Visible = false
            item2Visible = false
            item3Visible = false
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomEnd
    ) {
        // Fullscreen Scrim Backdrop when expanded
        if (isExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onToggleExpand()
                    }
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(end = 16.dp, bottom = 80.dp)
        ) {
            // 1. Add Customer (Topmost Mini-FAB)
            AnimatedSpeedDialRow(
                visible = item1Visible,
                label = "Add Customer",
                icon = Icons.Outlined.PersonAdd,
                testTag = "speed_dial_add_customer",
                onClick = {
                    onToggleExpand()
                    onAddCustomerClick()
                }
            )

            // 2. Add Sale (Middle Mini-FAB)
            AnimatedSpeedDialRow(
                visible = item2Visible,
                label = "Add Sale",
                icon = Icons.Outlined.CallMade,
                testTag = "speed_dial_add_sale",
                onClick = {
                    onToggleExpand()
                    onAddSaleClick()
                }
            )

            // 3. Add Deposit (Bottom Mini-FAB)
            AnimatedSpeedDialRow(
                visible = item3Visible,
                label = "Add Deposit",
                icon = Icons.Outlined.CallReceived,
                testTag = "speed_dial_add_deposit",
                onClick = {
                    onToggleExpand()
                    onAddDepositClick()
                }
            )
        }
    }
}

@Composable
private fun AnimatedSpeedDialRow(
    visible: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = AppMotion.standardIntOffsetSpec(reducedMotion)
        ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 160)) + scaleIn(
            initialScale = 0.85f,
            animationSpec = AppMotion.standardSpec(reducedMotion)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = AppMotion.standardIntOffsetSpec(reducedMotion)
        ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150)) + scaleOut(
            targetScale = 0.85f,
            animationSpec = AppMotion.standardSpec(reducedMotion)
        )
    ) {
        val isDark = isAppInDarkTheme()
        val chipInteraction = remember { MutableInteractionSource() }
        val fabInteraction = remember { MutableInteractionSource() }
        val floatingBg = elevatedSurfaceColor(isDark)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Label Chip (Floating Pill with Soft Shadow in light / subtle border in dark)
            Surface(
                shape = AppShapes.Medium,
                color = floatingBg,
                border = restingCardBorder(isDark = isDark),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .softCardShadow(
                        isDark = isDark,
                        shape = AppShapes.Medium,
                        elevation = CardElevations.Floating
                    )
                    .pressScale(
                        targetScale = 0.94f,
                        interactionSource = chipInteraction,
                        pressedAlpha = 0.85f
                    )
                    .clip(AppShapes.Medium)
                    .clickable(
                        interactionSource = chipInteraction,
                        indication = null
                    ) {
                        AppHaptics.light(view)
                        onClick()
                    }
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }

            // Mini-FAB (44dp Circle with Accent Green Icon)
            Surface(
                shape = CircleShape,
                color = floatingBg,
                border = restingCardBorder(isDark = isDark),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .size(44.dp)
                    .softCardShadow(
                        isDark = isDark,
                        shape = CircleShape,
                        elevation = CardElevations.Floating
                    )
                    .pressScale(
                        targetScale = 0.92f,
                        interactionSource = fabInteraction
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = null
                    ) {
                        AppHaptics.light(view)
                        onClick()
                    }
                    .testTag(testTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
