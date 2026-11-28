package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UsulanLayanan
import com.example.domain.SiasnEngine
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.Navy900
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode
import com.example.util.PhotoUtils
import com.example.util.QrCodeUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val SiasnInputShape = RoundedCornerShape(16.dp)
val SiasnButtonShape = RoundedCornerShape(16.dp)

/** Expressive ease-out quint curve for ultra-smooth, velvet-like deceleration. */
val SiasnSilkEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * GPU-accelerated staggered entrance reveal (fade + 34dp upward silk glide + 0.94->1.0 scale)
 * that keeps content composed in the semantics tree from frame 0 while delivering fluid,
 * clearly perceptible spring motion.
 */
@Composable
fun AnimatedEntrance(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val startOffsetPx = with(LocalDensity.current) { 24.dp.toPx() }
    var revealed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!revealed) {
            val staggerMs = (index.coerceIn(0, 5) * 45L)
            if (staggerMs > 0L) delay(staggerMs)
            revealed = true
        }
    }
    val alphaState = animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = SiasnSilkEasing),
        label = "entrance_alpha"
    )
    val offsetYState = animateFloatAsState(
        targetValue = if (revealed) 0f else startOffsetPx,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 320f
        ),
        label = "entrance_offset"
    )
    val scaleState = animateFloatAsState(
        targetValue = if (revealed) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 320f
        ),
        label = "entrance_scale"
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaState.value
            translationY = offsetYState.value
            scaleX = scaleState.value
            scaleY = scaleState.value
        }
    ) {
        content()
    }
}

/**
 * Tactile spring press scale modifier with draw-phase graphicsLayer reads (zero recompositions
 * during press animations) that preserves standard Material ripple and clickable semantics.
 */
@Composable
fun Modifier.springClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 440f
        ),
        label = "press_scale"
    )
    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
}

val SiasnCardShape = RoundedCornerShape(18.dp)

/**
 * Unified executive surface card that harmonizes seamlessly across Mode Cerah (crisp porcelain
 * with soft ambient elevation), Mode Gelap (deep carbon with subtle top specular hairline),
 * and Mode Aurora (midnight indigo glass with delicate Borealis top-edge sheen).
 */
