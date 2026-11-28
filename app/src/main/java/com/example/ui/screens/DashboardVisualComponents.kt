package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KalenderBulanItem
import com.example.data.PegawaiAsn
import com.example.data.RadarEvent
import com.example.data.UsulanLayanan
import com.example.domain.SiasnEngine
import com.example.ui.components.SiasnPrimaryGradientButton
import com.example.ui.components.SiasnSectionHeader
import com.example.ui.components.SiasnSilkEasing
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SiasnTonalPillButton
import com.example.ui.components.StatusPill
import com.example.ui.components.ThemeModeAnimatedIcon
import com.example.ui.components.springClickable
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Zen Atelier Open-Canvas Header:
 * Left: minimal editorial greeting & live pulse summary.
 * Right: sculpted circular Readiness Ring Dial floating directly on the canvas.
 */
@Composable
fun DashboardZenHeader(
    userDisplayName: String,
    roleLabel: String,
    aktifCount: Int,
    readyAutoCount: Int,
    pertekCount: Int,
    totalUsulanCount: Int,
    onOpenLayanan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    val dateLabel = remember {
        val sdf = SimpleDateFormat("EEEE, d MMM", Locale.forLanguageTag("id-ID"))
        sdf.format(Date())
    }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }
    val readinessTarget = remember(pertekCount, totalUsulanCount, readyAutoCount) {
        if (totalUsulanCount <= 0) {
            if (readyAutoCount == 0) 1f else 0.78f
        } else {
            val completion = pertekCount.toFloat() / totalUsulanCount.toFloat()
            val radarPenalty = (readyAutoCount * 0.04f).coerceAtMost(0.24f)
            (0.45f + completion * 0.55f - radarPenalty).coerceIn(0.25f, 1f)
        }
    }
    var played by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { played = true }
    val animatedReadiness by animateFloatAsState(
        targetValue = if (played) readinessTarget else 0f,
        animationSpec = tween(durationMillis = 860, easing = SiasnSilkEasing),
        label = "zen_readiness"
    )
    val readinessPct = (animatedReadiness * 100f).roundToInt()

    val pulseAlpha = rememberInfiniteTransition(label = "zen_live_pulse").animateFloat(
        initialValue = 0.38f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zen_live_pulse_alpha"
    )

    val dialAccent = if (ext.themeMode == SiasnThemeMode.AURORA) ext.heroAccent else ext.accentPrimary
    val dialTrack = MaterialTheme.colorScheme.onSurface.copy(alpha = if (ext.isDark) 0.10f else 0.07f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ext.success.copy(alpha = pulseAlpha.value))
                )
                Text(
                    text = "$dateLabel • $roleLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = userDisplayName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (readyAutoCount > 0) {
                    "$aktifCount ASN aktif • $readyAutoCount kandidat siap diusulkan"
                } else {
                    "$aktifCount ASN aktif • Semua layanan sinkron"
                },
                style = MaterialTheme.typography.bodySmall,
                color = dialAccent,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(14.dp))

        // Floating Circular Readiness Ring Dial directly on the open canvas
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(CircleShape)
                .springClickable(pressedScale = 0.93f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenLayanan()
                }
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                dialAccent.copy(alpha = if (ext.isDark) 0.14f else 0.08f),
                                Color.Transparent
                            ),
                            radius = size.maxDimension * 0.65f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val strokeW = 5.5.dp.toPx()
                val d = size.minDimension - strokeW
                val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                val sz = Size(d, d)
                drawArc(
                    color = dialTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = sz,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(dialAccent, ext.purple, dialAccent)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedReadiness * 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = sz,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$readinessPct%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "SIAP",
                    fontSize = 8.5.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = dialAccent
                )
            }
        }
    }
}

/**
 * Asymmetric Spatial Bento Mosaic:
 * Row 1: Left Tall Master ASN Tile (with live PNS/PPPK ratio bar) + Right Stacked Twin Tiles (Siap Usul & Pertek).
 * Row 2: Full-width Sleek Fiscal Impact & Action Ribbon.
 */
