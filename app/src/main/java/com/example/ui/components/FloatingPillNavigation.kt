package com.example.ui.components

import com.example.ui.theme.StatusEmerald
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import com.example.ui.AppHaptics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.CompositingStrategy
import com.example.ui.theme.AppShapes
import com.example.ui.theme.CardElevations
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InsetGroup
import com.example.ui.theme.SpringMotion
import com.example.ui.theme.softCardShadow

@Immutable
data class NavigationTabItem(
    val title: String,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector,
    val contentDescription: String
)

/**
 * Premium Floating Navigation Container combining the pill-shaped tab menu
 * with an active "Ball Movement" indicator and a contextual Floating Action Button (+).
 * Isolated in its own offscreen hardware layer so scrolling lists underneath never trigger dock re-renders.
 */
@Composable
fun FloatingPillNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit,
    isDarkMode: Boolean = false,
    isExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 12.dp, end = 12.dp)
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Floating Pill Navigation Bar
            FloatingPillNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                isDarkMode = isDarkMode
            )

            // Contextual Action Button (+) - always visible across all tabs
            ContextualActionFab(
                activeTab = selectedTab,
                isDarkMode = isDarkMode,
                isExpanded = isExpanded,
                onClick = onFabClick
            )
        }
    }
}

/**
 * High-Performance Frosted Translucent Dock with Dynamic Active Label Expansion,
 * Reflective Specular Rim, Static Diffuse Shadow, and Offscreen Hardware Layer Isolation.
 */
