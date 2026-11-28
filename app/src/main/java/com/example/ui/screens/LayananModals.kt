package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.AutoLockGuard
import com.example.data.FormasiBezeting
import com.example.data.GasApiClient
import com.example.data.GasDriveUploadResult
import com.example.data.HariLibur
import com.example.data.PegawaiAsn
import com.example.data.PortalRole
import com.example.data.SlotBerkas
import com.example.data.UsulanLayanan
import com.example.data.WorkspaceConfig
import com.example.domain.SiasnEngine
import com.example.ui.components.FormSectionCard
import com.example.ui.components.KeyValueLine
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnDateField
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnInputShape
import com.example.ui.components.VerificationQrSeal
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Navy900
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.Sky500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private suspend fun readBoundedSlotBytes(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val max = GasApiClient.MAX_DRIVE_UPLOAD_BYTES
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > max) return@use null
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    }.getOrNull()
}

private fun openDriveUrlSafely(context: Context, url: String, onFeedback: (String) -> Unit) {
    if (!GasApiClient.isSafeGoogleDriveUrl(url)) {
        onFeedback("Tautan Google Drive tidak valid.")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        AutoLockGuard.beginExternalActivity()
        context.startActivity(intent)
    }.onFailure {
        onFeedback("Tidak dapat membuka tautan Google Drive di perangkat ini.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjukanUsulanDialog(
    pegawaiList: List<PegawaiAsn>,
    bezeting: List<FormasiBezeting>,
    holidays: List<HariLibur>,
    activeRole: PortalRole,
    activeNip: String,
    gasDriveReady: Boolean = false,
    onUploadSlotToDrive: (suspend (String, String, String, String, String, String, ByteArray) -> GasDriveUploadResult)? = null,
    onDismiss: () -> Unit,
    onSubmit: (PegawaiAsn, String, String, List<SlotBerkas>, String, String, Int, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initialPeg = remember(pegawaiList, activeRole, activeNip) {
        if (activeRole == PortalRole.ASN && activeNip.isNotBlank()) {
            pegawaiList.firstOrNull { it.nip == activeNip } ?: pegawaiList.firstOrNull()
        } else {
            pegawaiList.firstOrNull()
        }
    }
    var selectedPeg by remember { mutableStateOf(initialPeg) }
    var selectedJenis by remember { mutableStateOf(SiasnEngine.ALL_JENIS_LAYANAN.first()) }
    var catatan by remember { mutableStateOf("") }
    var cutiMulai by remember { mutableStateOf(SiasnEngine.todayYmd()) }
    var cutiSelesai by remember { mutableStateOf(SiasnEngine.todayYmd()) }
    var mutasiUnit by remember { mutableStateOf(bezeting.firstOrNull()?.unitKerja ?: "") }
    var mutasiJabatan by remember { mutableStateOf(bezeting.firstOrNull()?.jabatan ?: "") }

    var pegExpanded by remember { mutableStateOf(false) }
    var jenisExpanded by remember { mutableStateOf(false) }

    val reqLabels = remember(selectedJenis) {
        SiasnEngine.SYARAT_BERKAS_MAP[selectedJenis] ?: listOf("Dokumen Pendukung")
    }
    var slotsState by remember(selectedJenis) {
        mutableStateOf(reqLabels.map { SlotBerkas(label = it) })
    }
    var activeSlotIdx by remember { mutableIntStateOf(-1) }
    var uploadingSlotIdx by remember { mutableIntStateOf(-1) }
    var slotDriveFeedback by remember { mutableStateOf<String?>(null) }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val targetIdx = activeSlotIdx
        if (uri != null && targetIdx in slotsState.indices) {
            var fn = "Lampiran_SIASN.pdf"
            var sz = "Tersimpan"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0) fn = c.getString(ni) ?: fn
                    if (si >= 0) sz = "${(c.getLong(si) / 1024).coerceAtLeast(1)} KB"
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/pdf"
            slotsState = slotsState.mapIndexed { idx, s ->
                if (idx == targetIdx) s.copy(
                    uploaded = true,
                    fileName = fn,
                    fileSize = sz,
                    uriString = uri.toString(),
                    driveFileId = "",
                    driveUrl = ""
                ) else s
            }
            val peg = selectedPeg
            if (gasDriveReady && onUploadSlotToDrive != null && peg != null) {
                val slotLabel = slotsState[targetIdx].label
                scope.launch {
                    uploadingSlotIdx = targetIdx
                    slotDriveFeedback = null
                    val bytes = readBoundedSlotBytes(context, uri)
                    if (bytes == null) {
                        slotDriveFeedback = "Berkas \"$fn\" melebihi 10 MB atau gagal dibaca (tersimpan lokal saja)."
                    } else {
                        val res = onUploadSlotToDrive(peg.nip, peg.nama, selectedJenis, slotLabel, fn, mime, bytes)
                        if (res.ok) {
                            slotsState = slotsState.mapIndexed { idx, s ->
                                if (idx == targetIdx) s.copy(driveFileId = res.fileId, driveUrl = res.fileUrl)
                                else s
                            }
                            slotDriveFeedback = "Berkas \"$fn\" otomatis tersimpan di Google Drive!"
                        } else {
                            slotDriveFeedback = "Unggah Drive gagal (${res.message}). Berkas tetap tercatat lokal."
                        }
                    }
                    uploadingSlotIdx = -1
                }
            }
        }
    }

    val isCuti = selectedJenis.contains("Cuti", ignoreCase = true)
    val isMutasi = selectedJenis.contains("Mutasi", ignoreCase = true)
    val isPensiunAps = selectedJenis.contains("APS", ignoreCase = true)
    val (hariKerjaCuti, hariLiburCuti) = remember(cutiMulai, cutiSelesai, holidays, isCuti) {
        if (isCuti) SiasnEngine.hitungHariKerjaEfektif(cutiMulai, cutiSelesai, holidays) else 0 to 0
    }

    val apsEligible = remember(selectedPeg, isPensiunAps) {
        if (!isPensiunAps || selectedPeg == null) true
        else {
            val usia = SiasnEngine.hitungUsiaDariNip(selectedPeg!!.nip) ?: 0
            val mk = SiasnEngine.hitungMasaKerjaDariNip(selectedPeg!!.nip)?.masaKerjaTahun ?: selectedPeg!!.mkgTahun
            usia >= 45 && mk >= 20
        }
    }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Ajukan Usulan Layanan Baru",
        subtitle = selectedJenis,
        icon = Icons.Rounded.PostAdd,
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
                ) {
                    Text("Batal")
                }
                Button(
                    enabled = selectedPeg != null,
                    shape = SiasnButtonShape,
                    onClick = {
                        val p = selectedPeg ?: return@Button
                        val finalCat = if (isCuti) {
                            "${catatan.ifBlank { selectedJenis }} ($hariKerjaCuti hari kerja: $cutiMulai s.d. $cutiSelesai)"
                        } else catatan
                        onSubmit(p, selectedJenis, finalCat, slotsState, cutiMulai, cutiSelesai, hariKerjaCuti, mutasiUnit, mutasiJabatan)
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kirim Usulan", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        // Section 1: Pegawai & Jenis Layanan
        FormSectionCard(
            title = "Pegawai & Jenis Layanan",
            icon = Icons.Rounded.Person,
            accentColor = ext.accentPrimary
        ) {
            ExposedDropdownMenuBox(expanded = pegExpanded, onExpandedChange = { pegExpanded = it }) {
                OutlinedTextField(
                    value = selectedPeg?.let { "${it.nama} (${it.golongan})" } ?: "-",
                    onValueChange = {},
                    readOnly = true,
                    shape = SiasnInputShape,
                    label = { Text("Pegawai ASN *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pegExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = pegExpanded, onDismissRequest = { pegExpanded = false }) {
                    pegawaiList.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.nama} — ${p.nip}") },
                            onClick = { selectedPeg = p; pegExpanded = false }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = jenisExpanded, onExpandedChange = { jenisExpanded = it }) {
                OutlinedTextField(
                    value = selectedJenis,
                    onValueChange = {},
                    readOnly = true,
                    shape = SiasnInputShape,
                    label = { Text("Jenis Layanan *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = jenisExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = jenisExpanded, onDismissRequest = { jenisExpanded = false }) {
                    SiasnEngine.ALL_JENIS_LAYANAN.forEach { j ->
                        DropdownMenuItem(
                            text = { Text(j) },
                            onClick = { selectedJenis = j; jenisExpanded = false }
                        )
                    }
                }
            }

            if (selectedPeg?.hukdisAktif == true) {
                Surface(shape = RoundedCornerShape(12.dp), color = ext.dangerContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.onDangerContainer, modifier = Modifier.size(18.dp))
                        Text(
                            "Peringatan Guardrail: Pegawai memiliki Hukdis aktif (${selectedPeg?.hukdisKeterangan}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.onDangerContainer
                        )
                    }
                }
            }

            if (isPensiunAps && !apsEligible) {
                Surface(shape = RoundedCornerShape(12.dp), color = ext.warningContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Syarat Pensiun APS (PP 11/2017): Minimal Usia 45 tahun dan Masa Kerja 20 tahun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onWarningContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Section 2a: Detail Cuti
        if (isCuti) {
            FormSectionCard(
                title = "Jadwal & Kalkulator Cuti",
                icon = Icons.Rounded.CalendarMonth,
                accentColor = ext.info
            ) {
                SiasnDateField(value = cutiMulai, onValueChange = { cutiMulai = it }, label = "Tanggal Mulai Cuti", modifier = Modifier.fillMaxWidth())
                SiasnDateField(value = cutiSelesai, onValueChange = { cutiSelesai = it }, label = "Tanggal Selesai Cuti", modifier = Modifier.fillMaxWidth())
                Surface(shape = RoundedCornerShape(12.dp), color = ext.infoContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Kalkulator Hari Kerja Efektif: $hariKerjaCuti hari kerja ($hariLiburCuti hari akhir pekan/libur nasional dilewati). Sisa kuota: ${selectedPeg?.kuotaCutiTahunan ?: 12} hr.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onInfoContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Section 2b: Detail Mutasi
        if (isMutasi) {
            FormSectionCard(
                title = "Tujuan Mutasi / Rotasi",
                icon = Icons.Rounded.SwapHoriz,
                accentColor = ext.purple
            ) {
                OutlinedTextField(
                    value = mutasiUnit,
                    onValueChange = { mutasiUnit = it },
                    label = { Text("Unit Kerja Tujuan") },
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = mutasiJabatan,
                    onValueChange = { mutasiJabatan = it },
                    label = { Text("Jabatan Tujuan") },
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        // Section 3: Catatan Usulan
        FormSectionCard(
            title = "Keterangan Usulan",
            icon = Icons.Rounded.EditNote,
            accentColor = ext.warning
        ) {
            OutlinedTextField(
                value = catatan,
                onValueChange = { catatan = it },
                label = { Text("Keterangan / Catatan Usulan") },
                minLines = 2,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 4: Persyaratan Berkas
        FormSectionCard(
            title = if (gasDriveReady) "Persyaratan Berkas (${slotsState.size} slot • Auto-Drive Aktif)"
            else "Persyaratan Berkas (${slotsState.size} slot)",
            icon = Icons.Rounded.FolderOpen,
            accentColor = ext.success
        ) {
            if (!slotDriveFeedback.isNullOrBlank()) {
                val isErr = slotDriveFeedback!!.contains("gagal", ignoreCase = true) ||
                    slotDriveFeedback!!.contains("melebihi", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErr) ext.warningContainer else ext.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = slotDriveFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErr) ext.onWarningContainer else ext.onSuccessContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            slotsState.forEachIndexed { idx, slot ->
                val hasDriveLink = GasApiClient.isSafeGoogleDriveUrl(slot.driveUrl)
                val isUploadingThis = uploadingSlotIdx == idx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (slot.uploaded) ext.success.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    isUploadingThis -> ext.infoContainer
                                    hasDriveLink -> ext.successContainer
                                    slot.uploaded -> ext.infoContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = when {
                                        isUploadingThis -> "Mengunggah..."
                                        hasDriveLink -> "Google Drive"
                                        slot.uploaded -> "Lokal"
                                        else -> "Wajib"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isUploadingThis -> ext.onInfoContainer
                                        hasDriveLink -> ext.onSuccessContainer
                                        slot.uploaded -> ext.onInfoContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isUploadingThis) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Mengunggah berkas ke Google Drive...", style = MaterialTheme.typography.bodySmall, color = ext.info)
                            }
                        } else if (slot.uploaded) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (hasDriveLink) Icons.Rounded.CloudDone else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "${slot.fileName} (${slot.fileSize})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.success,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasDriveLink) {
                                    OutlinedButton(
                                        onClick = { openDriveUrlSafely(context, slot.driveUrl) { slotDriveFeedback = it } },
                                        shape = SiasnButtonShape
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Drive")
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = uploadingSlotIdx == -1,
                                onClick = {
                                    activeSlotIdx = idx
                                    AutoLockGuard.beginExternalActivity()
                                    docPicker.launch(arrayOf("application/pdf", "image/*"))
                                },
                                shape = SiasnButtonShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pilih File")
                            }
                            val arsipMatch = selectedPeg?.arsipList?.firstOrNull()
                            if (arsipMatch != null) {
                                OutlinedButton(
                                    enabled = uploadingSlotIdx == -1,
                                    onClick = {
                                        slotsState = slotsState.mapIndexed { i, s ->
                                            if (i == idx) s.copy(
                                                uploaded = true,
                                                fileName = "[e-File] ${arsipMatch.fileName}",
                                                fileSize = arsipMatch.size,
                                                uriString = arsipMatch.uriString,
                                                driveFileId = arsipMatch.driveFileId,
                                                driveUrl = arsipMatch.driveUrl
                                            ) else s
                                        }
                                    },
                                    shape = SiasnButtonShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Tarik e-File")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RevisiBtlDialog(
    usulan: UsulanLayanan,
    gasDriveReady: Boolean = false,
    onUploadSlotToDrive: (suspend (String, String, String, String, String, String, ByteArray) -> GasDriveUploadResult)? = null,
    onDismiss: () -> Unit,
    onSubmit: (List<SlotBerkas>, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var slotsState by remember(usulan.kodeUsulan) { mutableStateOf(usulan.slots) }
    var activeSlotIdx by remember { mutableIntStateOf(-1) }
    var uploadingSlotIdx by remember { mutableIntStateOf(-1) }
    var slotDriveFeedback by remember { mutableStateOf<String?>(null) }
    var catatanRevisi by remember { mutableStateOf("Berkas kekurangan telah dilengkapi dan diunggah ulang.") }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val targetIdx = activeSlotIdx
        if (uri != null && targetIdx in slotsState.indices) {
            var fn = "Revisi_BTL.pdf"
            var sz = "Diperbarui"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0) fn = c.getString(ni) ?: fn
                    if (si >= 0) sz = "${(c.getLong(si) / 1024).coerceAtLeast(1)} KB"
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/pdf"
            slotsState = slotsState.mapIndexed { idx, s ->
                if (idx == targetIdx) s.copy(
                    uploaded = true,
                    fileName = fn,
                    fileSize = sz,
                    uriString = uri.toString(),
                    driveFileId = "",
                    driveUrl = ""
                ) else s
            }
            if (gasDriveReady && onUploadSlotToDrive != null) {
                val slotLabel = slotsState[targetIdx].label
                scope.launch {
                    uploadingSlotIdx = targetIdx
                    slotDriveFeedback = null
                    val bytes = readBoundedSlotBytes(context, uri)
                    if (bytes == null) {
                        slotDriveFeedback = "Berkas \"$fn\" melebihi 10 MB atau gagal dibaca (tersimpan lokal saja)."
                    } else {
                        val res = onUploadSlotToDrive(usulan.nip, usulan.nama, "BTL_${usulan.jenis}", slotLabel, fn, mime, bytes)
                        if (res.ok) {
                            slotsState = slotsState.mapIndexed { idx, s ->
                                if (idx == targetIdx) s.copy(driveFileId = res.fileId, driveUrl = res.fileUrl)
                                else s
                            }
                            slotDriveFeedback = "Revisi \"$fn\" otomatis tersimpan di Google Drive!"
                        } else {
                            slotDriveFeedback = "Unggah Drive gagal (${res.message}). Berkas tetap tercatat lokal."
                        }
                    }
                    uploadingSlotIdx = -1
                }
            }
        }
    }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Revisi Berkas BTL",
        subtitle = "${usulan.kodeUsulan} • ${usulan.nama}",
        icon = Icons.Rounded.EditNote,
        iconContainerColor = ext.orangeContainer,
        iconTint = ext.onOrangeContainer,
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
                        .weight(0.9f)
                        .height(48.dp)
                ) { Text("Batal") }
                Button(
                    enabled = uploadingSlotIdx == -1,
                    onClick = { onSubmit(slotsState, catatanRevisi) },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.orange,
                        contentColor = if (ext.isDark) Color(0xFF071120) else Color.White
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Kirim Ulang Verifikasi", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = ext.orangeContainer, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Catatan Verifikator: ${usulan.catatan}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.onOrangeContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
        FormSectionCard(
            title = if (gasDriveReady) "Perbaikan Berkas Lampiran (Auto-Drive Aktif)" else "Perbaikan Berkas Lampiran",
            icon = Icons.Rounded.FolderOpen,
            accentColor = ext.orange
        ) {
            if (!slotDriveFeedback.isNullOrBlank()) {
                val isErr = slotDriveFeedback!!.contains("gagal", ignoreCase = true) ||
                    slotDriveFeedback!!.contains("melebihi", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErr) ext.warningContainer else ext.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = slotDriveFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErr) ext.onWarningContainer else ext.onSuccessContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            slotsState.forEachIndexed { idx, slot ->
                val hasDriveLink = GasApiClient.isSafeGoogleDriveUrl(slot.driveUrl)
                val isUploadingThis = uploadingSlotIdx == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.label, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    when {
                                        isUploadingThis -> "Mengunggah ke Google Drive..."
                                        slot.uploaded && hasDriveLink -> "${slot.fileName} • Tersimpan di Drive"
                                        slot.uploaded -> slot.fileName
                                        else -> "Belum diunggah"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        isUploadingThis -> ext.info
                                        slot.uploaded -> ext.success
                                        else -> ext.danger
                                    }
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (isUploadingThis) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(
                                    enabled = uploadingSlotIdx == -1,
                                    onClick = {
                                        activeSlotIdx = idx
                                        AutoLockGuard.beginExternalActivity()
                                        docPicker.launch(arrayOf("application/pdf", "image/*"))
                                    },
                                    shape = SiasnButtonShape
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Unggah")
                                }
                            }
                        }
                        if (hasDriveLink) {
                            OutlinedButton(
                                onClick = { openDriveUrlSafely(context, slot.driveUrl) { slotDriveFeedback = it } },
                                shape = SiasnButtonShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buka Berkas di Google Drive")
                            }
                        }
                    }
                }
            }
            OutlinedTextField(
                value = catatanRevisi,
                onValueChange = { catatanRevisi = it },
                label = { Text("Keterangan Perbaikan *") },
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifikasiDialog(
    usulan: UsulanLayanan,
    activeRole: PortalRole,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Int) -> Unit
) {
    val context = LocalContext.current
    val allowedStatuses = remember(activeRole) {
        when (activeRole) {
            PortalRole.Verifikator -> listOf("Diverifikasi Verifikator", "BTL (Berkas Tidak Lengkap)", "Proses BKN", "Ditolak")
            else -> SiasnEngine.ALL_STATUS_LAYANAN
        }
    }
    var selectedStatus by remember { mutableStateOf(allowedStatuses.first()) }
    var catatan by remember { mutableStateOf(usulan.catatan) }
    var durasiKontrak by remember { mutableStateOf("5") }
    var expanded by remember { mutableStateOf(false) }
    var driveError by remember { mutableStateOf<String?>(null) }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Verifikasi Berjenjang",
        subtitle = "${usulan.kodeUsulan} • ${usulan.nama}",
        icon = Icons.Rounded.VerifiedUser,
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
                ) { Text("Batal") }
                Button(
                    onClick = { onSubmit(selectedStatus, catatan, durasiKontrak.toIntOrNull() ?: 5) },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Simpan Keputusan", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        if (usulan.slots.isNotEmpty()) {
            FormSectionCard(
                title = "Pemeriksaan Berkas Lampiran (${usulan.slots.count { it.uploaded }}/${usulan.slots.size})",
                icon = Icons.Rounded.FolderOpen,
                accentColor = ext.success
            ) {
                if (!driveError.isNullOrBlank()) {
                    Text(driveError!!, style = MaterialTheme.typography.bodySmall, color = ext.danger)
                }
                usulan.slots.forEach { slot ->
                    val hasDrive = GasApiClient.isSafeGoogleDriveUrl(slot.driveUrl)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when {
                                        hasDrive -> "${slot.fileName} • Google Drive"
                                        slot.uploaded -> "${slot.fileName} • Lokal"
                                        else -> "Belum diunggah"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (slot.uploaded) ext.success else ext.danger
                                )
                            }
                            if (hasDrive) {
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { openDriveUrlSafely(context, slot.driveUrl) { driveError = it } },
                                    shape = SiasnButtonShape
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Buka")
                                }
                            }
                        }
                    }
                }
            }
        }

        FormSectionCard(
            title = usulan.jenis,
            icon = Icons.Rounded.VerifiedUser,
            accentColor = ext.info
        ) {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = selectedStatus,
                    onValueChange = {},
                    readOnly = true,
                    shape = SiasnInputShape,
                    label = { Text("Keputusan Status") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    allowedStatuses.forEach { st ->
                        DropdownMenuItem(text = { Text(st) }, onClick = { selectedStatus = st; expanded = false })
                    }
                }
            }
            if (usulan.jenis == "Perpanjangan Kontrak PPPK" && selectedStatus == "Pertek Terbit") {
                OutlinedTextField(
                    value = durasiKontrak,
                    onValueChange = { durasiKontrak = it.filter { c -> c.isDigit() } },
                    label = { Text("Durasi Perpanjangan Kontrak (Tahun)") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = catatan,
                onValueChange = { catatan = it },
                label = { Text("Catatan Verifikator") },
                minLines = 2,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun TtePassphraseDialog(
    usulan: UsulanLayanan,
    suggestedNomorSk: String,
    suggestedTmt: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var nomorSk by remember { mutableStateOf(usulan.nomorSk.ifBlank { suggestedNomorSk }) }
    var tmt by remember { mutableStateOf(usulan.tmtBerlaku.ifBlank { suggestedTmt }) }
    var catatanSk by remember { mutableStateOf(usulan.catatanSk.ifBlank { "Disetujui sesuai peraturan kepegawaian ASN yang berlaku." }) }
    var passphrase by remember { mutableStateOf("") }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Tanda Tangan Elektronik (TTE)",
        subtitle = "${usulan.nama} • ${usulan.jenis}",
        icon = Icons.Rounded.Draw,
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
                        .weight(0.9f)
                        .height(48.dp)
                ) { Text("Batal") }
                Button(
                    onClick = { onConfirm(nomorSk, tmt, catatanSk, passphrase) },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.purple,
                        contentColor = if (ext.isDark) Color(0xFF071120) else Color.White
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sahkan & Terbitkan SK", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        FormSectionCard(
            title = "Pengesahan SK / Pertek",
            icon = Icons.Rounded.Draw,
            accentColor = ext.purple
        ) {
            OutlinedTextField(
                value = nomorSk,
                onValueChange = { nomorSk = it },
                label = { Text("Nomor SK / Pertek *") },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            SiasnDateField(
                value = tmt,
                onValueChange = { tmt = it },
                label = "TMT Berlaku *",
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = catatanSk,
                onValueChange = { catatanSk = it },
                label = { Text("Pertimbangan / Catatan SK") },
                minLines = 2,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                label = { Text("Passphrase TTE Pejabat *") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun A4SkPreviewDialog(
    usulan: UsulanLayanan,
    pegawai: PegawaiAsn?,
    config: WorkspaceConfig,
    onDismiss: () -> Unit,
    onSharePdf: () -> Unit
) {
    val nomorSk = usulan.nomorSk.ifBlank { "DRAFT/${usulan.kodeUsulan}/SIASN/2026" }
    val tmt = usulan.tmtBerlaku.ifBlank { SiasnEngine.todayYmd() }
    val tglCetak = usulan.tanggalCetak.ifBlank { SiasnEngine.todayYmd() }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Pratinjau Dokumen A4 SK",
        subtitle = nomorSk,
        icon = Icons.Rounded.PictureAsPdf,
        iconContainerColor = ext.successContainer,
        iconTint = ext.onSuccessContainer,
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
                        .weight(0.8f)
                        .height(48.dp)
                ) {
                    Text("Tutup")
                }
                Button(
                    onClick = onSharePdf,
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.success,
                        contentColor = if (ext.isDark) Color(0xFF071120) else Color.White
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export / Bagikan PDF A4", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color.LightGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "PEMERINTAH REPUBLIK INDONESIA\n${config.namaInstansi}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif),
                    color = Navy900
                )
                Text(config.alamatInstansi, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                HorizontalDivider(color = Navy900)
                Text(
                    text = if (usulan.jenis.contains("KGB")) "SURAT PEMBERITAHUAN KENAIKAN GAJI BERKALA"
                    else if (usulan.jenis.contains("Cuti")) "SURAT IZIN CUTI ASN"
                    else "KEPUTUSAN / PERTIMBANGAN TEKNIS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Serif),
                    color = Color.Black
                )
                Text("Nomor: $nomorSk", style = MaterialTheme.typography.bodySmall, color = Color.Black)
                KeyValueLine("Nama", usulan.nama, labelColor = Slate600, valueColor = Slate900)
                KeyValueLine("NIP", usulan.nip, monospace = true, labelColor = Slate600, valueColor = Slate900)
                KeyValueLine("Golongan", "${pegawai?.status ?: "PNS"} ${pegawai?.golongan ?: "-"}", labelColor = Slate600, valueColor = Slate900)
                KeyValueLine("Jabatan", pegawai?.jabatan ?: "-", labelColor = Slate600, valueColor = Slate900)
                KeyValueLine("Layanan", usulan.jenis, labelColor = Slate600, valueColor = Slate900)
                KeyValueLine("TMT Berlaku", SiasnEngine.formatIndoLong(tmt), labelColor = Slate600, valueColor = Slate900)
                if (usulan.catatanSk.isNotBlank()) {
                    Text(usulan.catatanSk, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                }
                HorizontalDivider(color = Color(0xFFCBD5E1))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        VerificationQrSeal(seed = "$nomorSk|${usulan.nip}", size = 64.dp)
                        Text("QR TTE Sah", style = MaterialTheme.typography.labelSmall, color = Emerald600)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${config.kotaPenetapan}, ${SiasnEngine.formatIndoLong(tglCetak)}", style = MaterialTheme.typography.bodySmall, color = Color.Black)
                        Text(config.jabatanPejabat, style = MaterialTheme.typography.labelMedium, color = Color.Black)
                        Text("[TTE Elektronik]", style = MaterialTheme.typography.labelSmall, color = Sky500)
                        Text(config.namaPejabat, style = MaterialTheme.typography.titleSmall, color = Color.Black)
                        Text("NIP. ${config.nipPejabat}", style = MaterialTheme.typography.labelSmall, color = Color.DarkGray)
                    }
                }
            }
        }
    }
}
