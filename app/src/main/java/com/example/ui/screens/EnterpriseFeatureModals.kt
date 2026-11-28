package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.AutoLockGuard
import com.example.data.PortalRole
import com.example.data.PresensiRecord
import com.example.domain.SiasnEngine
import com.example.ui.SiasnDataState
import com.example.ui.components.FormSectionCard
import com.example.ui.components.KeyValueLine
import com.example.ui.components.ModernSegmentedSelector
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnDropdownField
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnInputShape
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import com.example.util.PdfGenerator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 1. Master Unit Kerja & Jabatan Management Sheet.
 */
@Composable
fun MasterStrukturDialog(
    data: SiasnDataState.Ready,
    onDismiss: () -> Unit,
    onSave: (List<String>, List<String>) -> Unit
) {
    val ext = SiasnTheme.colors
    var activeTab by remember { mutableStateOf("Unit Kerja") }
    var units by remember(data.masterUnitKerja) { mutableStateOf(data.masterUnitKerja) }
    var jabatans by remember(data.masterJabatan) { mutableStateOf(data.masterJabatan) }
    var newEntry by remember { mutableStateOf("") }

    val currentList = if (activeTab == "Unit Kerja") units else jabatans

    SiasnFormSheet(
        title = "Master Unit Kerja & Jabatan",
        subtitle = "Daftar standar untuk dropdown ASN, Bezeting ABK & Mutasi",
        icon = Icons.Rounded.AccountTree,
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
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Batal") }
                Button(
                    onClick = {
                        onSave(units, jabatans)
                        onDismiss()
                    },
                    enabled = !data.isSharedWorkspace,
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_master_struktur_button")
                ) {
                    Text("Simpan Master", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        ModernSegmentedSelector(
            options = listOf("Unit Kerja", "Jabatan"),
            selected = activeTab,
            onSelect = { activeTab = it; newEntry = "" }
        )

        if (data.isSharedWorkspace) {
            Surface(shape = RoundedCornerShape(12.dp), color = ext.warningContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Hanya Admin Pemilik Workspace yang dapat mengubah daftar master struktur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.onWarningContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        FormSectionCard(
            title = "Tambah $activeTab Standar",
            icon = Icons.Rounded.Add,
            accentColor = ext.accentPrimary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newEntry,
                    onValueChange = { newEntry = it },
                    label = { Text("Nama $activeTab baru") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val clean = newEntry.trim()
                        if (clean.length >= 2) {
                            if (activeTab == "Unit Kerja") {
                                if (units.none { it.equals(clean, ignoreCase = true) }) {
                                    units = (units + clean).sorted()
                                }
                            } else {
                                if (jabatans.none { it.equals(clean, ignoreCase = true) }) {
                                    jabatans = (jabatans + clean).sorted()
                                }
                            }
                            newEntry = ""
                        }
                    },
                    enabled = !data.isSharedWorkspace && newEntry.trim().length >= 2,
                    shape = SiasnButtonShape,
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("Tambah")
                }
            }
        }

        FormSectionCard(
            title = "Daftar $activeTab (${currentList.size})",
            icon = Icons.Rounded.AccountTree,
            accentColor = ext.info
        ) {
            if (currentList.isEmpty()) {
                Text(
                    "Belum ada entri standar. Tambahkan di atas agar form ASN & Bezeting selalu seragam.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                currentList.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (!data.isSharedWorkspace) {
                                IconButton(
                                    onClick = {
                                        if (activeTab == "Unit Kerja") {
                                            units = units.filterNot { it == item }
                                        } else {
                                            jabatans = jabatans.filterNot { it == item }
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Hapus $item",
                                        tint = ext.danger,
                                        modifier = Modifier.size(18.dp)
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

/**
 * 2. Printable Executive Statistics Report Sheet (PDF + Excel CSV).
 */
@Composable
fun ExecutiveReportDialog(
    data: SiasnDataState.Ready,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = SiasnTheme.colors
    val pnsAktif = remember(data.pegawai) { data.pegawai.count { it.status.equals("PNS", true) && !it.statusAktif.equals("Pensiun", true) } }
    val pppkAktif = remember(data.pegawai) { data.pegawai.count { it.status.equals("PPPK", true) && !it.statusAktif.equals("Pensiun", true) } }
    val pensiunCnt = remember(data.pegawai) { data.pegawai.count { it.statusAktif.equals("Pensiun", true) } }
    val diklatMet = remember(data.pegawai) { data.pegawai.count { !it.statusAktif.equals("Pensiun", true) && it.jpDiklat >= 20 } }
    val aktifTotal = (pnsAktif + pppkAktif).coerceAtLeast(1)
    val lowongAbk = remember(data.bezetingSummary) { data.bezetingSummary.sumOf { it.selisih.coerceAtLeast(0) } }
    val totalTpp = remember(data.presensi) { data.presensi.sumOf { it.tppBersih } }

    val exportExcelCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val csvContent = SiasnEngine.exportExecutiveExcelCsv(
                    pegawai = data.pegawai,
                    bezetingSummary = data.bezetingSummary,
                    presensi = data.presensi,
                    config = data.config
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csvContent.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Laporan Statistik Eksekutif (Excel CSV) berhasil disimpan.")
            }.onFailure { err ->
                onShowMessage("Gagal mengekspor Excel CSV: ${err.localizedMessage}")
            }
        }
    }

    SiasnFormSheet(
        title = "Laporan Statistik Eksekutif",
        subtitle = "Ringkasan pimpinan siap cetak PDF A4 & Excel",
        icon = Icons.Rounded.Assessment,
        iconContainerColor = ext.successContainer,
        iconTint = ext.onSuccessContainer,
        onDismiss = onDismiss,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        AutoLockGuard.beginExternalActivity()
                        exportExcelCsvLauncher.launch("Laporan_Eksekutif_SNIPERS_${SiasnEngine.todayYmd()}.csv")
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_exec_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excel (CSV)")
                }
                Button(
                    onClick = {
                        runCatching {
                            val pdf = PdfGenerator.renderExecutiveReportPdf(
                                context = context,
                                pegawai = data.pegawai,
                                layanan = data.layanan,
                                bezetingSummary = data.bezetingSummary,
                                presensi = data.presensi,
                                config = data.config
                            )
                            PdfGenerator.sharePdf(context, pdf).getOrThrow()
                        }.onSuccess {
                            onShowMessage("Laporan Eksekutif PDF siap dibagikan/dicetak.")
                        }.onFailure { err ->
                            onShowMessage("Gagal membuat PDF Eksekutif: ${err.localizedMessage}")
                        }
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("export_exec_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cetak PDF A4", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        FormSectionCard(
            title = "Ikhtisar Kekuatan Personel",
            icon = Icons.Rounded.Groups,
            accentColor = ext.accentPrimary
        ) {
            KeyValueLine("Instansi", data.config.namaInstansi)
            KeyValueLine("Total Master ASN", "${data.pegawai.size} Pegawai ($pnsAktif PNS, $pppkAktif PPPK, $pensiunCnt Pensiun)")
            KeyValueLine("Kepatuhan Diklat 20 JP", "$diklatMet / ${pnsAktif + pppkAktif} (${(diklatMet * 100) / aktifTotal}%)")
            KeyValueLine("Formasi ABK Lowong", "$lowongAbk kursi dari ${data.bezetingSummary.size} jabatan")
            KeyValueLine("Akumulasi TPP Tercatat", SiasnEngine.formatRupiah(totalTpp))
        }

        val unitBreakdown = remember(data.pegawai) {
            data.pegawai.filter { !it.statusAktif.equals("Pensiun", true) }
                .groupBy { it.unitKerja.ifBlank { "Tanpa Unit" } }
                .entries.sortedByDescending { it.value.size }.take(6)
        }
        FormSectionCard(
            title = "Sebaran per Unit Kerja (Top ${unitBreakdown.size})",
            icon = Icons.Rounded.AccountTree,
            accentColor = ext.info
        ) {
            if (unitBreakdown.isEmpty()) {
                Text("Belum ada data ASN aktif.", style = MaterialTheme.typography.bodySmall)
            } else {
                unitBreakdown.forEach { (unit, list) ->
                    val pnsU = list.count { it.status.equals("PNS", true) }
                    val pppkU = list.count { it.status.equals("PPPK", true) }
                    KeyValueLine(unit, "${list.size} ASN ($pnsU PNS / $pppkU PPPK)")
                }
            }
        }
    }
}

/**
 * 3. Rekap Kehadiran / Disiplin & Kalkulator TPP Sheet.
 */
@Composable
fun PresensiTppDialog(
    data: SiasnDataState.Ready,
    onDismiss: () -> Unit,
    onSavePresensi: (PresensiRecord) -> Unit,
    onDeletePresensi: (PresensiRecord) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = SiasnTheme.colors
    val canEdit = data.effectiveRole in listOf(PortalRole.Admin, PortalRole.Verifikator)
    val activePegawai = remember(data.pegawai) {
        data.pegawai.filter { !it.statusAktif.equals("Pensiun", ignoreCase = true) }
    }

    var bulanCal by remember { mutableStateOf(Calendar.getInstance()) }
    val bulanKey = remember(bulanCal) {
        SimpleDateFormat("yyyy-MM", Locale.US).format(bulanCal.time)
    }
    val bulanLabel = remember(bulanCal) {
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(bulanCal.time)
    }

    val monthRecords = remember(data.presensi, bulanKey) {
        data.presensi.filter { it.bulanKey == bulanKey }
    }
    val totalTppBersih = remember(monthRecords) { monthRecords.sumOf { it.tppBersih } }
    val totalAlpa = remember(monthRecords) { monthRecords.sumOf { it.tanpaKeterangan } }
    val avgHadirPct = remember(monthRecords) {
        if (monthRecords.isEmpty()) 0
        else monthRecords.map { (it.hadir * 100) / it.hariKerja.coerceAtLeast(1) }.average().toInt()
    }

    // Add/Edit form state
    var selectedNip by remember(activePegawai) { mutableStateOf(activePegawai.firstOrNull()?.nip ?: "") }
    val selectedPeg = remember(selectedNip, activePegawai) { activePegawai.firstOrNull { it.nip == selectedNip } }
    var hariKerja by remember { mutableStateOf("22") }
    var hadir by remember { mutableStateOf("22") }
    var terlambatMenit by remember { mutableStateOf("0") }
    var izinSakit by remember { mutableStateOf("0") }
    var cuti by remember { mutableStateOf("0") }
    var alpa by remember { mutableStateOf("0") }
    var tppDasarText by remember(selectedPeg) {
        mutableStateOf(
            SiasnEngine.defaultTppDasarForGolongan(
                golongan = selectedPeg?.golongan ?: "III/a",
                status = selectedPeg?.status ?: "PNS"
            ).toString()
        )
    }
    var catatan by remember { mutableStateOf("") }

    val tppDasarNum = tppDasarText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val (potonganPersen, tppBersihPreview) = remember(
        tppDasarNum, alpa, terlambatMenit, selectedPeg?.hukdisAktif, selectedPeg?.hukdisTingkat
    ) {
        SiasnEngine.hitungEstimasiTpp(
            tppDasar = tppDasarNum,
            tanpaKeterangan = alpa.toIntOrNull() ?: 0,
            terlambatMenit = terlambatMenit.toIntOrNull() ?: 0,
            hukdisAktif = selectedPeg?.hukdisAktif == true,
            hukdisTingkat = selectedPeg?.hukdisTingkat.orEmpty()
        )
    }

    SiasnFormSheet(
        title = "Presensi, Disiplin & TPP",
        subtitle = "Rekap bulanan & kalkulasi tunjangan kinerja ($bulanLabel)",
        icon = Icons.Rounded.Payments,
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
                    modifier = Modifier.weight(0.9f).height(48.dp)
                ) { Text("Tutup") }
                Button(
                    onClick = {
                        runCatching {
                            val pdf = PdfGenerator.renderPresensiTppPdf(context, bulanKey, monthRecords, data.config)
                            PdfGenerator.sharePdf(context, pdf).getOrThrow()
                        }.onSuccess {
                            onShowMessage("Rekap Presensi & TPP $bulanKey PDF siap dibagikan.")
                        }.onFailure { err ->
                            onShowMessage("Gagal mencetak PDF Presensi & TPP: ${err.localizedMessage}")
                        }
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("export_presensi_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cetak Rekap TPP", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        // Month switcher + summary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        bulanCal = (bulanCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(bulanLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(bulanKey, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        bulanCal = (bulanCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan berikutnya")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                KeyValueLine("Tercatat Bulan Ini", "${monthRecords.size} ASN • Rata-rata Hadir $avgHadirPct%")
                KeyValueLine("Total Alpa", "$totalAlpa hari")
                KeyValueLine("Total TPP Bersih", SiasnEngine.formatRupiah(totalTppBersih), valueColor = ext.accentPrimary)
            }
        }

        if (canEdit && activePegawai.isNotEmpty()) {
            FormSectionCard(
                title = "Input / Hitung TPP Bulanan",
                icon = Icons.Rounded.EventAvailable,
                accentColor = ext.accentPrimary
            ) {
                SiasnDropdownField(
                    label = "Pegawai ASN",
                    selectedValue = selectedNip,
                    options = activePegawai.map { it.nip to "${it.nama} (${it.status} ${it.golongan})" },
                    onSelect = { selectedNip = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hariKerja,
                        onValueChange = { hariKerja = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Hari Kerja") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hadir,
                        onValueChange = { hadir = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Hadir") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = alpa,
                        onValueChange = { alpa = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Alpa") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = terlambatMenit,
                        onValueChange = { terlambatMenit = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Telat (Mnt)") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = izinSakit,
                        onValueChange = { izinSakit = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Izin/Sakit") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cuti,
                        onValueChange = { cuti = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Cuti") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = tppDasarText,
                    onValueChange = { tppDasarText = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("TPP Dasar Bulanan (Rp)") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan Disiplin (Opsional)") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (potonganPersen > 0) ext.warningContainer else ext.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Estimasi Potongan: $potonganPersen%${if (selectedPeg?.hukdisAktif == true) " (termasuk Hukdis aktif)" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (potonganPersen > 0) ext.onWarningContainer else ext.onSuccessContainer
                        )
                        Text(
                            text = "TPP Bersih Diterima: ${SiasnEngine.formatRupiah(tppBersihPreview)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (potonganPersen > 0) ext.onWarningContainer else ext.onSuccessContainer
                        )
                    }
                }
                Button(
                    onClick = {
                        val peg = selectedPeg ?: return@Button
                        onSavePresensi(
                            PresensiRecord(
                                id = "${bulanKey}_${peg.nip}",
                                bulanKey = bulanKey,
                                nip = peg.nip,
                                nama = peg.nama,
                                hariKerja = hariKerja.toIntOrNull()?.coerceIn(1, 31) ?: 22,
                                hadir = hadir.toIntOrNull()?.coerceIn(0, 31) ?: 22,
                                terlambatMenit = terlambatMenit.toIntOrNull()?.coerceIn(0, 10000) ?: 0,
                                izinSakit = izinSakit.toIntOrNull()?.coerceIn(0, 31) ?: 0,
                                cuti = cuti.toIntOrNull()?.coerceIn(0, 31) ?: 0,
                                tanpaKeterangan = alpa.toIntOrNull()?.coerceIn(0, 31) ?: 0,
                                tppDasar = tppDasarNum,
                                potonganPersen = potonganPersen,
                                tppBersih = tppBersihPreview,
                                catatan = catatan.trim()
                            )
                        )
                        catatan = ""
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_presensi_button")
                ) {
                    Text("Simpan Rekap & TPP", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        FormSectionCard(
            title = "Daftar Rekap $bulanLabel (${monthRecords.size})",
            icon = Icons.Rounded.Payments,
            accentColor = ext.purple
        ) {
            if (monthRecords.isEmpty()) {
                Text(
                    "Belum ada catatan presensi pada bulan $bulanLabel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                monthRecords.forEach { rec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(rec.nama, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "Hadir ${rec.hadir}/${rec.hariKerja} • Telat ${rec.terlambatMenit}m • Alpa ${rec.tanpaKeterangan} hr • Pot. ${rec.potonganPersen}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "TPP Bersih: ${SiasnEngine.formatRupiah(rec.tppBersih)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ext.accentPrimary
                                )
                            }
                            if (canEdit) {
                                IconButton(onClick = { onDeletePresensi(rec) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus presensi", tint = ext.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. Multi-Account Instansi RBAC Team Management & Shared Workspace Switcher Sheet.
 */
@Composable
fun TeamRbacDialog(
    data: SiasnDataState.Ready,
    currentUserEmail: String,
    onDismiss: () -> Unit,
    onInviteMember: (String, String, PortalRole, String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onSwitchWorkspace: (String?) -> Unit
) {
    val ext = SiasnTheme.colors
    var inviteEmail by remember { mutableStateOf("") }
    var inviteName by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf(PortalRole.Verifikator) }
    var inviteNip by remember { mutableStateOf("") }

    val roleOptions = remember {
        PortalRole.entries.map { it.name to "${it.label} (${it.badge})" }
    }

    SiasnFormSheet(
        title = "Tim Multi-Akun Instansi (RBAC)",
        subtitle = "Kolaborasi akun Google nyata lintas perangkat & peran",
        icon = Icons.Rounded.AdminPanelSettings,
        iconContainerColor = ext.navyBadgeBg,
        iconTint = ext.navyBadgeFg,
        onDismiss = onDismiss,
        bottomBar = {
            Button(
                onClick = onDismiss,
                shape = SiasnButtonShape,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Selesai", fontWeight = FontWeight.SemiBold) }
        }
    ) {
        // Active session card
        FormSectionCard(
            title = "Ruang Kerja Aktif Saat Ini",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = ext.accentPrimary
        ) {
            KeyValueLine("Akun Google Anda", currentUserEmail.ifBlank { "-" })
            KeyValueLine("Instansi Aktif", data.config.namaInstansi)
            KeyValueLine(
                "Status Ruang Kerja",
                if (data.isSharedWorkspace) "Ruang Kerja Bersama (${data.effectiveRole.label})"
                else "Pemilik Instansi (${data.effectiveRole.label})"
            )
            if (data.isSharedWorkspace) {
                OutlinedButton(
                    onClick = { onSwitchWorkspace(null) },
                    shape = SiasnButtonShape,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kembali ke Ruang Kerja Saya Sendiri")
                }
            }
        }

        // Shared workspaces invited to me
        if (data.myInvites.isNotEmpty()) {
            FormSectionCard(
                title = "Ruang Kerja Instansi yang Mengundang Anda (${data.myInvites.size})",
                icon = Icons.Rounded.Groups,
                accentColor = ext.success
            ) {
                data.myInvites.forEach { inv ->
                    val isCurrent = data.activeWorkspaceOwnerUid == inv.workspaceOwnerUid
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) ext.successContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = if (isCurrent) BorderStroke(1.dp, ext.success.copy(alpha = 0.4f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(inv.instansiName.ifBlank { "Instansi Bersama" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Peran: ${PortalRole.fromRaw(inv.role).label} • Diundang oleh ${inv.invitedByEmail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (isCurrent) {
                                Text("Aktif", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ext.onSuccessContainer)
                            } else {
                                Button(
                                    onClick = { onSwitchWorkspace(inv.workspaceOwnerUid) },
                                    shape = SiasnButtonShape
                                ) {
                                    Text("Masuk")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Owner section: Invite colleagues & manage members
        if (!data.isSharedWorkspace) {
            FormSectionCard(
                title = "Undang Anggota Tim Baru",
                icon = Icons.Rounded.GroupAdd,
                accentColor = ext.info
            ) {
                Text(
                    "Masukkan akun Google rekan Verifikator, Pejabat TTE, atau ASN agar dapat langsung mengakses data instansi Anda sesuai hak peran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inviteEmail,
                    onValueChange = { inviteEmail = it },
                    label = { Text("Email Google Anggota *") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth().testTag("rbac_invite_email_input")
                )
                OutlinedTextField(
                    value = inviteName,
                    onValueChange = { inviteName = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                SiasnDropdownField(
                    label = "Hak Akses / Peran RBAC",
                    selectedValue = inviteRole.name,
                    options = roleOptions,
                    onSelect = { inviteRole = PortalRole.fromRaw(it) }
                )
                if (inviteRole == PortalRole.ASN) {
                    OutlinedTextField(
                        value = inviteNip,
                        onValueChange = { inviteNip = it },
                        label = { Text("NIP ASN Terkait (Portal Mandiri)") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = {
                        onInviteMember(inviteEmail, inviteName, inviteRole, inviteNip)
                        inviteEmail = ""
                        inviteName = ""
                        inviteNip = ""
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("rbac_invite_submit_button")
                ) {
                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Berikan Akses Tim", fontWeight = FontWeight.SemiBold)
                }
            }

            FormSectionCard(
                title = "Anggota Tim Aktif (${data.config.members.size})",
                icon = Icons.Rounded.AdminPanelSettings,
                accentColor = ext.purple
            ) {
                if (data.config.members.isEmpty()) {
                    Text(
                        "Belum ada anggota tim lain. Hanya akun Anda yang mengakses ruang kerja ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    data.config.members.forEach { member ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(member.displayName.ifBlank { member.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "${PortalRole.fromRaw(member.role).label}${if (member.linkedNip.isNotBlank()) " • NIP ${member.linkedNip}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ext.purple
                                    )
                                }
                                IconButton(onClick = { onRemoveMember(member.email) }) {
                                    Icon(Icons.Rounded.PersonRemove, contentDescription = "Cabut akses", tint = ext.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
