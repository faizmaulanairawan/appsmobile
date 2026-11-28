package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraBorder
import com.example.ui.theme.AuroraCanvas
import com.example.ui.theme.AuroraCyan300
import com.example.ui.theme.AuroraTopEnd
import com.example.ui.theme.AuroraTopMid
import com.example.ui.theme.AuroraTopStart
import com.example.ui.theme.AuroraViolet400
import com.example.ui.theme.IceBlue400
import com.example.ui.theme.IceIndigo400
import com.example.ui.theme.IndigoHeaderEnd
import com.example.ui.theme.IndigoHeaderStart
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianTopEnd
import com.example.ui.theme.ObsidianTopStart
import com.example.ui.theme.PorcelainCanvas
import com.example.ui.theme.PorcelainCardBorder
import com.example.ui.theme.RoyalBlue600
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode
import com.example.ui.theme.Sky300
import com.example.ui.theme.Teal400
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * GPU draw-phase living ambient aura orbs & floating stardust particles.
 * Adapts smoothly to Putih (soft porcelain sky mist), Gelap (cobalt-cyan nebula),
 * and Aurora (emerald-teal & warm gold waves) with zero recompositions per frame.
 */
@Composable
fun SiasnAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val ext = SiasnTheme.colors
    val infinite = rememberInfiniteTransition(label = "siasn_ambient_orbs")
    val driftPhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_drift_phase"
    )
    val pulseState = infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )

    val glow1 = ext.ambientGlowPrimary
    val glow2 = ext.ambientGlowSecondary
    val accentSpark = ext.heroAccent
    val isAurora = ext.themeMode == SiasnThemeMode.AURORA
    val isDark = ext.isDark

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val angle = driftPhaseState.value
        val pulse = pulseState.value

        // Orb 1: Top-right drifting radial glow
        val c1 = Offset(
            x = w * (0.82f + 0.08f * cos(angle)),
            y = h * (0.14f + 0.05f * sin(angle))
        )
        val r1 = (w.coerceAtLeast(h) * 0.56f) * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow1.copy(alpha = (glow1.alpha * intensity).coerceIn(0f, 0.45f)), Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )

        // Orb 2: Mid-left counter-drifting radial glow
        val c2 = Offset(
            x = w * (0.16f + 0.07f * sin(angle * 0.85f)),
            y = h * (0.58f + 0.06f * cos(angle * 0.85f))
        )
        val r2 = (w.coerceAtLeast(h) * 0.50f) * (2f - pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow2.copy(alpha = (glow2.alpha * intensity).coerceIn(0f, 0.40f)), Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )

        // Orb 3: Aurora Borealis sweeping polar curtain wave vs Dark subtle nebula accent
        if (isAurora) {
            // Sweeping translucent Northern Lights diagonal curtain ribbon
            val waveShift = sin(angle * 0.7f) * w * 0.14f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        AuroraViolet400.copy(alpha = 0.12f * intensity),
                        Teal400.copy(alpha = 0.14f * intensity),
                        AuroraCyan300.copy(alpha = 0.08f * intensity),
                        Color.Transparent
                    ),
                    start = Offset(waveShift, h * 0.06f),
                    end = Offset(w + waveShift, h * 0.62f)
                )
            )
            val c3 = Offset(
                x = w * (0.54f + 0.16f * cos(angle + 1.4f)),
                y = h * (0.86f + 0.04f * sin(angle + 1.4f))
            )
            val r3 = w * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraViolet400.copy(alpha = 0.13f * intensity), Color.Transparent),
                    center = c3,
                    radius = r3
                ),
                radius = r3,
                center = c3
            )
        } else if (isDark) {
            val c3 = Offset(
                x = w * (0.56f + 0.14f * cos(angle + 1.6f)),
                y = h * (0.86f + 0.04f * sin(angle + 1.6f))
            )
            val r3 = w * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IceIndigo400.copy(alpha = 0.08f * intensity), Color.Transparent),
                    center = c3,
                    radius = r3
                ),
                radius = r3,
                center = c3
            )
        }

        // Subtle floating bokeh / starlight particles
        val dotAlphaBase = when (ext.themeMode) {
            SiasnThemeMode.LIGHT -> 0.09f
            SiasnThemeMode.DARK -> 0.15f
            SiasnThemeMode.AURORA -> 0.28f
        } * intensity
        for (i in 0 until 7) {
            val phase = angle + i * 0.95f
            val px = w * (0.10f + ((i * 19) % 80) / 100f) + 14f * cos(phase)
            val py = h * (0.09f + ((i * 23) % 78) / 100f) + 18f * sin(phase * 0.9f)
            val twinkle = 0.40f + 0.60f * ((sin(phase * 1.6f) + 1f) / 2f)
            val dotRadius = (2.0f + (i % 3) * 1.2f).dp.toPx()
            val particleColor = if (isAurora && i % 2 == 1) AuroraViolet400 else accentSpark
            drawCircle(
                color = particleColor.copy(alpha = (dotAlphaBase * twinkle).coerceIn(0f, 0.48f)),
                radius = dotRadius,
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Draw-phase diagonal glass shimmer sweep effect (zero recompositions per frame).
 */
fun Modifier.siasnShimmerSweep(
    durationMillis: Int = 4600,
    highlightAlpha: Float = 0.18f
): Modifier = composed {
    val ext = SiasnTheme.colors
    val infinite = rememberInfiniteTransition(label = "siasn_shimmer_sweep")
    val progressState = infinite.animateFloat(
        initialValue = -0.65f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep_progress"
    )
    val tint = ext.shimmerHighlight.copy(alpha = highlightAlpha)
    drawWithContent {
        drawContent()
        val p = progressState.value
        val w = size.width
        val h = size.height
        if (w > 0f && h > 0f) {
            val bandWidth = w * 0.42f
            val startX = p * w - bandWidth * 0.5f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, tint, Color.Transparent),
                    start = Offset(startX, 0f),
                    end = Offset(startX + bandWidth, h)
                )
            )
        }
    }
}

