package com.example.phyulay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppLaunchWithAnimation(
    isLoggedIn: Boolean,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val screenHeightPx = with(density) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }

    // 1f = hidden, 0f = fully shown
    val revealProgress = remember { Animatable(1f) }
    val splashAlpha = remember { Animatable(1f) }
    val dividerWidth = remember { Animatable(0f) }

    var typedMain by remember { mutableStateOf("") }
    var typedSub by remember { mutableStateOf("") }
    var showSplashStage by remember { mutableStateOf(true) }
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            revealProgress.snapTo(1f)
            splashAlpha.snapTo(1f)
            dividerWidth.snapTo(0f)

            delay(300)

            // 1) Type "Phyu Lay"
            val mainText = "Phyu Lay"
            for (i in mainText.indices) {
                typedMain = mainText.substring(0, i + 1)
                delay(95)
            }

            delay(140)

            // 2) Type "SHOE SHOP"
            val subText = "SHOE SHOP"
            for (i in subText.indices) {
                typedSub = subText.substring(0, i + 1)
                delay(70)
            }

            // 3) Expand gold divider
            delay(60)
            launch {
                dividerWidth.animateTo(
                    targetValue = 140f,
                    animationSpec = tween(450, easing = FastOutSlowInEasing)
                )
            }

            // 4) Pause ~1 second
            delay(1050)

            // 5) Reveal based on login state
            if (isLoggedIn) {
                // Logged in -> Dashboard raises up from bottom
                launch {
                    revealProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(800, easing = FastOutSlowInEasing)
                    )
                    delay(100)
                    showSplashStage = false
                }
            } else {
                // Not logged in -> Login appears from center
                launch {
                    splashAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(500, easing = FastOutSlowInEasing)
                    )
                    showSplashStage = false
                }
                revealProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(650, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {

        // Underlying content (Dashboard or Login)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = 1f - revealProgress.value
                    if (isLoggedIn) {
                        translationY = screenHeightPx * revealProgress.value
                        shadowElevation = if (revealProgress.value > 0.01f) 24f else 0f
                        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                        clip = true
                    } else {
                        alpha = p
                        val scale = 0.88f + (0.12f * p)
                        scaleX = scale
                        scaleY = scale
                        shape = RoundedCornerShape(24.dp)
                        clip = true
                    }
                }
        ) {
            if (revealProgress.value < 0.99f) {
                content()
            }
        }

        // Splash backdrop (Espresso + Gold Glow)
        if (showSplashStage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (isLoggedIn) 1f else splashAlpha.value
                    }
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                EspressoTop,
                                EspressoDark,
                                EspressoBottom
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Gold2.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = typedMain,
                        color = GoldLight,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 2.5.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = typedSub,
                        color = Color(0xFFE6D5B8),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.5.sp
                    )

                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .width(dividerWidth.value.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Gold2,
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}
