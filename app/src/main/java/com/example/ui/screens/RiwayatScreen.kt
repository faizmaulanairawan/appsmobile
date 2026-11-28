package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LogAktivitas
import com.example.ui.SiasnDataState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ModernSegmentedSelector
import com.example.ui.components.ScrollToTopPillButton
import com.example.ui.components.SiasnActionIconButton
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnScreenHeroBanner
import com.example.ui.components.SiasnSilkEasing
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SwipeActionCardWrapper
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import kotlinx.coroutines.launch

@Composable
fun RiwayatScreen(
    data: SiasnDataState.Ready,
    onDeleteLog: (LogAktivitas) -> Unit = {},
    onClearTabLogs: (List<LogAktivitas>, String) -> Unit = { _, _ -> }
) {
    val tabKeys = listOf("notif", "audit", "security")
    var selectedTab by remember { mutableStateOf("notif") }
    var deleteLogTarget by remember { mutableStateOf<LogAktivitas?>(null) }
    var clearTabTarget by remember { mutableStateOf<Pair<List<LogAktivitas>, String>?>(null) }

    val notifLogs = remember(data.logs) {
        data.logs.filter { it.kategori in listOf("NOTIF_EMAIL", "NOTIF_TELEGRAM") }
    }
    val auditLogs = remember(data.logs) {
        data.logs.filter { it.kategori == "AUDIT_SYNC" }
    }
    val securityLogs = remember(data.logs) {
        data.logs.filter { it.kategori == "SECURITY" }
    }

    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SiasnScreenHeroBanner(
            eyebrow = "Jejak Audit & Keamanan",
            title = "Riwayat Aktivitas",
            subtitle = "${data.logs.size} catatan • ${notifLogs.size} notif, ${auditLogs.size} sync, ${securityLogs.size} keamanan",
            icon = Icons.Rounded.HistoryEdu,
            accentColor = ext.success
        )

        ModernSegmentedSelector(
            options = tabKeys,
            selected = selectedTab,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedTab = it
            },
            labelProvider = { key ->
                when (key) {
                    "notif" -> "Notif (${notifLogs.size})"
                    "audit" -> "Audit (${auditLogs.size})"
                    else -> "Security (${securityLogs.size})"
                }
            }
        )

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val fromIdx = tabKeys.indexOf(initialState).coerceAtLeast(0)
                val toIdx = tabKeys.indexOf(targetState).coerceAtLeast(0)
                val dir = if (toIdx >= fromIdx) 1 else -1
                (slideInHorizontally(tween(300, easing = SiasnSilkEasing)) { (it * 0.24f * dir).toInt() } +
                    fadeIn(tween(260, easing = SiasnSilkEasing))).togetherWith(
                    slideOutHorizontally(tween(220, easing = SiasnSilkEasing)) { -(it * 0.16f * dir).toInt() } +
                        fadeOut(tween(180))
                )
            },
            label = "riwayat_tab_content"
        ) { tab ->
            val tabList = when (tab) {
                "notif" -> notifLogs
                "audit" -> auditLogs
                else -> securityLogs
            }
            val tabLabel = when (tab) {
                "notif" -> "Notifikasi"
                "audit" -> "Audit Sync"
                else -> "Keamanan"
            }
            val tabListState = rememberLazyListState()
            val showScrollToTop by remember(tabListState) {
                derivedStateOf { tabListState.firstVisibleItemIndex > 1 || tabListState.firstVisibleItemScrollOffset > 280 }
            }
            Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = tabListState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tabList.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = when (tab) {
                                "notif" -> Icons.Rounded.NotificationsNone
                                "audit" -> Icons.Rounded.Sync
                                else -> Icons.Rounded.Security
                            },
                            title = when (tab) {
                                "notif" -> "Belum Ada Log Notifikasi"
                                "audit" -> "Belum Ada Audit Sync Master"
                                else -> "Belum Ada Catatan Keamanan"
                            },
                            subtitle = when (tab) {
                                "notif" -> "Jalankan Sinkron Otomatis atau ubah status usulan untuk memicu pengiriman notifikasi Email / Telegram."
                                "audit" -> "Terbitkan Pertek atau SK pada layanan KP, KGB, PPPK, Pensiun, Mutasi, atau Cuti untuk melihat jejak sinkronisasi."
                                else -> "Aktivitas keamanan dan perubahan peran akses akan tercatat otomatis di sini."
                            }
                        )
                    }
                } else {
                    item(key = "riwayat_action_bar_$tab", contentType = "action_bar") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${tabList.size} catatan $tabLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { clearTabTarget = tabList to tabLabel },
                                colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                                modifier = Modifier.testTag("riwayat_clear_tab_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Hapus Semua", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    itemsIndexed(
                        items = tabList,
                        key = { _, it -> it.id.ifBlank { "${it.waktu}_${it.judul}" } },
                        contentType = { _, _ -> "log_card" }
                    ) { _, log ->
                        SwipeActionCardWrapper(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                                ),
                            endActionLabel = "Hapus",
                            endActionIcon = Icons.Rounded.DeleteOutline,
                            onSwipeEndToStart = { deleteLogTarget = log }
                        ) {
                            LogCard(
                                log = log,
                                onDelete = { deleteLogTarget = log },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            ScrollToTopPillButton(
                visible = showScrollToTop,
                onClick = { scope.launch { tabListState.animateScrollToItem(0) } },
                testTagName = "riwayat_scroll_top_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 12.dp)
            )
            }
        }
    }

    if (deleteLogTarget != null) {
        val log = deleteLogTarget!!
        AlertDialog(
            onDismissRequest = { deleteLogTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = ext.danger
                )
            },
            title = { Text("Hapus Catatan Riwayat?") },
            text = {
                Text("Catatan \"${log.judul}\" (${log.waktu}) akan dihapus permanen dari riwayat.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLog(log)
                        deleteLogTarget = null
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_log_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteLogTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (clearTabTarget != null) {
        val (logsToClear, label) = clearTabTarget!!
        AlertDialog(
            onDismissRequest = { clearTabTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = ext.danger
                )
            },
            title = { Text("Hapus Semua Riwayat $label?") },
            text = {
                Text("Seluruh ${logsToClear.size} catatan pada tab $label akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearTabLogs(logsToClear, label)
                        clearTabTarget = null
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_tab_logs_button")
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { clearTabTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun LogCard(
    log: LogAktivitas,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    val (bg, fg, icon, label) = when (log.kategori) {
        "NOTIF_EMAIL" -> Quadruple(ext.navyBadgeBg, ext.navyBadgeFg, Icons.Rounded.Email, "Email")
        "NOTIF_TELEGRAM" -> Quadruple(ext.infoContainer, ext.onInfoContainer, Icons.AutoMirrored.Rounded.Send, "Telegram")
        "AUDIT_SYNC" -> Quadruple(ext.successContainer, ext.onSuccessContainer, Icons.Rounded.Sync, "Sync Master")
        else -> Quadruple(ext.purpleContainer, ext.onPurpleContainer, Icons.Rounded.Security, "Security")
    }
    val edgeAccent = when (log.kategori) {
        "NOTIF_EMAIL" -> ext.accentPrimary
        "NOTIF_TELEGRAM" -> ext.info
        "AUDIT_SYNC" -> ext.success
        else -> ext.purple
    }

    SiasnSurfaceCard(
        accentEdgeColor = edgeAccent,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left Category Icon Medallion
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = bg,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = bg) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.70f)
                        ) {
                            Text(
                                text = log.waktu,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    SiasnActionIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus Riwayat",
                        tint = ext.onDangerContainer,
                        containerColor = ext.dangerContainer,
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_log_${log.id}")
                    )
                }
                Text(log.judul, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (log.subjudul.isNotBlank()) {
                    Text(log.subjudul, style = MaterialTheme.typography.labelMedium, color = ext.info, fontWeight = FontWeight.SemiBold)
                }
                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
