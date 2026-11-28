package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode

@Immutable
data class SiasnNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Sleek Floating Capsule Navigation Bar:
 * Truly floats above the bottom edge with zero full-width bottom scrim,
 * crisp elevated capsule island, compact accessible items, and contained active icon pill.
 */
@Composable
fun SiasnFloatingBottomBar(
    destinations: List<SiasnNavDestination>,
    currentRoute: String,
    badgeCounts: Map<String, Int> = emptyMap(),
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val mode = ext.themeMode
    val pillColor = MaterialTheme.colorScheme.surface
    val pillBorder = ext.cardBorder.copy(alpha = if (ext.isDark) 0.70f else 0.85f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(28.dp),
            color = pillColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = if (ext.isDark) 6.dp else 10.dp,
            border = BorderStroke(0.9.dp, pillBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val badgeCount = badgeCounts[dest.route] ?: 0
                    SiasnFloatingNavItem(
                        dest = dest,
                        selected = selected,
                        badgeCount = badgeCount,
                        themeMode = mode,
                        onClick = { onNavigate(dest.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SiasnFloatingNavItem(
    dest: SiasnNavDestination,
    selected: Boolean,
    badgeCount: Int,
    themeMode: SiasnThemeMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f),
        label = "nav_press_${dest.route}"
    )

    val activeAccent = if (themeMode == SiasnThemeMode.AURORA) ext.heroAccent else ext.accentPrimary

    val iconTint by animateColorAsState(
        targetValue = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        animationSpec = tween(220),
        label = "nav_icon_tint_${dest.route}"
    )

    val labelColor by animateColorAsState(
        targetValue = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
        animationSpec = tween(220),
        label = "nav_label_color_${dest.route}"
    )

    val pillWidth by animateDpAsState(
        targetValue = if (selected) 40.dp else 26.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_pill_w_${dest.route}"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 380f),
        label = "nav_icon_scale_${dest.route}"
    )

    val badgePulseState = if (badgeCount > 0) {
        rememberInfiniteTransition(label = "nav_badge_pulse_${dest.route}").animateFloat(
            initialValue = 1f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nav_badge_scale_${dest.route}"
        )
    } else {
        null
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .testTag(dest.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(pillWidth)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (selected) activeAccent.copy(alpha = if (ext.isDark) 0.16f else 0.12f)
                    else Color.Transparent
                )
        ) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.82f)).togetherWith(
                        fadeOut(tween(120)) + scaleOut(targetScale = 0.82f)
                    )
                },
                label = "nav_icon_swap_${dest.route}"
            ) { isSel ->
                Icon(
                    imageVector = if (isSel) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                    tint = iconTint,
                    modifier = Modifier
                        .size(19.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
            }

            if (badgeCount > 0) {
                val badgeText = if (badgeCount > 9) "9+" else badgeCount.toString()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-1).dp, y = (-1).dp)
                        .graphicsLayer {
                            val s = badgePulseState?.value ?: 1f
                            scaleX = s
                            scaleY = s
                        }
                        .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = MaterialTheme.colorScheme.onError,
                        fontSize = 8.5.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        Text(
            text = dest.label,
            color = labelColor,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Floating Vertical Capsule Navigation Rail for medium/expanded screens (tablets & foldables).
 */
@Composable
fun SiasnFloatingNavRail(
    destinations: List<SiasnNavDestination>,
    currentRoute: String,
    badgeCounts: Map<String, Int> = emptyMap(),
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val mode = ext.themeMode

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(Color.Transparent)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxHeight()
                .width(82.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = if (ext.isDark) 6.dp else 10.dp,
            border = BorderStroke(0.9.dp, ext.cardBorder.copy(alpha = if (ext.isDark) 0.70f else 0.85f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val badgeCount = badgeCounts[dest.route] ?: 0
                    SiasnFloatingNavItem(
                        dest = dest,
                        selected = selected,
                        badgeCount = badgeCount,
                        themeMode = mode,
                        onClick = { onNavigate(dest.route) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