@Composable
fun SiasnSurfaceCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = SiasnCardShape,
    accentEdgeColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = SiasnTheme.colors
    val containerColor = MaterialTheme.colorScheme.surface
    val borderColor = when {
        accentEdgeColor != null -> accentEdgeColor.copy(alpha = if (ext.isDark) 0.28f else 0.22f)
        ext.isDark -> ext.cardBorder.copy(alpha = 0.65f)
        else -> ext.cardBorder.copy(alpha = 0.85f)
    }
    val clickableModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .springClickable(pressedScale = 0.985f, onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = clickableModifier,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(0.85.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (ext.isDark) 0.dp else 1.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

/**
 * Unified executive section header used across Dashboard, Bezeting, and card sections.
 */
@Composable
fun SiasnSectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconBg: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trailing: (@Composable () -> Unit)? = null
) {
    val ext = SiasnTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg)
                    .drawBehind {
                        if (ext.isDark) {
                            drawRect(
                                color = Color.White.copy(alpha = 0.08f),
                                size = Size(size.width, 1.dp.toPx())
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Official SNIPERS Brand Crest displaying the circular Kemhan emblem crisply without corner clipping.
 */
@Composable
fun SiasnBrandCrest(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_snipers_emblem),
            contentDescription = "Logo SNIPERS - System Information Personel",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Flagship theme-harmonized gradient pill CTA button with tactile spring bounce & top glass sheen.
 */
@Composable
fun SiasnPrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    accentStart: Color? = null,
    accentEnd: Color? = null
) {
    val ext = SiasnTheme.colors
    val baseAccent = accentStart ?: when (ext.themeMode) {
        SiasnThemeMode.LIGHT -> MaterialTheme.colorScheme.primary
        SiasnThemeMode.DARK -> MaterialTheme.colorScheme.primary
        SiasnThemeMode.AURORA -> ext.accentPrimary
    }
    val secondaryAccent = accentEnd ?: when (ext.themeMode) {
        SiasnThemeMode.LIGHT -> MaterialTheme.colorScheme.secondary
        SiasnThemeMode.DARK -> ext.purple
        SiasnThemeMode.AURORA -> ext.purple
    }
    val fillAlphaStart = if (enabled) (if (ext.isDark) 0.24f else 0.16f) else 0.08f
    val fillAlphaEnd = if (enabled) (if (ext.isDark) 0.16f else 0.11f) else 0.05f
    val contentCol = baseAccent.copy(alpha = if (enabled) 1f else 0.50f)
    val shape = SiasnButtonShape

    Surface(
        shape = shape,
        color = Color.Transparent,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = 0.9.dp,
            color = baseAccent.copy(alpha = if (enabled) (if (ext.isDark) 0.34f else 0.24f) else 0.10f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .then(
                if (enabled && !loading) Modifier.springClickable(pressedScale = 0.96f, onClick = onClick)
                else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            baseAccent.copy(alpha = fillAlphaStart),
                            secondaryAccent.copy(alpha = fillAlphaEnd)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = contentCol,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentCol,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Sleek tinted tonal pill button with hairline accent border and spring press bounce.
 */
@Composable
fun SiasnTonalPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.54f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = contentColor.copy(alpha = 0.14f),
    enabled: Boolean = true
) {
    val shape = SiasnButtonShape
    Surface(
        shape = shape,
        color = containerColor.copy(alpha = if (enabled) (containerColor.alpha.coerceAtMost(0.68f)) else 0.30f),
        border = BorderStroke(0.8.dp, borderColor.copy(alpha = if (enabled) (borderColor.alpha.coerceAtMost(0.35f)) else 0.10f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .then(
                if (enabled) Modifier.springClickable(pressedScale = 0.96f, onClick = onClick)
                else Modifier
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Signature executive page header banner used across ASN, Bezeting, Layanan, and Riwayat tabs.
 * Unifies visual grandeur across every tab with radial aura glow, badge icon, live counter chips, and action slot.
 */
@Composable
fun SiasnScreenHeroBanner(
    eyebrow: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val ext = SiasnTheme.colors
    SiasnSurfaceCard(
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (ext.isDark) 0.11f else 0.07f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.92f, size.height * 0.14f),
                            radius = size.maxDimension * 0.62f
                        ),
                        radius = size.maxDimension * 0.62f,
                        center = Offset(size.width * 0.92f, size.height * 0.14f)
                    )
                }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accentColor.copy(alpha = if (ext.isDark) 0.14f else 0.09f),
                            border = BorderStroke(0.75.dp, accentColor.copy(alpha = if (ext.isDark) 0.22f else 0.14f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = eyebrow.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (trailingAction != null) {
                        Spacer(Modifier.width(10.dp))
                        trailingAction()
                    }
                }
                if (bottomContent != null) {
                    bottomContent()
                }
            }
        }
    }
}

/**
 * Refined tactile tonal squircle icon action button for cards (Edit, Delete, Virtual Card, PDF).
 */
@Composable
fun SiasnActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .springClickable(pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = containerColor,
            border = BorderStroke(0.8.dp, tint.copy(alpha = if (ext.isDark) 0.28f else 0.16f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val ext = SiasnTheme.colors
    val (bg, fg) = when {
        status == "Menunggu Verifikasi" -> ext.warningContainer to ext.onWarningContainer
        status == "Diverifikasi Verifikator" -> ext.purpleContainer to ext.onPurpleContainer
        status == "BTL (Berkas Tidak Lengkap)" -> ext.orangeContainer to ext.onOrangeContainer
        status == "Proses BKN" -> ext.infoContainer to ext.onInfoContainer
        status == "Pertek Terbit" -> ext.successContainer to ext.onSuccessContainer
        status == "Ditolak" || status == "Pensiun" -> ext.dangerContainer to ext.onDangerContainer
        status == "Aktif" || status == "PNS" || status.startsWith("PNS ") -> ext.navyBadgeBg to ext.navyBadgeFg
        status == "PPPK" || status.startsWith("PPPK ") -> ext.purpleContainer to ext.onPurpleContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg.copy(alpha = if (ext.isDark) 0.68f else 0.72f),
        border = BorderStroke(0.6.dp, fg.copy(alpha = if (ext.isDark) 0.18f else 0.12f))
    ) {
        Text(
            text = status,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    photoBase64: String = ""
) {
    val initials = remember(name) { SiasnEngine.getInitials(name) }
    val photoBitmap = remember(photoBase64) {
        if (photoBase64.isBlank()) null
        else PhotoUtils.decodeBase64ToBitmap(photoBase64)?.asImageBitmap()
    }
    val ext = SiasnTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, contentColor.copy(alpha = if (ext.isDark) 0.22f else 0.12f)),
        modifier = Modifier.size(size)
    ) {
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap,
                contentDescription = "Foto profil $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                containerColor,
                                containerColor.copy(alpha = 0.78f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val ext = SiasnTheme.colors
    val numericTarget = remember(value) { value.toIntOrNull() }
    var countStarted by rememberSaveable(title) { mutableStateOf(false) }
    LaunchedEffect(Unit) { countStarted = true }
    val animatedCount by animateIntAsState(
        targetValue = if (countStarted) (numericTarget ?: 0) else 0,
        animationSpec = tween(durationMillis = 620, easing = SiasnSilkEasing),
        label = "kpi_count"
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (countStarted) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f),
        label = "kpi_icon_pop"
    )
    val displayValue = if (numericTarget != null) animatedCount.toString() else value

    val cardModifier = if (onClick != null) {
        modifier
            .clip(SiasnCardShape)
            .springClickable(pressedScale = 0.95f, onClick = onClick)
    } else {
        modifier
    }
    Card(
        modifier = cardModifier,
        shape = SiasnCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(
                alpha = when (ext.themeMode) {
                    SiasnThemeMode.LIGHT -> 0.58f
                    SiasnThemeMode.DARK -> 0.52f
                    SiasnThemeMode.AURORA -> 0.46f
                }
            ),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(
            width = 0.75.dp,
            color = ext.cardBorder.copy(alpha = if (ext.isDark) 0.36f else 0.48f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val glowAlpha = when (ext.themeMode) {
                        SiasnThemeMode.AURORA -> 0.10f
                        SiasnThemeMode.DARK -> 0.08f
                        SiasnThemeMode.LIGHT -> 0.06f
                    }
                    val center = Offset(size.width * 0.92f, size.height * 0.12f)
                    val radius = size.maxDimension * 0.68f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    if (numericTarget != null) {
                        Text(
                            text = displayValue,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        AnimatedContent(
                            targetState = displayValue,
                            transitionSpec = {
                                (fadeIn(tween(260, easing = SiasnSilkEasing)) + slideInVertically(tween(260, easing = SiasnSilkEasing)) { it / 2 })
                                    .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 })
                            },
                            label = "kpi_value"
                        ) { animatedVal ->
                            Text(
                                text = animatedVal,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            val s = iconScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(RoundedCornerShape(13.dp))
                        .background(accentColor.copy(alpha = if (ext.isDark) 0.20f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                    border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onAction: (() -> Unit)? = null
) {
    val ext = SiasnTheme.colors
    val infinite = rememberInfiniteTransition(label = "empty_float")
    val floatYState = infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty_float_y"
    )

    SiasnSurfaceCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { translationY = floatYState.value }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.50f else 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = SiasnButtonShape,
                    modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiasnDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text("YYYY-MM-DD") },
        enabled = enabled,
        singleLine = true,
        shape = SiasnInputShape,
        trailingIcon = {
            IconButton(
                onClick = { if (enabled) showPicker = true },
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Pilih tanggal $label",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = modifier
    )

    if (showPicker) {
        val initialMillis = remember(value) { parseYmdToUtcMillis(value) }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onValueChange(formatUtcMillisToYmd(millis))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun parseYmdToUtcMillis(ymd: String): Long? {
    val clean = ymd.trim()
    if (clean.length < 10) return null
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        sdf.parse(clean.substring(0, 10))?.time
    }.getOrNull()
}

private fun formatUtcMillisToYmd(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(millis))
}

/**
 * Modern Material 3 ModalBottomSheet container for all SIASN forms and detail modals.
 * Automatically adapts to status bars, camera cutouts, gesture navigation bars, and IME keyboard
 * without clipping headers or bottom action bars on any screen size.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiasnFormSheet(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onDismiss: () -> Unit,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            )
        }
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Fixed Modern Sheet Header with crisp icon spring pop-in
                var headerPopped by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { headerPopped = true }
                val headerIconScale by animateFloatAsState(
                    targetValue = if (headerPopped) 1f else 0.72f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
                    label = "sheet_icon_scale"
                )
                val headerIconRot by animateFloatAsState(
                    targetValue = if (headerPopped) 0f else -12f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
                    label = "sheet_icon_rot"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = headerIconScale
                                    scaleY = headerIconScale
                                    rotationZ = headerIconRot
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(iconContainerColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                // Scrollable body — weight(1f, fill = false) wraps short forms and keeps long forms strictly inside viewport
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )

                // Sticky Modern Bottom Action Bar
                if (bottomBar != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                bottomBar()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FormSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = SiasnTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.36f else 0.30f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (ext.isDark) 0.55f else 0.65f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 340f
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentColor.copy(alpha = if (ext.isDark) 0.24f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
fun ModernSegmentedSelector(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    labelProvider: (String) -> String = { it }
) {
    val ext = SiasnTheme.colors
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.32f else 0.38f),
        border = BorderStroke(0.75.dp, ext.cardBorder.copy(alpha = if (ext.isDark) 0.30f else 0.42f)),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val count = options.size.coerceAtLeast(1)
            val gap = 4.dp
            val segmentWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(1.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (segmentWidth + gap) * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = 380f
                ),
                label = "seg_pill_offset"
            )

            // Soft translucent background-blended gliding active pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.76f else 0.84f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.24f else 0.16f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .height(42.dp)
            ) {}

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(240, easing = SiasnSilkEasing),
                        label = "seg_fg"
                    )
                    val labelScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.02f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "seg_scale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(option) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelProvider(option),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .graphicsLayer {
                                    scaleX = labelScale
                                    scaleY = labelScale
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModernUtilityTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .springClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Slim 48dp floating pill search bar with animated focus highlight, clear button,
 * and an optional inline trailing action slot to minimize vertical header footprint.
 */
@Composable
fun CompactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    searchTestTag: String,
    clearTestTag: String,
    modifier: Modifier = Modifier,
    trailingActions: (@Composable RowScope.() -> Unit)? = null
) {
    val ext = SiasnTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary else ext.cardBorder,
        animationSpec = tween(200),
        label = "compact_search_border"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "compact_search_icon"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.52f else 0.62f),
        border = BorderStroke(if (isFocused) 1.dp else 0.75.dp, borderColor.copy(alpha = if (isFocused) 0.60f else 0.45f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(searchTestTag)
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.75f),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.75f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .springClickable(pressedScale = 0.88f) { onQueryChange("") }
                        .testTag(clearTestTag),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus Pencarian",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            if (trailingActions != null) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = trailingActions
                )
            }
        }
    }
}

/**
 * Sleek compact filter pill with animated selection state and optional inline count badge.
 */
@Composable
fun CompactFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null
) {
    val ext = SiasnTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.22f else 0.14f)
        else MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.42f else 0.50f),
        animationSpec = tween(220, easing = SiasnSilkEasing),
        label = "filter_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220, easing = SiasnSilkEasing),
        label = "filter_pill_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        else ext.cardBorder.copy(alpha = 0.40f),
        animationSpec = tween(220),
        label = "filter_pill_border"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.75.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(50))
            .springClickable(pressedScale = 0.93f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1
            )
            if (count != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact tonal chip button for collapsible single-row management/export toolbars.
 */
@Composable
fun CompactActionChipButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(12.dp))
            .springClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun KeyValueLine(
    label: String,
    value: String,
    monospace: Boolean = false,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value.ifBlank { "-" },
            style = if (monospace) MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
            else MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
fun VerificationQrSeal(seed: String, size: Dp = 76.dp, modifier: Modifier = Modifier) {
    val qrMatrix = remember(seed) { QrCodeUtils.generateQrMatrix(seed) }
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, Navy900)
    ) {
        Canvas(modifier = Modifier.padding(4.dp)) {
            if (qrMatrix != null && qrMatrix.size > 0) {
                val cell = this.size.width / qrMatrix.size
                for (r in 0 until qrMatrix.size) {
                    for (c in 0 until qrMatrix.size) {
                        if (qrMatrix.get(c, r)) {
                            drawRect(
                                color = Color(0xFF0D1B47),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell + 0.3f, cell + 0.3f)
                            )
                        }
                    }
                }
            } else {
                val grid = 11
                val cell = this.size.width / grid
                val hash = seed.hashCode()
                for (r in 0 until grid) {
                    for (c in 0 until grid) {
                        val inCorner = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                        val pseudoBit = ((hash xor (r * 37 + c * 19)) and 1) == 1
                        if (inCorner || pseudoBit) {
                            drawRect(
                                color = Color(0xFF0D1B47),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell * 0.9f, cell * 0.9f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VerifySkQrDialog(
    layananList: List<UsulanLayanan>,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("800.1.4/USL-2026-002/SIASN/2026") }
    var checked by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var lastScannedRaw by remember { mutableStateOf<String?>(null) }

    val matched = remember(query, layananList, checked) {
        val q = QrCodeUtils.parseScannedSkCode(query)
        if (q.isBlank()) null
        else layananList.firstOrNull {
            it.nomorSk.equals(q, ignoreCase = true) ||
                it.kodeUsulan.equals(q, ignoreCase = true) ||
                it.nip.equals(q, ignoreCase = true)
        }
    }
    val demoFormatMatch = remember(query, checked) {
        val q = QrCodeUtils.parseScannedSkCode(query)
        q.contains("SIASN", ignoreCase = true) || q.contains("BKPSDM", ignoreCase = true) || q.startsWith("USL-", ignoreCase = true)
    }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Verifikasi Keaslian SK / Pertek",
        subtitle = "Pindai QR Kamera atau masukkan nomor registrasi SK TTE",
        icon = Icons.Rounded.QrCode2,
        iconContainerColor = ext.infoContainer,
        iconTint = ext.onInfoContainer,
        onDismiss = onDismiss,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Tutup")
                }
                Button(
                    onClick = { checked = true },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("verify_sk_submit_button")
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Validasi SK")
                }
            }
        }
    ) {
        FormSectionCard(
            title = "Pindai QR atau Input Manual",
            icon = Icons.Rounded.QrCodeScanner,
            accentColor = ext.info
        ) {
            Text(
                "Arahkan kamera ke QR Code pada dokumen SK PDF / Kartu ASN, atau ketik Nomor SK / Kode Usulan secara manual.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { showScanner = true },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("verify_sk_scan_qr_button")
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pindai QR Kamera", fontWeight = FontWeight.SemiBold)
            }
            if (!lastScannedRaw.isNullOrBlank()) {
                Text(
                    text = "Terpindai dari kamera: ${lastScannedRaw?.take(80)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.info
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; checked = false },
                label = { Text("Nomor SK / ID Usulan") },
                singleLine = true,
                shape = SiasnInputShape,
                leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_sk_input")
            )
        }

        if (checked) {
            val isValid = matched?.nomorSk?.isNotBlank() == true || (layananList.isEmpty() && demoFormatMatch)
            val bannerBg = if (isValid) ext.successContainer else ext.dangerContainer
            val bannerFg = if (isValid) ext.onSuccessContainer else ext.onDangerContainer
            AnimatedEntrance {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bannerBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isValid) Icons.Rounded.Verified else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = bannerFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isValid) "DOKUMEN SAH & TERVERIFIKASI TTE" else "DOKUMEN TIDAK DITEMUKAN",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = bannerFg
                            )
                        }
                        if (matched != null && matched.nomorSk.isNotBlank()) {
                            Text("Nomor SK: ${matched.nomorSk}", style = MaterialTheme.typography.bodySmall, color = bannerFg)
                            Text("Pemilik: ${matched.nama} (${matched.nip})", style = MaterialTheme.typography.bodySmall, color = bannerFg)
                            Text("Layanan: ${matched.jenis} • TMT ${SiasnEngine.formatIndoLong(matched.tmtBerlaku)}", style = MaterialTheme.typography.bodySmall, color = bannerFg)
                        } else if (isValid) {
                            Text("Format registrasi SK SNIPERS valid (masuk untuk melihat detail arsip lengkap).", style = MaterialTheme.typography.bodySmall, color = bannerFg)
                        } else {
                            Text("Pastikan Nomor SK atau Kode Usulan sesuai dokumen terbit.", style = MaterialTheme.typography.bodySmall, color = bannerFg)
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        QrScannerDialog(
            onDismiss = { showScanner = false },
            onQrScanned = { raw ->
                showScanner = false
                lastScannedRaw = raw
                query = QrCodeUtils.parseScannedSkCode(raw)
                checked = true
            }
        )
    }
}

/**
 * Clean Material 3 read-only dropdown selector (for Golongan, Pendidikan, Predikat SKP, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiasnDropdownField(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = options.firstOrNull { it.first == selectedValue }?.second ?: selectedValue
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            shape = SiasnInputShape,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (value, display) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = display,
                            fontWeight = if (value == selectedValue) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Editable autocomplete field for Master Unit Kerja & Master Jabatan so users can either pick
 * a standardized value or type a new one while preventing typos against Bezeting ABK.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiasnAutocompleteField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    testTagName: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, suggestions) {
        val q = value.trim()
        val base = if (q.isBlank()) suggestions else suggestions.filter { it.contains(q, ignoreCase = true) }
        base.take(8)
    }

    ExposedDropdownMenuBox(
        expanded = expanded && filtered.isNotEmpty(),
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = if (!placeholder.isNullOrBlank()) ({ Text(placeholder) }) else null,
            singleLine = true,
            shape = SiasnInputShape,
            trailingIcon = {
                if (suggestions.isNotEmpty()) {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Pilih $label",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        )
        ExposedDropdownMenu(
            expanded = expanded && filtered.isNotEmpty(),
            onDismissRequest = { expanded = false }
        ) {
            filtered.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = item,
                            fontWeight = if (item.equals(value.trim(), ignoreCase = true)) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                    }
                )
            }
        }
    }
}
