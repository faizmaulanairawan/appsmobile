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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.BiometricAvailability
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.FormSectionCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.SiasnAmbientBackground
import com.example.ui.components.SiasnBrandCrest
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnPrimaryGradientButton
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SiasnTonalPillButton
import com.example.ui.components.ThemeModeAnimatedIcon
import com.example.ui.components.springClickable
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode

@Composable
fun BiometricLockScreen(
    userUid: String,
    userDisplayName: String,
    userEmail: String,
    isDarkTheme: Boolean,
    biometricAvailability: BiometricAvailability,
    canUseDeviceCredential: Boolean,
    errorMessage: String?,
    onToggleTheme: () -> Unit,
    onRequestBiometricUnlock: () -> Unit,
    onRequestDeviceCredentialUnlock: () -> Unit,
    onOpenBiometricEnroll: () -> Unit,
    onSignOut: () -> Unit,
    themeMode: SiasnThemeMode = if (isDarkTheme) SiasnThemeMode.DARK else SiasnThemeMode.LIGHT
) {
    val ext = SiasnTheme.colors

    LaunchedEffect(userUid, biometricAvailability) {
        if (biometricAvailability == BiometricAvailability.AVAILABLE) {
            onRequestBiometricUnlock()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "biometric_pulse")
    val ringScale = pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "biometric_ring_scale"
    )
    val ringAlpha = pulseTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "biometric_ring_alpha"
    )

    val lockAccent = if (ext.themeMode == SiasnThemeMode.AURORA) ext.heroAccent else ext.accentPrimary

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AnimatedEntrance(index = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SiasnBrandCrest(size = 44.dp)
                        Column {
                            Text(
                                text = "SYSTEM INFORMATION PERSONEL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = lockAccent
                            )
                            Text(
                                text = "SNIPERS",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, ext.cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .springClickable(pressedScale = 0.92f, onClick = onToggleTheme)
                            .testTag("biometric_theme_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeModeAnimatedIcon(
                                themeMode = themeMode,
                                tint = lockAccent,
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

            Spacer(Modifier.height(4.dp))

            AnimatedEntrance(index = 1) {
                SiasnSurfaceCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ext.infoContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = ext.onInfoContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "PERLINDUNGAN DATA SENSITIF ASN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.onInfoContainer
                                )
                            }
                        }

                        // Signed-in user identity badge
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.45f else 0.55f),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InitialsAvatar(name = userDisplayName.ifBlank { "ASN" }, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = userDisplayName.ifBlank { "Operator ASN" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = userEmail.ifBlank { "Akun Google Terverifikasi" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Terkunci",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Pulsing Biometric Orb
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .graphicsLayer {
                                        scaleX = ringScale.value
                                        scaleY = ringScale.value
                                    }
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = ringAlpha.value))
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .springClickable(
                                        pressedScale = 0.92f,
                                        onClick = {
                                            if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                                onRequestBiometricUnlock()
                                            } else if (canUseDeviceCredential) {
                                                onRequestDeviceCredentialUnlock()
                                            }
                                        }
                                    )
                                    .testTag("biometric_orb_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = "Verifikasi Sidik Jari atau Wajah",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Verifikasi Identitas Biometrik",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = when (biometricAvailability) {
                                BiometricAvailability.AVAILABLE ->
                                    "Gunakan sidik jari atau pengenalan wajah Anda untuk membuka akses ke Data Master ASN, Usulan Layanan, dan Arsip Kepegawaian."
                                BiometricAvailability.NONE_ENROLLED ->
                                    "Sidik jari atau pengenalan wajah belum terdaftar di perangkat ini. Daftarkan di Setelan atau gunakan kredensial perangkat."
                                else ->
                                    "Sensor biometrik tidak tersedia pada perangkat ini. Gunakan PIN/Pola perangkat atau masuk ulang dengan akun Google."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        AnimatedVisibility(
                            visible = !errorMessage.isNullOrBlank(),
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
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

                        if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                            SiasnPrimaryGradientButton(
                                text = "Buka dengan Sidik Jari / Wajah",
                                icon = Icons.Rounded.Fingerprint,
                                onClick = onRequestBiometricUnlock,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("biometric_unlock_button")
                            )
                        } else if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                            SiasnPrimaryGradientButton(
                                text = "Atur Biometrik di Setelan",
                                icon = Icons.Rounded.Settings,
                                onClick = onOpenBiometricEnroll,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("biometric_enroll_button")
                            )
                        }

                        if (canUseDeviceCredential) {
                            SiasnTonalPillButton(
                                text = "Gunakan PIN / Pola Perangkat",
                                icon = Icons.Rounded.PhonelinkLock,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.65f else 0.72f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                borderColor = ext.cardBorder,
                                onClick = onRequestDeviceCredentialUnlock,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("biometric_device_cred_button")
                            )
                        }

                        TextButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                            modifier = Modifier.testTag("biometric_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Ganti Akun / Keluar Google", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BiometricSecurityDialog(
    biometricEnabled: Boolean,
    autoLockOnBackground: Boolean,
    availability: BiometricAvailability,
    onDismiss: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleAutoLock: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onOpenBiometricEnroll: () -> Unit
) {
    val ext = SiasnTheme.colors
    val isHardwareReady = availability == BiometricAvailability.AVAILABLE

    SiasnFormSheet(
        title = "Keamanan Biometrik",
        subtitle = "Perlindungan sidik jari & pengenalan wajah untuk data ASN",
        icon = Icons.Rounded.Fingerprint,
        iconContainerColor = if (biometricEnabled && isHardwareReady) ext.successContainer else MaterialTheme.colorScheme.primaryContainer,
        iconTint = if (biometricEnabled && isHardwareReady) ext.onSuccessContainer else MaterialTheme.colorScheme.onPrimaryContainer,
        onDismiss = onDismiss
    ) {
        FormSectionCard(
            title = "Status Sensor Perangkat",
            icon = Icons.Rounded.Security,
            accentColor = if (isHardwareReady) ext.success else ext.warning
        ) {
            val (badgeBg, badgeFg, statusTitle, statusDesc) = when (availability) {
                BiometricAvailability.AVAILABLE -> QuadBiometric(
                    ext.successContainer,
                    ext.onSuccessContainer,
                    "Biometrik Siap Digunakan",
                    "Perangkat mendukung sidik jari atau pengenalan wajah yang sudah terdaftar."
                )
                BiometricAvailability.NONE_ENROLLED -> QuadBiometric(
                    ext.warningContainer,
                    ext.onWarningContainer,
                    "Belum Ada Biometrik Terdaftar",
                    "Sensor biometrik terdeteksi, namun Anda belum mendaftarkan sidik jari atau wajah di Setelan Android."
                )
                BiometricAvailability.NO_HARDWARE -> QuadBiometric(
                    ext.dangerContainer,
                    ext.onDangerContainer,
                    "Perangkat Tidak Mendukung",
                    "Perangkat ini tidak memiliki sensor sidik jari atau pengenalan wajah."
                )
                BiometricAvailability.UNAVAILABLE -> QuadBiometric(
                    ext.warningContainer,
                    ext.onWarningContainer,
                    "Sensor Tidak Tersedia",
                    "Hardware biometrik sedang tidak tersedia sementara. Coba lagi beberapa saat."
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isHardwareReady) Icons.Rounded.VerifiedUser else Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = statusDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (availability == BiometricAvailability.NONE_ENROLLED) {
                OutlinedButton(
                    onClick = onOpenBiometricEnroll,
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_biometric_enroll_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Daftarkan Sidik Jari / Wajah")
                }
            }
        }

        FormSectionCard(
            title = "Pengaturan Kunci Portal",
            icon = Icons.Rounded.Lock,
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Login Biometrik (Sidik Jari / Wajah)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Wajibkan verifikasi biometrik saat membuka portal untuk melindungi NIP, riwayat karier, dan SK ASN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = biometricEnabled,
                    enabled = isHardwareReady || biometricEnabled,
                    onCheckedChange = onToggleBiometric,
                    modifier = Modifier.testTag("biometric_enable_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Kunci Otomatis di Latar Belakang",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Kunci portal kembali secara otomatis ketika aplikasi ditinggalkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoLockOnBackground,
                    enabled = biometricEnabled && isHardwareReady,
                    onCheckedChange = onToggleAutoLock,
                    modifier = Modifier.testTag("biometric_autolock_switch")
                )
            }
        }

        if (biometricEnabled && isHardwareReady) {
            Button(
                onClick = {
                    onDismiss()
                    onLockNow()
                },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("biometric_lock_now_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Kunci Portal Sekarang", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private data class QuadBiometric(
    val bg: Color,
    val fg: Color,
    val title: String,
    val desc: String
)