@Composable
fun FloatingPillNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    isDarkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val darkActive = isDarkMode
    val currentLang = com.example.ui.i18n.LocalAppLanguage.current

    val tabs = remember(currentLang) {
        listOf(
            NavigationTabItem(com.example.ui.i18n.AppStrings.navItems(currentLang), Icons.Outlined.Inventory2, Icons.Filled.Inventory2, com.example.ui.i18n.AppStrings.navItems(currentLang)),
            NavigationTabItem(com.example.ui.i18n.AppStrings.navCustomers(currentLang), Icons.Outlined.PeopleOutline, Icons.Filled.People, com.example.ui.i18n.AppStrings.navCustomers(currentLang)),
            NavigationTabItem(com.example.ui.i18n.AppStrings.navInvoices(currentLang), Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Filled.ReceiptLong, com.example.ui.i18n.AppStrings.navInvoices(currentLang)),
            NavigationTabItem(com.example.ui.i18n.AppStrings.navSettings(currentLang), Icons.Outlined.Settings, Icons.Filled.Settings, com.example.ui.i18n.AppStrings.navSettings(currentLang))
        )
    }

    val inactiveTabWidth = 62.dp
    val activeTabWidth = 78.dp
    val tabSlotHeight = 52.dp
    val pillPadding = 4.dp

    // Swipe Gesture State
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val bounceX = remember { Animatable(0f) }
    val thresholdPx = remember(density) { with(density) { 42.dp.toPx() } }

    // Live preview index during swipe
    val visualActiveTab = remember(selectedTab, dragAccumulator, thresholdPx) {
        val halfThreshold = thresholdPx * 0.4f
        when {
            dragAccumulator < -halfThreshold && selectedTab < tabs.lastIndex -> selectedTab + 1
            dragAccumulator > halfThreshold && selectedTab > 0 -> selectedTab - 1
            else -> selectedTab
        }
    }

    // Translucent hairline rim (0.5dp) using shared specular border helper
    val specularRimBorder = remember(darkActive) {
        BorderStroke(
            width = 0.5.dp,
            brush = getGlassSpecularBorderBrush(darkActive)
        )
    }

    // Translucent surface (0.90 alpha light / 0.92 alpha dark) without blur library
    val containerColor = getGlassSurfaceColor(isDarkMode = darkActive)

    Surface(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                translationX = bounceX.value
            }
            .softCardShadow(
                isDark = darkActive,
                shape = CircleShape,
                elevation = CardElevations.Floating
            )
            .border(
                border = specularRimBorder,
                shape = CircleShape
            )
            .pointerInput(selectedTab) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccumulator = 0f
                    },
                    onDragEnd = {
                        if (bounceX.value != 0f) {
                            coroutineScope.launch {
                                bounceX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = AppMotion.standardSpec(reducedMotion)
                                )
                            }
                        } else {
                            if (dragAccumulator < -thresholdPx && selectedTab < tabs.lastIndex) {
                                AppHaptics.light(view)
                                onTabSelected(selectedTab + 1)
                            } else if (dragAccumulator > thresholdPx && selectedTab > 0) {
                                AppHaptics.light(view)
                                onTabSelected(selectedTab - 1)
                            }
                        }
                        dragAccumulator = 0f
                    },
                    onDragCancel = {
                        if (bounceX.value != 0f) {
                            coroutineScope.launch {
                                bounceX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = AppMotion.standardSpec(reducedMotion)
                                )
                            }
                        }
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val isAtLeftBoundary = selectedTab == 0 && dragAmount > 0
                        val isAtRightBoundary = selectedTab == tabs.lastIndex && dragAmount < 0

                        if (isAtLeftBoundary || isAtRightBoundary) {
                            coroutineScope.launch {
                                val currentBounce = bounceX.value
                                val resisted = currentBounce + (dragAmount * 0.22f)
                                bounceX.snapTo(resisted.coerceIn(-30f, 30f))
                            }
                        } else {
                            dragAccumulator += dragAmount
                        }
                    }
                )
            }
            .clip(CircleShape),
        color = containerColor,
        shape = CircleShape
    ) {
        val ledgerColors = com.example.ui.theme.LocalLedgerColors.current
        val activeBgColor = ledgerColors.creditContainer
        val activeBorder = BorderStroke(
            0.5.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = if (darkActive) 0.30f else 0.28f)
        )
        val activeColor = ledgerColors.creditStrong
        val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

        // Liquid sliding active pill horizontal offset (animated in GPU graphicsLayer, zero layout recomposition)
        val targetPillOffsetPx = with(density) { ((inactiveTabWidth + 2.dp) * visualActiveTab).toPx() }
        val animatedPillOffsetPx = animateFloatAsState(
            targetValue = targetPillOffsetPx,
            animationSpec = AppMotion.standardSpec(reducedMotion),
            label = "liquidPillOffset"
        )

        Box(
            modifier = Modifier
                .padding(pillPadding)
                .height(tabSlotHeight)
        ) {
            // Gliding Liquid Pill Indicator
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = animatedPillOffsetPx.value
                    }
                    .width(activeTabWidth)
                    .height(tabSlotHeight)
                    .clip(CircleShape)
                    .background(activeBgColor, CircleShape)
                    .border(activeBorder, CircleShape)
            )

            Row(
                modifier = Modifier.height(tabSlotHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = visualActiveTab == index

                    val targetWidth = if (isSelected) activeTabWidth else inactiveTabWidth
                    val animatedWidth by animateDpAsState(
                        targetValue = targetWidth,
                        animationSpec = AppMotion.standardDpSpec(reducedMotion),
                        label = "tabWidth_${tab.title}"
                    )

                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val tabScale = animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.93f
                            isSelected -> 1.0f
                            else -> 0.98f
                        },
                        animationSpec = AppMotion.pressSpec(reducedMotion),
                        label = "tabPressScale"
                    )

                    val iconPopScale = animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1.0f,
                        animationSpec = AppMotion.standardSpec(reducedMotion),
                        label = "iconPopScale_${tab.title}"
                    )

                    val iconLiftY = animateFloatAsState(
                        targetValue = if (isSelected) -1.5f else 0f,
                        animationSpec = AppMotion.standardSpec(reducedMotion),
                        label = "iconLiftY_${tab.title}"
                    )

                    Box(
                        modifier = Modifier
                            .width(animatedWidth)
                            .height(tabSlotHeight)
                            .graphicsLayer {
                                val s = tabScale.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (selectedTab != index) {
                                    AppHaptics.light(view)
                                    onTabSelected(index)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.filledIcon else tab.outlinedIcon,
                                contentDescription = tab.contentDescription,
                                tint = if (isSelected) activeColor else inactiveColor,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        val s = iconPopScale.value
                                        scaleX = s
                                        scaleY = s
                                        translationY = iconLiftY.value
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.title,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) activeColor else inactiveColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Contextual Floating Action Button with Refined Accent Color,
 * Specular Rim, Subtle Elevation, and Tactile Spring Feedback.
 */
@Composable
fun ContextualActionFab(
    activeTab: Int,
    isDarkMode: Boolean = false,
    isExpanded: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val darkActive = isDarkMode

    // Tactile micro-interaction: scale(0.92) with AppMotion.Press spring
    val fabScale = animateFloatAsState(
        targetValue = if (isPressed) 0.92f else if (isExpanded) 1.04f else 1.0f,
        animationSpec = AppMotion.pressSpec(reducedMotion),
        label = "appleFabTactileScale"
    )

    // Rotation angle for FAB '+' icon when speed dial is expanded or tab changes
    val rotationAngle = animateFloatAsState(
        targetValue = if (isExpanded && activeTab != 3) 135f else (activeTab * 90f),
        animationSpec = AppMotion.standardSpec(reducedMotion),
        label = "fabRotation"
    )

    // Subtle 0.5dp rim for FAB (faint 8% white border in dark mode)
    val fabSpecularBorder = BorderStroke(
        0.5.dp,
        if (darkActive) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = fabScale.value
                scaleX = s
                scaleY = s
            }
            .size(50.dp)
            .softCardShadow(
                isDark = darkActive,
                shape = CircleShape,
                elevation = CardElevations.Floating
            )
            .border(
                border = fabSpecularBorder,
                shape = CircleShape
            )
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    AppHaptics.light(view)
                    onClick()
                }
            )
            .testTag("contextual_action_fab"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = "Quick Add Action",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    rotationZ = rotationAngle.value
                }
        )
    }
}