/**
 * Radiant ripple/sheen wave overlay triggered briefly whenever the user switches theme modes,
 * giving tactile visual confirmation of the theme morph.
 */
@Composable
fun SiasnThemeTransitionWave(
    themeMode: SiasnThemeMode,
    modifier: Modifier = Modifier
) {
    var initialized by remember { mutableStateOf(false) }
    val waveProgress = remember { Animatable(1f) }

    LaunchedEffect(themeMode) {
        if (!initialized) {
            initialized = true
        } else {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = SiasnSilkEasing)
            )
        }
    }

    val p = waveProgress.value
    if (p < 0.999f) {
        val waveTint = when (themeMode) {
            SiasnThemeMode.LIGHT -> Sky300
            SiasnThemeMode.DARK -> IceBlue400
            SiasnThemeMode.AURORA -> Teal400
        }
        val secondaryWaveTint = when (themeMode) {
            SiasnThemeMode.LIGHT -> RoyalBlue600
            SiasnThemeMode.DARK -> IceIndigo400
            SiasnThemeMode.AURORA -> AuroraViolet400
        }
        Canvas(modifier = modifier.fillMaxSize()) {
            val maxRadius = (size.width + size.height) * 0.85f
            val radius = (maxRadius * p).coerceAtLeast(1f)
            val fadeAlpha = ((1f - p) * 0.32f).coerceIn(0f, 0.32f)
            val origin = Offset(size.width * 0.84f, size.height * 0.08f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        waveTint.copy(alpha = fadeAlpha * 0.55f),
                        secondaryWaveTint.copy(alpha = fadeAlpha),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = radius
                ),
                radius = radius,
                center = origin
            )
        }
    }
}

/**
 * Animated rotating + scaling icon representing the current [SiasnThemeMode].
 */
@Composable
fun ThemeModeAnimatedIcon(
    themeMode: SiasnThemeMode,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    AnimatedContent(
        targetState = themeMode,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.65f)).togetherWith(
                fadeOut(tween(150)) + scaleOut(targetScale = 0.65f)
            )
        },
        label = "theme_mode_icon"
    ) { mode ->
        val icon = when (mode) {
            SiasnThemeMode.LIGHT -> Icons.Rounded.LightMode
            SiasnThemeMode.DARK -> Icons.Rounded.DarkMode
            SiasnThemeMode.AURORA -> Icons.Rounded.AutoAwesome
        }
        Icon(
            imageVector = icon,
            contentDescription = "Ganti Tema (${mode.label})",
            tint = tint,
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    rotationZ = when (mode) {
                        SiasnThemeMode.LIGHT -> 0f
                        SiasnThemeMode.DARK -> -12f
                        SiasnThemeMode.AURORA -> 8f
                    }
                }
        )
    }
}

/**
 * Interactive 3-Mode Visual Theme Picker (Putih, Gelap, Aurora Zamrud)
 * with live miniature palette previews, glowing active border, and spring bounce.
 */
@Composable
fun SiasnThemeModeSelector(
    selectedMode: SiasnThemeMode,
    onSelectMode: (SiasnThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TEMA & TAMPILAN",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = selectedMode.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SiasnThemeMode.entries.forEach { mode ->
                ThemePreviewCard(
                    mode = mode,
                    selected = mode == selectedMode,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    mode: SiasnThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "theme_card_border_w_${mode.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(220),
        label = "theme_card_border_c_${mode.name}"
    )

    val (previewBg, headerBrush, accentPill, cardPreviewBorder) = when (mode) {
        SiasnThemeMode.LIGHT -> Quadruple(
            PorcelainCanvas,
            Brush.horizontalGradient(listOf(IndigoHeaderStart, IndigoHeaderEnd)),
            RoyalBlue600,
            PorcelainCardBorder
        )
        SiasnThemeMode.DARK -> Quadruple(
            ObsidianCanvas,
            Brush.horizontalGradient(listOf(ObsidianTopStart, ObsidianTopEnd)),
            IceBlue400,
            ObsidianBorder
        )
        SiasnThemeMode.AURORA -> Quadruple(
            AuroraCanvas,
            Brush.horizontalGradient(listOf(AuroraTopStart, AuroraTopMid, AuroraTopEnd)),
            Teal400,
            AuroraBorder
        )
    }

    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 96.dp)
            .clip(RoundedCornerShape(16.dp))
            .springClickable(pressedScale = 0.94f) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("theme_mode_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Miniature live theme mockup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewBg)
                    .then(if (selected) Modifier.siasnShimmerSweep(durationMillis = 3200, highlightAlpha = 0.22f) else Modifier)
            ) {
                // Mini header strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(headerBrush)
                )
                // Mini floating cards & accent pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (mode == SiasnThemeMode.LIGHT) Color.White else cardPreviewBorder.copy(alpha = 0.7f))
                    )
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(accentPill)
                    )
                }
                if (mode == SiasnThemeMode.AURORA) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AuroraViolet400)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mode.subtitle,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Aktif",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
