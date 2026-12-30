package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import kotlinx.coroutines.delay

/**
 * Full-screen royal blue splash screen matching the Al-Qimma brand identity:
 * radiant light rings, golden crown & open book emblem, bold white "القمة",
 * gold "ALQIMMA", subtitle "مستقبلك يبدأ من هنا ..", and smooth gold-to-blue loader.
 */
@Composable
fun AlQimmaSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(true) }
    var targetProgress by remember { mutableFloatStateOf(0.08f) }
    var entered by remember { mutableStateOf(false) }

    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
        label = "splash_progress",
    )
    val emblemScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.84f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "splash_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 520),
        label = "splash_alpha",
    )

    LaunchedEffect(Unit) {
        entered = true
        delay(80L)
        targetProgress = 1f
        delay(1450L)
        visible = false
        delay(360L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 320)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF071A49),
                            0.42f to Color(0xFF0B3EA8),
                            0.75f to Color(0xFF0A2A75),
                            1.0f to NavyDeep,
                        )
                    )
                )
                .testTag("alqimma_splash_overlay"),
        ) {
            // Subtle radiant energy rings & golden light glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.36f)
                val maxR = size.minDimension * 0.62f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            QimmaElectric.copy(alpha = 0.36f),
                            QimmaPrimary.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxR * 1.1f,
                    ),
                    radius = maxR * 1.1f,
                    center = center,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.11f),
                    radius = maxR * 0.72f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = QimmaGold.copy(alpha = 0.16f),
                    radius = maxR * 0.90f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .alpha(contentAlpha)
                        .scale(emblemScale),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Glowing Crown & Open Book emblem
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(QimmaGold, QimmaGold.copy(alpha = 0.3f), QimmaElectric)
                                ),
                                shape = RoundedCornerShape(36.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_hero_crown_modern_1798539077740),
                            contentDescription = "شعار منصة القمة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Spacer(Modifier.height(26.dp))

                    Text(
                        text = "القمة",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = (-1).sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "ALQIMMA",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = QimmaGold,
                        letterSpacing = 4.sp,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "مستقبلك يبدأ من هنا ..",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                }

                // Bottom Gold-to-Blue loading bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .padding(bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "جاري التحميل...",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f),
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(QimmaGold, Color(0xFFFFD966), QimmaElectric)
                                    )
                                ),
                        )
                    }
                }
            }
        }
    }
}
