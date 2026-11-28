package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SiasnTheme
import kotlin.math.roundToInt

enum class SiasnToastTone {
    SUCCESS,
    ERROR,
    WARNING,
    INFO
}

/**
 * Classifies Indonesian & technical SIASN status messages into semantic toast tones.
 */
fun classifyToastTone(message: String): SiasnToastTone {
    val lower = message.lowercase()
    return when {
        listOf("gagal", "error", "tidak valid", "ditolak", "kosong", "tidak ditemukan", "exception", "timeout")
            .any { it in lower } -> SiasnToastTone.ERROR
        listOf("peringatan", "btl", "belum", "dibatalkan", "terlambat", "tunda", "kunci", "harus", "daftarkan")
            .any { it in lower } -> SiasnToastTone.WARNING
        listOf("berhasil", "tersimpan", "terbit", "selesai", "aktif", "terhapus", "mutakhir", "sinkron", "terkirim", "valid")
            .any { it in lower } -> SiasnToastTone.SUCCESS
        else -> SiasnToastTone.INFO
    }
}

/**
 * Modern elevated floating pill SnackbarHost with automatic status color coding & icons,
 * harmonious across Putih, Gelap, and Aurora theme modes.
 */
@Composable
fun SiasnFloatingSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) { data ->
        val tone = remember(data.visuals.message) { classifyToastTone(data.visuals.message) }
        val (accentColor, badgeBg, badgeFg, icon, statusTitle) = when (tone) {
            SiasnToastTone.SUCCESS -> ToastStyle(ext.success, ext.successContainer, ext.onSuccessContainer, Icons.Rounded.CheckCircle, "Berhasil")
            SiasnToastTone.ERROR -> ToastStyle(ext.danger, ext.dangerContainer, ext.onDangerContainer, Icons.Rounded.ErrorOutline, "Gagal")
            SiasnToastTone.WARNING -> ToastStyle(ext.warning, ext.warningContainer, ext.onWarningContainer, Icons.Rounded.WarningAmber, "Perhatian")
            SiasnToastTone.INFO -> ToastStyle(ext.info, ext.infoContainer, ext.onInfoContainer, Icons.Rounded.Info, "Informasi")
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("siasn_floating_snackbar"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = if (ext.isDark) 6.dp else 10.dp,
                border = BorderStroke(1.dp, accentColor.copy(alpha = if (ext.isDark) 0.42f else 0.30f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = statusTitle,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { data.dismiss() },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup notifikasi",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ToastStyle(
    val accent: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String
)

/**
 * Draw-phase sliding shimmer skeleton modifier for loading placeholders.
 */
fun Modifier.skeletonShimmer(): Modifier = composed {
    val ext = SiasnTheme.colors
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.58f else 0.78f)
    val highlight = if (ext.isDark) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }
    val infinite = rememberInfiniteTransition(label = "skeleton_shimmer")
    val shiftState = infinite.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_shimmer_shift"
    )
    drawBehind {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawBehind
        val p = shiftState.value
        val band = w * 0.55f
        val startX = p * w - band * 0.5f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(startX, 0f),
                end = Offset(startX + band, h)
            )
        )
    }
}

/**
 * Full-screen Shimmer Skeleton matching the SIASN Beranda layout while initial workspace data loads.
 */
