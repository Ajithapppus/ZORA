package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.SomnaAuthManager
import com.example.ui.components.CreatedByFooter
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.ZoraAnimatedLogoMedallion
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SomnaSplashScreen() {
    val logoScale = remember { Animatable(0.42f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringSweep = remember { Animatable(0f) }
    val titleProgress = remember { Animatable(0f) }
    val launchBarProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 360))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            ringSweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1150, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(220L)
            titleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(180L)
            launchBarProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1280, easing = FastOutSlowInEasing)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_moon")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "moon_pulse"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "moon_glow"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_orbit_angle"
    )

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) { metrics ->
        val minDim = minOf(metrics.availableWidth, metrics.availableHeight)
        val haloSize = (minDim * 0.38f).coerceIn(112.dp, 168.dp)
        val logoSize = haloSize * 0.72f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("somna_splash_screen"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(metrics.horizontalPadding)
            ) {
                val primaryPurple = SomnaPrimaryPurple
                val recoveryTeal = SomnaRecoveryTeal
                val borderColor = SomnaBorder
                Box(
                    modifier = Modifier
                        .size(haloSize)
                        .graphicsLayer {
                            val combinedScale = logoScale.value * pulse
                            scaleX = combinedScale
                            scaleY = combinedScale
                            alpha = logoAlpha.value
                        }
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryPurple.copy(alpha = 0.30f * glowAlpha),
                                    recoveryTeal.copy(alpha = 0.12f * glowAlpha),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val outerStroke = 3.5.dp.toPx()
                        val innerStroke = 2.dp.toPx()
                        val outerInset = outerStroke / 2f + 2.dp.toPx()
                        val outerSize = Size(size.width - outerInset * 2f, size.height - outerInset * 2f)
                        drawArc(
                            color = borderColor.copy(alpha = 0.45f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(outerInset, outerInset),
                            size = outerSize,
                            style = Stroke(width = outerStroke)
                        )
                        val sweep = 360f * ringSweep.value
                        if (sweep > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        primaryPurple,
                                        recoveryTeal,
                                        primaryPurple
                                    )
                                ),
                                startAngle = -90f + orbitAngle * 0.35f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(outerInset, outerInset),
                                size = outerSize,
                                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                            )
                        }
                        val innerInset = outerInset + 8.dp.toPx()
                        val innerSize = Size(size.width - innerInset * 2f, size.height - innerInset * 2f)
                        if (innerSize.width > 0f && ringSweep.value > 0.05f) {
                            drawArc(
                                color = recoveryTeal.copy(alpha = 0.72f),
                                startAngle = 90f - orbitAngle * 0.5f,
                                sweepAngle = (220f * ringSweep.value).coerceAtMost(220f),
                                useCenter = false,
                                topLeft = Offset(innerInset, innerInset),
                                size = innerSize,
                                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFEFEFE),
                        modifier = Modifier.size(logoSize)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.zora_brand_logo),
                            contentDescription = "ZORA Brand Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (metrics.isShortHeight) 14.dp else 22.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleProgress.value
                        translationY = (1f - titleProgress.value) * 20.dp.toPx()
                    }
                ) {
                    Text(
                        text = "ZORA",
                        style = MaterialTheme.typography.displayMedium,
                        color = SomnaTextPrimary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = MaterialTheme.typography.displayMedium.letterSpacing
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.somna_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SomnaTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(0.9f)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Canvas(
                        modifier = Modifier
                            .width(136.dp)
                            .height(5.dp)
                    ) {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = borderColor.copy(alpha = 0.55f),
                            cornerRadius = radius,
                            size = size
                        )
                        val fillWidth = (size.width * launchBarProgress.value).coerceAtLeast(0f)
                        if (fillWidth > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(primaryPurple, recoveryTeal)
                                ),
                                cornerRadius = radius,
                                size = Size(fillWidth, size.height)
                            )
                        }
                    }
                }
            }

            CreatedByFooter(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = metrics.horizontalPadding, vertical = 18.dp)
                    .alpha(titleProgress.value)
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit
) {
    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (metrics.useTwoPane) {
                Row(
                    modifier = Modifier
                        .widthIn(max = metrics.maxContentWidth)
                        .fillMaxSize()
                        .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        WelcomeBrandHeader()
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, SomnaBorder),
                            color = SomnaSecondaryBg
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_somna_aurora_1795427483484),
                                contentDescription = "ZORA Rose Aurora",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(metrics.heroBannerHeight.coerceIn(130.dp, 220.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.somna_tagline),
                            style = MaterialTheme.typography.headlineLarge,
                            color = SomnaTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Automatic nighttime rest detection, Health Connect recovery insights, and uplifting morning motivation — with zero bedtime buttons to press.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SomnaTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        WelcomeHighlightsCard(cardPadding = metrics.cardPadding)
                        WelcomeActionButtons(onGetStarted = onGetStarted, onLogin = onLogin)
                        CreatedByFooter(modifier = Modifier.padding(top = 6.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        WelcomeBrandHeader()
                        Spacer(modifier = Modifier.height(if (metrics.isShortHeight) 14.dp else 20.dp))

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, SomnaBorder),
                            color = SomnaSecondaryBg
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_somna_aurora_1795427483484),
                                contentDescription = "ZORA Rose Aurora",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(metrics.heroBannerHeight),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.height(if (metrics.isShortHeight) 16.dp else 24.dp))

                        Text(
                            text = stringResource(R.string.somna_tagline),
                            style = if (metrics.isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            color = SomnaTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Automatic nighttime rest detection, Health Connect recovery insights, and uplifting morning motivation — with zero bedtime buttons to press.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SomnaTextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        WelcomeHighlightsCard(cardPadding = metrics.cardPadding)
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        WelcomeActionButtons(onGetStarted = onGetStarted, onLogin = onLogin)
                        CreatedByFooter(modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeBrandHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ZoraAnimatedLogoMedallion(
            logoSize = 44.dp,
            contentDescription = "ZORA Logo",
            enableFloat = false,
            continuousAnimation = false
        )
        Text(
            text = "ZORA",
            style = MaterialTheme.typography.headlineMedium,
            color = SomnaTextPrimary
        )
    }
}

@Composable
private fun WelcomeHighlightsCard(cardPadding: androidx.compose.ui.unit.Dp) {
    SomnaGlowCard(
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.12f,
        contentPadding = cardPadding
    ) {
        WelcomeFeatureRow(
            icon = Icons.Rounded.Bedtime,
            tint = SomnaPrimaryPurple,
            title = "Automatic Inactivity Detection",
            subtitle = "Detects your last phone screen-off at night and morning wake activity."
        )
        Spacer(modifier = Modifier.height(14.dp))
        WelcomeFeatureRow(
            icon = Icons.Rounded.FavoriteBorder,
            tint = SomnaRecoveryTeal,
            title = "Recovery & Health Connect",
            subtitle = "Syncs verified sleep stages, HRV, and resting heart rate from your watch."
        )
        Spacer(modifier = Modifier.height(14.dp))
        WelcomeFeatureRow(
            icon = Icons.Rounded.AutoAwesome,
            tint = SomnaPrimaryPurple,
            title = "Personalized Morning Motivation",
            subtitle = "Supportive, non-judgmental guidance tailored to each morning report."
        )
    }
}

@Composable
private fun WelcomeActionButtons(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onGetStarted,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("welcome_get_started_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaPrimaryPurple,
                contentColor = SomnaOnAccent
            )
        ) {
            Text(
                text = stringResource(R.string.welcome_get_started),
                style = MaterialTheme.typography.labelLarge
            )
        }

        OutlinedButton(
            onClick = onLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("welcome_login_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            Text(
                text = "I already have an account",
                style = MaterialTheme.typography.labelLarge,
                color = SomnaTextPrimary
            )
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = SomnaTextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SomnaTextSecondary)
        }
    }
}

