package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.testTag
import com.example.auth.AutoLockGuard
import com.example.data.GasApiClient
import com.example.data.HariLibur
import com.example.data.PegawaiAsn
import com.example.data.PortalRole
import com.example.data.WorkspaceConfig
import com.example.domain.SiasnEngine
import com.example.notifications.RadarReminderManager
import com.example.ui.SiasnDataState
import com.example.ui.components.FormSectionCard
import com.example.ui.components.ModernSegmentedSelector
import com.example.ui.components.ModernUtilityTile
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnDateField
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnInputShape
import com.example.ui.theme.SiasnTheme

@Composable
fun BellAlertsDialog(
    data: SiasnDataState.Ready,
    onDismiss: () -> Unit,
    onGoLayanan: () -> Unit,
    onGoDashboard: () -> Unit
) {
    val waitingCount = data.layanan.count { it.status == "Menunggu Verifikasi" }
    val btlCount = data.layanan.count { it.status == "BTL (Berkas Tidak Lengkap)" }
    val readyAuto = data.radarEvents.count { !it.alreadyQueued && !it.blockedByGuardrail }
    val guardrailCount = data.radarEvents.count { it.blockedByGuardrail }
    val totalActive = waitingCount + btlCount + readyAuto
    val urgentRadar = remember(data.radarEvents) {
        data.radarEvents.filter { !it.alreadyQueued }.take(2)
    }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Pusat Notifikasi",
        subtitle = if (totalActive > 0) "$totalActive item memerlukan tindak lanjut" else "Semua agenda kepegawaian terpantau aman",
        icon = Icons.Rounded.Notifications,
        iconContainerColor = if (totalActive > 0) ext.warningContainer else ext.successContainer,
        iconTint = if (totalActive > 0) ext.onWarningContainer else ext.onSuccessContainer,
        onDismiss = onDismiss,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tutup")
                }
                Button(
                    onClick = { onDismiss(); onGoLayanan() },
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Buka Layanan", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        // 2x2 Interactive Bento Notification Tiles
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NotificationBentoTile(
                    count = waitingCount,
                    title = "Verifikasi",
                    subtitle = "Usulan baru",
                    icon = Icons.Rounded.CheckCircle,
                    accent = ext.warning,
                    containerBg = ext.warningContainer,
                    contentFg = ext.onWarningContainer,
                    onClick = { onDismiss(); onGoLayanan() },
                    modifier = Modifier.weight(1f)
                )
                NotificationBentoTile(
                    count = btlCount,
                    title = "Revisi BTL",
                    subtitle = "Lengkapi berkas",
                    icon = Icons.Rounded.Warning,
                    accent = ext.orange,
                    containerBg = ext.orangeContainer,
                    contentFg = ext.onOrangeContainer,
                    onClick = { onDismiss(); onGoLayanan() },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NotificationBentoTile(
                    count = readyAuto,
                    title = "Siap Usul",
                    subtitle = "Radar otomatis",
                    icon = Icons.Rounded.Notifications,
                    accent = ext.success,
                    containerBg = ext.successContainer,
                    contentFg = ext.onSuccessContainer,
                    onClick = { onDismiss(); onGoDashboard() },
                    modifier = Modifier.weight(1f)
                )
                NotificationBentoTile(
                    count = guardrailCount,
                    title = "Guardrail",
                    subtitle = "Tertahan aturan",
                    icon = Icons.Rounded.Shield,
                    accent = ext.danger,
                    containerBg = ext.dangerContainer,
                    contentFg = ext.onDangerContainer,
                    onClick = { onDismiss(); onGoDashboard() },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (urgentRadar.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.42f else 0.46f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "JADWAL TERDEKAT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ext.accentPrimary
                    )
                    urgentRadar.forEachIndexed { idx, ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDismiss(); onGoDashboard() }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ev.jenis} • ${ev.pegawai.nama}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (ev.blockedByGuardrail) "Tertahan Guardrail" else "Jatuh tempo ${SiasnEngine.formatIndoShort(ev.targetDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (ev.blockedByGuardrail) ext.dangerContainer else ext.infoContainer
                            ) {
                                Text(
                                    text = if (ev.sisaHari <= 0) "Tempo" else "H-${ev.sisaHari}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ev.blockedByGuardrail) ext.onDangerContainer else ext.onInfoContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (idx < urgentRadar.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationBentoTile(
    count: Int,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    containerBg: Color,
    contentFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(0.9.dp, accent.copy(alpha = if (count > 0) 0.34f else 0.16f)),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = containerBg,
                    modifier = Modifier.size(34.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (count > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun QuickSearchDialog(
    data: SiasnDataState.Ready,
    onDismiss: () -> Unit,
    onSelectPegawai: (String) -> Unit,
    onSelectLayanan: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val pegMatches = remember(query, data.pegawai) {
        val q = query.trim()
        if (q.isEmpty()) data.pegawai.take(4)
        else data.pegawai.filter {
            it.nama.contains(q, true) || it.nip.contains(q, true) || it.jabatan.contains(q, true)
        }.take(6)
    }
    val layMatches = remember(query, data.layanan) {
        val q = query.trim()
        if (q.isEmpty()) data.layanan.take(3)
        else data.layanan.filter {
            it.kodeUsulan.contains(q, true) || it.nama.contains(q, true) || it.nomorSk.contains(q, true) || it.jenis.contains(q, true)
        }.take(6)
    }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Pencarian Cepat Global",
        subtitle = "Temukan ASN, NIP, ID Usulan, atau Nomor SK",
        icon = Icons.Rounded.Search,
        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Ketik NIP, Nama, ID Usulan, No. SK...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus Pencarian")
                    }
                }
            },
            singleLine = true,
            shape = SiasnInputShape,
            modifier = Modifier.fillMaxWidth()
        )

        FormSectionCard(
            title = "Pegawai ASN (${pegMatches.size})",
            icon = Icons.Rounded.Search,
            accentColor = ext.info
        ) {
            if (pegMatches.isEmpty()) {
                Text("Tidak ada pegawai yang cocok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                pegMatches.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDismiss(); onSelectPegawai(p.nip) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(p.nama, style = MaterialTheme.typography.titleSmall)
                            Text("${p.nip} • ${p.status} ${p.golongan}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        FormSectionCard(
            title = "Layanan & SK (${layMatches.size})",
            icon = Icons.Rounded.Description,
            accentColor = ext.success
        ) {
            if (layMatches.isEmpty()) {
                Text("Tidak ada usulan yang cocok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                layMatches.forEach { l ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDismiss(); onSelectLayanan() }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${l.kodeUsulan} • ${l.jenis}", style = MaterialTheme.typography.titleSmall)
                            Text("${l.nama} (${l.status})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSwitcherDialog(
    currentRole: PortalRole,
    currentNip: String,
    pegawaiList: List<PegawaiAsn>,
    onDismiss: () -> Unit,
    onSwitch: (PortalRole, String) -> Unit
) {
    var selectedRole by remember { mutableStateOf(currentRole) }
    var selectedPeg by remember {
        mutableStateOf(pegawaiList.firstOrNull { it.nip == currentNip } ?: pegawaiList.firstOrNull())
    }
    var pegExpanded by remember { mutableStateOf(false) }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Simulasi Peran Portal (RBAC)",
        subtitle = "Uji hak akses Admin, Verifikator, Pejabat TTE & ASN",
        icon = Icons.Rounded.SwapHoriz,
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
                    onClick = {
                        val nip = if (selectedRole == PortalRole.ASN) selectedPeg?.nip.orEmpty() else ""
                        onSwitch(selectedRole, nip)
                        onDismiss()
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Terapkan Peran", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        FormSectionCard(
            title = "Pilih Peran Aktif",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = ext.purple
        ) {
            PortalRole.entries.forEach { role ->
                val active = selectedRole == role
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedRole = role }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = role.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Badge: ${role.badge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (active) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Aktif",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (selectedRole == PortalRole.ASN && pegawaiList.isNotEmpty()) {
                ExposedDropdownMenuBox(expanded = pegExpanded, onExpandedChange = { pegExpanded = it }) {
                    OutlinedTextField(
                        value = selectedPeg?.nama ?: "-",
                        onValueChange = {},
                        readOnly = true,
                        shape = SiasnInputShape,
                        label = { Text("Akun ASN Aktif") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pegExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = pegExpanded, onDismissRequest = { pegExpanded = false }) {
                        pegawaiList.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.nama} (${p.nip})") },
                                onClick = { selectedPeg = p; pegExpanded = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TemplateConfigDialog(
    config: WorkspaceConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var instansi by remember { mutableStateOf(config.namaInstansi) }
    var alamat by remember { mutableStateOf(config.alamatInstansi) }
    var pejabat by remember { mutableStateOf(config.namaPejabat) }
    var jabatan by remember { mutableStateOf(config.jabatanPejabat) }
    var nipPej by remember { mutableStateOf(config.nipPejabat) }
    var kota by remember { mutableStateOf(config.kotaPenetapan) }
    var pass by remember { mutableStateOf(config.passphraseTte) }
    var pembuka by remember { mutableStateOf(config.teksPembuka) }
    var penutup by remember { mutableStateOf(config.teksPenutup) }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Template & Pejabat SK",
        subtitle = "Kop surat instansi, penandatangan & passphrase TTE",
        icon = Icons.Rounded.Description,
        iconContainerColor = ext.navyBadgeBg,
        iconTint = ext.navyBadgeFg,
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
                ) { Text("Tutup") }
                Button(
                    onClick = { onSave(instansi, alamat, pejabat, jabatan, nipPej, kota, pass, pembuka, penutup); onDismiss() },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Simpan Template", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        FormSectionCard(
            title = "Identitas Instansi (Kop SK)",
            icon = Icons.Rounded.Description,
            accentColor = ext.accentPrimary
        ) {
            OutlinedTextField(value = instansi, onValueChange = { instansi = it }, label = { Text("Nama Instansi (Kop SK) *") }, shape = SiasnInputShape, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat Instansi") }, shape = SiasnInputShape, modifier = Modifier.fillMaxWidth())
        }
        FormSectionCard(
            title = "Pejabat Penandatangan & TTE",
            icon = Icons.Rounded.Key,
            accentColor = ext.purple
        ) {
            OutlinedTextField(value = pejabat, onValueChange = { pejabat = it }, label = { Text("Nama Pejabat TTE *") }, shape = SiasnInputShape, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = jabatan, onValueChange = { jabatan = it }, label = { Text("Jabatan Pejabat") }, shape = SiasnInputShape, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = nipPej, onValueChange = { nipPej = it }, label = { Text("NIP Pejabat") }, singleLine = true, shape = SiasnInputShape, modifier = Modifier.weight(1.25f))
                OutlinedTextField(value = kota, onValueChange = { kota = it }, label = { Text("Kota") }, singleLine = true, shape = SiasnInputShape, modifier = Modifier.weight(0.95f))
            }
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                label = { Text("Passphrase TTE (min 4 char) *") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
        FormSectionCard(
            title = "Naskah Paragraf SK",
            icon = Icons.Rounded.Description,
            accentColor = ext.info
        ) {
            OutlinedTextField(value = pembuka, onValueChange = { pembuka = it }, label = { Text("Paragraf Pembuka SK") }, minLines = 2, shape = SiasnInputShape, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = penutup, onValueChange = { penutup = it }, label = { Text("Paragraf Penutup SK") }, minLines = 2, shape = SiasnInputShape, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun HolidaysManagerDialog(
    holidays: List<HariLibur>,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
    onDelete: (HariLibur) -> Unit
) {
    var tgl by remember { mutableStateOf("2026-12-26") }
    var nama by remember { mutableStateOf("") }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Kalender Hari Libur Nasional",
        subtitle = "Acuan otomatis kalkulator hari kerja efektif e-Cuti",
        icon = Icons.Rounded.CalendarMonth,
        iconContainerColor = ext.warningContainer,
        iconTint = ext.onWarningContainer,
        onDismiss = onDismiss
    ) {
        FormSectionCard(
            title = "Tambah Hari Libur Baru",
            icon = Icons.Rounded.AddCircleOutline,
            accentColor = ext.warning
        ) {
            SiasnDateField(value = tgl, onValueChange = { tgl = it }, label = "Tanggal Libur", modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Keterangan Hari Libur *") },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (nama.isNotBlank()) {
                        onAdd(tgl, nama)
                        nama = ""
                    }
                },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah Libur Nasional", fontWeight = FontWeight.SemiBold)
            }
        }

        FormSectionCard(
            title = "Daftar Hari Libur (${holidays.size})",
            icon = Icons.Rounded.CalendarMonth,
            accentColor = ext.info
        ) {
            if (holidays.isEmpty()) {
                Text("Belum ada hari libur tersimpan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                holidays.forEach { h ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                                Text(SiasnEngine.formatIndoLong(h.tanggal), style = MaterialTheme.typography.titleSmall)
                                Text(h.nama, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDelete(h) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus Libur", tint = ext.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotifConfigDialog(
    config: WorkspaceConfig,
    isBusy: Boolean = false,
    testFeedback: String? = null,
    defaultTestEmail: String = "",
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (Boolean, Boolean, String, String, String, Boolean, String) -> Unit
) {
    val context = LocalContext.current
    var enableEmail by remember { mutableStateOf(config.enableEmail) }
    var enableTelegram by remember { mutableStateOf(config.enableTelegram) }
    var botToken by remember { mutableStateOf(config.botToken) }
    var chatId by remember { mutableStateOf(config.chatId) }
    var portalUrl by remember { mutableStateOf(config.portalUrl) }
    var testEmailTo by remember { mutableStateOf(defaultTestEmail) }

    val initialReminder = remember { RadarReminderManager.getSettings(context) }
    var localReminderEnabled by remember { mutableStateOf(initialReminder.enabled) }
    var localIntervalHours by remember { mutableStateOf(initialReminder.intervalHours) }
    var localReminderFeedback by remember { mutableStateOf<String?>(null) }
    var pendingLocalAction by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingLocalAction) {
                "enable" -> {
                    RadarReminderManager.updateSchedule(context, true, localIntervalHours)
                    localReminderEnabled = true
                    localReminderFeedback = "Pengingat berkala HP aktif (setiap $localIntervalHours jam)."
                }
                "test" -> {
                    val sent = RadarReminderManager.postCachedReminderNotification(context, isManualTest = true)
                    localReminderFeedback = if (sent) {
                        "Notifikasi tes berhasil dikirim ke bilah status HP!"
                    } else {
                        "Notifikasi diblokir pengaturan sistem HP."
                    }
                }
            }
        } else {
            localReminderEnabled = false
            localReminderFeedback = "Izin notifikasi HP ditolak. Aktifkan izin notifikasi di Pengaturan Android."
        }
        pendingLocalAction = null
    }

    val ext = SiasnTheme.colors
    val gasReady = config.gasEnabled && config.gasWebAppUrl.isNotBlank()

    SiasnFormSheet(
        title = "Notifikasi HP, Email & Telegram",
        subtitle = "Pengingat jatuh tempo Android & pengiriman nyata Email/Bot",
        icon = Icons.Rounded.MarkEmailRead,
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
                ) { Text("Tutup") }
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onSave(enableEmail, enableTelegram, botToken, chatId, portalUrl, false, testEmailTo)
                        onDismiss()
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("Simpan Pengaturan", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        // Section 1: Pengingat Lokal Android (WorkManager)
        FormSectionCard(
            title = "Pengingat Jatuh Tempo di HP (Otomatis)",
            icon = Icons.Rounded.Notifications,
            accentColor = ext.warning
        ) {
            ToggleOptionRow(
                title = "Notifikasi Berkala Android",
                subtitle = "Ingatkan jadwal KP, KGB, Kontrak PPPK & BUP langsung di bilah notifikasi HP",
                checked = localReminderEnabled,
                onCheckedChange = { wantsOn ->
                    if (!wantsOn) {
                        RadarReminderManager.updateSchedule(context, false, localIntervalHours)
                        localReminderEnabled = false
                        localReminderFeedback = "Pengingat berkala HP dimatikan."
                    } else if (RadarReminderManager.hasNotificationPermission(context)) {
                        RadarReminderManager.updateSchedule(context, true, localIntervalHours)
                        localReminderEnabled = true
                        localReminderFeedback = "Pengingat berkala HP aktif (setiap $localIntervalHours jam)."
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pendingLocalAction = "enable"
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        RadarReminderManager.updateSchedule(context, true, localIntervalHours)
                        localReminderEnabled = true
                        localReminderFeedback = "Pengingat berkala HP aktif."
                    }
                }
            )
            ModernSegmentedSelector(
                options = listOf("24", "12"),
                selected = localIntervalHours.toString(),
                labelProvider = { if (it == "12") "Setiap 12 Jam" else "Harian (24 Jam)" },
                onSelect = { selected ->
                    val hrs = selected.toLongOrNull() ?: 24L
                    localIntervalHours = hrs
                    if (localReminderEnabled) {
                        RadarReminderManager.updateSchedule(context, true, hrs)
                        localReminderFeedback = "Jadwal diperbarui: setiap $hrs jam."
                    }
                }
            )
            OutlinedButton(
                onClick = {
                    if (RadarReminderManager.hasNotificationPermission(context)) {
                        val sent = RadarReminderManager.postCachedReminderNotification(context, isManualTest = true)
                        val msg = if (sent) "Notifikasi tes berhasil dikirim ke bilah status HP!"
                        else "Notifikasi sistem sedang nonaktif di pengaturan Android."
                        localReminderFeedback = msg
                        onShowMessage(msg)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pendingLocalAction = "test"
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("local_reminder_test_button")
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tes Notifikasi HP Sekarang")
            }
            if (!localReminderFeedback.isNullOrBlank()) {
                val isErr = localReminderFeedback!!.contains("ditolak", ignoreCase = true) ||
                    localReminderFeedback!!.contains("diblokir", ignoreCase = true) ||
                    localReminderFeedback!!.contains("nonaktif", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErr) ext.warningContainer else ext.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = localReminderFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErr) ext.onWarningContainer else ext.onSuccessContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // Section 2: Kanal Email & Telegram Nyata
        FormSectionCard(
            title = "Kanal Pengiriman Nyata (Email & Telegram)",
            icon = Icons.Rounded.MarkEmailRead,
            accentColor = ext.info
        ) {
            ToggleOptionRow(
                title = "Notifikasi Email Pegawai (via GAS MailApp)",
                subtitle = if (gasReady) "Konektor GAS aktif • Sisa kuota harian: ${config.emailQuota}"
                else "Aktifkan Konektor Apps Script terlebih dahulu untuk kirim email nyata",
                checked = enableEmail,
                onCheckedChange = { enableEmail = it }
            )
            ToggleOptionRow(
                title = "Telegram Bot Grup Admin (Nyata)",
                subtitle = "Kirim langsung melalui Bot API resmi api.telegram.org",
                checked = enableTelegram,
                onCheckedChange = { enableTelegram = it }
            )
        }
        FormSectionCard(
            title = "Kredensial Bot, Email Tes & Portal",
            icon = Icons.Rounded.Link,
            accentColor = ext.accentPrimary
        ) {
            OutlinedTextField(
                value = botToken,
                onValueChange = { botToken = it },
                label = { Text("Bot Token Telegram (@BotFather)") },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = chatId,
                onValueChange = { chatId = it },
                label = { Text("Chat ID Grup / Admin Telegram") },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testEmailTo,
                onValueChange = { testEmailTo = it },
                label = { Text("Email Tujuan Tes Nyata (opsional)") },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = portalUrl,
                onValueChange = { portalUrl = it },
                label = { Text("URL Verifikasi Portal") },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            if (!testFeedback.isNullOrBlank()) {
                val hasError = testFeedback.contains("Gagal", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasError) ext.warningContainer else ext.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = testFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasError) ext.onWarningContainer else ext.onSuccessContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Button(
                enabled = !isBusy,
                onClick = { onSave(enableEmail, enableTelegram, botToken, chatId, portalUrl, true, testEmailTo) },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("notif_send_real_test_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Mengirim Tes Nyata...")
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan & Kirim Tes Nyata", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun GasApiDialog(
    config: WorkspaceConfig,
    serverLogs: List<String>,
    isSyncing: Boolean = false,
    lastSyncInfo: String? = null,
    onDismiss: () -> Unit,
    onSave: (Boolean, String, String) -> Unit,
    onPing: (String, String) -> Unit,
    onPush: (String, String) -> Unit,
    onPull: (String, String) -> Unit,
    onCron: (String, String) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(config.gasEnabled) }
    var url by remember { mutableStateOf(config.gasWebAppUrl) }
    var secret by remember { mutableStateOf(config.gasSecretKey) }
    var autoEnabledOnce by remember { mutableStateOf(config.gasWebAppUrl.isNotBlank()) }
    var showDriveScript by remember { mutableStateOf(false) }
    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Konektor Google Apps Script",
        subtitle = "Auto-Sync Google Sheets & Auto-Upload Arsip DMS ke Google Drive",
        icon = Icons.Rounded.WifiTethering,
        iconContainerColor = if (enabled) ext.successContainer else ext.purpleContainer,
        iconTint = if (enabled) ext.onSuccessContainer else ext.onPurpleContainer,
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
                ) { Text("Tutup") }
                Button(
                    onClick = { onSave(enabled, url, secret); onDismiss() },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) { Text("Simpan Konektor", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        if (isSyncing || !lastSyncInfo.isNullOrBlank()) {
            val isError = lastSyncInfo?.contains("gagal", ignoreCase = true) == true
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isSyncing -> ext.infoContainer
                    isError -> ext.dangerContainer
                    else -> ext.successContainer
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isSyncing) "Menyinkronkan data ke Google Sheets..." else lastSyncInfo.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isSyncing -> ext.onInfoContainer
                        isError -> ext.onDangerContainer
                        else -> ext.onSuccessContainer
                    },
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        FormSectionCard(
            title = "Pengaturan Auto-Sync Spreadsheet",
            icon = Icons.Rounded.WifiTethering,
            accentColor = ext.success
        ) {
            ToggleOptionRow(
                title = "Aktifkan Auto-Sync Otomatis",
                subtitle = "Setiap tambah, ubah, atau hapus data langsung terkirim otomatis ke Google Sheets.",
                checked = enabled,
                onCheckedChange = { enabled = it }
            )
            OutlinedTextField(
                value = url,
                onValueChange = { newVal ->
                    url = newVal
                    if (!autoEnabledOnce && newVal.trim().startsWith("https://")) {
                        enabled = true
                        autoEnabledOnce = true
                    }
                },
                label = { Text("URL Deployment Web App (.../exec)") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it },
                label = { Text("API Secret Key") },
                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        FormSectionCard(
            title = "Aksi Manual & Diagnostik",
            icon = Icons.Rounded.PlayArrow,
            accentColor = ext.info
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onPing(url, secret) }, shape = SiasnButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                    Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ping")
                }
                OutlinedButton(onClick = { onPush(url, secret) }, shape = SiasnButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Push")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onPull(url, secret) }, shape = SiasnButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pull")
                }
                OutlinedButton(onClick = { onCron(url, secret) }, shape = SiasnButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cron GAS")
                }
            }
            if (serverLogs.isNotEmpty()) {
                HorizontalDivider()
                Text("Log Sinkronisasi GAS:", style = MaterialTheme.typography.labelMedium)
                serverLogs.take(5).forEach { ln ->
                    Text("• $ln", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        FormSectionCard(
            title = "Handler Drive (e-File & Usulan) + Email GAS",
            icon = Icons.Rounded.FolderOpen,
            accentColor = ext.orange
        ) {
            Text(
                "Agar berkas e-File DMS & Usulan Layanan otomatis tersimpan/terhapus di Google Drive serta Email notifikasi terkirim nyata via MailApp, tempelkan kode handler ini ke dalam doPost(e) di proyek Apps Script Anda lalu Deploy ulang versi baru.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showDriveScript = !showDriveScript },
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text(if (showDriveScript) "Sembunyikan Kode" else "Lihat Kode GAS")
                }
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("GAS_Drive_DMS", GasApiClient.GAS_DRIVE_UPLOAD_SNIPPET))
                        onShowMessage("Kode Apps Script Google Drive berhasil disalin ke clipboard!")
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin Kode", fontWeight = FontWeight.SemiBold)
                }
            }
            if (showDriveScript) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = GasApiClient.GAS_DRIVE_UPLOAD_SNIPPET,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = com.example.ui.theme.JetBrainsMono),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BackupRestoreDialog(
    data: SiasnDataState.Ready,
    onDismiss: () -> Unit,
    onRestoreJson: (String) -> Unit,
    onResetDemo: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showConfirmReset by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = SiasnEngine.exportJsonBackup(
                    data.pegawai, data.layanan, data.bezeting, data.pltList, data.holidays, data.config
                )
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                onShowMessage("Snapshot Backup JSON berhasil disimpan.")
            }.onFailure {
                onShowMessage("Gagal export JSON: ${it.localizedMessage}")
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("File tidak dapat dibaca")
            }.onSuccess { raw ->
                onRestoreJson(raw)
                onDismiss()
            }.onFailure { err ->
                onShowMessage("Gagal membaca file backup: ${err.localizedMessage}")
            }
        }
    }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Backup, Restore & Reset",
        subtitle = "Kelola cadangan JSON & pemulihan data workspace",
        icon = Icons.Rounded.Backup,
        iconContainerColor = ext.orangeContainer,
        iconTint = ext.onOrangeContainer,
        onDismiss = onDismiss
    ) {
        FormSectionCard(
            title = "Cadangan Snapshot JSON",
            icon = Icons.Rounded.Backup,
            accentColor = ext.accentPrimary
        ) {
            Button(
                onClick = {
                    AutoLockGuard.beginExternalActivity()
                    exportJsonLauncher.launch("SIASN_Backup_${SiasnEngine.todayYmd()}.json")
                },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Unduh Snapshot Backup (.json)", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    AutoLockGuard.beginExternalActivity()
                    restoreJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pulihkan dari Backup (.json)")
            }
        }

        FormSectionCard(
            title = "Zona Reset Workspace",
            icon = Icons.Rounded.Restore,
            accentColor = ext.danger
        ) {
            Text(
                "Mengembalikan seluruh data ASN, usulan, bezeting, dan konfigurasi ke contoh awal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { showConfirmReset = true },
                shape = SiasnButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.dangerContainer,
                    contentColor = ext.onDangerContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset Ulang Data Demo SNIPERS", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.danger) },
            title = { Text("Konfirmasi Reset Demo") },
            text = { Text("Seluruh data di workspace Anda akan dikembalikan ke data demo awal SNIPERS (System Information Personel). Lanjutkan?") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmReset = false
                        onDismiss()
                        onResetDemo()
                    },
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Ya, Reset Data") }
            },
            dismissButton = { TextButton(onClick = { showConfirmReset = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
