package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GasApiClient
import com.example.data.GasDriveUploadResult
import com.example.data.PegawaiAsn
import com.example.data.PortalRole
import com.example.data.SlotBerkas
import com.example.data.UsulanLayanan
import com.example.domain.SiasnEngine
import com.example.ui.SiasnDataState
import com.example.ui.components.CompactFilterPill
import com.example.ui.components.CompactSearchBar
import com.example.ui.components.CompactSortChipButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormSectionCard
import com.example.ui.components.LayananSortOption
import com.example.ui.components.QuickCopyChipButton
import com.example.ui.components.ScrollToTopPillButton
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnInputShape
import com.example.ui.components.SiasnScreenHeroBanner
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SiasnTonalPillButton
import com.example.ui.components.StatusPill
import com.example.ui.components.SwipeActionCardWrapper
import com.example.ui.components.sortLayananList
import com.example.ui.components.springClickable
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import com.example.util.PdfGenerator
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayananScreen(
    data: SiasnDataState.Ready,
    selectedBatchIds: Set<String>,
    showAjukanExternal: Boolean,
    onDismissAjukanExternal: () -> Unit,
    onOpenAjukan: () -> Unit,
    onToggleBatch: (String) -> Unit,
    onClearBatch: () -> Unit,
    onBatchProsesBkn: () -> Unit,
    onBatchSkKgb: (String) -> Unit,
    onSinkronOtomatis: () -> Unit,
    onSubmitUsulan: (PegawaiAsn, String, String, List<SlotBerkas>, String, String, Int, String, String) -> Unit,
    onSubmitRevisiBtl: (UsulanLayanan, List<SlotBerkas>, String) -> Unit,
    onVerifikasi: (UsulanLayanan, String, String, Int) -> Unit,
    onTerbitkanSk: (UsulanLayanan, String, String, String, String) -> Boolean,
    onDeleteUsulan: (UsulanLayanan) -> Unit = {},
    onBatchDeleteUsulan: () -> Unit = {},
    onUploadSlotToDrive: (suspend (String, String, String, String, String, String, ByteArray) -> GasDriveUploadResult)? = null,
    onScrolledDownChanged: (Boolean) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val activeRole = data.effectiveRole
    val canVerify = activeRole in listOf(PortalRole.Admin, PortalRole.Verifikator)
    val canSignTte = activeRole in listOf(PortalRole.Admin, PortalRole.PejabatTTE)

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("Semua") }
    var sortOption by remember { mutableStateOf(LayananSortOption.TERBARU) }

    var revisiTarget by remember { mutableStateOf<UsulanLayanan?>(null) }
    var verifikasiTarget by remember { mutableStateOf<UsulanLayanan?>(null) }
    var tteTarget by remember { mutableStateOf<UsulanLayanan?>(null) }
    var previewTarget by remember { mutableStateOf<UsulanLayanan?>(null) }
    var deleteTarget by remember { mutableStateOf<UsulanLayanan?>(null) }
    var showBatchKgbPassDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val scopedLayanan = remember(data.layanan, activeRole, data.effectivePortalNip) {
        if (activeRole == PortalRole.ASN && data.effectivePortalNip.isNotBlank()) {
            data.layanan.filter { it.nip == data.effectivePortalNip }
        } else {
            data.layanan
        }
    }
    val statusCounts = remember(scopedLayanan) {
        buildMap {
            put("Semua", scopedLayanan.size)
            SiasnEngine.ALL_STATUS_LAYANAN.forEach { st ->
                put(st, scopedLayanan.count { it.status == st })
            }
        }
    }
    val filtered = remember(scopedLayanan, searchQuery, statusFilter, sortOption) {
        val base = scopedLayanan.filter { u ->
            val q = searchQuery.trim()
            val matchQ = q.isEmpty() ||
                u.kodeUsulan.contains(q, ignoreCase = true) ||
                u.nama.contains(q, ignoreCase = true) ||
                u.nip.contains(q, ignoreCase = true) ||
                u.jenis.contains(q, ignoreCase = true)
            val matchStatus = statusFilter == "Semua" || u.status == statusFilter
            matchQ && matchStatus
        }
        sortLayananList(base, sortOption)
    }

    val ext = SiasnTheme.colors

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val isScrolledDown by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140 }
    }
    LaunchedEffect(isScrolledDown) {
        onScrolledDownChanged(isScrolledDown)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "layanan_hero_banner", contentType = "hero") {
            val waitCnt = statusCounts["Menunggu Verifikasi"] ?: 0
            val bknCnt = (statusCounts["Diverifikasi Verifikator"] ?: 0) + (statusCounts["Proses BKN"] ?: 0)
            val pertekCnt = statusCounts["Pertek Terbit"] ?: 0
            val btlCnt = statusCounts["BTL (Berkas Tidak Lengkap)"] ?: 0
            SiasnScreenHeroBanner(
                eyebrow = "Alur Layanan Digital",
                title = "Usulan & Penerbitan SK",
                subtitle = "${scopedLayanan.size} usulan • $pertekCnt Pertek/SK telah terbit",
                icon = Icons.Rounded.TaskAlt,
                accentColor = ext.purple,
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PipelineStageBadge(
                            label = "Antrean",
                            count = waitCnt,
                            accent = ext.warning,
                            selected = statusFilter == "Menunggu Verifikasi",
                            onClick = {
                                statusFilter = if (statusFilter == "Menunggu Verifikasi") "Semua" else "Menunggu Verifikasi"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PipelineStageBadge(
                            label = "BKN",
                            count = bknCnt,
                            accent = ext.info,
                            selected = statusFilter == "Proses BKN",
                            onClick = {
                                statusFilter = if (statusFilter == "Proses BKN") "Semua" else "Proses BKN"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PipelineStageBadge(
                            label = "Pertek",
                            count = pertekCnt,
                            accent = ext.success,
                            selected = statusFilter == "Pertek Terbit",
                            onClick = {
                                statusFilter = if (statusFilter == "Pertek Terbit") "Semua" else "Pertek Terbit"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PipelineStageBadge(
                            label = "BTL",
                            count = btlCnt,
                            accent = ext.orange,
                            selected = statusFilter == "BTL (Berkas Tidak Lengkap)",
                            onClick = {
                                statusFilter = if (statusFilter == "BTL (Berkas Tidak Lengkap)") "Semua" else "BTL (Berkas Tidak Lengkap)"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            )
        }

        item(key = "layanan_header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari kode usulan, NIP, nama...",
                        searchTestTag = "layanan_search_input",
                        clearTestTag = "layanan_clear_search_button",
                        trailingActions = {
                            if (canVerify) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ext.warningContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .springClickable(pressedScale = 0.90f, onClick = onSinkronOtomatis)
                                        .testTag("layanan_sync_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Scan Otomatis",
                                            tint = ext.onWarningContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Scan",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ext.onWarningContainer
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .springClickable(pressedScale = 0.88f, onClick = onOpenAjukan)
                                    .testTag("ajukan_layanan_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PostAdd,
                                    contentDescription = "Ajukan Usulan",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactSortChipButton(
                            selectedLabel = sortOption.label,
                            options = LayananSortOption.entries,
                            selectedOption = sortOption,
                            optionLabel = { it.label },
                            onSelect = { sortOption = it },
                            testTagName = "layanan_sort_chip"
                        )
                        (listOf("Semua") + SiasnEngine.ALL_STATUS_LAYANAN).forEach { st ->
                            CompactFilterPill(
                                label = compactLayananStatusLabel(st),
                                count = statusCounts[st],
                                selected = statusFilter == st,
                                onClick = { statusFilter = st }
                            )
                        }
                    }
                }
        }

        item {
            AnimatedVisibility(
                visible = selectedBatchIds.isNotEmpty() && (canVerify || canSignTte),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${selectedBatchIds.size} usulan dipilih (Batch)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TextButton(
                                onClick = onClearBatch,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                            ) { Text("Batal Pilih") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canVerify) {
                                Button(
                                    onClick = onBatchProsesBkn,
                                    shape = SiasnButtonShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.infoContainer,
                                        contentColor = ext.onInfoContainer
                                    ),
                                    border = BorderStroke(1.dp, ext.info.copy(alpha = 0.35f))
                                ) {
                                    Text("Verifikasi Massal -> Proses BKN", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (canSignTte) {
                                Button(
                                    onClick = { showBatchKgbPassDialog = true },
                                    shape = SiasnButtonShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.successContainer,
                                        contentColor = ext.onSuccessContainer
                                    ),
                                    border = BorderStroke(1.dp, ext.success.copy(alpha = 0.35f))
                                ) {
                                    Text("Terbitkan SK KGB Massal (TTE)", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Button(
                                onClick = { showBatchDeleteConfirm = true },
                                shape = SiasnButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier.testTag("batch_delete_layanan_button")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hapus Terpilih", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                val hasFilter = searchQuery.isNotBlank() || statusFilter != "Semua"
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    title = if (hasFilter) "Usulan Layanan Tidak Ditemukan" else "Belum Ada Usulan Layanan",
                    subtitle = if (hasFilter) {
                        "Tidak ada usulan yang cocok dengan kata kunci \"$searchQuery\" pada status \"$statusFilter\"."
                    } else {
                        "Ajukan usulan layanan baru atau jalankan Scan Otomatis untuk mendeteksi jatuh tempo ASN."
                    },
                    actionLabel = if (hasFilter) "Reset Filter" else "Ajukan Usulan",
                    actionTestTag = "layanan_empty_action_button",
                    onAction = if (hasFilter) {
                        { searchQuery = ""; statusFilter = "Semua" }
                    } else {
                        onOpenAjukan
                    }
                )
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, it -> it.kodeUsulan },
                contentType = { _, _ -> "layanan_card" }
            ) { _, u ->
                val checked = u.kodeUsulan in selectedBatchIds
                val tmtLabel = remember(u.tmtBerlaku) { SiasnEngine.formatIndoShort(u.tmtBerlaku) }
                val tanggalLabel = remember(u.tanggal) { SiasnEngine.formatIndoShort(u.tanggal) }
                val uploadedCount = remember(u.slots) { u.slots.count { it.uploaded || it.fileName.isNotBlank() } }
                val canDeleteUsulan = canVerify || canSignTte ||
                    (activeRole == PortalRole.ASN && u.status != "Pertek Terbit")

                val primarySwipeLabel: String?
                val primarySwipeIcon: androidx.compose.ui.graphics.vector.ImageVector?
                val primarySwipeBg: Color
                val primarySwipeFg: Color
                val primarySwipeAction: (() -> Unit)?
                when {
                    u.status == "Pertek Terbit" || u.nomorSk.isNotBlank() -> {
                        primarySwipeLabel = "Pratinjau SK"
                        primarySwipeIcon = Icons.Rounded.PictureAsPdf
                        primarySwipeBg = ext.successContainer
                        primarySwipeFg = ext.onSuccessContainer
                        primarySwipeAction = { previewTarget = u }
                    }
                    u.status == "BTL (Berkas Tidak Lengkap)" -> {
                        primarySwipeLabel = "Revisi BTL"
                        primarySwipeIcon = Icons.Rounded.EditNote
                        primarySwipeBg = ext.warningContainer
                        primarySwipeFg = ext.onWarningContainer
                        primarySwipeAction = { revisiTarget = u }
                    }
                    canSignTte && u.status in listOf("Diverifikasi Verifikator", "Proses BKN") -> {
                        primarySwipeLabel = "TTE & SK"
                        primarySwipeIcon = Icons.Rounded.Draw
                        primarySwipeBg = ext.purpleContainer
                        primarySwipeFg = ext.onPurpleContainer
                        primarySwipeAction = { tteTarget = u }
                    }
                    canVerify && u.status in listOf("Menunggu Verifikasi", "Diverifikasi Verifikator", "Proses BKN") -> {
                        primarySwipeLabel = "Verifikasi"
                        primarySwipeIcon = Icons.Rounded.VerifiedUser
                        primarySwipeBg = ext.infoContainer
                        primarySwipeFg = ext.onInfoContainer
                        primarySwipeAction = { verifikasiTarget = u }
                    }
                    else -> {
                        primarySwipeLabel = null
                        primarySwipeIcon = null
                        primarySwipeBg = ext.infoContainer
                        primarySwipeFg = ext.onInfoContainer
                        primarySwipeAction = null
                    }
                }

                SwipeActionCardWrapper(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f)),
                    startActionLabel = primarySwipeLabel,
                    startActionIcon = primarySwipeIcon,
                    startActionBg = primarySwipeBg,
                    startActionFg = primarySwipeFg,
                    onSwipeStartToEnd = primarySwipeAction,
                    endActionLabel = if (canDeleteUsulan) "Hapus" else null,
                    endActionIcon = if (canDeleteUsulan) Icons.Rounded.DeleteOutline else null,
                    onSwipeEndToStart = if (canDeleteUsulan) ({ deleteTarget = u }) else null
                ) {
                val (statusBg, statusFg) = when (u.status) {
                    "Pertek Terbit" -> ext.successContainer to ext.onSuccessContainer
                    "BTL (Berkas Tidak Lengkap)" -> ext.orangeContainer to ext.onOrangeContainer
                    "Ditolak" -> ext.dangerContainer to ext.onDangerContainer
                    "Proses BKN" -> ext.infoContainer to ext.onInfoContainer
                    "Diverifikasi Verifikator" -> ext.purpleContainer to ext.onPurpleContainer
                    else -> ext.warningContainer to ext.onWarningContainer
                }
                val serviceIcon = when {
                    u.status == "Pertek Terbit" -> Icons.Rounded.PictureAsPdf
                    u.status == "BTL (Berkas Tidak Lengkap)" -> Icons.Rounded.EditNote
                    u.status == "Proses BKN" || u.status == "Diverifikasi Verifikator" -> Icons.Rounded.VerifiedUser
                    else -> Icons.AutoMirrored.Rounded.Assignment
                }
                SiasnSurfaceCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // Top Header Strip: Icon Badge + Code/Title/Employee + Status Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (canVerify || canSignTte) {
                                Checkbox(checked = checked, onCheckedChange = { onToggleBatch(u.kodeUsulan) })
                            }
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = statusBg,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = serviceIcon,
                                        contentDescription = null,
                                        tint = statusFg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                            text = u.kodeUsulan,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.Bold,
                                            color = ext.onInfoContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    QuickCopyChipButton(
                                        textToCopy = u.kodeUsulan,
                                        clipLabel = "Kode Usulan",
                                        onCopied = onShowMessage,
                                        modifier = Modifier.testTag("copy_kode_${u.kodeUsulan}")
                                    )
                                    if (u.autoGenerated) {
                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = ext.purpleContainer
                                        ) {
                                            Text(
                                                text = "AUTO",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ext.onPurpleContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = u.jenis,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${u.nama} • ${u.nip}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(u.status)
                        }

                        // Recessed Workflow & Document Metadata Tray
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.42f else 0.48f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WorkflowStepper(status = u.status)

                                if (u.catatan.isNotBlank()) {
                                    Text(
                                        text = u.catatan,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (u.nomorSk.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "SK: ${u.nomorSk} • TMT $tmtLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ext.success,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        QuickCopyChipButton(
                                            textToCopy = u.nomorSk,
                                            clipLabel = "Nomor SK",
                                            onCopied = onShowMessage,
                                            modifier = Modifier.testTag("copy_sk_${u.kodeUsulan}")
                                        )
                                    }
                                }

                                val driveSlotCount = remember(u.slots) { u.slots.count { GasApiClient.isSafeGoogleDriveUrl(it.driveUrl) } }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            append("Berkas $uploadedCount/${u.slots.size}")
                                            if (driveSlotCount > 0) append(" ($driveSlotCount Drive)")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Diajukan $tanggalLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (u.status == "BTL (Berkas Tidak Lengkap)") {
                                SiasnTonalPillButton(
                                    text = "Revisi BTL",
                                    icon = Icons.Rounded.EditNote,
                                    containerColor = ext.orangeContainer,
                                    contentColor = ext.onOrangeContainer,
                                    borderColor = ext.orange.copy(alpha = 0.42f),
                                    onClick = { revisiTarget = u },
                                    modifier = Modifier.testTag("revisi_btl_${u.kodeUsulan}")
                                )
                            }
                            if (canVerify && u.status in listOf("Menunggu Verifikasi", "Diverifikasi Verifikator", "Proses BKN")) {
                                SiasnTonalPillButton(
                                    text = "Verifikasi",
                                    icon = Icons.Rounded.VerifiedUser,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                                    onClick = { verifikasiTarget = u },
                                    modifier = Modifier.testTag("verifikasi_${u.kodeUsulan}")
                                )
                            }
                            if (canSignTte && u.status in listOf("Diverifikasi Verifikator", "Proses BKN")) {
                                SiasnTonalPillButton(
                                    text = "TTE & Terbitkan SK",
                                    icon = Icons.Rounded.Draw,
                                    containerColor = ext.purpleContainer,
                                    contentColor = ext.onPurpleContainer,
                                    borderColor = ext.purple.copy(alpha = 0.42f),
                                    onClick = { tteTarget = u },
                                    modifier = Modifier.testTag("tte_${u.kodeUsulan}")
                                )
                            }
                            if (u.status == "Pertek Terbit" || u.nomorSk.isNotBlank()) {
                                SiasnTonalPillButton(
                                    text = "Pratinjau & PDF",
                                    icon = Icons.Rounded.PictureAsPdf,
                                    containerColor = ext.successContainer,
                                    contentColor = ext.onSuccessContainer,
                                    borderColor = ext.success.copy(alpha = 0.42f),
                                    onClick = { previewTarget = u },
                                    modifier = Modifier.testTag("preview_pdf_${u.kodeUsulan}")
                                )
                            }
                            if (canDeleteUsulan) {
                                SiasnTonalPillButton(
                                    text = "Hapus",
                                    icon = Icons.Rounded.DeleteOutline,
                                    containerColor = ext.dangerContainer.copy(alpha = 0.75f),
                                    contentColor = ext.onDangerContainer,
                                    borderColor = ext.danger.copy(alpha = 0.38f),
                                    onClick = { deleteTarget = u },
                                    modifier = Modifier.testTag("delete_layanan_${u.kodeUsulan}")
                                )
                            }
                        }
                    }
                }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    ScrollToTopPillButton(
        visible = isScrolledDown,
        onClick = { scope.launch { listState.animateScrollToItem(0) } },
        testTagName = "layanan_scroll_top_button",
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(bottom = 14.dp)
    )
    }

    val gasDriveReady = data.config.gasEnabled && data.config.gasWebAppUrl.isNotBlank()

    if (showAjukanExternal) {
        AjukanUsulanDialog(
            pegawaiList = data.pegawai.filter { !it.statusAktif.equals("Pensiun", ignoreCase = true) },
            bezeting = data.bezeting,
            holidays = data.holidays,
            activeRole = activeRole,
            activeNip = data.effectivePortalNip,
            gasDriveReady = gasDriveReady,
            onUploadSlotToDrive = onUploadSlotToDrive,
            onDismiss = onDismissAjukanExternal,
            onSubmit = { peg, jenis, catatan, slots, cMulai, cSelesai, cHari, mUnit, mJab ->
                onSubmitUsulan(peg, jenis, catatan, slots, cMulai, cSelesai, cHari, mUnit, mJab)
                onDismissAjukanExternal()
            }
        )
    }

    if (revisiTarget != null) {
        RevisiBtlDialog(
            usulan = revisiTarget!!,
            gasDriveReady = gasDriveReady,
            onUploadSlotToDrive = onUploadSlotToDrive,
            onDismiss = { revisiTarget = null },
            onSubmit = { updatedSlots, note ->
                onSubmitRevisiBtl(revisiTarget!!, updatedSlots, note)
                revisiTarget = null
            }
        )
    }

    if (verifikasiTarget != null) {
        VerifikasiDialog(
            usulan = verifikasiTarget!!,
            activeRole = activeRole,
            onDismiss = { verifikasiTarget = null },
            onSubmit = { statusBaru, catBaru, durasi ->
                onVerifikasi(verifikasiTarget!!, statusBaru, catBaru, durasi)
                verifikasiTarget = null
            }
        )
    }

    if (tteTarget != null) {
        val u = tteTarget!!
        val existingIssued = data.layanan.count { it.nomorSk.isNotBlank() }
        val suggestedNomor = SiasnEngine.generateNextNomorSk(u.jenis, existingIssued, data.pltList.size)
        val suggestedTmt = SiasnEngine.ekstrakJatuhTempo(u.catatan).ifBlank { SiasnEngine.todayYmd() }
        TtePassphraseDialog(
            usulan = u,
            suggestedNomorSk = suggestedNomor,
            suggestedTmt = suggestedTmt,
            onDismiss = { tteTarget = null },
            onConfirm = { nomor, tmt, cat, pass ->
                if (onTerbitkanSk(u, nomor, tmt, cat, pass)) {
                    tteTarget = null
                }
            }
        )
    }

    if (previewTarget != null) {
        val u = previewTarget!!
        val peg = data.pegawai.firstOrNull { it.nip == u.nip }
        A4SkPreviewDialog(
            usulan = u,
            pegawai = peg,
            config = data.config,
            onDismiss = { previewTarget = null },
            onSharePdf = {
                runCatching {
                    val file = PdfGenerator.renderUsulanSkPdf(context, u, peg, data.config)
                    PdfGenerator.sharePdf(context, file).getOrThrow()
                }.onSuccess {
                    onShowMessage("Dokumen A4 SK PDF ${u.kodeUsulan} siap dibagikan/dicetak.")
                }.onFailure { err ->
                    onShowMessage("Gagal membuat/membagikan SK PDF: ${err.localizedMessage}")
                }
            }
        )
    }

    if (showBatchKgbPassDialog) {
        var pass by remember { mutableStateOf("") }
        SiasnFormSheet(
            title = "Passphrase TTE SK KGB Massal",
            subtitle = "Pengesahan serentak ${selectedBatchIds.size} usulan terpilih",
            icon = Icons.Rounded.Draw,
            iconContainerColor = ext.purpleContainer,
            iconTint = ext.onPurpleContainer,
            onDismiss = { showBatchKgbPassDialog = false },
            bottomBar = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showBatchKgbPassDialog = false },
                        shape = SiasnButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("Batal") }
                    Button(
                        onClick = {
                            onBatchSkKgb(pass)
                            showBatchKgbPassDialog = false
                        },
                        shape = SiasnButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                    ) { Text("Terbitkan Massal", fontWeight = FontWeight.SemiBold) }
                }
            }
        ) {
            FormSectionCard(
                title = "Otorisasi TTE Pejabat",
                icon = Icons.Rounded.Key,
                accentColor = ext.purple
            ) {
                Text(
                    "Masukkan Passphrase TTE Pejabat untuk menerbitkan SK KGB serentak (default: ${data.config.passphraseTte}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Passphrase TTE") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (deleteTarget != null) {
        val u = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = ext.danger
                )
            },
            title = { Text("Hapus Usulan Layanan?") },
            text = {
                Text(
                    buildString {
                        append("Usulan ${u.kodeUsulan} (${u.jenis}) atas nama ${u.nama} akan dihapus permanen dari daftar.")
                        if (u.nomorSk.isNotBlank()) {
                            append(" Catatan: SK ${u.nomorSk} telah terbit pada usulan ini.")
                        }
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUsulan(u)
                        deleteTarget = null
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_layanan_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showBatchDeleteConfirm) {
        val count = selectedBatchIds.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = ext.danger
                )
            },
            title = { Text("Hapus $count Usulan Terpilih?") },
            text = {
                Text("Seluruh $count usulan layanan yang Anda pilih akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBatchDeleteUsulan()
                        showBatchDeleteConfirm = false
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_batch_delete_layanan_button")
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun WorkflowStepper(status: String) {
    val ext = SiasnTheme.colors
    val activeStep = when (status) {
        "Menunggu Verifikasi", "BTL (Berkas Tidak Lengkap)" -> 1
        "Diverifikasi Verifikator" -> 2
        "Proses BKN" -> 3
        "Pertek Terbit" -> 4
        else -> 1
    }
    val labels = listOf("Usulan", "Verif", "BKN", "Terbit")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { idx, lbl ->
            val step = idx + 1
            val isRejected = status == "Ditolak"
            val isBtl = status == "BTL (Berkas Tidak Lengkap)"
            val done = step <= activeStep && !isRejected
            val completedPrior = step < activeStep && !isRejected && !isBtl
            val isCurrent = step == activeStep
            val (bgColor, fgColor) = when {
                isRejected && step == 1 -> ext.danger to MaterialTheme.colorScheme.onError
                isBtl && step == 1 -> ext.orange to Color.White
                done && activeStep == 4 -> ext.success to MaterialTheme.colorScheme.onTertiary
                done -> ext.accentPrimary to MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 22.dp else 20.dp)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (completedPrior || (activeStep == 4 && done)) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Text("$step", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fgColor)
                    }
                }
                Text(
                    lbl,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                    color = if (done || (isRejected && step == 1)) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (idx < labels.lastIndex) {
                val linkFilled = step < activeStep && !isRejected
                val linkColor = if (linkFilled) {
                    if (activeStep == 4) ext.success else ext.accentPrimary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(linkColor)
                )
            }
        }
    }
}

private fun compactLayananStatusLabel(status: String): String = when (status) {
    "Semua" -> "Semua"
    "Menunggu Verifikasi" -> "Menunggu"
    "Diverifikasi Verifikator" -> "Verifikator"
    "BTL (Berkas Tidak Lengkap)" -> "BTL"
    "Proses BKN" -> "Proses BKN"
    "Pertek Terbit" -> "Terbit"
    "Ditolak" -> "Ditolak"
    else -> status
}

@Composable
private fun PipelineStageBadge(
    label: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            accent.copy(alpha = if (ext.isDark) 0.28f else 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.55f else 0.65f)
        },
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.8.dp,
            color = if (selected) accent else ext.cardBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .springClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected || count > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


