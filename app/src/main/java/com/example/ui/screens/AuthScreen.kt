package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.BiometricAvailability
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.SiasnAmbientBackground
import com.example.ui.components.SiasnBrandCrest
import com.example.ui.components.SiasnPrimaryGradientButton
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SiasnTonalPillButton
import com.example.ui.components.ThemeModeAnimatedIcon
import com.example.ui.components.VerifySkQrDialog
import com.example.ui.components.springClickable
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode

@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onGoogleSignIn: () -> Unit,
    biometricAvailability: BiometricAvailability = BiometricAvailability.NO_HARDWARE,
    themeMode: SiasnThemeMode = if (isDarkTheme) SiasnThemeMode.DARK else SiasnThemeMode.LIGHT
) {
    var showVerifyDialog by remember { mutableStateOf(false) }
    val ext = SiasnTheme.colors
    val infinite = rememberInfiniteTransition(label = "auth_living")
    val emblemFloatY = infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auth_emblem_float"
    )
    val livePulse = infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auth_live_pulse"
    )

    val primaryAccent = if (ext.themeMode == SiasnThemeMode.AURORA) ext.heroAccent else ext.accentPrimary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Seamless Top Brand Header Bar
            AnimatedEntrance(index = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SiasnBrandCrest(
                            size = 46.dp,
                            modifier = Modifier.graphicsLayer { translationY = emblemFloatY.value }
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "SYSTEM INFORMATION PERSONEL",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = primaryAccent
                            )
                            Text(
                                text = "SNIPERS",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Seamless Frosted Theme Mode Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.44f else 0.56f),
                        border = BorderStroke(0.75.dp, ext.cardBorder.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .springClickable(pressedScale = 0.92f, onClick = onToggleTheme)
                            .testTag("auth_theme_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeModeAnimatedIcon(
                                themeMode = themeMode,
                                tint = primaryAccent,
                                size = 18.dp
                            )
                            Text(
                                text = themeMode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 2. Editorial Showcase Headline + Live Status Pill
            AnimatedEntrance(index = 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryAccent.copy(alpha = if (ext.isDark) 0.14f else 0.10f),
                        border = BorderStroke(0.7.dp, primaryAccent.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(primaryAccent.copy(alpha = livePulse.value))
                            )
                            Text(
                                text = "SNIPERS • SYSTEM INFORMATION PERSONEL",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                color = primaryAccent
                            )
                        }
                    }

                    Text(
                        text = "Otomatisasi Karier & Layanan ASN Modern",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = 36.sp
                    )

                    Text(
                        text = "Pantau 5 siklus layanan, Bezeting ABK, Kartu ASN Virtual, hingga penerbitan SK PDF bertanda tangan elektronik dalam satu genggaman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                }
            }

            // 3. Sleek 3-Pillar Glass Capability Strip
            AnimatedEntrance(index = 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthGlassPillar(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "5 Siklus",
                        subtitle = "Auto Radar",
                        modifier = Modifier.weight(1f)
                    )
                    AuthGlassPillar(
                        icon = Icons.Rounded.AccountTree,
                        title = "Bezeting",
                        subtitle = "ABK & Plt.",
                        modifier = Modifier.weight(1f)
                    )
                    AuthGlassPillar(
                        icon = Icons.Rounded.Verified,
                        title = "SK TTE",
                        subtitle = "PDF & QR",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Elevated Floating SSO Portal Card
            AnimatedEntrance(index = 3) {
                SiasnSurfaceCard(
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "OTENTIKASI SSO INSTANSI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.accentPrimary
                                )
                                Text(
                                    text = "Masuk ke Workspace",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = "Masuk dengan akun Google resmi untuk menyinkronkan data ASN, usulan layanan, bezeting, dan arsip secara real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )

                        AnimatedVisibility(
                            visible = !errorMessage.isNullOrBlank(),
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        SiasnPrimaryGradientButton(
                            text = if (isSigningIn) "Menghubungkan Akun Google..." else "Masuk dengan Google",
                            icon = Icons.AutoMirrored.Rounded.Login,
                            loading = isSigningIn,
                            enabled = !isSigningIn,
                            onClick = onGoogleSignIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        )

                        SiasnTonalPillButton(
                            text = "Cek Keaslian SK / Pertek (Publik)",
                            icon = Icons.Rounded.QrCodeScanner,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.65f else 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            borderColor = ext.cardBorder,
                            onClick = { showVerifyDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("public_verify_sk_button")
                        )

                        if (biometricAvailability == BiometricAvailability.AVAILABLE ||
                            biometricAvailability == BiometricAvailability.NONE_ENROLLED
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.infoContainer.copy(alpha = if (ext.isDark) 0.55f else 0.72f),
                                border = BorderStroke(0.8.dp, ext.info.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_biometric_info_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.info.copy(alpha = 0.16f),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = null,
                                                tint = ext.onInfoContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                            "Perlindungan Biometrik (Sidik Jari / Wajah) siap diaktifkan di Pengaturan."
                                        } else {
                                            "Perangkat mendukung biometrik. Daftarkan sidik jari/wajah di Setelan."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.onInfoContainer,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showVerifyDialog) {
        VerifySkQrDialog(
            layananList = emptyList(),
            onDismiss = { showVerifyDialog = false }
        )
    }
}

@Composable
private fun AuthGlassPillar(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val accent = if (ext.themeMode == SiasnThemeMode.AURORA) ext.heroAccent else ext.accentPrimary
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.44f else 0.54f),
        border = BorderStroke(0.7.dp, ext.cardBorder.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = if (ext.isDark) 0.16f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