@Composable
fun DashboardBentoMosaic(
    aktifCount: Int,
    pnsCount: Int,
    pppkCount: Int,
    readyAutoCount: Int,
    pertekCount: Int,
    pdfCount: Int,
    estimasiGajiBulanan: Long,
    isStaff: Boolean,
    onNavigateToPegawai: () -> Unit,
    onNavigateToLayanan: () -> Unit,
    onSinkronOtomatis: () -> Unit,
    onOpenAjukanManual: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    var played by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { played = true }

    val animatedAktif by animateIntAsState(
        targetValue = if (played) aktifCount else 0,
        animationSpec = tween(durationMillis = 680, easing = SiasnSilkEasing),
        label = "bento_aktif"
    )
    val animatedReady by animateIntAsState(
        targetValue = if (played) readyAutoCount else 0,
        animationSpec = tween(durationMillis = 680, easing = SiasnSilkEasing),
        label = "bento_ready"
    )
    val animatedPertek by animateIntAsState(
        targetValue = if (played) pertekCount else 0,
        animationSpec = tween(durationMillis = 680, easing = SiasnSilkEasing),
        label = "bento_pertek"
    )
    val totalActiveSafe = (pnsCount + pppkCount).coerceAtLeast(1)
    val pnsFraction by animateFloatAsState(
        targetValue = if (played) (pnsCount.toFloat() / totalActiveSafe.toFloat()).coerceIn(0.08f, 0.92f) else 0.5f,
        animationSpec = tween(durationMillis = 760, easing = SiasnSilkEasing),
        label = "bento_pns_ratio"
    )
    val estimasiCompact = remember(estimasiGajiBulanan) { SiasnEngine.formatRupiah(estimasiGajiBulanan) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Asymmetric Bento Split (Left Tall Master ASN : Right Twin Micro-Tiles)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Hero Bento Tile — Master ASN + Proportional Ratio Bar
            SiasnSurfaceCard(
                shape = RoundedCornerShape(24.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNavigateToPegawai()
                },
                modifier = Modifier
                    .weight(1.12f)
                    .height(166.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        ext.accentPrimary.copy(alpha = if (ext.isDark) 0.11f else 0.07f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.88f, size.height * 0.15f),
                                    radius = size.maxDimension * 0.72f
                                ),
                                radius = size.maxDimension * 0.72f,
                                center = Offset(size.width * 0.88f, size.height * 0.15f)
                            )
                        }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(ext.accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = "Master ASN",
                                tint = ext.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "MASTER ASN",
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = animatedAktif.toString(),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        // Subtle proportional dual-segment bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(pnsFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(ext.accentPrimary.copy(alpha = 0.82f))
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f - pnsFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(ext.success.copy(alpha = 0.82f))
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$pnsCount PNS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.accentPrimary
                            )
                            Text(
                                text = "$pppkCount PPPK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.success
                            )
                        }
                    }
                }
            }

            // Right Column: Stacked Twin Micro-Tiles (Siap Usul + Pertek Terbit)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(166.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoMicroStatTile(
                    label = "SIAP USUL",
                    value = animatedReady.toString(),
                    caption = if (readyAutoCount > 0) "Antrean radar" else "Semua sinkron",
                    icon = Icons.Rounded.Schedule,
                    accent = ext.warning,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateToLayanan()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                BentoMicroStatTile(
                    label = "PERTEK SAH",
                    value = animatedPertek.toString(),
                    caption = "$pdfCount SK PDF",
                    icon = Icons.Rounded.CheckCircle,
                    accent = ext.success,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateToLayanan()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        // Row 2: Seamless Fiscal Impact & Dual Action Ribbon
        SiasnSurfaceCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.info.copy(alpha = if (ext.isDark) 0.16f else 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = "Dampak Gaji",
                                tint = ext.info,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "ESTIMASI DAMPAK GAJI / BLN",
                                fontSize = 9.5.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = estimasiCompact,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.info.copy(alpha = if (ext.isDark) 0.14f else 0.09f)
                    ) {
                        Text(
                            text = "KP & KGB",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.info,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isStaff) {
                        SiasnPrimaryGradientButton(
                            text = "Pindai Otomatis",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSinkronOtomatis()
                            },
                            modifier = Modifier
                                .weight(1.18f)
                                .height(46.dp)
                                .testTag("dashboard_sync_button")
                        )
                    }
                    SiasnTonalPillButton(
                        text = "Ajukan Manual",
                        icon = Icons.AutoMirrored.Rounded.NoteAdd,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.36f else 0.44f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        borderColor = ext.cardBorder.copy(alpha = 0.36f),
                        onClick = onOpenAjukanManual,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("dashboard_manual_submit_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoMicroStatTile(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    SiasnSurfaceCard(
        shape = RoundedCornerShape(20.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (ext.isDark) 0.10f else 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.2f),
                            radius = size.maxDimension * 0.65f
                        ),
                        radius = size.maxDimension * 0.65f,
                        center = Offset(size.width * 0.92f, size.height * 0.2f)
                    )
                }
                .padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = caption,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (ext.isDark) 0.16f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * Airy 4-Column Open-Canvas Quick Icon Dock:
 * Four harmonious borderless squircle icons floating cleanly directly over the background.
 */
