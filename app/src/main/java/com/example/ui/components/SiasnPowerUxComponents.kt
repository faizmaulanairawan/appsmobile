package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PegawaiAsn
import com.example.data.UsulanLayanan
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Purple400
import com.example.ui.theme.Rose400
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode
import com.example.ui.theme.Sky400
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 1. REAL-TIME NETWORK CONNECTIVITY BANNER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun rememberIsNetworkOnline(): State<Boolean> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(checkCurrentNetworkOnline(context)) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            onDispose {}
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    state.value = checkCurrentNetworkOnline(context)
                }

                override fun onLost(network: Network) {
                    state.value = checkCurrentNetworkOnline(context)
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    state.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }
            val registered = runCatching {
                cm.registerDefaultNetworkCallback(callback)
                true
            }.getOrDefault(false)
            onDispose {
                if (registered) {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }
        }
    }
    return state
}

private fun checkCurrentNetworkOnline(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
}

@Composable
fun SiasnConnectivityBanner(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    var wasOffline by remember { mutableStateOf(false) }
    var showRestoredBanner by remember { mutableStateOf(false) }

    LaunchedEffect(isOnline) {
        if (!isOnline) {
            wasOffline = true
            showRestoredBanner = false
        } else if (wasOffline) {
            showRestoredBanner = true
            delay(2800L)
            showRestoredBanner = false
            wasOffline = false
        }
    }

    val visible = !isOnline || showRestoredBanner
    val bgColor by animateColorAsState(
        targetValue = if (!isOnline) ext.dangerContainer else ext.successContainer,
        animationSpec = tween(260),
        label = "conn_banner_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (!isOnline) ext.onDangerContainer else ext.onSuccessContainer,
        animationSpec = tween(260),
        label = "conn_banner_fg"
    )

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(240)) + fadeIn(tween(220)),
        exit = shrinkVertically(tween(220)) + fadeOut(tween(180)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("connectivity_status_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (!isOnline) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                contentDescription = if (!isOnline) "Offline" else "Online",
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (!isOnline) {
                    "Mode Offline • Perubahan disimpan lokal & otomatis sinkron saat terhubung"
                } else {
                    "Koneksi Pulih • Sinkronisasi cloud kembali aktif"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. 1-TAP QUICK COPY MICRO-BUTTON (NIP / KODE USULAN / NOMOR SK)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun QuickCopyChipButton(
    textToCopy: String,
    clipLabel: String,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
    compactLabel: String? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val ext = SiasnTheme.colors
    var copied by remember(textToCopy) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    val bg by animateColorAsState(
        targetValue = if (copied) ext.successContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        animationSpec = tween(200),
        label = "quick_copy_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (copied) ext.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "quick_copy_fg"
    )

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .springClickable(pressedScale = 0.88f) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText(clipLabel, textToCopy))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                copied = true
                onCopied("$clipLabel tersalin: $textToCopy")
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f)).togetherWith(
                        fadeOut(tween(110)) + scaleOut(targetScale = 0.72f)
                    )
                },
                label = "quick_copy_icon"
            ) { isDone ->
                Icon(
                    imageVector = if (isDone) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = "Salin $clipLabel",
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            if (compactLabel != null || copied) {
                Text(
                    text = if (copied) "Tersalin" else compactLabel.orEmpty(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. QUICK SORT OPTIONS & COMPACT SORT CHIP
// ─────────────────────────────────────────────────────────────────────────────

enum class PegawaiSortOption(val label: String) {
    NAMA_ASC("Nama A–Z"),
    NAMA_DESC("Nama Z–A"),
    GOLONGAN_DESC("Golongan Tertinggi"),
    UNIT_ASC("Unit Kerja")
}

enum class LayananSortOption(val label: String) {
    TERBARU("Terbaru"),
    PRIORITAS_BTL("Prioritas BTL & Antre"),
    NAMA_ASC("Nama ASN A–Z"),
    JENIS_ASC("Jenis Layanan")
}

private val PNS_GOLONGAN_ORDER = listOf(
    "I/a", "I/b", "I/c", "I/d",
    "II/a", "II/b", "II/c", "II/d",
    "III/a", "III/b", "III/c", "III/d",
    "IV/a", "IV/b", "IV/c", "IV/d", "IV/e"
)

private val PPPK_GOLONGAN_ORDER = listOf(
    "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
    "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII"
)

fun asnGolonganRank(golongan: String): Int {
    val clean = golongan.trim()
    val pnsIdx = PNS_GOLONGAN_ORDER.indexOfFirst { it.equals(clean, ignoreCase = true) }
    if (pnsIdx >= 0) return 100 + pnsIdx
    val pppkIdx = PPPK_GOLONGAN_ORDER.indexOfFirst { it.equals(clean, ignoreCase = true) }
    if (pppkIdx >= 0) return 50 + pppkIdx
    return 0
}

fun sortPegawaiList(list: List<PegawaiAsn>, option: PegawaiSortOption): List<PegawaiAsn> = when (option) {
    PegawaiSortOption.NAMA_ASC -> list.sortedBy { it.nama.lowercase() }
    PegawaiSortOption.NAMA_DESC -> list.sortedByDescending { it.nama.lowercase() }
    PegawaiSortOption.GOLONGAN_DESC -> list.sortedWith(
        compareByDescending<PegawaiAsn> { asnGolonganRank(it.golongan) }
            .thenBy { it.nama.lowercase() }
    )
    PegawaiSortOption.UNIT_ASC -> list.sortedWith(
        compareBy<PegawaiAsn> { it.unitKerja.lowercase() }
            .thenBy { it.nama.lowercase() }
    )
}

private fun layananPriorityRank(status: String): Int = when (status) {
    "BTL (Berkas Tidak Lengkap)" -> 0
    "Menunggu Verifikasi" -> 1
    "Diverifikasi Verifikator" -> 2
    "Proses BKN" -> 3
    "Pertek Terbit" -> 4
    "Ditolak" -> 5
    else -> 6
}

fun sortLayananList(list: List<UsulanLayanan>, option: LayananSortOption): List<UsulanLayanan> = when (option) {
    LayananSortOption.TERBARU -> list.sortedWith(
        compareByDescending<UsulanLayanan> { it.tanggal }
            .thenByDescending { it.kodeUsulan }
    )
    LayananSortOption.PRIORITAS_BTL -> list.sortedWith(
        compareBy<UsulanLayanan> { layananPriorityRank(it.status) }
            .thenByDescending { it.tanggal }
    )
    LayananSortOption.NAMA_ASC -> list.sortedBy { it.nama.lowercase() }
    LayananSortOption.JENIS_ASC -> list.sortedWith(
        compareBy<UsulanLayanan> { it.jenis.lowercase() }
            .thenByDescending { it.tanggal }
    )
}

@Composable
fun <T> CompactSortChipButton(
    selectedLabel: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "sort_chip_button"
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .springClickable(pressedScale = 0.93f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = true
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = "Urutkan",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                val isSel = opt == selectedOption
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(opt),
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingIcon = if (isSel) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Aktif",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. GPU CONFETTI CELEBRATION OVERLAY
// ─────────────────────────────────────────────────────────────────────────────

fun shouldCelebrateToast(message: String): Boolean {
    val lower = message.lowercase()
    return listOf(
        "berhasil diterbitkan",
        "sk & pertek",
        "pertek terbit",
        "sinkronisasi berhasil",
        "usulan otomatis baru",
        "terbit serentak"
    ).any { it in lower }
}

@Immutable
private data class ConfettiPiece(
    val xStart: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val rotSpeed: Float,
    val swayPhase: Float,
    val colorIndex: Int,
    val isRibbon: Boolean
)

@Composable
fun SiasnConfettiOverlay(
    triggerCount: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    val pieces = remember {
        List(44) { idx ->
            val f = (idx + 1).toFloat() / 44f
            val spread = ((idx * 37) % 100) / 100f - 0.5f
            ConfettiPiece(
                xStart = 0.12f + 0.76f * ((idx * 29) % 100) / 100f,
                vx = spread * 0.42f,
                vy = 0.55f + (idx % 5) * 0.14f,
                sizeDp = 5.5f + (idx % 4) * 2.0f,
                rotSpeed = (if (idx % 2 == 0) 1f else -1f) * (220f + (idx % 6) * 65f),
                swayPhase = f * (2f * PI).toFloat(),
                colorIndex = idx % 5,
                isRibbon = idx % 3 != 0
            )
        }
    }
    val palette = listOf(Sky400, Emerald400, Amber400, Rose400, Purple400)

    LaunchedEffect(triggerCount) {
        if (triggerCount > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1650, easing = LinearEasing)
            )
        }
    }

    val p = progress.value
    if (triggerCount > 0 && p < 0.999f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val fadeAlpha = when {
                p < 0.12f -> (p / 0.12f).coerceIn(0f, 1f)
                p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }

            pieces.forEach { piece ->
                val x = w * (piece.xStart + piece.vx * p) + 18f * sin(p * 8f + piece.swayPhase)
                val y = -24f + (h * 0.85f) * (piece.vy * p + 0.45f * p * p)
                val sz = piece.sizeDp.dp.toPx()
                val color = palette[piece.colorIndex].copy(alpha = fadeAlpha * 0.92f)
                val rot = piece.rotSpeed * p

                if (y <= h + 40f) {
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        if (piece.isRibbon) {
                            drawRect(
                                color = color,
                                topLeft = Offset(x - sz * 0.7f, y - sz * 0.35f),
                                size = Size(sz * 1.4f, sz * 0.7f)
                            )
                        } else {
                            drawCircle(
                                color = color,
                                radius = sz * 0.48f,
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 5. DASHBOARD QUICK SHORTCUTS STRIP & SAFE SWIPE-TO-ACTION CARD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun DashboardQuickShortcutsRow(
    themeMode: SiasnThemeMode,
    onVerifyQr: () -> Unit,
    onQuickSearch: () -> Unit,
    onOpenSheetsSync: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current

    SiasnSurfaceCard(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_quick_shortcuts_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickShortcutTile(
                label = "Cek QR SK",
                accentColor = ext.info,
                iconBg = ext.infoContainer,
                icon = {
                    Icon(
                        Icons.Rounded.QrCodeScanner,
                        contentDescription = "Cek QR SK",
                        tint = ext.onInfoContainer,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onVerifyQr()
                },
                testTagName = "shortcut_verify_qr",
                modifier = Modifier.weight(1f)
            )
            QuickShortcutTile(
                label = "Cari Cepat",
                accentColor = ext.purple,
                iconBg = ext.purpleContainer,
                icon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Cari Cepat",
                        tint = ext.onPurpleContainer,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickSearch()
                },
                testTagName = "shortcut_quick_search",
                modifier = Modifier.weight(1f)
            )
            QuickShortcutTile(
                label = "Sheets",
                accentColor = ext.success,
                iconBg = ext.successContainer,
                icon = {
                    Icon(
                        Icons.Rounded.CloudSync,
                        contentDescription = "Sinkron Sheets",
                        tint = ext.onSuccessContainer,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSheetsSync()
                },
                testTagName = "shortcut_sheets_sync",
                modifier = Modifier.weight(1f)
            )
            QuickShortcutTile(
                label = themeMode.shortLabel,
                accentColor = ext.warning,
                iconBg = ext.warningContainer,
                icon = {
                    ThemeModeAnimatedIcon(
                        themeMode = themeMode,
                        tint = ext.onWarningContainer,
                        size = 20.dp
                    )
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
}

@Composable
private fun QuickShortcutTile(
    label: String,
    accentColor: Color,
    iconBg: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .springClickable(pressedScale = 0.93f, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(testTagName),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                color = accentColor.copy(alpha = if (ext.isDark) 0.34f else 0.18f)
            ),
            modifier = Modifier.size(42.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                iconBg,
                                iconBg.copy(alpha = if (ext.isDark) 0.72f else 0.56f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Safe swipe-to-action card wrapper that triggers haptic + callback and snaps back cleanly
 * (never silently deleting data without confirmation).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeActionCardWrapper(
    modifier: Modifier = Modifier,
    startActionLabel: String? = null,
    startActionIcon: ImageVector? = null,
    startActionBg: Color = SiasnTheme.colors.infoContainer,
    startActionFg: Color = SiasnTheme.colors.onInfoContainer,
    onSwipeStartToEnd: (() -> Unit)? = null,
    endActionLabel: String? = null,
    endActionIcon: ImageVector? = null,
    endActionBg: Color = SiasnTheme.colors.dangerContainer,
    endActionFg: Color = SiasnTheme.colors.onDangerContainer,
    onSwipeEndToStart: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (onSwipeStartToEnd != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipeStartToEnd()
                    }
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (onSwipeEndToStart != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipeEndToStart()
                    }
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = onSwipeStartToEnd != null,
        enableDismissFromEndToStart = onSwipeEndToStart != null,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> startActionBg
                SwipeToDismissBoxValue.EndToStart -> endActionBg
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                }
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd && startActionLabel != null && startActionIcon != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(startActionIcon, contentDescription = startActionLabel, tint = startActionFg, modifier = Modifier.size(20.dp))
                        Text(startActionLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = startActionFg)
                    }
                } else if (dir == SwipeToDismissBoxValue.EndToStart && endActionLabel != null && endActionIcon != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(endActionLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = endActionFg)
                        Icon(endActionIcon, contentDescription = endActionLabel, tint = endActionFg, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        content = content
    )
}
