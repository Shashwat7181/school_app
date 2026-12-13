package com.example.ui.splash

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolConstants
import com.example.ui.components.FestivalAmbientCanvas
import com.example.ui.components.SaraswatiCrestImage
import com.example.ui.components.shimmerSheen
import com.example.ui.theme.LocalActiveFestival
import com.example.ui.theme.LocalSaraswatiColors

@Composable
fun SplashScreen(
    onSkipSplash: () -> Unit,
) {
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current

    val logoReveal = remember { Animatable(0f) }
    val textReveal = remember { Animatable(0f) }
    val progressReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoReveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 950f,
            ),
        )
    }

    LaunchedEffect(Unit) {
        textReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 160, delayMillis = 20, easing = FastOutSlowInEasing),
        )
    }

    LaunchedEffect(Unit) {
        progressReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        )
    }

    val infinite = rememberInfiniteTransition(label = "splashAura")
    val outerOrbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing)),
        label = "outerOrbit",
    )
    val innerOrbit by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "innerOrbit",
    )
    val haloBreath by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloBreath",
    )

    val noRipple = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ext.heroStart,
                        ext.heroEnd,
                        Color(0xFF0A0F24),
                    ),
                ),
            )
            .clickable(interactionSource = noRipple, indication = null, onClick = onSkipSplash)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen"),
    ) {
        FestivalAmbientCanvas(
            festivalResult = activeFest,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle ambient center bloom glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.43f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ext.saffron.copy(alpha = 0.22f * logoReveal.value),
                        ext.heroEnd.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = size.minDimension * 0.62f * haloBreath,
                ),
                radius = size.minDimension * 0.62f * haloBreath,
                center = center,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top subtle affiliation pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.graphicsLayer { alpha = textReveal.value },
            ) {
                Text(
                    text = activeFest?.let { "${it.festival.badgeEmoji} ${it.festival.hindiTitle} · ${SchoolConstants.AFFILIATION}" }
                        ?: SchoolConstants.AFFILIATION,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.saffronGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            // Centerpiece Animated Crest Medallion + Typography
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(214.dp)
                        .graphicsLayer {
                            val s = 0.72f + (0.28f * logoReveal.value)
                            scaleX = s
                            scaleY = s
                            alpha = logoReveal.value.coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Outer dashed gold orbit
                    Canvas(
                        modifier = Modifier
                            .size(210.dp)
                            .graphicsLayer { rotationZ = outerOrbit },
                    ) {
                        drawCircle(
                            color = ext.saffronGold.copy(alpha = 0.55f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f),
                            ),
                        )
                    }

                    // Counter-rotating inner radiant arc ring
                    Canvas(
                        modifier = Modifier
                            .size(182.dp)
                            .graphicsLayer { rotationZ = innerOrbit },
                    ) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    ext.saffron,
                                    Color.Transparent,
                                    ext.saffronGold,
                                    Color.White.copy(alpha = 0.85f),
                                ),
                            ),
                            startAngle = 0f,
                            sweepAngle = 300f,
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Frosted glass outer ring holding luminous ivory-white emblem pedestal
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.75f),
                                    ext.saffronGold.copy(alpha = 0.85f),
                                ),
                            ),
                        ),
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .size(160.dp)
                            .graphicsLayer {
                                scaleX = haloBreath
                                scaleY = haloBreath
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFFDF9))
                                .border(2.dp, ext.saffronGold.copy(alpha = 0.7f), CircleShape)
                                .shimmerSheen(maxAlpha = 0.16f, durationMillis = 2200)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SaraswatiCrestImage(
                                contentDescription = SchoolConstants.SCHOOL_NAME,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = textReveal.value
                        translationY = (1f - textReveal.value) * 26f
                    },
                ) {
                    Text(
                        text = SchoolConstants.PORTAL_NAME,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            letterSpacing = 2.sp,
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "सरस्वती शिशु विद्या मन्दिर, उत्तर प्रदेश",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.saffronGold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    ) {
                        Text(
                            text = "स्वयमेव मृगेन्द्रता · ${SchoolConstants.CITY}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Bottom Shimmering Progress Pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.graphicsLayer { alpha = textReveal.value },
            ) {
                Box(
                    modifier = Modifier
                        .width(196.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressReveal.value.coerceIn(0.06f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ext.saffron, ext.saffronGold, Color.White),
                                ),
                            ),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Loading Campus Intelligence & Live Sync…",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}
