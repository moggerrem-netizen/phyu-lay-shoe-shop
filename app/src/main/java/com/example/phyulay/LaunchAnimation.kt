package com.example.phyulay

import kotlinx.coroutines.launch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun AppLaunchWithAnimation(
    content: @Composable () -> Unit
) {
    var started by rememberSaveable { mutableStateOf(false) }
    var showLaunch by rememberSaveable { mutableStateOf(true) }

    val overlayAlpha = remember { Animatable(1f) }
    val logoScale = remember { Animatable(0.92f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val subAlpha = remember { Animatable(0f) }
    val lineWidth = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true

            // Stage 1: Logo fade + scale
            launch {
                logoAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                logoScale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            }

            delay(140)
            launch { titleAlpha.animateTo(1f, tween(420)) }

            delay(140)
            launch { subAlpha.animateTo(1f, tween(420)) }

            delay(160)
            launch {
                lineWidth.animateTo(120f, tween(600, easing = FastOutSlowInEasing))
            }

            // Hold, then fade out the overlay
            delay(1100)
            overlayAlpha.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
            showLaunch = false
        } else {
            // Already played (e.g. rotation) -> skip
            showLaunch = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        content()

        if (showLaunch) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = overlayAlpha.value }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x29D4A14C),
                                Color.Transparent
                            ),
                            radius = 900f
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1F150D),
                                Color(0xFF120C07),
                                Color(0xFF090604)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Logo tile
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .graphicsLayer {
                                alpha = logoAlpha.value
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF2C1B0E), Color(0xFF1A120B))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "PL",
                            color = Color(0xFFF3D08A),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Phyu Lay",
                        color = Color(0xFFF3D08A),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.sp,
                        modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "BKK FASHION",
                        color = Color(0xFFB9A58D),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.2.sp,
                        modifier = Modifier.graphicsLayer { alpha = subAlpha.value }
                    )

                    Spacer(Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .width(lineWidth.value.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFFD4A14C),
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