@Composable
fun AuthScreen(
    isRegistrationIntent: Boolean,
    onBackToWelcome: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        SomnaAuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val triggerGoogleSignIn = {
                errorMessage = null
                isLoading = true
                SomnaAuthManager.onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isLoading = false
                    }
                )
            }

            if (metrics.useTwoPane) {
                Row(
                    modifier = Modifier
                        .widthIn(max = metrics.maxContentWidth)
                        .fillMaxSize()
                        .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuthHeaderBlock(
                            isRegistrationIntent = isRegistrationIntent,
                            logoSize = 72.dp,
                            isAuthenticating = isLoading
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        AuthPrivacyCard(cardPadding = metrics.cardPadding)
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (errorMessage != null) {
                            AuthErrorBanner(errorMessage!!)
                        }
                        AuthActionButtons(
                            isLoading = isLoading,
                            onSignInClick = triggerGoogleSignIn,
                            onBackToWelcome = onBackToWelcome
                        )
                        CreatedByFooter(modifier = Modifier.padding(top = 6.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AuthHeaderBlock(
                            isRegistrationIntent = isRegistrationIntent,
                            logoSize = if (metrics.isShortHeight) 64.dp else 84.dp,
                            isAuthenticating = isLoading
                        )
                        Spacer(modifier = Modifier.height(if (metrics.isShortHeight) 16.dp else 26.dp))
                        AuthPrivacyCard(cardPadding = metrics.cardPadding)

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            AuthErrorBanner(errorMessage!!)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuthActionButtons(
                            isLoading = isLoading,
                            onSignInClick = triggerGoogleSignIn,
                            onBackToWelcome = onBackToWelcome
                        )
                        CreatedByFooter(modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthHeaderBlock(
    isRegistrationIntent: Boolean,
    logoSize: androidx.compose.ui.unit.Dp,
    isAuthenticating: Boolean = false
) {
    val headerFade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(140L)
        headerFade.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    ZoraAnimatedLogoMedallion(
        logoSize = logoSize,
        contentDescription = "ZORA Logo",
        isAuthenticating = isAuthenticating,
        enableFloat = true,
        modifier = Modifier.testTag("auth_zora_animated_logo")
    )
    Spacer(modifier = Modifier.height(14.dp))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            alpha = headerFade.value
            translationY = (1f - headerFade.value) * 14.dp.toPx()
        }
    ) {
        Text(
            text = if (isRegistrationIntent) "Create Your ZORA Cloud" else "Welcome Back to ZORA",
            style = MaterialTheme.typography.headlineLarge,
            color = SomnaTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Sign in securely with Google to sync your sleep reports, recovery trends, and achievements across devices.",
            style = MaterialTheme.typography.bodyMedium,
            color = SomnaTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AuthPrivacyCard(cardPadding: androidx.compose.ui.unit.Dp) {
    SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.12f, contentPadding = cardPadding) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = SomnaRecoveryTeal
            )
            Text(
                text = "Zero-Trust Private Sleep Vault",
                style = MaterialTheme.typography.titleMedium,
                color = SomnaTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Your phone activity timestamps and Health Connect biometrics stay isolated under your encrypted account. ZORA never records audio or video.",
            style = MaterialTheme.typography.bodySmall,
            color = SomnaTextSecondary
        )
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SomnaSoftRose.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = SomnaSoftRose,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun AuthActionButtons(
    isLoading: Boolean,
    onSignInClick: () -> Unit,
    onBackToWelcome: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onSignInClick,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaPrimaryPurple,
                contentColor = SomnaOnAccent
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = SomnaOnAccent,
                    strokeWidth = 2.5.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.sign_in_with_google),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        OutlinedButton(
            onClick = onBackToWelcome,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("auth_back_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SomnaBorder)
        ) {
            Text(
                text = "Back",
                style = MaterialTheme.typography.labelLarge,
                color = SomnaTextSecondary
            )
        }
    }
}
