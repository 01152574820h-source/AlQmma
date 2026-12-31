package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccessLevel
import com.example.data.StudyShort
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGoldDeep
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import kotlinx.coroutines.delay

private data class SubjectReelTheme(
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val accent: Color,
    val icon: ImageVector,
)

private fun themeForSubject(subject: String): SubjectReelTheme = when {
    subject.contains("فيزياء") -> SubjectReelTheme(
        topColor = Color(0xFF06163A),
        midColor = Color(0xFF0E2C6E),
        bottomColor = Color(0xFF050F26),
        accent = QimmaElectric,
        icon = Icons.Rounded.Bolt,
    )
    subject.contains("كيمياء") -> SubjectReelTheme(
        topColor = Color(0xFF042124),
        midColor = Color(0xFF0B464A),
        bottomColor = Color(0xFF031517),
        accent = AccentCyan,
        icon = Icons.Rounded.Science,
    )
    subject.contains("أحياء") -> SubjectReelTheme(
        topColor = Color(0xFF052116),
        midColor = Color(0xFF0D4A31),
        bottomColor = Color(0xFF03140E),
        accent = AccentEmerald,
        icon = Icons.Rounded.AutoAwesome,
    )
    subject.contains("عرب") -> SubjectReelTheme(
        topColor = Color(0xFF1F0C24),
        midColor = Color(0xFF3E1945),
        bottomColor = Color(0xFF0D0818),
        accent = QimmaGold,
        icon = Icons.AutoMirrored.Rounded.MenuBook,
    )
    subject.contains("إنجليز") || subject.contains("انجليز") -> SubjectReelTheme(
        topColor = Color(0xFF0B1638),
        midColor = Color(0xFF282068),
        bottomColor = Color(0xFF060B22),
        accent = AccentViolet,
        icon = Icons.Rounded.Language,
    )
    subject.contains("رياض") -> SubjectReelTheme(
        topColor = Color(0xFF0A1B3D),
        midColor = Color(0xFF163D80),
        bottomColor = Color(0xFF061026),
        accent = QimmaGold,
        icon = Icons.Rounded.Calculate,
    )
    subject.contains("تاريخ") -> SubjectReelTheme(
        topColor = Color(0xFF261708),
        midColor = Color(0xFF4A2E0F),
        bottomColor = Color(0xFF120B04),
        accent = QimmaGold,
        icon = Icons.Rounded.HistoryEdu,
    )
    subject.contains("جغرافيا") -> SubjectReelTheme(
        topColor = Color(0xFF071F2A),
        midColor = Color(0xFF114052),
        bottomColor = Color(0xFF041219),
        accent = AccentCyan,
        icon = Icons.Rounded.Public,
    )
    subject.contains("متكاملة") -> SubjectReelTheme(
        topColor = Color(0xFF051C30),
        midColor = Color(0xFF0D4463),
        bottomColor = Color(0xFF03101D),
        accent = AccentEmerald,
        icon = Icons.Rounded.Science,
    )
    else -> SubjectReelTheme(
        topColor = NavyDeep,
        midColor = QimmaPrimaryDeep,
        bottomColor = Color(0xFF040D21),
        accent = QimmaElectric,
        icon = Icons.Rounded.Lightbulb,
    )
}

/**
 * Full-bleed vertical TikTok-style interactive Tip/Trick Reel card.
 * Displays a crisp, animated educational tip or exam trap (<= 60s reading pace)
 * with a top progress bar and tap-to-reveal golden answer box.
 */
