package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.auth.AutoLockGuard
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArsipItem
import com.example.data.PegawaiAsn
import com.example.data.PortalRole
import com.example.data.SkpRecord
import com.example.domain.SiasnEngine
import com.example.ui.ArsipDriveFeedback
import com.example.ui.SiasnDataState
import com.example.ui.components.CompactActionChipButton
import com.example.ui.components.CompactFilterPill
import com.example.ui.components.CompactSearchBar
import com.example.ui.components.CompactSortChipButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.PegawaiSortOption
import com.example.ui.components.QuickCopyChipButton
import com.example.ui.components.ScrollToTopPillButton
import com.example.ui.components.SiasnActionIconButton
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnDropdownField
import com.example.ui.components.SiasnScreenHeroBanner
import com.example.ui.components.SiasnSilkEasing
import com.example.ui.components.SiasnSurfaceCard
import com.example.ui.components.SiasnTonalPillButton
import com.example.ui.components.StatusPill
import com.example.ui.components.sortPegawaiList
import com.example.ui.components.springClickable
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import com.example.util.PdfGenerator
import kotlinx.coroutines.launch

@Composable
fun PegawaiScreen(
    data: SiasnDataState.Ready,
    selectedProfileNip: String?,
    onSelectProfile: (String?) -> Unit,
    onSavePegawai: (PegawaiAsn, Boolean) -> Unit,
    onDeletePegawai: (PegawaiAsn) -> Unit,
    onImportCsv: (String) -> Unit,
    onAddPendidikan: (PegawaiAsn, String, String, String) -> Unit,
    onAddArsip: (PegawaiAsn, String, String, String, String, String) -> Unit,
    onSubmitPdm: (PegawaiAsn, String, String, Int, String, String, String, String) -> Unit,
    onAddSkp: (PegawaiAsn, SkpRecord) -> Unit = { _, _ -> },
    onUpdatePhoto: (PegawaiAsn, String) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit,
    showAddExternal: Boolean = false,
    onDismissAddExternal: () -> Unit = {},
    isUploadingArsip: Boolean = false,
    arsipDriveFeedback: ArsipDriveFeedback? = null,
    onDismissArsipFeedback: () -> Unit = {},
    onUploadArsipWithBytes: ((PegawaiAsn, String, String, String, String, String, ByteArray?) -> Unit)? = null,
    onRetryUploadArsip: (PegawaiAsn, ArsipItem, ByteArray?) -> Unit = { _, _, _ -> },
    onDeleteArsip: (PegawaiAsn, ArsipItem) -> Unit = { _, _ -> },
    onForceDeleteArsipLocal: (PegawaiAsn, ArsipItem) -> Unit = { _, _ -> },
    onScrolledDownChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val activeRole = data.effectiveRole
    val activeNip = data.effectivePortalNip
    val isStaff = activeRole != PortalRole.ASN
    val canEdit = activeRole == PortalRole.Admin

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("Semua") }
    var sortOption by remember { mutableStateOf(PegawaiSortOption.NAMA_ASC) }
    var compactView by remember { mutableStateOf(false) }
    var showManageTray by remember { mutableStateOf(false) }

    // Advanced Filters
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var filterUnit by remember { mutableStateOf("Semua") }
    var filterGolongan by remember { mutableStateOf("Semua") }
    var filterPendidikan by remember { mutableStateOf("Semua") }
    var filterHukdisOnly by remember { mutableStateOf(false) }
    var filterUnder20Jp by remember { mutableStateOf(false) }

    val activeAdvFilterCount = remember(filterUnit, filterGolongan, filterPendidikan, filterHukdisOnly, filterUnder20Jp) {
        var c = 0
        if (filterUnit != "Semua") c++
        if (filterGolongan != "Semua") c++
        if (filterPendidikan != "Semua") c++
        if (filterHukdisOnly) c++
        if (filterUnder20Jp) c++
        c
    }

    fun resetAllFilters() {
        searchQuery = ""
        statusFilter = "Semua"
        filterUnit = "Semua"
        filterGolongan = "Semua"
        filterPendidikan = "Semua"
        filterHukdisOnly = false
        filterUnder20Jp = false
    }

    var editingPegawai by remember { mutableStateOf<PegawaiAsn?>(null) }
    var deletingPegawai by remember { mutableStateOf<PegawaiAsn?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var showImportCsv by remember { mutableStateOf(false) }
    var virtualCardPegawai by remember { mutableStateOf<PegawaiAsn?>(null) }
    val ext = SiasnTheme.colors

    val scopedPegawai = remember(data.pegawai, activeRole, activeNip) {
        if (activeRole == PortalRole.ASN && activeNip.isNotBlank()) {
            data.pegawai.filter { it.nip == activeNip }
        } else {
            data.pegawai
        }
    }
    val statusCounts = remember(scopedPegawai) {
        mapOf(
            "Semua" to scopedPegawai.size,
            "PNS" to scopedPegawai.count { it.status.equals("PNS", ignoreCase = true) && !it.statusAktif.equals("Pensiun", ignoreCase = true) },
            "PPPK" to scopedPegawai.count { it.status.equals("PPPK", ignoreCase = true) && !it.statusAktif.equals("Pensiun", ignoreCase = true) },
            "Pensiun" to scopedPegawai.count { it.statusAktif.equals("Pensiun", ignoreCase = true) }
        )
    }

    val unitFilterOptions = remember(scopedPegawai, data.masterUnitKerja) {
        listOf("Semua" to "Semua Unit Kerja") +
            (scopedPegawai.map { it.unitKerja } + data.masterUnitKerja)
                .map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted().map { it to it }
    }
    val golonganFilterOptions = remember(scopedPegawai) {
        listOf("Semua" to "Semua Golongan") +
            scopedPegawai.map { it.golongan.trim() }.filter { it.isNotBlank() }.distinct().sorted().map { it to "Gol. $it" }
    }
    val pendidikanFilterOptions = remember(scopedPegawai) {
        listOf("Semua" to "Semua Pendidikan") +
            (scopedPegawai.map { it.pendidikanTerakhir.trim() } + SiasnEngine.PENDIDIKAN_OPTIONS)
                .filter { it.isNotBlank() }.distinct().map { it to it }
    }

    val filtered = remember(
        scopedPegawai, searchQuery, statusFilter, sortOption,
        filterUnit, filterGolongan, filterPendidikan, filterHukdisOnly, filterUnder20Jp
    ) {
        val base = scopedPegawai.filter { p ->
            val q = searchQuery.trim()
            val matchQ = q.isEmpty() ||
                p.nama.contains(q, ignoreCase = true) ||
                p.nip.contains(q, ignoreCase = true) ||
                p.jabatan.contains(q, ignoreCase = true) ||
                p.unitKerja.contains(q, ignoreCase = true) ||
                p.golongan.contains(q, ignoreCase = true)
            val isPensiun = p.statusAktif.equals("Pensiun", ignoreCase = true)
            val matchStatus = when (statusFilter) {
                "PNS" -> p.status.equals("PNS", ignoreCase = true) && !isPensiun
                "PPPK" -> p.status.equals("PPPK", ignoreCase = true) && !isPensiun
                "Pensiun" -> isPensiun
                else -> true
            }
            val matchUnit = filterUnit == "Semua" || p.unitKerja.equals(filterUnit, ignoreCase = true)
            val matchGol = filterGolongan == "Semua" || p.golongan.equals(filterGolongan, ignoreCase = true)
            val matchPend = filterPendidikan == "Semua" || p.pendidikanTerakhir.equals(filterPendidikan, ignoreCase = true)
            val matchHukdis = !filterHukdisOnly || p.hukdisAktif
            val matchJp = !filterUnder20Jp || p.jpDiklat < 20
            matchQ && matchStatus && matchUnit && matchGol && matchPend && matchHukdis && matchJp
        }
        sortPegawaiList(base, sortOption)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(SiasnEngine.exportDukCsv(filtered).toByteArray())
                }
                onShowMessage("Export DUK CSV (${filtered.size} ASN) berhasil disimpan.")
            }.onFailure {
                onShowMessage("Gagal menulis CSV: ${it.localizedMessage}")
            }
        }
    }

    val selectedProfile = remember(data.pegawai, selectedProfileNip) {
        selectedProfileNip?.let { nip -> data.pegawai.firstOrNull { it.nip == nip } }
    }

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
        item(key = "pegawai_hero_banner", contentType = "hero") {
            val pnsCnt = statusCounts["PNS"] ?: 0
            val pppkCnt = statusCounts["PPPK"] ?: 0
            val aktifTotal = (pnsCnt + pppkCnt).coerceAtLeast(1)
            val pnsRatio = (pnsCnt.toFloat() / aktifTotal.toFloat()).coerceIn(0f, 1f)
            SiasnScreenHeroBanner(
                eyebrow = "Direktori Kepegawaian",
                title = "Data Master ASN",
                subtitle = "${scopedPegawai.size} pegawai • $pnsCnt PNS & $pppkCnt PPPK aktif",
                icon = Icons.Rounded.Badge,
                accentColor = ext.accentPrimary,
                bottomContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        ) {
                            if (pnsRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(pnsRatio.coerceAtLeast(0.05f))
                                        .height(7.dp)
                                        .background(ext.accentPrimary)
                                )
                            }
                            if (1f - pnsRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight((1f - pnsRatio).coerceAtLeast(0.05f))
                                        .height(7.dp)
                                        .background(ext.purple)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "PNS Aktif: $pnsCnt",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "PPPK Aktif: $pppkCnt • Pensiun: ${statusCounts["Pensiun"] ?: 0}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }

        item(key = "pegawai_header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari NIP, nama, jabatan...",
                        searchTestTag = "pegawai_search_input",
                        clearTestTag = "pegawai_clear_search_button",
                        trailingActions = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .springClickable(pressedScale = 0.88f) { compactView = !compactView },
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = compactView,
                                    transitionSpec = {
                                        (fadeIn(tween(160)) + scaleIn(initialScale = 0.8f)).togetherWith(
                                            fadeOut(tween(120)) + scaleOut(targetScale = 0.8f)
                                        )
                                    },
                                    label = "pegawai_view_toggle"
                                ) { compact ->
                                    Icon(
                                        imageVector = if (compact) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                        contentDescription = "Ganti Tampilan",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            val trayBg by animateColorAsState(
                                targetValue = if (showManageTray) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                animationSpec = tween(220),
                                label = "manage_tray_bg"
                            )
                            val trayFg by animateColorAsState(
                                targetValue = if (showManageTray) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                animationSpec = tween(220),
                                label = "manage_tray_fg"
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(trayBg)
                                    .springClickable(pressedScale = 0.88f) { showManageTray = !showManageTray }
                                    .testTag("pegawai_manage_tray_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = showManageTray,
                                    transitionSpec = {
                                        (fadeIn(tween(160)) + scaleIn(initialScale = 0.8f)).togetherWith(
                                            fadeOut(tween(120)) + scaleOut(targetScale = 0.8f)
                                        )
                                    },
                                    label = "manage_tray_icon"
                                ) { open ->
                                    Icon(
                                        imageVector = if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.Tune,
                                        contentDescription = "Kelola & Ekspor Data ASN",
                                        tint = trayFg,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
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
                            options = PegawaiSortOption.entries,
                            selectedOption = sortOption,
                            optionLabel = { it.label },
                            onSelect = { sortOption = it },
                            testTagName = "pegawai_sort_chip"
                        )
                        listOf("Semua", "PNS", "PPPK", "Pensiun").forEach { st ->
                            CompactFilterPill(
                                label = st,
                                count = statusCounts[st],
                                selected = statusFilter == st,
                                onClick = { statusFilter = st }
                            )
                        }
                        CompactFilterPill(
                            label = if (activeAdvFilterCount > 0) "Filter ($activeAdvFilterCount)" else "Filter",
                            selected = showAdvancedFilters || activeAdvFilterCount > 0,
                            onClick = { showAdvancedFilters = !showAdvancedFilters },
                            modifier = Modifier.testTag("pegawai_advanced_filter_toggle")
                        )
                    }

                    if (activeRole == PortalRole.ASN && activeNip.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.infoContainer.copy(alpha = 0.78f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.onInfoContainer, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Mode Portal Mandiri aktif: hanya menampilkan profil NIP $activeNip.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onInfoContainer
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showAdvancedFilters,
                        enter = fadeIn(tween(200)) + expandVertically(),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        SiasnSurfaceCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = ext.accentPrimary, modifier = Modifier.size(17.dp))
                                        Text(
                                            text = "Filter Lanjutan ASN",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (activeAdvFilterCount > 0 || statusFilter != "Semua" || searchQuery.isNotBlank()) {
                                        TextButton(onClick = { resetAllFilters() }) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reset")
                                        }
                                    }
                                }
                                SiasnDropdownField(
                                    label = "Unit Kerja",
                                    selectedValue = filterUnit,
                                    options = unitFilterOptions,
                                    onSelect = { filterUnit = it }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SiasnDropdownField(
                                        label = "Golongan",
                                        selectedValue = filterGolongan,
                                        options = golonganFilterOptions,
                                        onSelect = { filterGolongan = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SiasnDropdownField(
                                        label = "Pendidikan",
                                        selectedValue = filterPendidikan,
                                        options = pendidikanFilterOptions,
                                        onSelect = { filterPendidikan = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = filterHukdisOnly,
                                        onClick = { filterHukdisOnly = !filterHukdisOnly },
                                        label = { Text("Hukdis Aktif") }
                                    )
                                    FilterChip(
                                        selected = filterUnder20Jp,
                                        onClick = { filterUnder20Jp = !filterUnder20Jp },
                                        label = { Text("Diklat < 20 JP") }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showManageTray,
                        enter = fadeIn(tween(220, easing = SiasnSilkEasing)) +
                            expandVertically(spring(dampingRatio = 0.82f, stiffness = 360f)),
                        exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactActionChipButton(
                                icon = Icons.Rounded.PictureAsPdf,
                                label = "DUK PDF",
                                containerColor = ext.successContainer,
                                contentColor = ext.onSuccessContainer,
                                onClick = {
                                    runCatching {
                                        val file = PdfGenerator.renderDukLandscapePdf(context, filtered, data.config)
                                        PdfGenerator.sharePdf(context, file).getOrThrow()
                                    }.onSuccess {
                                        onShowMessage("Laporan DUK PDF (${filtered.size} ASN) siap dibagikan.")
                                    }.onFailure { err ->
                                        onShowMessage("Gagal membuat/membagikan DUK PDF: ${err.localizedMessage}")
                                    }
                                },
                                modifier = Modifier.testTag("export_duk_pdf_button")
                            )
                            CompactActionChipButton(
                                icon = Icons.Rounded.Download,
                                label = "Ekspor CSV",
                                containerColor = ext.infoContainer,
                                contentColor = ext.onInfoContainer,
                                onClick = {
                                    AutoLockGuard.beginExternalActivity()
                                    exportCsvLauncher.launch("DUK_SIASN_${SiasnEngine.todayYmd()}.csv")
                                },
                                modifier = Modifier.testTag("export_csv_button")
                            )
                            if (isStaff) {
                                CompactActionChipButton(
                                    icon = Icons.Rounded.FileUpload,
                                    label = "Import CSV",
                                    containerColor = ext.purpleContainer,
                                    contentColor = ext.onPurpleContainer,
                                    onClick = { showImportCsv = true },
                                    modifier = Modifier.testTag("import_csv_button")
                                )
                            }
                            if (canEdit) {
                                CompactActionChipButton(
                                    icon = Icons.Rounded.PersonAdd,
                                    label = "Tambah ASN",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    onClick = { showAddForm = true },
                                    modifier = Modifier.testTag("add_pegawai_button")
                                )
                            }
                        }
                    }
                }
        }

        if (filtered.isEmpty()) {
            item {
                val hasFilter = searchQuery.isNotBlank() || statusFilter != "Semua" || activeAdvFilterCount > 0
                EmptyStateCard(
                    icon = Icons.Rounded.Groups,
                    title = if (hasFilter) "Data ASN Tidak Ditemukan" else "Belum Ada Data Pegawai ASN",
                    subtitle = if (hasFilter) {
                        "Tidak ada ASN yang cocok dengan pencarian/filter aktif ($statusFilter)."
                    } else {
                        "Tambahkan data pegawai ASN baru atau impor massal menggunakan file CSV."
                    },
                    actionLabel = if (hasFilter) "Reset Filter" else if (canEdit) "Tambah ASN" else null,
                    actionTestTag = "pegawai_empty_action_button",
                    onAction = if (hasFilter) {
                        { resetAllFilters() }
                    } else if (canEdit) {
                        { showAddForm = true }
                    } else null
                )
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { idx, it -> it.id.ifBlank { "${it.nip}_$idx" } },
                contentType = { _, _ -> "pegawai_card" }
            ) { _, p ->
                val gajiNominal = remember(p.golongan, p.mkgTahun) {
                    SiasnEngine.formatRupiah(SiasnEngine.hitungGajiPokokMkg(p.golongan, p.mkgTahun))
                }
                val jpMet = p.jpDiklat >= 20
                SiasnSurfaceCard(
                    shape = RoundedCornerShape(22.dp),
                    onClick = { onSelectProfile(p.nip) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(placementSpec = spring(dampingRatio = 0.86f, stiffness = 420f))
                        .testTag("pegawai_card_${p.nip}")
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // Top Identity Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box {
                                InitialsAvatar(
                                    name = p.nama,
                                    size = 46.dp,
                                    photoBase64 = p.photoBase64
                                )
                                val dotCol = when {
                                    p.hukdisAktif -> ext.danger
                                    p.statusAktif.equals("Pensiun", ignoreCase = true) -> ext.warning
                                    else -> ext.success
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(dotCol)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = ext.infoContainer.copy(alpha = if (ext.isDark) 0.72f else 0.85f),
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        Text(
                                            text = p.nip,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.SemiBold,
                                            color = ext.onInfoContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    QuickCopyChipButton(
                                        textToCopy = p.nip,
                                        clipLabel = "NIP",
                                        onCopied = onShowMessage,
                                        modifier = Modifier.testTag("copy_nip_${p.nip}")
                                    )
                                }
                                Text(
                                    text = p.nama,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${p.jabatan} • ${p.unitKerja}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(if (p.statusAktif == "Pensiun") "Pensiun" else "${p.status} ${p.golongan}")
                        }

                        if (!compactView) {
                            // Recessed 3-Column Telemetry & Salary Tray
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.42f else 0.48f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "SKP",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = p.predikatSkp,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = ext.info,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(24.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = "Diklat",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${p.jpDiklat}/20 JP",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (jpMet) ext.success else ext.warning,
                                                maxLines = 1
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(24.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .padding(start = 10.dp)
                                        ) {
                                            Text(
                                                text = "Cuti",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${p.kuotaCutiTahunan} hr",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (p.status.equals("PPPK", ignoreCase = true)) {
                                                "Kontrak ${p.durasiKontrakTahun} Thn • Akhir ${SiasnEngine.formatIndoShort(p.tmtAkhirKontrak)}"
                                            } else {
                                                "Gaji Pokok MKG (${p.mkgTahun} thn)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = gajiNominal,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ext.accentPrimary
                                        )
                                    }
                                }
                            }

                            if (p.hukdisAktif) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ext.dangerContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = ext.onDangerContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Guardrail Hukdis ${p.hukdisTingkat}: ${p.hukdisKeterangan}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ext.onDangerContainer
                                        )
                                    }
                                }
                            }

                            // Balanced Bottom Action Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SiasnTonalPillButton(
                                    text = "Kartu Virtual",
                                    icon = Icons.Rounded.Badge,
                                    containerColor = ext.infoContainer.copy(alpha = if (ext.isDark) 0.72f else 0.85f),
                                    contentColor = ext.onInfoContainer,
                                    borderColor = ext.info.copy(alpha = 0.30f),
                                    onClick = { virtualCardPegawai = p }
                                )
                                if (canEdit) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SiasnActionIconButton(
                                            icon = Icons.Rounded.Edit,
                                            contentDescription = "Edit ASN",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            onClick = { editingPegawai = p }
                                        )
                                        SiasnActionIconButton(
                                            icon = Icons.Rounded.Delete,
                                            contentDescription = "Hapus ASN",
                                            tint = ext.onDangerContainer,
                                            containerColor = ext.dangerContainer.copy(alpha = if (ext.isDark) 0.65f else 0.82f),
                                            onClick = { deletingPegawai = p }
                                        )
                                    }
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
        testTagName = "pegawai_scroll_top_button",
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(bottom = 14.dp)
    )
    }

    if (showAddForm || showAddExternal || editingPegawai != null) {
        PegawaiFormDialog(
            initial = editingPegawai,
            unitSuggestions = data.masterUnitKerja,
            jabatanSuggestions = data.masterJabatan,
            onDismiss = {
                showAddForm = false
                editingPegawai = null
                onDismissAddExternal()
            },
            onSave = { updated ->
                val isCreating = editingPegawai == null
                onSavePegawai(updated, isCreating)
                if (isCreating) {
                    resetAllFilters()
                }
                showAddForm = false
                editingPegawai = null
                onDismissAddExternal()
            }
        )
    }

    if (showImportCsv) {
        ImportCsvDialog(
            onDismiss = { showImportCsv = false },
            onImport = { raw ->
                onImportCsv(raw)
                showImportCsv = false
            }
        )
    }

    if (virtualCardPegawai != null) {
        VirtualAsnCardDialog(
            pegawai = virtualCardPegawai!!,
            config = data.config,
            onDismiss = { virtualCardPegawai = null },
            onExportPdf = {
                runCatching {
                    val pdf = PdfGenerator.renderVirtualCardPdf(context, virtualCardPegawai!!, data.config)
                    PdfGenerator.sharePdf(context, pdf).getOrThrow()
                }.onSuccess {
                    onShowMessage("Kartu Identitas ASN Virtual PDF siap dibagikan.")
                }.onFailure { err ->
                    onShowMessage("Gagal membuat/membagikan Kartu PDF: ${err.localizedMessage}")
                }
            }
        )
    }

    if (deletingPegawai != null) {
        val target = deletingPegawai!!
        AlertDialog(
            onDismissRequest = { deletingPegawai = null },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.danger) },
            title = { Text("Hapus Data ASN") },
            text = {
                Text("Anda yakin ingin menghapus data ${target.nama} (NIP. ${target.nip}) dari Master ASN?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePegawai(target)
                        deletingPegawai = null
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
                TextButton(onClick = { deletingPegawai = null }) { Text("Batal") }
            }
        )
    }

    if (selectedProfile != null) {
        PegawaiDetailDialog(
            pegawai = selectedProfile,
            config = data.config,
            canEdit = canEdit,
            onDismiss = { onSelectProfile(null) },
            onOpenVirtualCard = { virtualCardPegawai = selectedProfile },
            onAddPendidikan = { jenjang, prodi, tahun -> onAddPendidikan(selectedProfile, jenjang, prodi, tahun) },
            onAddArsip = { jenis, fn, sz, mime, uri -> onAddArsip(selectedProfile, jenis, fn, sz, mime, uri) },
            onSubmitPdm = { cat, dNama, dJp, dThn, kHub, kNama, kTgl ->
                onSubmitPdm(selectedProfile, cat, dNama, dJp, dThn, kHub, kNama, kTgl)
            },
            onAddSkp = { record -> onAddSkp(selectedProfile, record) },
            onUpdatePhoto = { b64 -> onUpdatePhoto(selectedProfile, b64) },
            isUploadingArsip = isUploadingArsip,
            arsipDriveFeedback = arsipDriveFeedback,
            onDismissArsipFeedback = onDismissArsipFeedback,
            onUploadArsipWithBytes = onUploadArsipWithBytes?.let { cb ->
                { jenis, fn, sz, mime, uri, bytes -> cb(selectedProfile, jenis, fn, sz, mime, uri, bytes) }
            },
            onRetryUploadArsip = { arsip, bytes -> onRetryUploadArsip(selectedProfile, arsip, bytes) },
            onDeleteArsip = { arsip -> onDeleteArsip(selectedProfile, arsip) },
            onForceDeleteArsipLocal = { arsip -> onForceDeleteArsipLocal(selectedProfile, arsip) },
            onShowMessage = onShowMessage
        )
    }
}