@Composable
fun SiasnLoadingSkeletonScreen(
    userSubtitle: String,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ext.canvasTop, MaterialTheme.colorScheme.background, ext.canvasBottom)
                )
            )
    ) {
        SiasnAmbientBackground(intensity = 0.8f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("siasn_loading_skeleton"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar skeleton
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .skeletonShimmer()
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .skeletonShimmer()
                        )
                        Box(
                            modifier = Modifier
                                .width(172.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .skeletonShimmer()
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .skeletonShimmer()
                        )
                    }
                }
            }

            // Hero banner skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(MaterialTheme.shapes.large)
                    .skeletonShimmer()
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .width(190.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
                    )
                    Box(
                        modifier = Modifier
                            .width(230.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.30f))
                    )
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .width(142.dp)
                                .height(36.dp)
                                .clip(SiasnButtonShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.32f))
                        )
                        Box(
                            modifier = Modifier
                                .width(110.dp)
                                .height(36.dp)
                                .clip(SiasnButtonShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f))
                        )
                    }
                }
            }

            // 2x2 KPI Skeleton Grid
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .skeletonShimmer()
                        )
                    }
                }
            }

            // Chart + List Skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .skeletonShimmer()
            )

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Menyiapkan Workspace SNIPERS...",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (userSubtitle.isNotBlank()) {
                    Text(
                        text = userSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Floating pill button to smoothly jump back to the top of long lists.
 */
@Composable
fun ScrollToTopPillButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "scroll_to_top_button"
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
        ) { it / 2 } + fadeIn(tween(220)) + scaleIn(initialScale = 0.82f),
        exit = slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(160)) + scaleOut(targetScale = 0.84f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.72f else 0.78f),
            shadowElevation = 0.dp,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(50))
                .springClickable(pressedScale = 0.92f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Kembali ke atas",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "Ke Atas",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Immutable
data class DonutSegment(
    val label: String,
    val value: Int,
    val color: Color,
    val detail: String
)

/**
 * Interactive animated multi-segment Donut Chart card with dual-mode switching
 * (Komposisi ASN & Distribusi Usulan) and tap-to-inspect center readout.
 */
@Composable
fun InteractiveDonutChartCard(
    asnSegments: List<DonutSegment>,
    layananSegments: List<DonutSegment>,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    var selectedDataset by remember { mutableStateOf("asn") }
    var selectedSegIndex by remember(selectedDataset) { mutableIntStateOf(-1) }
    var animateIn by remember { mutableStateOf(false) }

    LaunchedEffect(selectedDataset) {
        animateIn = false
        animateIn = true
    }

    val sweepProgress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing),
        label = "donut_sweep_progress"
    )

    val activeSegments = remember(selectedDataset, asnSegments, layananSegments) {
        val raw = if (selectedDataset == "asn") asnSegments else layananSegments
        raw.filter { it.value > 0 }
    }
    val totalValue = remember(activeSegments) { activeSegments.sumOf { it.value } }
    val inspected = activeSegments.getOrNull(selectedSegIndex)

    SiasnSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_interactive_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SiasnSectionHeader(
                title = "Analitik Interaktif",
                subtitle = "Ketuk segmen untuk melihat rincian",
                icon = Icons.Rounded.DonutLarge,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
            )

            ModernSegmentedSelector(
                options = listOf("asn", "layanan"),
                selected = selectedDataset,
                onSelect = { key ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedDataset = key
                },
                labelProvider = { key -> if (key == "asn") "Komposisi ASN" else "Status Usulan" }
            )

            if (totalValue <= 0) {
                Text(
                    text = "Belum ada data untuk ditampilkan pada grafik ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(CircleShape)
                            .springClickable(pressedScale = 0.96f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSegIndex = if (activeSegments.isEmpty()) -1
                                else if (selectedSegIndex + 1 >= activeSegments.size) -1
                                else selectedSegIndex + 1
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            val baseStroke = 16.dp.toPx()
                            val activeStroke = 21.dp.toPx()
                            val diameter = size.minDimension - activeStroke
                            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                            val arcSize = Size(diameter, diameter)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = baseStroke, cap = StrokeCap.Round)
                            )

                            var startAngle = -90f
                            val gap = if (activeSegments.size > 1) 4.5f else 0f
                            activeSegments.forEachIndexed { idx, seg ->
                                val rawSweep = (seg.value.toFloat() / totalValue.toFloat()) * 360f
                                val drawSweep = ((rawSweep - gap).coerceAtLeast(2f)) * sweepProgress
                                val isSel = idx == selectedSegIndex
                                val strokeW = if (isSel) activeStroke else baseStroke
                                val segAlpha = if (selectedSegIndex == -1 || isSel) 1f else 0.34f
                                if (isSel) {
                                    drawArc(
                                        color = seg.color.copy(alpha = 0.24f),
                                        startAngle = startAngle,
                                        sweepAngle = drawSweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = activeStroke + 7.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                drawArc(
                                    color = seg.color.copy(alpha = segAlpha),
                                    startAngle = startAngle,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                startAngle += rawSweep
                            }
                        }

                        AnimatedContent(
                            targetState = inspected,
                            transitionSpec = {
                                (fadeIn(tween(200)) + scaleIn(initialScale = 0.88f)).togetherWith(
                                    fadeOut(tween(140)) + scaleOut(targetScale = 0.88f)
                                )
                            },
                            label = "donut_center_readout"
                        ) { seg ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                if (seg == null) {
                                    Text(
                                        text = totalValue.toString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (selectedDataset == "asn") "Total ASN" else "Total Usulan",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    val pct = ((seg.value * 100f) / totalValue).roundToInt()
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = seg.color
                                    )
                                    Text(
                                        text = "${seg.value} data",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Interactive legend chips
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeSegments.forEachIndexed { idx, seg ->
                            val isSel = idx == selectedSegIndex
                            val pct = ((seg.value * 100f) / totalValue).roundToInt()
                            val chipBg by animateColorAsState(
                                targetValue = if (isSel) seg.color.copy(alpha = if (ext.isDark) 0.16f else 0.10f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                animationSpec = tween(200),
                                label = "donut_leg_bg_$idx"
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = chipBg,
                                border = BorderStroke(
                                    width = if (isSel) 1.dp else 0.65.dp,
                                    color = if (isSel) seg.color.copy(alpha = 0.45f) else ext.cardBorder.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .springClickable(pressedScale = 0.96f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedSegIndex = if (isSel) -1 else idx
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(seg.color)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = seg.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSel) {
                                            Text(
                                                text = seg.detail,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${seg.value} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) seg.color else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Immutable
data class BezetingUnitMetric(
    val unitName: String,
    val eksisting: Int,
    val kebutuhan: Int
)

/**
 * Interactive visual fulfillment card for Bezeting:
 * Animated overall fulfillment gauge + tappable horizontal progress bars per unit kerja.
 */
@Composable
fun BezetingFulfillmentVisualCard(
    totalEksisting: Int,
    totalAbk: Int,
    unitMetrics: List<BezetingUnitMetric>,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    var selectedUnit by remember { mutableStateOf<String?>(null) }
    var animateBars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateBars = true }

    val overallRatio = if (totalAbk > 0) (totalEksisting.toFloat() / totalAbk.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedOverall by animateFloatAsState(
        targetValue = if (animateBars) overallRatio else 0f,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "bezeting_overall_fill"
    )
    val overallPct = (overallRatio * 100f).roundToInt()
    val gaugeColor = when {
        overallRatio >= 0.85f -> ext.success
        overallRatio >= 0.60f -> ext.warning
        else -> ext.danger
    }

    SiasnSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bezeting_visual_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val strokeW = 9.dp.toPx()
                        val d = size.minDimension - strokeW
                        val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                        val sz = Size(d, d)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = gaugeColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedOverall,
                            useCenter = false,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$overallPct%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = gaugeColor
                        )
                        Text(
                            text = "Terisi",
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = ext.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Progres Pemenuhan ABK",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "$totalEksisting terisi dari $totalAbk kebutuhan formasi (${(totalAbk - totalEksisting).coerceAtLeast(0)} lowong).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (unitMetrics.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    unitMetrics.take(5).forEach { unit ->
                        val ratio = if (unit.kebutuhan > 0) (unit.eksisting.toFloat() / unit.kebutuhan.toFloat()).coerceIn(0f, 1f) else 0f
                        val animFill by animateFloatAsState(
                            targetValue = if (animateBars) ratio else 0f,
                            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                            label = "bez_unit_bar_${unit.unitName}"
                        )
                        val isSel = selectedUnit == unit.unitName
                        val barColor = when {
                            ratio >= 1f -> ext.success
                            ratio >= 0.65f -> ext.info
                            else -> ext.warning
                        }
                        val barHeight by animateDpAsState(
                            targetValue = if (isSel) 10.dp else 7.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "bez_bar_h_${unit.unitName}"
                        )
                        val lowong = (unit.kebutuhan - unit.eksisting).coerceAtLeast(0)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSel) barColor.copy(alpha = if (ext.isDark) 0.16f else 0.10f)
                                    else Color.Transparent
                                )
                                .springClickable(pressedScale = 0.98f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedUnit = if (isSel) null else unit.unitName
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = unit.unitName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${unit.eksisting}/${unit.kebutuhan} (${(ratio * 100f).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barHeight)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animFill.coerceAtLeast(0.02f))
                                        .height(barHeight)
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                            AnimatedVisibility(visible = isSel) {
                                Text(
                                    text = if (lowong > 0) "Sisa lowongan: $lowong formasi perlu pemenuhan / penunjukan Plt."
                                    else "Seluruh kebutuhan ABK unit kerja ini telah terpenuhi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