@Composable
fun TikTokTipReelCard(
    short: StudyShort,
    isSettled: Boolean,
    bottomInsetPadding: Int,
    modifier: Modifier = Modifier,
) {
    val reelTheme = remember(short.subject) { themeForSubject(short.subject) }
    val isVip = short.accessEnum == AccessLevel.PRO
    var revealed by remember(short.id) { mutableStateOf(false) }
    val progress = remember(short.id) { Animatable(0f) }

    // Subtle ambient glow animation
    val infiniteTransition = rememberInfiniteTransition(label = "tip_reel_ambient")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tip_reel_drift",
    )

    // Smooth TikTok-style story progress bar + auto-reveal after 3.2s when settled
    LaunchedEffect(short.id, isSettled) {
        if (!isSettled) {
            progress.snapTo(0f)
            revealed = false
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        val totalDurationMs = (short.durationSec.coerceIn(15L, 55L) * 260L).toInt().coerceIn(7_000, 14_000)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = totalDurationMs, easing = LinearEasing),
        )
    }

    LaunchedEffect(short.id, isSettled) {
        if (isSettled && !revealed) {
            delay(3_200L)
            revealed = true
        }
    }

    val cardBorderColor by animateColorAsState(
        targetValue = if (revealed) QimmaGold.copy(alpha = 0.78f) else reelTheme.accent.copy(alpha = 0.45f),
        animationSpec = tween(280),
        label = "tip_card_border",
    )

    val gradeLabel = remember(short.grade) {
        when (short.grade) {
            "FIRST" -> "أولى ثانوي"
            "SECOND" -> "ثانية ثانوي"
            "THIRD" -> "تالتة ثانوي"
            else -> "كل الصفوف"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(reelTheme.topColor, reelTheme.midColor, reelTheme.bottomColor),
                ),
            ),
    ) {
        // Subtle animated atmospheric orbs & crisp geometric rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        reelTheme.accent.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.22f + 0.14f * drift), h * (0.26f + 0.05f * drift)),
                    radius = w * 0.62f,
                ),
                center = Offset(w * (0.22f + 0.14f * drift), h * (0.26f + 0.05f * drift)),
                radius = w * 0.62f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isVip) QimmaGold else QimmaPrimary).copy(alpha = 0.20f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.78f - 0.12f * drift), h * (0.64f - 0.06f * drift)),
                    radius = w * 0.56f,
                ),
                center = Offset(w * (0.78f - 0.12f * drift), h * (0.64f - 0.06f * drift)),
                radius = w * 0.56f,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = w * 0.44f,
                center = Offset(w * 0.5f, h * 0.40f),
                style = Stroke(width = 1.5f),
            )
            drawCircle(
                color = reelTheme.accent.copy(alpha = 0.09f),
                radius = w * 0.66f,
                center = Offset(w * 0.5f, h * 0.40f),
                style = Stroke(width = 1.2f),
            )
        }

        // Top TikTok-style story progress indicator
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 72.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(reelTheme.accent, if (isVip) QimmaGold else Color.White),
                            ),
                        ),
                )
            }
        }

        // Main center interactive educational card (keeps clear margins from top bar, action rail & caption)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 74.dp,
                    top = 92.dp,
                    bottom = (bottomInsetPadding + 160).dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Glowing subject emblem
            Surface(
                shape = CircleShape,
                color = reelTheme.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, reelTheme.accent.copy(alpha = 0.58f)),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = reelTheme.icon,
                        contentDescription = short.subject,
                        tint = if (isVip) QimmaGold else reelTheme.accent,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            // Crisp micro-pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlQimmaBadge(
                    text = "تركة في ${short.durationSec} ث",
                    containerColor = QimmaGold.copy(alpha = 0.20f),
                    contentColor = QimmaGold,
                    icon = Icons.Rounded.Bolt,
                )
                AlQimmaBadge(
                    text = gradeLabel,
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                )
                if (isVip) {
                    AlQimmaBadge(
                        text = "VIP",
                        containerColor = AccentGoldDeep.copy(alpha = 0.35f),
                        contentColor = QimmaGold,
                        icon = Icons.Rounded.WorkspacePremium,
                    )
                }
            }

            // Bold TikTok Hook Headline
            Text(
                text = short.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    lineHeight = 34.sp,
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            // Interactive Tap-to-Reveal Golden Trick Card
            Surface(
                onClick = { revealed = !revealed },
                shape = RoundedCornerShape(24.dp),
                color = if (revealed) Color.Black.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.5.dp, cardBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp)
                    .testTag("tip_reel_reveal_${short.id}"),
            ) {
                AnimatedContent(
                    targetState = revealed,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                            fadeOut(tween(180))
                    },
                    label = "tip_reveal_content",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                ) { isShown ->
                    if (isShown) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = QimmaGold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "الزتونة الذهبية",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = QimmaGold,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Text(
                                text = short.keyTakeaway,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.56f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "اضغط لإخفاء الخلاصة واختبر نفسك",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.62f),
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = QimmaGold.copy(alpha = 0.18f),
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = "اضغط لكشف الزتونة",
                                        tint = QimmaGold,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "اضغط لكشف التركة والزتونة!",
                                style = MaterialTheme.typography.titleMedium,
                                color = QimmaGold,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "أو انتظر لحظة وهتظهر تلقائي",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Subtle swipe guidance
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = AccentRose.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "اسحب لأعلى للتركة اللي بعدها • دبل تاب للإعجاب",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }
    }
}