@Composable
fun DashboardQuickIconDock(
    themeMode: SiasnThemeMode,
    onVerifyQr: () -> Unit,
    onQuickSearch: () -> Unit,
    onOpenSheetsSync: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_quick_shortcuts_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZenDockShortcut(
            label = "Cek QR SK",
            accent = ext.info,
            icon = {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Cek QR SK", tint = ext.info, modifier = Modifier.size(20.dp))
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onVerifyQr()
            },
            testTagName = "shortcut_verify_qr",
            modifier = Modifier.weight(1f)
        )
        ZenDockShortcut(
            label = "Cari Cepat",
            accent = ext.purple,
            icon = {
                Icon(Icons.Rounded.Search, contentDescription = "Cari Cepat", tint = ext.purple, modifier = Modifier.size(20.dp))
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onQuickSearch()
            },
            testTagName = "shortcut_quick_search",
            modifier = Modifier.weight(1f)
        )
        ZenDockShortcut(
            label = "Sheets",
            accent = ext.success,
            icon = {
                Icon(Icons.Rounded.CloudSync, contentDescription = "Sinkron Sheets", tint = ext.success, modifier = Modifier.size(20.dp))
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenSheetsSync()
            },
            testTagName = "shortcut_sheets_sync",
            modifier = Modifier.weight(1f)
        )
        ZenDockShortcut(
            label = themeMode.shortLabel,
            accent = ext.warning,
            icon = {
                ThemeModeAnimatedIcon(themeMode = themeMode, tint = ext.warning, size = 20.dp)
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCycleTheme()
            },
            testTagName = "shortcut_cycle_theme",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ZenDockShortcut(
    label: String,
    accent: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .springClickable(pressedScale = 0.92f, onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTagName),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.46f else 0.56f),
            border = BorderStroke(0.7.dp, accent.copy(alpha = if (ext.isDark) 0.20f else 0.16f)),
            shadowElevation = 0.dp,
            modifier = Modifier.size(46.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(accent.copy(alpha = if (ext.isDark) 0.10f else 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Minimalist Editorial Open-Canvas Underline Tab Strip:
 * Replaces boxy segmented containers with crisp typography and a fluid spring accent indicator.
 */
@Composable
fun DashboardMinimalTabStrip(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    labelProvider: (String) -> String,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val accent = if (ext.themeMode == SiasnThemeMode.AURORA) ext.heroAccent else ext.accentPrimary

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val count = options.size.coerceAtLeast(1)
            val tabWidth = (maxWidth / count).coerceAtLeast(1.dp)
            val indicatorWidth = (tabWidth * 0.46f).coerceIn(28.dp, 72.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex + (tabWidth - indicatorWidth) / 2f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "minimal_tab_offset"
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    options.forEach { option ->
                        val isSelected = option == selected
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f),
                            animationSpec = tween(220),
                            label = "minimal_tab_text_$option"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(option) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = labelProvider(option),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    // Ultra-subtle full-width hairline rail
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.Center)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    )
                    // Gliding accent bar
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(indicatorWidth)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
    }
}

/**
 * Unified Tabbed Executive Bar Analytics Card:
 * Switches smoothly between Distribusi Golongan & Proyeksi Pensiun 5 Tahun,
 * with interactive tappable bars that reveal crisp breakdown callouts.
 */
@Composable
fun DashboardUnifiedBarAnalyticsCard(
    pegawai: List<PegawaiAsn>,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    var activeTab by rememberSaveable { mutableStateOf("golongan") }
    var selectedBarIndex by remember(activeTab) { mutableIntStateOf(-1) }

    val golCounts = remember(pegawai) {
        pegawai.groupBy { it.golongan }.mapValues { it.value.size }.toList().sortedBy { it.first }
    }
    val curYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val pensionCounts = remember(pegawai, curYear) {
        (0..4).map { offset ->
            val y = curYear + offset
            val count = pegawai.count { p ->
                val t = SiasnEngine.hitungTmtPensiunDariNip(p.nip, p.bupUsia)
                t != null && t.get(Calendar.YEAR) == y
            }
            y.toString() to count
        }
    }

    val isGolongan = activeTab == "golongan"
    val entries = if (isGolongan) golCounts else pensionCounts
    val barColor = if (isGolongan) ext.accentPrimary else ext.danger
    val totalCount = remember(entries) { entries.sumOf { it.second }.coerceAtLeast(1) }

    SiasnSurfaceCard(
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SiasnSectionHeader(
                title = if (isGolongan) "Distribusi Golongan ASN" else "Proyeksi Pensiun 5 Tahun",
                subtitle = if (isGolongan) "Ketuk batang untuk detail proporsi" else "Estimasi BUP periode $curYear–${curYear + 4}",
                icon = if (isGolongan) Icons.Rounded.Assessment else Icons.Rounded.EventRepeat,
                iconBg = if (isGolongan) MaterialTheme.colorScheme.primaryContainer else ext.dangerContainer,
                iconTint = if (isGolongan) MaterialTheme.colorScheme.onPrimaryContainer else ext.onDangerContainer
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.52f else 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnalyticsPillTab(
                        label = "Golongan ASN",
                        selected = isGolongan,
                        accentColor = ext.accentPrimary,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTab = "golongan"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsPillTab(
                        label = "Proyeksi Pensiun",
                        selected = !isGolongan,
                        accentColor = ext.danger,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTab = "pensiun"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val inspected = entries.getOrNull(selectedBarIndex)
            AnimatedContent(
                targetState = inspected,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.96f)).togetherWith(
                        fadeOut(tween(130)) + scaleOut(targetScale = 0.96f)
                    )
                },
                label = "bar_callout"
            ) { item ->
                if (item != null) {
                    val pct = ((item.second * 100f) / totalCount).roundToInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = barColor.copy(alpha = if (ext.isDark) 0.20f else 0.10f),
                        border = BorderStroke(1.dp, barColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGolongan) "Golongan ${item.first}" else "Tahun BUP ${item.first}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                            Text(
                                text = "${item.second} ASN ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(0.dp))
                }
            }

            InteractiveBarChart(
                entries = entries,
                barColor = barColor,
                selectedIndex = selectedBarIndex,
                onSelectIndex = { idx ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedBarIndex = if (selectedBarIndex == idx) -1 else idx
                }
            )
        }
    }
}

@Composable
private fun AnalyticsPillTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.72f else 0.80f) else Color.Transparent,
        animationSpec = tween(200),
        label = "analytics_tab_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "analytics_tab_fg"
    )
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = bg,
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 10.dp)
        )
    }
}

