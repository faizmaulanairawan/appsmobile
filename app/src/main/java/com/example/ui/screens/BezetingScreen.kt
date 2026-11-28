package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormasiBezeting
import com.example.data.PegawaiAsn
import com.example.data.PenugasanPlt
import com.example.data.PortalRole
import com.example.domain.SiasnEngine
import com.example.ui.SiasnDataState
import com.example.ui.components.BezetingFulfillmentVisualCard
import com.example.ui.components.BezetingUnitMetric
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormSectionCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.ModernSegmentedSelector
import com.example.ui.components.ScrollToTopPillButton
import com.example.ui.components.SiasnActionIconButton
import com.example.ui.components.SiasnAutocompleteField
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnDateField
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnInputShape
import com.example.ui.components.SiasnPrimaryGradientButton
import com.example.ui.components.SiasnScreenHeroBanner
import com.example.ui.components.SiasnSectionHeader
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SiasnTonalPillButton
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import com.example.util.PdfGenerator
import kotlinx.coroutines.launch

@Composable
fun BezetingScreen(
    data: SiasnDataState.Ready,
    onAddFormasi: (String, String, Int, Int) -> Unit,
    onDeleteFormasi: (FormasiBezeting) -> Unit,
    onAddPlt: (String, PegawaiAsn, FormasiBezeting, String, String) -> Unit,
    onDeletePlt: (PenugasanPlt) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val activeRole = data.effectiveRole
    val canManage = activeRole in listOf(PortalRole.Admin, PortalRole.Verifikator)

    var showAddFormasi by remember { mutableStateOf(false) }
    var showTunjukPlt by remember { mutableStateOf(false) }
    var deletingFormasi by remember { mutableStateOf<FormasiBezeting?>(null) }
    var deletingPlt by remember { mutableStateOf<PenugasanPlt?>(null) }

    val totalAbk = remember(data.bezetingSummary) { data.bezetingSummary.sumOf { it.bezeting.kebutuhanAbk } }
    val totalEksisting = remember(data.bezetingSummary) { data.bezetingSummary.sumOf { it.eksisting } }
    val totalLowongan = (totalAbk - totalEksisting).coerceAtLeast(0)
    val ext = SiasnTheme.colors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 300 }
    }
    val unitMetrics = remember(data.bezetingSummary) {
        data.bezetingSummary
            .groupBy { it.bezeting.unitKerja }
            .map { (unit, rows) ->
                BezetingUnitMetric(
                    unitName = unit,
                    eksisting = rows.sumOf { it.eksisting },
                    kebutuhan = rows.sumOf { it.bezeting.kebutuhanAbk }
                )
            }
            .sortedByDescending { it.kebutuhan }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "bezeting_hero_banner", contentType = "hero") {
            SiasnScreenHeroBanner(
                eyebrow = "Peta Jabatan & Formasi",
                title = "Bezeting & Plt./Plh.",
                subtitle = "$totalEksisting terisi dari $totalAbk kebutuhan ABK • ${data.pltList.size} penugasan Plt.",
                icon = Icons.Rounded.AccountTree,
                accentColor = ext.info
            )
        }

        item(key = "bezeting_kpi", contentType = "kpi") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Kebutuhan ABK",
                    value = totalAbk.toString(),
                    subtitle = "${data.bezeting.size} formasi",
                    badgeText = "Peta",
                    icon = Icons.Rounded.AccountTree,
                    accentColor = ext.accentPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Eksisting / Lowong",
                    value = "$totalEksisting / $totalLowongan",
                    subtitle = "${data.pltList.size} Plt./Plh. aktif",
                    badgeText = if (totalLowongan > 0) "Lowong" else "Penuh",
                    icon = Icons.Rounded.WorkOutline,
                    accentColor = if (totalLowongan > 0) ext.danger else ext.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (data.bezetingSummary.isNotEmpty()) {
            item(key = "bezeting_visual_progress", contentType = "chart_card") {
                BezetingFulfillmentVisualCard(
                    totalEksisting = totalEksisting,
                    totalAbk = totalAbk,
                    unitMetrics = unitMetrics
                )
            }
        }

        if (canManage) {
            item(key = "bezeting_actions", contentType = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SiasnPrimaryGradientButton(
                        text = "Tambah ABK",
                        icon = Icons.Rounded.LibraryAdd,
                        onClick = { showAddFormasi = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("add_formasi_button")
                    )
                    SiasnTonalPillButton(
                        text = "Tunjuk Plt./Plh.",
                        icon = Icons.Rounded.AssignmentInd,
                        containerColor = ext.purpleContainer,
                        contentColor = ext.onPurpleContainer,
                        borderColor = ext.purple.copy(alpha = 0.35f),
                        onClick = { showTunjukPlt = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("tunjuk_plt_button")
                    )
                }
            }
        }

        item {
            SiasnSectionHeader(
                title = "Peta Jabatan & Bezeting",
                subtitle = "${data.bezetingSummary.size} formasi jabatan aktif",
                icon = Icons.Rounded.AccountTree,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (data.bezetingSummary.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountTree,
                    title = "Belum Ada Formasi ABK",
                    subtitle = "Tambahkan formasi jabatan & kebutuhan ABK untuk memantau lowongan unit kerja.",
                    actionLabel = if (canManage) "Tambah Formasi ABK" else null,
                    onAction = if (canManage) { { showAddFormasi = true } } else null
                )
            }
        } else {
            itemsIndexed(
                items = data.bezetingSummary,
                key = { _, it -> it.bezeting.kodeFormasi },
                contentType = { _, _ -> "formasi_card" }
            ) { _, row ->
                val bz = row.bezeting
                val ratio = (row.eksisting.toFloat() / bz.kebutuhanAbk.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val animatedRatio by animateFloatAsState(
                    targetValue = ratio,
                    animationSpec = tween(550, easing = FastOutSlowInEasing),
                    label = "bz_ratio_${bz.kodeFormasi}"
                )
                val pct = (ratio * 100f).toInt()
                val isVacant = row.selisih > 0
                val toneColor = if (isVacant) ext.purple else ext.success
                val statusColor = if (isVacant) ext.danger else ext.success
                val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.72f else 0.90f)

                SiasnSurfaceCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f))
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Circular Mini Fulfillment Gauge
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokePx = 4.5.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = toneColor,
                                        startAngle = -90f,
                                        sweepAngle = (animatedRatio * 360f).coerceAtLeast(if (ratio > 0f) 8f else 0f),
                                        useCenter = false,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    text = "$pct%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = toneColor
                                )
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
                                        shape = RoundedCornerShape(7.dp),
                                        color = ext.infoContainer.copy(alpha = if (ext.isDark) 0.72f else 0.85f)
                                    ) {
                                        Text(
                                            text = bz.kodeFormasi,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.Bold,
                                            color = ext.onInfoContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "Kelas ${bz.kelasJabatan}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = bz.jabatan,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Business,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = bz.unitKerja,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (activeRole == PortalRole.Admin) {
                                SiasnActionIconButton(
                                    icon = Icons.Rounded.Delete,
                                    contentDescription = "Hapus Formasi",
                                    tint = ext.onDangerContainer,
                                    containerColor = ext.dangerContainer.copy(alpha = if (ext.isDark) 0.65f else 0.82f),
                                    onClick = { deletingFormasi = bz }
                                )
                            }
                        }

                        // Recessed Fulfillment Meter Footer
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.42f else 0.48f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Terisi ${row.eksisting} dari ${bz.kebutuhanAbk} kebutuhan ABK",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(statusColor)
                                        )
                                        Text(
                                            text = if (isVacant) "Lowong ${row.selisih}" else "Terpenuhi",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                }
                                // Clean continuous gradient bar without M3 stop-dot
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(trackColor)
                                ) {
                                    if (animatedRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedRatio.coerceAtLeast(0.04f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = if (isVacant) listOf(ext.accentPrimary, ext.purple)
                                                        else listOf(ext.success, ext.info)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            SiasnSectionHeader(
                title = "Penugasan Plt. / Plh. Aktif",
                subtitle = "${data.pltList.size} surat perintah aktif",
                icon = Icons.Rounded.Badge,
                iconBg = ext.purpleContainer,
                iconTint = ext.onPurpleContainer
            )
        }

        if (data.pltList.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Badge,
                    title = "Belum Ada Penugasan Plt. / Plh.",
                    subtitle = "Terbitkan Surat Perintah Plt. atau Plh. untuk mengisi jabatan struktural yang sementara lowong.",
                    actionLabel = if (canManage) "Tunjuk Plt. / Plh." else null,
                    onAction = if (canManage) { { showTunjukPlt = true } } else null
                )
            }
        } else {
            itemsIndexed(
                items = data.pltList,
                key = { _, it -> it.nomorSprint },
                contentType = { _, _ -> "plt_card" }
            ) { _, plt ->
                SiasnSurfaceCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f))
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.purpleContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = plt.jenisTugas.take(4),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ext.onPurpleContainer
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = ext.purpleContainer.copy(alpha = if (ext.isDark) 0.70f else 0.85f)
                                ) {
                                    Text(
                                        text = plt.nomorSprint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.SemiBold,
                                        color = ext.onPurpleContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = plt.nama,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SiasnActionIconButton(
                                    icon = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Cetak Sprint PDF",
                                    tint = ext.onSuccessContainer,
                                    containerColor = ext.successContainer,
                                    onClick = {
                                        runCatching {
                                            val pdf = PdfGenerator.renderPltSprintPdf(context, plt, data.config)
                                            PdfGenerator.sharePdf(context, pdf).getOrThrow()
                                        }.onSuccess {
                                            onShowMessage("Sprint PDF ${plt.nomorSprint} siap dibagikan/dicetak.")
                                        }.onFailure { err ->
                                            onShowMessage("Gagal membuat/membagikan Sprint PDF: ${err.localizedMessage}")
                                        }
                                    }
                                )
                                if (canManage) {
                                    SiasnActionIconButton(
                                        icon = Icons.Rounded.Delete,
                                        contentDescription = "Cabut Plt",
                                        tint = ext.onDangerContainer,
                                        containerColor = ext.dangerContainer.copy(alpha = if (ext.isDark) 0.65f else 0.82f),
                                        onClick = { deletingPlt = plt }
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.42f else 0.48f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Work,
                                        contentDescription = null,
                                        tint = ext.purple,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${plt.jabatanRangkap} • ${plt.unitKerjaRangkap}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Masa Tugas: ${SiasnEngine.formatIndoShort(plt.tmtMulai)} s.d. ${SiasnEngine.formatIndoShort(plt.tmtSelesai)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
        testTagName = "bezeting_scroll_top_button",
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(bottom = 12.dp)
    )
    }

    if (showAddFormasi) {
        AddFormasiDialog(
            unitSuggestions = data.masterUnitKerja,
            jabatanSuggestions = data.masterJabatan,
            onDismiss = { showAddFormasi = false },
            onSubmit = { unit, jab, kelas, abk ->
                onAddFormasi(unit, jab, kelas, abk)
                showAddFormasi = false
            }
        )
    }

    if (showTunjukPlt) {
        TunjukPltDialog(
            pegawaiList = data.pegawai.filter { !it.statusAktif.equals("Pensiun", ignoreCase = true) },
            formasiList = data.bezeting,
            onDismiss = { showTunjukPlt = false },
            onSubmit = { jenis, peg, formasi, mulai, selesai ->
                onAddPlt(jenis, peg, formasi, mulai, selesai)
                showTunjukPlt = false
            }
        )
    }

    if (deletingFormasi != null) {
        val target = deletingFormasi!!
        AlertDialog(
            onDismissRequest = { deletingFormasi = null },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.danger) },
            title = { Text("Hapus Formasi ABK") },
            text = { Text("Anda yakin ingin menghapus formasi ${target.jabatan} (${target.unitKerja}) dari Peta Jabatan?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFormasi(target)
                        deletingFormasi = null
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingFormasi = null }) { Text("Batal") }
            }
        )
    }

    if (deletingPlt != null) {
        val target = deletingPlt!!
        AlertDialog(
            onDismissRequest = { deletingPlt = null },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.danger) },
            title = { Text("Cabut Penugasan Plt. / Plh.") },
            text = { Text("Anda yakin ingin mencabut Sprint ${target.nomorSprint} atas nama ${target.nama} (${target.jabatanRangkap})?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlt(target)
                        deletingPlt = null
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Cabut Sprint")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlt = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun AddFormasiDialog(
    unitSuggestions: List<String> = emptyList(),
    jabatanSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSubmit: (String, String, Int, Int) -> Unit
) {
    var unit by remember { mutableStateOf("") }
    var jabatan by remember { mutableStateOf("") }
    var kelas by remember { mutableStateOf("8") }
    var abk by remember { mutableStateOf("2") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Tambah Formasi Jabatan (ABK)",
        subtitle = "Daftarkan peta jabatan & kebutuhan pegawai unit kerja",
        icon = Icons.Rounded.LibraryAdd,
        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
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
                ) { Text("Batal") }
                Button(
                    onClick = {
                        if (unit.trim().length < 2 || jabatan.trim().length < 2) {
                            validationError = "Unit Kerja dan Nama Jabatan wajib diisi minimal 2 karakter."
                            return@Button
                        }
                        onSubmit(unit.trim(), jabatan.trim(), kelas.toIntOrNull() ?: 8, abk.toIntOrNull() ?: 1)
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Simpan Formasi", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        if (!validationError.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(14.dp), color = ext.dangerContainer, modifier = Modifier.fillMaxWidth()) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = ext.onDangerContainer, modifier = Modifier.padding(12.dp))
            }
        }
        FormSectionCard(
            title = "Detail Formasi & Beban Kerja",
            icon = Icons.Rounded.AccountTree,
            accentColor = ext.accentPrimary
        ) {
            SiasnAutocompleteField(
                label = "Unit Kerja *",
                value = unit,
                onValueChange = { unit = it; validationError = null },
                suggestions = unitSuggestions,
                placeholder = "Pilih dari Master atau ketik unit kerja"
            )
            SiasnAutocompleteField(
                label = "Nama Jabatan *",
                value = jabatan,
                onValueChange = { jabatan = it; validationError = null },
                suggestions = jabatanSuggestions,
                placeholder = "Pilih dari Master atau ketik nama jabatan"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = kelas,
                    onValueChange = { kelas = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Kelas (1-17)") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = abk,
                    onValueChange = { abk = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Kebutuhan ABK") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TunjukPltDialog(
    pegawaiList: List<PegawaiAsn>,
    formasiList: List<FormasiBezeting>,
    onDismiss: () -> Unit,
    onSubmit: (String, PegawaiAsn, FormasiBezeting, String, String) -> Unit
) {
    val jenisOptions = listOf("Pelaksana Tugas (Plt.)", "Pelaksana Harian (Plh.)")
    var selectedJenis by remember { mutableStateOf(jenisOptions.first()) }
    var selectedPeg by remember { mutableStateOf(pegawaiList.firstOrNull()) }
    var selectedFormasi by remember { mutableStateOf(formasiList.firstOrNull()) }
    var tmtMulai by remember { mutableStateOf(SiasnEngine.todayYmd()) }
    var tmtSelesai by remember { mutableStateOf(SiasnEngine.todayYmd()) }
    var pegExpanded by remember { mutableStateOf(false) }
    var formasiExpanded by remember { mutableStateOf(false) }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Penunjukan Plt. / Plh. & Sprint",
        subtitle = "Terbitkan Surat Perintah rangkap jabatan struktural",
        icon = Icons.Rounded.AssignmentInd,
        iconContainerColor = ext.purpleContainer,
        iconTint = ext.onPurpleContainer,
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
                ) { Text("Batal") }
                Button(
                    enabled = selectedPeg != null && selectedFormasi != null,
                    shape = SiasnButtonShape,
                    onClick = {
                        val p = selectedPeg
                        val f = selectedFormasi
                        if (p != null && f != null) {
                            onSubmit(selectedJenis, p, f, tmtMulai, tmtSelesai)
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Terbitkan Sprint", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        if (pegawaiList.isEmpty() || formasiList.isEmpty()) {
            Surface(shape = RoundedCornerShape(14.dp), color = ext.dangerContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Pastikan minimal terdapat 1 ASN aktif dan 1 Formasi Jabatan sebelum menunjuk Plt./Plh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.onDangerContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        FormSectionCard(
            title = "Jenis & Pejabat yang Ditunjuk",
            icon = Icons.Rounded.AssignmentInd,
            accentColor = ext.purple
        ) {
            ModernSegmentedSelector(
                options = jenisOptions,
                selected = selectedJenis,
                onSelect = { selectedJenis = it },
                labelProvider = { if (it.contains("Plt")) "Plt. (Pelaksana Tugas)" else "Plh. (Pelaksana Harian)" }
            )

            ExposedDropdownMenuBox(expanded = pegExpanded, onExpandedChange = { pegExpanded = it }) {
                OutlinedTextField(
                    value = selectedPeg?.nama ?: "-",
                    onValueChange = {},
                    readOnly = true,
                    shape = SiasnInputShape,
                    label = { Text("ASN yang Ditunjuk") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pegExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = pegExpanded, onDismissRequest = { pegExpanded = false }) {
                    pegawaiList.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.nama} (${p.golongan})") },
                            onClick = { selectedPeg = p; pegExpanded = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = formasiExpanded, onExpandedChange = { formasiExpanded = it }) {
                OutlinedTextField(
                    value = selectedFormasi?.let { "${it.jabatan} (${it.unitKerja})" } ?: "-",
                    onValueChange = {},
                    readOnly = true,
                    shape = SiasnInputShape,
                    label = { Text("Jabatan Rangkap") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = formasiExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = formasiExpanded, onDismissRequest = { formasiExpanded = false }) {
                    formasiList.forEach { f ->
                        DropdownMenuItem(
                            text = { Text("${f.jabatan} — ${f.unitKerja}") },
                            onClick = { selectedFormasi = f; formasiExpanded = false }
                        )
                    }
                }
            }
        }

        FormSectionCard(
            title = "Masa Berlaku Sprint",
            icon = Icons.Rounded.CalendarMonth,
            accentColor = ext.info
        ) {
            SiasnDateField(
                value = tmtMulai,
                onValueChange = { tmtMulai = it },
                label = "TMT Mulai",
                modifier = Modifier.fillMaxWidth()
            )
            SiasnDateField(
                value = tmtSelesai,
                onValueChange = { tmtSelesai = it },
                label = "Berlaku s.d.",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
