package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.data.GuestProfile
import com.example.data.openTelegramSupport
import com.example.ui.components.AlQimmaAmbientBackground
import com.example.ui.components.AlQimmaBadge
import com.example.ui.components.AlQimmaDrawableImage
import com.example.ui.components.GuestEntryDialog
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.QimmaElectric
import com.example.ui.theme.QimmaGold
import com.example.ui.theme.QimmaPrimary
import com.example.ui.theme.QimmaPrimaryDeep
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterGuest: (GuestProfile) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGuestDialog by remember { mutableStateOf(false) }

    var showHero by remember { mutableStateOf(false) }
    var showFeatures by remember { mutableStateOf(false) }
    var showCta by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHero = true
        delay(90L)
        showFeatures = true
        delay(90L)
        showCta = true
    }

    AlQimmaAmbientBackground(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        primaryGlow = QimmaPrimary,
        secondaryGlow = QimmaGold,
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = showHero,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { -it / 6 },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.28f)),
                        shadowElevation = 10.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9.2f),
                        ) {
                            AlQimmaDrawableImage(
                                resId = R.drawable.img_auth_banner_1798324065917,
                                contentDescription = "منصة القمة التعليمية",
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                NavyDeep.copy(alpha = 0.45f),
                                                NavyDeep.copy(alpha = 0.92f),
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.5.dp, QimmaGold.copy(alpha = 0.65f)),
                                    ) {
                                        AlQimmaDrawableImage(
                                            resId = R.drawable.ic_alqimma_logo,
                                            contentDescription = "شعار القمة",
                                            modifier = Modifier.size(52.dp).padding(2.dp),
                                        )
                                    }
                                Column {
                                    Text(
                                        text = "منصة القمّة",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "بوابتك الذكية للتفوق في الثانوية المصرية",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = QimmaGold,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    AlQimmaBadge(
                        text = "الثانوية العامة • البكالوريا المصرية",
                        containerColor = QimmaPrimary.copy(alpha = 0.2f),
                        contentColor = QimmaElectric,
                        icon = Icons.Rounded.VerifiedUser,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "ذاكر بذكاء، نافس أبطال دفعتك، واستعن بالمعلم الذكي نِبراس في كل خطوة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedVisibility(
                visible = showFeatures,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 6 },
            ) {
                FeatureGrid()
            }

            Spacer(modifier = Modifier.height(26.dp))

            AnimatedVisibility(
                visible = showCta,
                enter = fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 5 },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (errorMessage != null) {
                        var copiedErr by remember(errorMessage) { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                )
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("AlQimmaAuthError", errorMessage))
                                        copiedErr = true
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        text = if (copiedErr) "تم نسخ رسالة الخطأ ✓" else "نسخ رسالة الخطأ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (!isLoading) {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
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
                                    },
                                )
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, QimmaElectric.copy(alpha = 0.45f)),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(QimmaPrimary, QimmaPrimaryDeep)))
                            .testTag("google_sign_in_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "جاري تسجيل الدخول...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Login,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "الدخول الآمن بحساب Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    androidx.compose.material3.OutlinedButton(
                        onClick = { showGuestDialog = true },
                        border = BorderStroke(1.dp, QimmaGold.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("guest_entry_button"),
                    ) {
                        Text(
                            text = "الدخول المباشر بالاسم والصف (بدون حساب)",
                            style = MaterialTheme.typography.labelLarge,
                            color = QimmaGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "سجّل بـ Google لحفظ تقدمك سحابياً ومنافسة الطلاب، أو ادخل مباشرة بالاسم والصف",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    androidx.compose.material3.TextButton(
                        onClick = {
                            openTelegramSupport(
                                context,
                                "السلام عليكم، أحتاج مساعدة في تسجيل الدخول أو الاشتراك في منصة القمة.",
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = "مشكلة في الدخول؟ تواصل عبر تليجرام الدعم",
                            style = MaterialTheme.typography.labelSmall,
                            color = QimmaElectric,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showGuestDialog) {
        GuestEntryDialog(
            onEnter = { guest ->
                showGuestDialog = false
                onEnterGuest(guest)
            },
            onDismiss = { showGuestDialog = false },
        )
    }
}

@Composable
private fun FeatureGrid() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AuthFeatureTile(
                title = "دروس وامتحانات",
                subtitle = "تصحيح فوري وتفسير",
                icon = Icons.Rounded.Quiz,
                accent = QimmaElectric,
                modifier = Modifier.weight(1f),
            )
            AuthFeatureTile(
                title = "نِبراس الذكي",
                subtitle = "حل بالصورة وبطاقات",
                icon = Icons.Rounded.AutoAwesome,
                accent = QimmaGold,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AuthFeatureTile(
                title = "مسابقات حية",
                subtitle = "سرعة + دقة + تتويج",
                icon = Icons.Rounded.EmojiEvents,
                accent = AccentEmerald,
                modifier = Modifier.weight(1f),
            )
            AuthFeatureTile(
                title = "مجتمعات وقنوات",
                subtitle = "تفاعل ومراجعات يومية",
                icon = Icons.Rounded.Groups,
                accent = AccentCyan,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AuthFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