@Composable
private fun InteractiveBarChart(
    entries: List<Pair<String, Int>>,
    barColor: Color,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    if (entries.isEmpty()) {
        Text(
            "Belum ada data untuk grafik ini.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val ext = SiasnTheme.colors
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.46f else 0.60f)
    val maxVal = remember(entries) { (entries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }
    var played by remember(entries) { mutableStateOf(false) }
    LaunchedEffect(entries) { played = true }
    val waveProgressState = animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = SiasnSilkEasing),
        label = "interactive_bar_wave"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                listOf(0.22f, 0.52f, 0.82f).forEach { frac ->
                    val y = size.height * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                entries.forEachIndexed { idx, (_, value) ->
                    val isSel = idx == selectedIndex
                    val dimmed = selectedIndex != -1 && !isSel
                    val barAlpha by animateFloatAsState(
                        targetValue = if (dimmed) 0.35f else 1f,
                        animationSpec = tween(180),
                        label = "bar_alpha_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .springClickable(pressedScale = 0.94f) { onSelectIndex(idx) },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            val wave = waveProgressState.value
                            val stagger = (idx * 0.05f).coerceAtMost(0.30f)
                            val local = ((wave - stagger) / (1f - stagger)).coerceIn(0f, 1f)
                            val barW = size.width.coerceAtMost(36.dp.toPx())
                            val x = (size.width - barW) / 2f
                            val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = radius
                            )

                            val ratio = value.toFloat() / maxVal.toFloat()
                            val barH = ((size.height - 4f) * ratio * local).coerceAtLeast(5.dp.toPx())
                            val topY = size.height - barH

                            if (isSel) {
                                drawRoundRect(
                                    color = barColor.copy(alpha = 0.24f),
                                    topLeft = Offset(x - 3.dp.toPx(), (topY - 3.dp.toPx()).coerceAtLeast(0f)),
                                    size = Size(barW + 6.dp.toPx(), (barH + 3.dp.toPx()).coerceAtMost(size.height)),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                                )
                            }

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        barColor.copy(alpha = barAlpha),
                                        barColor.copy(alpha = barAlpha * 0.62f)
                                    ),
                                    startY = topY,
                                    endY = size.height
                                ),
                                topLeft = Offset(x, topY),
                                size = Size(barW, barH),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            entries.forEachIndexed { idx, (label, value) ->
                val isSel = idx == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = value.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSel || value > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tactile Radar Event Row with Countdown Medallion (H-14 / NOW), cycle chip, and status pill.
 */
@Composable
fun DashboardRadarTimelineRow(
    ev: RadarEvent,
    onClick: () -> Unit
) {
    val ext = SiasnTheme.colors
    val targetLabel = remember(ev.targetDate) { SiasnEngine.formatIndoShort(ev.targetDate) }
    val (medallionBg, medallionFg, medallionBorder) = when {
        ev.blockedByGuardrail -> Triple(ext.dangerContainer, ext.onDangerContainer, ext.danger)
        ev.sisaHari <= 0 -> Triple(ext.dangerContainer, ext.onDangerContainer, ext.danger)
        ev.sisaHari <= 30 -> Triple(ext.warningContainer, ext.onWarningContainer, ext.warning)
        else -> Triple(ext.infoContainer, ext.onInfoContainer, ext.info)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.28f else 0.34f),
        border = BorderStroke(0.65.dp, ext.cardBorder.copy(alpha = if (ext.isDark) 0.28f else 0.40f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .springClickable(pressedScale = 0.98f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = medallionBg.copy(alpha = if (ext.isDark) 0.72f else 0.78f),
                border = BorderStroke(0.6.dp, medallionBorder.copy(alpha = 0.22f)),
                modifier = Modifier.size(width = 50.dp, height = 46.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (ev.sisaHari <= 0) "NOW" else "H-${ev.sisaHari}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = medallionFg,
                        maxLines = 1
                    )
                    Text(
                        text = ev.shortLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = medallionFg.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = ev.pegawai.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${ev.jenis} • $targetLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when {
                ev.blockedByGuardrail -> Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.dangerContainer,
                    border = BorderStroke(0.8.dp, ext.danger.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = ext.onDangerContainer,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            ev.blockReason,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ext.onDangerContainer
                        )
                    }
                }
                ev.alreadyQueued -> Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.infoContainer,
                    border = BorderStroke(0.8.dp, ext.info.copy(alpha = 0.28f))
                ) {
                    Text(
                        "Antrean",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.onInfoContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                else -> Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.successContainer,
                    border = BorderStroke(0.8.dp, ext.success.copy(alpha = 0.30f))
                ) {
                    Text(
                        "Siap Usul",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.onSuccessContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Tactile Calendar Slip Card supporting full-width 2-column grid layout on the Jadwal 12 Bln tab.
 */
@Composable
fun DashboardCalendarSlipCard(
    item: KalenderBulanItem,
    isCurrentMonth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val headerBg = when {
        item.isPeriodeKpBkn -> Brush.horizontalGradient(
            listOf(
                ext.accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.10f),
                ext.info.copy(alpha = if (ext.isDark) 0.12f else 0.06f)
            )
        )
        else -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.38f else 0.46f),
        border = BorderStroke(
            width = if (isCurrentMonth) 1.dp else 0.7.dp,
            color = when {
                isCurrentMonth -> ext.accentPrimary.copy(alpha = 0.48f)
                item.isPeriodeKpBkn -> ext.info.copy(alpha = if (ext.isDark) 0.24f else 0.18f)
                else -> ext.cardBorder.copy(alpha = 0.36f)
            }
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .springClickable(pressedScale = 0.96f, onClick = onClick)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.isPeriodeKpBkn) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.accentPrimary.copy(alpha = if (ext.isDark) 0.28f else 0.16f)
                    ) {
                        Text(
                            text = "KP BKN",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.accentPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                } else if (isCurrentMonth) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.successContainer
                    ) {
                        Text(
                            text = "Kini",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.onSuccessContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (item.events.isEmpty()) {
                    Text(
                        text = "Jadwal lengang",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                } else {
                    item.events.take(3).forEach { ev ->
                        val dotColor = if (ev.blockedByGuardrail) ext.danger else ext.accentPrimary
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = "${ev.shortLabel} • ${ev.pegawai.nama.substringBefore(",")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (item.events.size > 3) {
                        Text(
                            text = "+${item.events.size - 3} agenda",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ext.info
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek Executive Activity Timeline Item for Monitoring Usulan Terbaru.
 */
@Composable
fun DashboardActivityTimelineItem(
    usulan: UsulanLayanan,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val ext = SiasnTheme.colors
    val dotColor = when (usulan.status) {
        "Pertek Terbit" -> ext.success
        "Proses BKN", "Diverifikasi Verifikator" -> ext.info
        "BTL (Berkas Tidak Lengkap)", "Ditolak" -> ext.danger
        else -> ext.warning
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(1.5.dp)
                        .height(34.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ext.infoContainer.copy(alpha = if (ext.isDark) 0.72f else 0.85f)
                ) {
                    Text(
                        text = usulan.kodeUsulan,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = ext.onInfoContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = usulan.jenis,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${usulan.nama} • ${usulan.nip}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(top = 2.dp)
        ) {
            StatusPill(usulan.status)
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Buka Layanan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
