package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.ui.AppHaptics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.components.pressScale
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.delay


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    isCheckingAuth: Boolean,
    isSigningIn: Boolean,
    onSignInWithGoogle: (android.content.Context) -> Unit,
    onSignInWithEmail: (email: String, pass: String) -> Unit,
    onSignUpWithEmail: (email: String, pass: String, name: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit = {},
    onContinueOffline: () -> Unit = {},
    userMessage: String? = null,
    currentLang: AppLanguage = LocalAppLanguage.current
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val isDark = isAppInDarkTheme()
    val ledgerColors = LocalLedgerColors.current
    val accentGreen = MaterialTheme.colorScheme.primary
    val accentGreenStrong = ledgerColors.creditStrong
    val accentGreenLight = ledgerColors.creditContainer
    val pageBackground = MaterialTheme.colorScheme.background
    val cardBackground = MaterialTheme.colorScheme.surface
    val borderGreenGray = restingCardBorderColor(isDark)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val onAccent = MaterialTheme.colorScheme.onPrimary

    // Auth Mode: "SIGN_IN" vs "SIGN_UP"
    var authMode by remember { mutableStateOf("SIGN_IN") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showPrivacyTermsDialog by remember { mutableStateOf(false) }
    var isAgeConfirmed by remember { mutableStateOf(false) }

    // Staggered entrance choreography
    var showHero by remember { mutableStateOf(false) }
    var showCard by remember { mutableStateOf(false) }
    var showFooter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHero = true
        delay(60)
        showCard = true
        delay(70)
        showFooter = true
    }

    // Ambient radial glow behind hero
    val infiniteTransition = rememberInfiniteTransition(label = "heroAura")
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraScale"
    )
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraAlpha"
    )

    val googleBtnInteraction = remember { MutableInteractionSource() }
    val isGooglePressed by googleBtnInteraction.collectIsPressedAsState()
    val googleBtnScale by animateFloatAsState(
        targetValue = if (isGooglePressed) 0.96f else 1.0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 500f),
        label = "googleBtnScale"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentGreen.copy(alpha = auraAlpha * 0.5f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.18f),
                        radius = size.minDimension * 0.65f * auraScale
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.18f),
                    radius = size.minDimension * 0.65f * auraScale
                )
            },
        color = pageBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ============================================================
            // 1. HERO SECTION: BRAND HEADER (NO UNNECESSARY FEATURE TAGS)
            // ============================================================
            AnimatedVisibility(
                visible = showHero,
                enter = fadeIn(tween(240)) + slideInVertically(
                    initialOffsetY = { -it / 4 },
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
                ) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .graphicsLayer {
                                    scaleX = auraScale
                                    scaleY = auraScale
                                }
                                .clip(CircleShape)
                                .background(accentGreen.copy(alpha = 0.10f))
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_app_logo),
                            contentDescription = "LedgerMate Logo",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(68.dp)
                        )
                    }

                    Text(
                        text = "LedgerMate",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        letterSpacing = (-0.5).sp
                    )

                    Text(
                        text = AppStrings.signInToLedger(currentLang),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // ============================================================
            // 2. AUTHENTICATION CARD: GOOGLE SIGN-IN + EMAIL & PASSWORD
            // ============================================================
            AnimatedVisibility(
                visible = showCard,
                enter = fadeIn(tween(260)) + slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 360f)
                )
            ) {
                Card(
                    shape = AppShapes.XLarge,
                    colors = CardDefaults.cardColors(containerColor = cardBackground),
                    border = BorderStroke(0.5.dp, borderGreenGray),
                    elevation = CardDefaults.cardElevation(defaultElevation = CardElevations.Resting),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1-Tap Google Sign-In Button
                        Button(
                            onClick = {
                                AppHaptics.light(view)
                                onSignInWithGoogle(context)
                            },
                            enabled = !isSigningIn && !isCheckingAuth,
                            interactionSource = googleBtnInteraction,
                            shape = AppShapes.Large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentGreen,
                                contentColor = onAccent,
                                disabledContainerColor = accentGreen.copy(alpha = 0.55f),
                                disabledContentColor = onAccent
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 1.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .graphicsLayer {
                                    scaleX = googleBtnScale
                                    scaleY = googleBtnScale
                                }
                                .testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = onAccent
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Connecting...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        GoogleLogoIcon(modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Continue with Google",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp
                                )
                            }
                        }

                        // Subtle Divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HairlineDivider(
                                modifier = Modifier.weight(1f),
                                color = borderGreenGray
                            )
                            Text(
                                text = "or with email",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = textSecondary
                            )
                            HairlineDivider(
                                modifier = Modifier.weight(1f),
                                color = borderGreenGray
                            )
                        }

                        // Mode Switcher: Sign In vs Create Account
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(AppShapes.Medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val isSignInMode = authMode == "SIGN_IN"
                            val activeSegmentBg = if (isDark) ledgerColors.surfaceLevel3 else cardBackground
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(AppShapes.Small)
                                    .background(if (isSignInMode) activeSegmentBg else Color.Transparent)
                                    .pressScale(targetScale = 0.96f)
                                    .clickable {
                                        AppHaptics.selection(view)
                                        authMode = "SIGN_IN"
                                    }
                                    .testTag("tab_switch_sign_in"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sign In",
                                    fontSize = 13.sp,
                                    fontWeight = if (isSignInMode) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSignInMode) accentGreenStrong else textSecondary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(AppShapes.Small)
                                    .background(if (!isSignInMode) activeSegmentBg else Color.Transparent)
                                    .pressScale(targetScale = 0.96f)
                                    .clickable {
                                        AppHaptics.selection(view)
                                        authMode = "SIGN_UP"
                                    }
                                    .testTag("tab_switch_sign_up"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Create Account",
                                    fontSize = 13.sp,
                                    fontWeight = if (!isSignInMode) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (!isSignInMode) accentGreenStrong else textSecondary
                                )
                            }
                        }

                        // Optional Name field (Only shown for Sign Up)
                        AnimatedVisibility(
                            visible = authMode == "SIGN_UP",
                            enter = expandVertically(spring(dampingRatio = 0.8f)) + fadeIn(tween(180)),
                            exit = shrinkVertically(spring(dampingRatio = 0.8f)) + fadeOut(tween(140))
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Your Name (optional)") },
                                placeholder = { Text("e.g. John Doe") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = textSecondary)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                shape = AppShapes.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_name_input")
                            )
                        }

                        // Email Field
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Email Address") },
                            placeholder = { Text("name@example.com") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Email, contentDescription = null, tint = textSecondary)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = AppShapes.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input")
                        )

                        // Password Field
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("Password") },
                            placeholder = { Text("Minimum 6 characters") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = textSecondary)
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = textSecondary
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (authMode == "SIGN_IN") {
                                        onSignInWithEmail(emailInput, passwordInput)
                                    } else if (isAgeConfirmed) {
                                        onSignUpWithEmail(emailInput, passwordInput, nameInput)
                                    }
                                }
                            ),
                            shape = AppShapes.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )

                        // Forgot Password Link (Only in Sign In mode)
                        if (authMode == "SIGN_IN") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentGreenStrong,
                                    modifier = Modifier
                                        .clickable { showForgotPasswordDialog = true }
                                        .padding(vertical = 2.dp)
                                        .testTag("login_forgot_password_link")
                                )
                            }
                        }

                        // Inline Error / Diagnostic Banner
                        val isTrueError = !isSigningIn &&
                            !userMessage.isNullOrBlank() &&
                            !userMessage.equals("Signed out", ignoreCase = true) &&
                            !userMessage.startsWith("Signed in", ignoreCase = true) &&
                            !userMessage.startsWith("Password reset link sent", ignoreCase = true)

                        if (isTrueError && userMessage != null) {
                            Surface(
                                shape = AppShapes.Medium,
                                color = ledgerColors.debitContainer,
                                border = BorderStroke(0.5.dp, ledgerColors.debit.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = ledgerColors.debitStrong,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = userMessage,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ledgerColors.debitStrong,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        } else if (!userMessage.isNullOrBlank() && userMessage.startsWith("Password reset link sent", ignoreCase = true)) {
                            Surface(
                                shape = AppShapes.Medium,
                                color = accentGreenLight,
                                border = BorderStroke(0.5.dp, accentGreen.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = userMessage,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = accentGreenStrong,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (authMode == "SIGN_UP") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AppShapes.Small)
                                    .clickable { isAgeConfirmed = !isAgeConfirmed }
                                    .padding(vertical = 2.dp)
                                    .testTag("login_age_confirm_row")
                            ) {
                                Checkbox(
                                    checked = isAgeConfirmed,
                                    onCheckedChange = { isAgeConfirmed = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accentGreen,
                                        uncheckedColor = textSecondary
                                    )
                                )
                                Text(
                                    text = "I confirm I am 18+ years old and agree to the Privacy Policy & Terms",
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        // Submit Button for Email / Password
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                AppHaptics.light(view)
                                if (authMode == "SIGN_IN") {
                                    onSignInWithEmail(emailInput, passwordInput)
                                } else {
                                    onSignUpWithEmail(emailInput, passwordInput, nameInput)
                                }
                            },
                            enabled = !isSigningIn &&
                                !isCheckingAuth &&
                                emailInput.isNotBlank() &&
                                passwordInput.isNotBlank() &&
                                (authMode == "SIGN_IN" || isAgeConfirmed),
                            shape = AppShapes.Large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = textPrimary,
                                contentColor = cardBackground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pressScale(targetScale = 0.96f)
                                .testTag("login_submit_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = cardBackground
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (authMode == "SIGN_IN") "Signing in..." else "Creating account...",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = if (authMode == "SIGN_IN") "Sign In with Email" else "Create Account",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ============================================================
            // 3. OFFLINE / GUEST CONTINUATION FLOW
            // ============================================================
            AnimatedVisibility(
                visible = showFooter,
                enter = fadeIn(tween(280)) + slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            AppHaptics.light(view)
                            onContinueOffline()
                        },
                        shape = AppShapes.Large,
                        border = BorderStroke(0.5.dp, borderGreenGray),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = cardBackground,
                            contentColor = textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressScale(targetScale = 0.96f)
                            .testTag("login_continue_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = accentGreenStrong
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppStrings.continueOffline(currentLang),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                    }

                    Text(
                        text = "Data stays on this device — you can sign in anytime in Settings",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Privacy Policy & Terms of Use",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentGreenStrong,
                        modifier = Modifier
                            .clickable { showPrivacyTermsDialog = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("login_privacy_terms_link")
                    )
                }
            }
        }
    }

    // Password Reset Dialog
    if (showForgotPasswordDialog) {
        var resetEmail by remember { mutableStateOf(emailInput) }
        Dialog(onDismissRequest = { showForgotPasswordDialog = false }) {
            Surface(
                shape = AppShapes.XLarge,
                color = elevatedSurfaceColor(isDark),
                border = restingCardBorder(isDark),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .softCardShadow(
                        isDark = isDark,
                        shape = AppShapes.XLarge,
                        elevation = CardElevations.Modal
                    )
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Reset Password",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = "Enter your registered email address and we'll send you a password reset link.",
                        fontSize = 13.sp,
                        color = textSecondary,
                        lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = AppShapes.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showForgotPasswordDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (resetEmail.isNotBlank()) {
                                    onSendPasswordReset(resetEmail.trim())
                                    showForgotPasswordDialog = false
                                }
                            },
                            enabled = resetEmail.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentGreen,
                                contentColor = onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Send Link")
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyTermsDialog) {
        com.example.ui.components.PrivacyPolicyAndTermsDialog(
            onDismiss = { showPrivacyTermsDialog = false },
            isDark = isDark
        )
    }
}