/**
 * Contextual modal popup for the 'Ledger' tab, allowing the user to select
 * between recording a transaction/entry or adding a new customer/person.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionOrPersonSheet(
    onDismiss: () -> Unit,
    onAddTransaction: () -> Unit,
    onAddPerson: () -> Unit,
    onGenerateReceipt: () -> Unit = {}
) {
    BackHandler { onDismiss() }

    LedgerSheet(
        onDismissRequest = onDismiss,
        containerColor = com.example.ui.theme.elevatedSurfaceColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "Add Entry",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            InsetGroup(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                // Option 1: Record Transaction / Payment
                val txnOptionInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cardPressScale(interactionSource = txnOptionInteraction)
                        .clickable(
                            interactionSource = txnOptionInteraction,
                            indication = null
                        ) {
                            onDismiss()
                            onAddTransaction()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Receipt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Transaction",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                HairlineDivider(startIndent = 80.dp)

                // Option 2: Add New Customer / Party
                val personOptionInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cardPressScale(interactionSource = personOptionInteraction)
                        .clickable(
                            interactionSource = personOptionInteraction,
                            indication = null
                        ) {
                            onDismiss()
                            onAddPerson()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ledgerColors = com.example.ui.theme.LocalLedgerColors.current
                    Surface(
                        shape = CircleShape,
                        color = ledgerColors.creditContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PersonAdd,
                                contentDescription = null,
                                tint = ledgerColors.creditStrong,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Customer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                HairlineDivider(startIndent = 80.dp)

                // Option 3: Generate Receipt / Invoice
                val receiptOptionInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cardPressScale(interactionSource = receiptOptionInteraction)
                        .clickable(
                            interactionSource = receiptOptionInteraction,
                            indication = null
                        ) {
                            onDismiss()
                            onGenerateReceipt()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Generate Receipt",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
