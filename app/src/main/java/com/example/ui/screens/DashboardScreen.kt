package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Timeline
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PortalRole
import com.example.domain.SiasnEngine
import com.example.ui.SiasnDataState
import com.example.ui.components.DonutSegment
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InteractiveDonutChartCard
import com.example.ui.components.ScrollToTopPillButton
import com.example.ui.components.SiasnSilkEasing
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

@Composable
fun DashboardScreen(
    data: SiasnDataState.Ready,
    userDisplayName: String,
    onSinkronOtomatis: () -> Unit,
    onOpenAjukanManual: () -> Unit,
    onNavigateToLayanan: () -> Unit,
    onNavigateToPegawai: () -> Unit = {},
    onSelectPegawai: (String) -> Unit = {},
    themeMode: SiasnThemeMode = SiasnThemeMode.LIGHT,
    onOpenVerifyQr: () -> Unit = {},
    onOpenQuickSearch: () -> Unit = {},
    onOpenGasSync: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenExecutiveReport: () -> Unit = {},
    onOpenPresensiTpp: () -> Unit = {},
    onOpenTeamRbac: () -> Unit = {}
) {
    val activeRole = data.effectiveRole
    val isStaff = activeRole != PortalRole.ASN
    val aktifAsn = remember(data.pegawai) { data.pegawai.filter { !it.statusAktif.equals("Pensiun", ignoreCase = true) } }
    val pnsCount = remember(aktifAsn) { aktifAsn.count { it.status.equals("PNS", ignoreCase = true) } }
    val pppkCount = remember(aktifAsn) { aktifAsn.count { it.status.equals("PPPK", ignoreCase = true) } }
    val readyAutoCount = remember(data.radarEvents) {
        data.radarEvents.count { !it.alreadyQueued && !it.blockedByGuardrail }
    }
    val blockedCount = remember(data.radarEvents) {
        data.radarEvents.count { it.blockedByGuardrail }
    }
    val pertekCount = remember(data.layanan) { data.layanan.count { it.status == "Pertek Terbit" } }
    val pdfCount = remember(data.layanan) { data.layanan.count { it.nomorSk.isNotBlank() } }
    val pensiunCount = remember(data.pegawai) { data.pegawai.count { it.statusAktif.equals("Pensiun", ignoreCase = true) } }
    val menungguCount = remember(data.layanan) { data.layanan.count { it.status == "Menunggu Verifikasi" } }
    val bknCount = remember(data.layanan) { data.layanan.count { it.status in listOf("Diverifikasi Verifikator", "Proses BKN") } }
    val btlOrTolakCount = remember(data.layanan) { data.layanan.count { it.status in listOf("BTL (Berkas Tidak Lengkap)", "Ditolak") } }

    val currentMonthKey = remember {
        val cal = Calendar.getInstance()
        String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    val deckTabs = listOf("ringkasan", "analitik", "kalender")
    var selectedDeckTab by rememberSaveable { mutableStateOf("ringkasan") }
    var radarFilter by rememberSaveable { mutableStateOf("SEMUA") }
    val filteredRadarEvents = remember(data.radarEvents, radarFilter) {
        when (radarFilter) {
            "SIAP" -> data.radarEvents.filter { !it.alreadyQueued && !it.blockedByGuardrail }
            "GUARDRAIL" -> data.radarEvents.filter { it.blockedByGuardrail }
            else -> data.radarEvents
        }
    }

    val ext = SiasnTheme.colors
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 380 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Zen Atelier Greeting + Floating Circular Readiness Ring Dial
            item(key = "zen_header", contentType = "hero") {
                DashboardZenHeader(
                    userDisplayName = userDisplayName,
                    roleLabel = activeRole.label,
                    aktifCount = aktifAsn.size,
                    readyAutoCount = readyAutoCount,
                    pertekCount = pertekCount,
                    totalUsulanCount = data.layanan.size,
                    onOpenLayanan = onNavigateToLayanan
                )
            }

            // 2. Asymmetric Spatial Bento Mosaic + Fiscal Action Ribbon
            item(key = "bento_mosaic", contentType = "bento") {
                DashboardBentoMosaic(
                    aktifCount = aktifAsn.size,
                    pnsCount = pnsCount,
                    pppkCount = pppkCount,
                    readyAutoCount = readyAutoCount,
                    pertekCount = pertekCount,
                    pdfCount = pdfCount,
                    estimasiGajiBulanan = data.estimasiDampakGajiBulanan,
                    isStaff = isStaff,
                    onNavigateToPegawai = onNavigateToPegawai,
                    onNavigateToLayanan = onNavigateToLayanan,
                    onSinkronOtomatis = onSinkronOtomatis,
                    onOpenAjukanManual = onOpenAjukanManual
                )
            }

            // 3. Airy 4-Column Open-Canvas Quick Icon Dock
            item(key = "quick_dock", contentType = "shortcuts") {
                DashboardQuickIconDock(
                    themeMode = themeMode,
                    onVerifyQr = onOpenVerifyQr,
                    onQuickSearch = onOpenQuickSearch,
                    onOpenSheetsSync = onOpenGasSync,
                    onCycleTheme = onToggleTheme
                )
            }

            // 4. Minimalist Open-Canvas Underline Tab Strip
            item(key = "minimal_tabs", contentType = "tabs") {
                DashboardMinimalTabStrip(
                    options = deckTabs,
                    selected = selectedDeckTab,
                    onSelect = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedDeckTab = it
                    },
                    labelProvider = { tab ->
                        when (tab) {
                            "ringkasan" -> "Ringkasan"
                            "analitik" -> "Analitik"
                            else -> "Kalender"
                        }
                    }
                )
            }

            // 5. Dynamic Borderless Canvas Deck Content
            item(key = "deck_body", contentType = "deck_body") {
                AnimatedContent(
                    targetState = selectedDeckTab,
                    transitionSpec = {
                        val fromIdx = deckTabs.indexOf(initialState).coerceAtLeast(0)
                        val toIdx = deckTabs.indexOf(targetState).coerceAtLeast(0)
                        val dir = if (toIdx >= fromIdx) 1 else -1
                        (slideInHorizontally(tween(280, easing = SiasnSilkEasing)) { (it * 0.16f * dir).toInt() } +
                            fadeIn(tween(240, easing = SiasnSilkEasing))).togetherWith(
                            slideOutHorizontally(tween(200, easing = SiasnSilkEasing)) { -(it * 0.10f * dir).toInt() } +
                                fadeOut(tween(160))
                        )
                    },
                    label = "dashboard_zen_deck"
                ) { tab ->
                    when (tab) {
                        "ringkasan" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                // Section A: Open-Canvas Radar Jatuh Tempo
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Radar,
                                                contentDescription = null,
                                                tint = ext.warning,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Radar Jatuh Tempo",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = "Prioritas 5 siklus & guardrail otomatis",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isStaff && readyAutoCount > 0) {
                                            TextButton(
                                                onClick = onSinkronOtomatis,
                                                modifier = Modifier.testTag("radar_sync_all_button")
                                            ) {
                                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text("Proses ($readyAutoCount)", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    if (data.radarEvents.isNotEmpty()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadarFilterPill(
                                                label = "Semua (${data.radarEvents.size})",
                                                selected = radarFilter == "SEMUA",
                                                onClick = { radarFilter = "SEMUA" }
                                            )
                                            RadarFilterPill(
                                                label = "Siap Usul ($readyAutoCount)",
                                                selected = radarFilter == "SIAP",
                                                onClick = { radarFilter = "SIAP" }
                                            )
                                            if (blockedCount > 0) {
                                                RadarFilterPill(
                                                    label = "Guardrail ($blockedCount)",
                                                    selected = radarFilter == "GUARDRAIL",
                                                    onClick = { radarFilter = "GUARDRAIL" }
                                                )
                                            }
                                        }
                                    }

                                    if (filteredRadarEvents.isEmpty()) {
                                        SiasnSurfaceCard(
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (data.radarEvents.isEmpty()) {
                                                    "Tidak ada ASN yang memasuki jendela jatuh tempo dalam waktu dekat."
                                                } else {
                                                    "Tidak ada data pada filter ini."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            filteredRadarEvents.forEach { ev ->
                                                DashboardRadarTimelineRow(
                                                    ev = ev,
                                                    onClick = { onSelectPegawai(ev.pegawai.nip) }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Section B: Open-Canvas Aktivitas Usulan Terbaru
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Timeline,
                                                contentDescription = null,
                                                tint = ext.purple,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Aktivitas Usulan Terbaru",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = "${data.layanan.size} total usulan tercatat",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        TextButton(onClick = onNavigateToLayanan) {
                                            Text("Lihat Semua", fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    if (data.layanan.isEmpty()) {
                                        EmptyStateCard(
                                            icon = Icons.Rounded.FolderOpen,
                                            title = "Belum Ada Usulan Layanan",
                                            subtitle = "Gunakan Pindai Otomatis atau Ajukan Manual untuk membuat usulan pertama.",
                                            actionLabel = "Ajukan Usulan",
                                            onAction = onOpenAjukanManual
                                        )
                                    } else {
                                        SiasnSurfaceCard(
                                            shape = RoundedCornerShape(22.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val recentItems = remember(data.layanan) { data.layanan.take(5) }
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                recentItems.forEachIndexed { idx, u ->
                                                    DashboardActivityTimelineItem(
                                                        usulan = u,
                                                        isLast = idx == recentItems.lastIndex,
                                                        onClick = onNavigateToLayanan
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "analitik" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                val totalTppBulanIni = remember(data.presensi, currentMonthKey) {
                                    data.presensi.filter { it.bulanKey == currentMonthKey }.sumOf { it.tppBersih }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SiasnSurfaceCard(
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable(onClick = onOpenExecutiveReport)
                                            .testTag("dashboard_exec_report_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Assessment,
                                                contentDescription = null,
                                                tint = ext.accentPrimary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = "Laporan Eksekutif",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Cetak PDF A4 & Ekspor Excel CSV",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    SiasnSurfaceCard(
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable(onClick = onOpenPresensiTpp)
                                            .testTag("dashboard_presensi_tpp_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Payments,
                                                contentDescription = null,
                                                tint = ext.success,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = "Presensi & TPP",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (totalTppBulanIni > 0L) {
                                                    SiasnEngine.formatRupiah(totalTppBulanIni)
                                                } else {
                                                    "${data.presensi.size} rekap tercatat"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (data.isSharedWorkspace || data.myInvites.isNotEmpty() || data.config.members.isNotEmpty()) {
                                    SiasnSurfaceCard(
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(onClick = onOpenTeamRbac)
                                            .testTag("dashboard_team_rbac_card")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Groups,
                                                contentDescription = null,
                                                tint = ext.info,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (data.isSharedWorkspace) "Workspace Bersama Aktif" else "Tim Multi-Akun Instansi (RBAC)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${data.config.members.size} anggota tim • ${data.myInvites.size} undangan masuk",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                val asnSegments = listOf(
                                    DonutSegment("PNS Aktif", pnsCount, ext.accentPrimary, "Pegawai Negeri Sipil aktif"),
                                    DonutSegment("PPPK Aktif", pppkCount, ext.success, "Pegawai Pemerintah dgn Perjanjian Kerja"),
                                    DonutSegment("Pensiun", pensiunCount, ext.warning, "ASN berstatus purna tugas")
                                )
                                val layananSegments = listOf(
                                    DonutSegment("Pertek Terbit", pertekCount, ext.success, "SK / Pertek telah terbit"),
                                    DonutSegment("Proses BKN", bknCount, ext.info, "Terverifikasi & diproses BKN"),
                                    DonutSegment("Menunggu", menungguCount, ext.warning, "Antrean verifikasi instansi"),
                                    DonutSegment("BTL / Ditolak", btlOrTolakCount, ext.danger, "Perlu perbaikan berkas / ditolak")
                                )
                                InteractiveDonutChartCard(
                                    asnSegments = asnSegments,
                                    layananSegments = layananSegments
                                )
                                DashboardUnifiedBarAnalyticsCard(pegawai = aktifAsn)
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = ext.info,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Proyeksi 12 Bulan",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "6 Periode KP BKN (Feb, Apr, Jun, Agu, Okt, Des)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val pairs = remember(data.kalender12Bulan) { data.kalender12Bulan.chunked(2) }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pairs.forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEach { month ->
                                                DashboardCalendarSlipCard(
                                                    item = month,
                                                    isCurrentMonth = month.monthKey == currentMonthKey,
                                                    onClick = {
                                                        val firstNip = month.events.firstOrNull()?.pegawai?.nip
                                                        if (firstNip != null) onSelectPegawai(firstNip)
                                                        else onNavigateToLayanan()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (rowItems.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }

        ScrollToTopPillButton(
            visible = showScrollToTop,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            testTagName = "dashboard_scroll_top_button",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 12.dp)
        )
    }
}

@Composable
private fun RadarFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ext = SiasnTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) {
            ext.accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.11f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
        },
        border = BorderStroke(
            width = 0.7.dp,
            color = if (selected) ext.accentPrimary.copy(alpha = 0.34f) else ext.cardBorder.copy(alpha = 0.30f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ext.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
