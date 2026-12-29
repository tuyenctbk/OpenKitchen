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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CulinaryDisplayFontFamily
import com.example.ui.theme.PolishBackgroundDark
import com.example.ui.theme.PolishGoldAccent
import com.example.ui.theme.PolishHeroCardDark
import com.example.ui.theme.PolishPrimaryDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

private data class EmberSeed(
    val xFraction: Float,
    val startYFraction: Float,
    val radiusPx: Float,
    val phase: Float,
    val speed: Float,
    val alpha: Float
)

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.62f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textTranslateY = remember { Animatable(26f) }
    val badgeAlpha = remember { Animatable(0f) }
    val progressFraction = remember { Animatable(0.08f) }
    val focusRequester = remember { FocusRequester() }

    val embers = remember {
        listOf(
            EmberSeed(0.14f, 0.88f, 3.2f, 0.2f, 1.0f, 0.48f),
            EmberSeed(0.24f, 0.72f, 2.4f, 1.1f, 0.85f, 0.36f),
            EmberSeed(0.36f, 0.94f, 4.0f, 2.3f, 1.2f, 0.52f),
            EmberSeed(0.45f, 0.62f, 2.2f, 0.7f, 0.75f, 0.32f),
            EmberSeed(0.57f, 0.90f, 3.6f, 3.0f, 1.1f, 0.50f),
            EmberSeed(0.66f, 0.76f, 2.6f, 1.8f, 0.9f, 0.38f),
            EmberSeed(0.75f, 0.85f, 3.8f, 0.5f, 1.15f, 0.46f),
            EmberSeed(0.84f, 0.68f, 2.5f, 2.6f, 0.82f, 0.35f),
            EmberSeed(0.90f, 0.92f, 3.0f, 1.4f, 1.05f, 0.42f),
            EmberSeed(0.18f, 0.44f, 2.0f, 2.1f, 0.7f, 0.28f),
            EmberSeed(0.80f, 0.38f, 2.2f, 0.9f, 0.72f, 0.30f)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splashPulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    val orbitalRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitalRotation"
    )

    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(8400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counterRotation"
    )

    val emberDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emberDrift"
    )

    val emblemFloat by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblemFloat"
    )

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = LinearEasing)
            )
        }
        launch {
            progressFraction.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 1950, easing = FastOutSlowInEasing)
            )
        }

        delay(260)
        launch {
            textAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
            )
        }
        launch {
            textTranslateY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }

        delay(200)
        launch {
            badgeAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = LinearEasing)
            )
        }

        delay(1700)
        onSplashFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyUp) {
                    onSplashFinished()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSplashFinished
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF42190C),
                        Color(0xFF220E07),
                        PolishBackgroundDark
                    ),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 600.dp
        val medallionSize = if (isWide) 164.dp else 128.dp
        val innerRingSize = if (isWide) 184.dp else 146.dp
        val outerRingSize = if (isWide) 206.dp else 164.dp
        val titleSize = if (isWide) 48.sp else 34.sp
        val subtitleSize = if (isWide) 17.sp else 14.sp

        // Ambient rising golden ember particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            embers.forEach { seed ->
                val progress = (emberDrift * seed.speed + seed.phase) % 1f
                val xWobble = sin((progress * Math.PI * 2.0) + seed.phase).toFloat() * 20f
                val x = size.width * seed.xFraction + xWobble
                val y = size.height * (seed.startYFraction - progress * 0.55f)
                val fade = sin(progress * Math.PI).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = if (seed.radiusPx > 3.0f) {
                        PolishGoldAccent.copy(alpha = seed.alpha * fade)
                    } else {
                        PolishPrimaryDark.copy(alpha = seed.alpha * fade)
                    },
                    radius = seed.radiusPx * (if (isWide) 1.6f else 1.2f),
                    center = Offset(x, y)
                )
            }
        }

        // Ambient Radial Hearth Glow
        Box(
            modifier = Modifier
                .size(if (isWide) 460.dp else 340.dp)
                .scale(pulseGlow)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x4AFF7043),
                            Color(0x2AFFB300),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Dual Counter-Rotating Orbital Rings + Sculpted Medallion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .offset(y = emblemFloat.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(outerRingSize)
                        .rotate(counterRotation)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    PolishPrimaryDark.copy(alpha = 0.25f),
                                    PolishGoldAccent.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Box(
                    modifier = Modifier
                        .size(innerRingSize)
                        .rotate(orbitalRotation)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    PolishGoldAccent.copy(alpha = 0.28f),
                                    PolishGoldAccent,
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                // Golden bezel ring holding the studio-rendered OpenKitchen medallion
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(medallionSize)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFFFE082),
                                    Color(0xFFFFB300),
                                    Color(0xFFD84315)
                                )
                            )
                        )
                        .padding(if (isWide) 4.5.dp else 3.5.dp)
                ) {
                    Surface(
                        color = PolishHeroCardDark,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                color = PolishGoldAccent.copy(alpha = 0.45f),
                                shape = CircleShape
                            ),
                        shadowElevation = 20.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_launcher_foreground_art),
                            contentDescription = stringResource(R.string.splash_logo_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isWide) 32.dp else 26.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = textTranslateY.value.dp)
                    .alpha(textAlpha.value)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = PolishGoldAccent,
                            modifier = Modifier.size(if (isWide) 18.dp else 15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = CulinaryDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSize,
                    letterSpacing = 1.6.sp,
                    color = Color(0xFFFFFBF7)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Delicate golden hairline divider
                Box(
                    modifier = Modifier
                        .width(if (isWide) 140.dp else 96.dp)
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    PolishGoldAccent.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = subtitleSize,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    ),
                    color = PolishGoldAccent.copy(alpha = 0.95f)
                )
            }

            Spacer(modifier = Modifier.height(if (isWide) 36.dp else 30.dp))

            // Smooth Animated Progress Pill
            Surface(
                color = Color(0xCC1E0E08),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .alpha(badgeAlpha.value)
                    .border(
                        width = 1.dp,
                        color = PolishGoldAccent.copy(alpha = 0.38f),
                        shape = RoundedCornerShape(24.dp)
                    ),
                shadowElevation = 8.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(
                        horizontal = if (isWide) 28.dp else 20.dp,
                        vertical = if (isWide) 12.dp else 10.dp
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = PolishGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.splash_loading),
                            fontSize = if (isWide) 12.5.sp else 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            color = Color(0xFFE6D6CE)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isWide) 200.dp else 150.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0x33FFD54F))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction.value)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFC84B26), PolishGoldAccent, Color(0xFFFFF3E0))
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}
