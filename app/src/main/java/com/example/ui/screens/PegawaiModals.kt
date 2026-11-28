package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.AutoLockGuard
import com.example.data.ArsipItem
import com.example.data.GasApiClient
import com.example.data.PegawaiAsn
import com.example.data.SkpRecord
import com.example.data.WorkspaceConfig
import com.example.domain.SiasnEngine
import com.example.ui.ArsipDriveFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.FormSectionCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.KeyValueLine
import com.example.ui.components.ModernSegmentedSelector
import com.example.ui.components.SiasnAutocompleteField
import com.example.ui.components.SiasnBrandCrest
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnDateField
import com.example.ui.components.SiasnDropdownField
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnInputShape
import com.example.ui.components.SiasnSilkEasing
import com.example.ui.components.VerificationQrSeal
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SiasnTheme
import com.example.util.PhotoUtils
import java.util.Calendar
import java.util.Locale

@Composable
fun PegawaiFormDialog(
    initial: PegawaiAsn?,
    unitSuggestions: List<String> = emptyList(),
    jabatanSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (PegawaiAsn) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nip by remember { mutableStateOf(initial?.nip ?: "") }
    var nama by remember { mutableStateOf(initial?.nama ?: "") }
    var status by remember { mutableStateOf(if (initial?.status.equals("PPPK", ignoreCase = true)) "PPPK" else "PNS") }
    var pendidikan by remember { mutableStateOf(initial?.pendidikanTerakhir?.ifBlank { "S1" } ?: "S1") }
    var golongan by remember {
        mutableStateOf(
            initial?.golongan?.ifBlank {
                SiasnEngine.defaultGolonganForPendidikan(status, pendidikan)
            } ?: "III/a"
        )
    }
    var jabatan by remember { mutableStateOf(initial?.jabatan ?: "") }
    var unitKerja by remember { mutableStateOf(initial?.unitKerja ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var tmtPangkat by remember { mutableStateOf(initial?.tmtPangkat?.ifBlank { SiasnEngine.todayYmd() } ?: SiasnEngine.todayYmd()) }
    var durasiKontrakTahun by remember { mutableStateOf((initial?.durasiKontrakTahun ?: 5).toString()) }
    var tmtAkhirKontrak by remember {
        mutableStateOf(
            initial?.tmtAkhirKontrak?.ifBlank {
                if (status == "PPPK") SiasnEngine.hitungAkhirKontrakPppk(tmtPangkat, initial.durasiKontrakTahun) else ""
            } ?: ""
        )
    }
    var tmtKgb by remember { mutableStateOf(initial?.tmtKgb ?: SiasnEngine.todayYmd()) }
    var bupUsia by remember { mutableStateOf((initial?.bupUsia ?: 58).toString()) }
    var mkgTahun by remember { mutableStateOf((initial?.mkgTahun ?: 0).toString()) }
    var jalurKp by remember { mutableStateOf(initial?.jalurKp ?: "Reguler") }
    var predikatSkp by remember { mutableStateOf(initial?.predikatSkp?.ifBlank { "Baik" } ?: "Baik") }
    var hukdisAktif by remember { mutableStateOf(initial?.hukdisAktif ?: false) }
    var hukdisKet by remember { mutableStateOf(initial?.hukdisKeterangan ?: "") }
    var photoBase64 by remember { mutableStateOf(initial?.photoBase64 ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    PhotoUtils.encodeAvatarUriToBase64(context, uri)
                }
                if (encoded != null) {
                    photoBase64 = encoded
                }
            }
        }
    }

    val pnsGolOptions = remember {
        SiasnEngine.GOLONGAN_ORDER.map { it to "Gol. $it (PNS)" }
    }
    val pppkGolOptions = remember {
        SiasnEngine.GOLONGAN_PPPK_ORDER.map { code ->
            code to (SiasnEngine.GOLONGAN_PPPK_LABELS[code] ?: "Gol. $code (PPPK)")
        }
    }
    val pendidikanOptions = remember {
        SiasnEngine.PENDIDIKAN_OPTIONS.map { it to it }
    }
    val skpOptions = remember {
        SiasnEngine.PREDIKAT_SKP_OPTIONS.map { it to it }
    }
    val ext = SiasnTheme.colors
    val isPppk = status == "PPPK"

    SiasnFormSheet(
        title = if (initial == null) "Tambah Pegawai ASN" else "Edit Data ASN",
        subtitle = if (initial == null) "Lengkapi biodata, jabatan & TMT kepegawaian" else "NIP. ${initial.nip}",
        icon = if (initial == null) Icons.Rounded.PersonAdd else Icons.Rounded.Edit,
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
                    onClick = {
                        val cleanNip = nip.trim()
                        val cleanNama = nama.trim()
                        val cleanJab = jabatan.trim()
                        val cleanUnit = unitKerja.trim()
                        when {
                            cleanNip.length < 8 -> {
                                validationError = "NIP / NI PPPK wajib diisi minimal 8 karakter."
                                return@Button
                            }
                            cleanNama.length < 2 -> {
                                validationError = "Nama lengkap wajib diisi minimal 2 karakter."
                                return@Button
                            }
                            cleanJab.length < 2 -> {
                                validationError = "Jabatan wajib diisi minimal 2 karakter."
                                return@Button
                            }
                            cleanUnit.length < 2 -> {
                                validationError = "Unit Kerja wajib diisi minimal 2 karakter."
                                return@Button
                            }
                        }
                        validationError = null
                        val base = initial ?: PegawaiAsn()
                        val durasi = durasiKontrakTahun.toIntOrNull()?.coerceIn(1, 10) ?: 5
                        val finalAkhirKontrak = if (isPppk) {
                            tmtAkhirKontrak.trim().ifBlank {
                                SiasnEngine.hitungAkhirKontrakPppk(tmtPangkat.trim().ifBlank { SiasnEngine.todayYmd() }, durasi)
                            }
                        } else ""
                        val finalGol = golongan.trim().ifBlank {
                            SiasnEngine.defaultGolonganForPendidikan(status, pendidikan)
                        }
                        onSave(
                            base.copy(
                                nip = cleanNip,
                                nama = cleanNama,
                                status = status,
                                golongan = finalGol,
                                jabatan = cleanJab,
                                unitKerja = cleanUnit,
                                email = email.trim(),
                                tmtPangkat = tmtPangkat.trim(),
                                tmtAkhirKontrak = finalAkhirKontrak,
                                tmtKgb = tmtKgb.trim(),
                                bupUsia = bupUsia.toIntOrNull()?.coerceIn(50, 75) ?: 58,
                                durasiKontrakTahun = durasi,
                                mkgTahun = mkgTahun.toIntOrNull()?.coerceIn(0, 60) ?: 0,
                                jalurKp = if (isPppk) "Kontrak PPPK" else jalurKp,
                                pendidikanTerakhir = pendidikan.trim().ifBlank { "S1" },
                                predikatSkp = predikatSkp.trim().ifBlank { "Baik" },
                                hukdisAktif = hukdisAktif,
                                hukdisKeterangan = hukdisKet.trim(),
                                photoBase64 = photoBase64
                            )
                        )
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("save_pegawai_submit_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan Data", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        AnimatedVisibility(
            visible = !validationError.isNullOrBlank(),
            enter = fadeIn(tween(180)) + expandVertically(),
            exit = fadeOut(tween(140)) + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.dangerContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.onDangerContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Section 0: Foto Profil Resmi Pegawai (Zero-Permission Photo Picker)
        FormSectionCard(
            title = "Foto Profil Resmi ASN",
            icon = Icons.Rounded.PhotoCamera,
            accentColor = ext.info
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialsAvatar(
                    name = nama.ifBlank { "ASN" },
                    size = 64.dp,
                    photoBase64 = photoBase64
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (photoBase64.isBlank()) "Belum ada pas foto resmi" else "Pas foto resmi tersimpan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Otomatis tampil di Kartu ASN Virtual, Profil, dan PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                AutoLockGuard.beginExternalActivity()
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = SiasnButtonShape,
                            modifier = Modifier.testTag("pick_pegawai_photo_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoBase64.isBlank()) "Pilih Foto" else "Ganti Foto")
                        }
                        if (photoBase64.isNotBlank()) {
                            TextButton(onClick = { photoBase64 = "" }) {
                                Text("Hapus", color = ext.danger)
                            }
                        }
                    }
                }
            }
        }

        // Section 1: Identitas ASN
        FormSectionCard(
            title = "Identitas Pegawai ASN",
            icon = Icons.Rounded.Badge,
            accentColor = ext.accentPrimary
        ) {
            OutlinedTextField(
                value = nip,
                onValueChange = { nip = it; validationError = null },
                label = { Text("NIP / NI PPPK (min 8 digit) *") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                enabled = initial == null,
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pegawai_nip_input")
            )
            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it; validationError = null },
                label = { Text("Nama Lengkap & Gelar *") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pegawai_nama_input")
            )
            Text(
                text = "Status Kepegawaian",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ModernSegmentedSelector(
                options = listOf("PNS", "PPPK"),
                selected = status,
                onSelect = { newStatus ->
                    status = newStatus
                    if (newStatus == "PPPK") {
                        if (golongan !in SiasnEngine.GOLONGAN_PPPK_ORDER) {
                            golongan = SiasnEngine.defaultGolonganForPendidikan("PPPK", pendidikan)
                        }
                        val dur = durasiKontrakTahun.toIntOrNull()?.coerceIn(1, 10) ?: 5
                        if (tmtAkhirKontrak.isBlank()) {
                            tmtAkhirKontrak = SiasnEngine.hitungAkhirKontrakPppk(tmtPangkat, dur)
                        }
                    } else {
                        if (golongan !in SiasnEngine.GOLONGAN_ORDER) {
                            golongan = SiasnEngine.defaultGolonganForPendidikan("PNS", pendidikan)
                        }
                    }
                }
            )
            SiasnDropdownField(
                label = "Pendidikan Terakhir",
                selectedValue = pendidikan,
                options = pendidikanOptions,
                onSelect = { selectedPend ->
                    pendidikan = selectedPend
                    if (initial == null) {
                        golongan = SiasnEngine.defaultGolonganForPendidikan(status, selectedPend)
                    }
                },
                testTagName = "pegawai_pendidikan_dropdown"
            )
            SiasnDropdownField(
                label = if (isPppk) "Golongan PPPK (incl. Gol. V SMA)" else "Golongan / Ruang PNS",
                selectedValue = golongan,
                options = if (isPppk) pppkGolOptions else pnsGolOptions,
                onSelect = { golongan = it },
                testTagName = "pegawai_golongan_dropdown"
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Dinas") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                singleLine = true,
                shape = SiasnInputShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 2: Jabatan & Unit Kerja (Master Autocomplete)
        FormSectionCard(
            title = "Jabatan & Unit Kerja",
            icon = Icons.Rounded.Work,
            accentColor = ext.info
        ) {
            SiasnAutocompleteField(
                label = "Jabatan *",
                value = jabatan,
                onValueChange = { jabatan = it; validationError = null },
                suggestions = jabatanSuggestions,
                placeholder = "Pilih atau ketik jabatan",
                testTagName = "pegawai_jabatan_input"
            )
            SiasnAutocompleteField(
                label = "Unit Kerja *",
                value = unitKerja,
                onValueChange = { unitKerja = it; validationError = null },
                suggestions = unitSuggestions,
                placeholder = "Pilih atau ketik unit kerja",
                testTagName = "pegawai_unit_input"
            )
        }

        // Section 3: TMT & Masa Kerja / Kontrak PPPK
        FormSectionCard(
            title = if (isPppk) "TMT & Masa Kontrak PPPK (5 Tahun)" else "TMT & Masa Kerja PNS",
            icon = Icons.Rounded.CalendarMonth,
            accentColor = ext.purple
        ) {
            if (isPppk) {
                SiasnDateField(
                    value = tmtPangkat,
                    onValueChange = { newStart ->
                        tmtPangkat = newStart
                        val dur = durasiKontrakTahun.toIntOrNull()?.coerceIn(1, 10) ?: 5
                        tmtAkhirKontrak = SiasnEngine.hitungAkhirKontrakPppk(newStart, dur)
                    },
                    label = "TMT Mulai Kontrak PPPK",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SiasnDateField(
                        value = tmtAkhirKontrak,
                        onValueChange = { tmtAkhirKontrak = it },
                        label = "TMT Akhir Kontrak",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            durasiKontrakTahun = "5"
                            tmtAkhirKontrak = SiasnEngine.hitungAkhirKontrakPppk(tmtPangkat.ifBlank { SiasnEngine.todayYmd() }, 5)
                        },
                        shape = SiasnButtonShape,
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text("+5 Thn", fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = durasiKontrakTahun,
                        onValueChange = { raw ->
                            val clean = raw.filter { c -> c.isDigit() }.take(2)
                            durasiKontrakTahun = clean
                            val dur = clean.toIntOrNull()?.coerceIn(1, 10)
                            if (dur != null) {
                                tmtAkhirKontrak = SiasnEngine.hitungAkhirKontrakPppk(tmtPangkat.ifBlank { SiasnEngine.todayYmd() }, dur)
                            }
                        },
                        label = { Text("Masa Kontrak (Thn)") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pppk_kontrak_tahun_input")
                    )
                    OutlinedTextField(
                        value = mkgTahun,
                        onValueChange = { mkgTahun = it.filter { c -> c.isDigit() } },
                        label = { Text("MKG (Thn)") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                }
                SiasnDateField(
                    value = tmtKgb,
                    onValueChange = { tmtKgb = it },
                    label = "TMT KGB Terakhir",
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Sesuai kontrak PPPK (default 5 tahun), sistem memantau perpanjangan kontrak otomatis tanpa BUP PNS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.purple
                )
            } else {
                SiasnDateField(
                    value = tmtPangkat,
                    onValueChange = { tmtPangkat = it },
                    label = "TMT Pangkat Terakhir",
                    modifier = Modifier.fillMaxWidth()
                )
                SiasnDateField(
                    value = tmtKgb,
                    onValueChange = { tmtKgb = it },
                    label = "TMT KGB Terakhir",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = bupUsia,
                        onValueChange = { bupUsia = it.filter { c -> c.isDigit() } },
                        label = { Text("Usia BUP") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mkgTahun,
                        onValueChange = { mkgTahun = it.filter { c -> c.isDigit() } },
                        label = { Text("MKG (Thn)") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Jalur Kenaikan Pangkat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ModernSegmentedSelector(
                    options = listOf("Reguler", "Fungsional"),
                    selected = jalurKp,
                    onSelect = { jalurKp = it }
                )
            }
        }

        // Section 4: Kinerja & Guardrail
        FormSectionCard(
            title = "Kinerja & Guardrail Hukdis",
            icon = Icons.Rounded.Shield,
            accentColor = ext.warning
        ) {
            SiasnDropdownField(
                label = "Predikat SKP Terbaru",
                selectedValue = predikatSkp,
                options = skpOptions,
                onSelect = { predikatSkp = it }
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hukdisAktif) ext.dangerContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (hukdisAktif) ext.danger.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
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
                        Text(
                            text = "Guardrail Hukdis Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (hukdisAktif) ext.onDangerContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Menahan otomatis usulan KP/KGB saat sanksi aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hukdisAktif) ext.onDangerContainer.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = hukdisAktif, onCheckedChange = { hukdisAktif = it })
                }
            }
            AnimatedVisibility(
                visible = hukdisAktif,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                OutlinedTextField(
                    value = hukdisKet,
                    onValueChange = { hukdisKet = it },
                    label = { Text("Keterangan Hukdis") },
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ImportCsvDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    val context = LocalContext.current
    var rawCsv by remember {
        mutableStateOf(
            "nip,nama,status,golongan,jabatan,unitKerja,tmtJabatan,email,tmtPangkat,tmtAkhirKontrak,tmtKgb,bupUsia\n" +
                "199105102016031008,Rudi Hartono S.E.,PNS,III/b,Analis Anggaran Pertama,Biro Keuangan dan BMN,2022-03-01,rudi.hartono@instansi.go.id,2022-04-01,,2024-04-01,58"
        )
    }

    val openCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { rawCsv = it }
        }
    }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = "Import Massal Data ASN (CSV)",
        subtitle = "Muat berkas .CSV atau tempel data langsung",
        icon = Icons.Rounded.FileUpload,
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
                    onClick = { onImport(rawCsv) },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Proses Import", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        FormSectionCard(
            title = "Sumber Berkas CSV",
            icon = Icons.Rounded.Description,
            accentColor = ext.info
        ) {
            Text(
                "Pilih file .CSV melalui pemilih dokumen perangkat atau tempel baris CSV langsung di bawah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    AutoLockGuard.beginExternalActivity()
                    openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                },
                shape = SiasnButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pilih File .CSV dari Perangkat")
            }
            OutlinedTextField(
                value = rawCsv,
                onValueChange = { rawCsv = it },
                label = { Text("Konten Data CSV") },
                minLines = 5,
                maxLines = 8,
                shape = SiasnInputShape,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun VirtualAsnCardDialog(
    pegawai: PegawaiAsn,
    config: WorkspaceConfig,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit
) {
    val ext = SiasnTheme.colors
    SiasnFormSheet(
        title = "Kartu Identitas ASN Virtual",
        subtitle = "NIP. ${pegawai.nip}",
        icon = Icons.Rounded.Badge,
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
                        .weight(0.9f)
                        .height(48.dp)
                ) { Text("Tutup") }
                Button(
                    onClick = onExportPdf,
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unduh Kartu PDF", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ext.heroGradientStart, ext.heroGradientMid, ext.heroGradientEnd)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("REPUBLIK INDONESIA", style = MaterialTheme.typography.labelSmall, color = ext.heroAccent)
                            Text("KARTU IDENTITAS ASN VIRTUAL", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        SiasnBrandCrest(size = 36.dp)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialsAvatar(
                            name = pegawai.nama,
                            size = 56.dp,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            photoBase64 = pegawai.photoBase64
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(pegawai.nama, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                "NIP. ${pegawai.nip}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = ext.heroAccent
                            )
                            Text(
                                if (pegawai.status.equals("PPPK", ignoreCase = true)) {
                                    "PPPK • Gol. ${pegawai.golongan} • Kontrak ${pegawai.durasiKontrakTahun} Thn"
                                } else {
                                    "${pegawai.status} • Gol. ${pegawai.golongan}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                            Text(pegawai.unitKerja, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                        }
                        VerificationQrSeal(seed = pegawai.nip, size = 60.dp)
                    }
                    Text(config.namaInstansi, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                }
            }
        }
    }
}

@Composable
fun PegawaiDetailDialog(
    pegawai: PegawaiAsn,
    config: WorkspaceConfig,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onOpenVirtualCard: () -> Unit,
    onAddPendidikan: (String, String, String) -> Unit,
    onAddArsip: (String, String, String, String, String) -> Unit,
    onSubmitPdm: (String, String, Int, String, String, String, String) -> Unit,
    onAddSkp: (SkpRecord) -> Unit = {},
    onUpdatePhoto: (String) -> Unit = {},
    isUploadingArsip: Boolean = false,
    arsipDriveFeedback: ArsipDriveFeedback? = null,
    onDismissArsipFeedback: () -> Unit = {},
    onUploadArsipWithBytes: ((String, String, String, String, String, ByteArray?) -> Unit)? = null,
    onRetryUploadArsip: (ArsipItem, ByteArray?) -> Unit = { _, _ -> },
    onDeleteArsip: (ArsipItem) -> Unit = {},
    onForceDeleteArsipLocal: (ArsipItem) -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gasDriveReady = config.gasEnabled && config.gasWebAppUrl.isNotBlank()
    val tabOptions = listOf("Profil", "Kinerja", "Diklat", "KP4", "e-File")
    var activeTab by rememberSaveable(pegawai.nip) { mutableStateOf(tabOptions.first()) }
    var showPdmForm by remember { mutableStateOf<String?>(null) }

    var newJenjang by remember { mutableStateOf("S2") }
    var newProdi by remember { mutableStateOf("") }
    var newTahun by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var arsipJenis by rememberSaveable(pegawai.nip) { mutableStateOf("SK Pangkat Terakhir") }

    // SKP annual record input state
    var skpTahun by remember(pegawai.nip) { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR).toString()) }
    var skpPredikat by remember(pegawai.nip) { mutableStateOf(pegawai.predikatSkp.ifBlank { "Baik" }) }
    var skpNilai by remember(pegawai.nip) { mutableStateOf("88") }
    var skpTargetJp by remember(pegawai.nip) { mutableStateOf("20") }
    var skpRealJp by remember(pegawai.nip) { mutableStateOf(pegawai.jpDiklat.toString()) }
    var skpCatatan by remember(pegawai.nip) { mutableStateOf("") }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val b64 = withContext(Dispatchers.IO) {
                    PhotoUtils.encodeAvatarUriToBase64(context, uri)
                }
                if (b64 != null) onUpdatePhoto(b64)
                else onShowMessage("Gagal memproses gambar pas foto.")
            }
        }
    }

    fun queryMeta(uri: Uri): Triple<String, String, Long> {
        var name = "Dokumen_ASN.pdf"
        var sizeStr = "Tersimpan"
        var rawBytes = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) {
                    rawBytes = cursor.getLong(sizeIdx)
                    sizeStr = if (rawBytes >= 1_048_576) String.format(Locale.US, "%.1f MB", rawBytes / 1_048_576f)
                    else "${(rawBytes / 1024).coerceAtLeast(1)} KB"
                }
            }
        }
        return Triple(name, sizeStr, rawBytes)
    }

    suspend fun readBoundedBytes(uri: Uri, knownSize: Long): ByteArray? = withContext(Dispatchers.IO) {
        if (knownSize > GasApiClient.MAX_DRIVE_UPLOAD_BYTES) return@withContext null
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > GasApiClient.MAX_DRIVE_UPLOAD_BYTES) return@withContext null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    fun handlePickedUri(uri: Uri, defaultMime: String) {
        val (name, sz, rawSize) = queryMeta(uri)
        val mime = context.contentResolver.getType(uri) ?: defaultMime
        if (onUploadArsipWithBytes != null) {
            scope.launch {
                val bytes = if (gasDriveReady) readBoundedBytes(uri, rawSize) else null
                onUploadArsipWithBytes(arsipJenis, name, sz, mime, uri.toString(), bytes)
            }
        } else {
            onAddArsip(arsipJenis, name, sz, mime, uri.toString())
        }
    }

    val pickDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            handlePickedUri(uri, "application/pdf")
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            handlePickedUri(uri, "image/jpeg")
        }
    }

    val ext = SiasnTheme.colors

    SiasnFormSheet(
        title = pegawai.nama,
        subtitle = "NIP. ${pegawai.nip} • ${pegawai.status} ${pegawai.golongan}",
        icon = Icons.Rounded.Person,
        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        onDismiss = onDismiss,
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenVirtualCard,
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kartu Virtual")
                }
                Button(
                    onClick = onDismiss,
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                ) {
                    Text("Tutup")
                }
            }
        }
    ) {
        ModernSegmentedSelector(
            options = tabOptions,
            selected = activeTab,
            onSelect = { activeTab = it }
        )

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val fromIdx = tabOptions.indexOf(initialState).coerceAtLeast(0)
                val toIdx = tabOptions.indexOf(targetState).coerceAtLeast(0)
                val dir = if (toIdx >= fromIdx) 1 else -1
                (slideInHorizontally(tween(300, easing = SiasnSilkEasing)) { (it * 0.22f * dir).toInt() } +
                    fadeIn(tween(260, easing = SiasnSilkEasing))).togetherWith(
                    slideOutHorizontally(tween(220, easing = SiasnSilkEasing)) { -(it * 0.16f * dir).toInt() } +
                        fadeOut(tween(180))
                )
            },
            label = "pegawai_detail_tab"
        ) { tab ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    "Profil" -> {
                        FormSectionCard(
                            title = "Identitas & Foto Resmi",
                            icon = Icons.Rounded.PhotoCamera,
                            accentColor = ext.info
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InitialsAvatar(
                                    name = pegawai.nama,
                                    size = 64.dp,
                                    photoBase64 = pegawai.photoBase64
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(pegawai.nama, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${pegawai.status} • Gol. ${pegawai.golongan} (${pegawai.pendidikanTerakhir})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (canEdit) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    AutoLockGuard.beginExternalActivity()
                                                    avatarPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                shape = SiasnButtonShape
                                            ) {
                                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(if (pegawai.photoBase64.isBlank()) "Unggah Foto" else "Ganti Foto")
                                            }
                                            if (pegawai.photoBase64.isNotBlank()) {
                                                TextButton(onClick = { onUpdatePhoto("") }) {
                                                    Text("Hapus", color = ext.danger)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FormSectionCard(
                            title = "Ringkasan Kepegawaian",
                            icon = Icons.Rounded.Work,
                            accentColor = ext.accentPrimary
                        ) {
                            KeyValueLine("Jabatan", pegawai.jabatan)
                            KeyValueLine("Unit Kerja", pegawai.unitKerja)
                            if (pegawai.status.equals("PPPK", ignoreCase = true)) {
                                val akhirLabel = SiasnEngine.formatIndoShort(pegawai.tmtAkhirKontrak)
                                KeyValueLine("Masa Kontrak PPPK", "${pegawai.durasiKontrakTahun} Thn • Akhir $akhirLabel")
                            } else {
                                KeyValueLine("Jalur KP / BUP", "${pegawai.jalurKp} • BUP ${pegawai.bupUsia} thn")
                            }
                            KeyValueLine("Predikat SKP", pegawai.predikatSkp)
                            KeyValueLine("Angka Kredit", "${pegawai.angkaKredit} / ${pegawai.targetAngkaKredit}")
                            KeyValueLine("MKG / Gaji Pokok", "${pegawai.mkgTahun} Thn • ${SiasnEngine.formatRupiah(SiasnEngine.hitungGajiPokokMkg(pegawai.golongan, pegawai.mkgTahun))}")
                            KeyValueLine("Sisa Kuota Cuti", "${pegawai.kuotaCutiTahunan} hari kerja")
                        }
                        if (pegawai.riwayatKarier.isNotEmpty()) {
                            FormSectionCard(
                                title = "Riwayat Karier",
                                icon = Icons.Rounded.CalendarMonth,
                                accentColor = ext.info
                            ) {
                                pegawai.riwayatKarier.take(5).forEach { r ->
                                    Text("• ${r.tanggal} — ${r.jenis}: ${r.keterangan}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    "Kinerja" -> {
                        FormSectionCard(
                            title = "Riwayat SKP & Target 20 JP Tahunan",
                            icon = Icons.Rounded.Assessment,
                            accentColor = ext.accentPrimary
                        ) {
                            val currentJpRatio = (pegawai.jpDiklat / 20f).coerceIn(0f, 1f)
                            Text(
                                text = "Predikat Aktif: ${pegawai.predikatSkp} • Realisasi JP Tahun Berjalan: ${pegawai.jpDiklat}/20 JP",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pegawai.jpDiklat >= 20) ext.success else ext.warning
                            )
                            LinearProgressIndicator(
                                progress = { currentJpRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (pegawai.jpDiklat >= 20) ext.success else ext.warning,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            if (pegawai.skpHistory.isEmpty()) {
                                Text(
                                    "Belum ada arsip SKP tahunan. Tambahkan penilaian SKP tahunan di bawah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                pegawai.skpHistory.sortedByDescending { it.tahun }.forEach { skp ->
                                    val ratio = if (skp.targetJp > 0) (skp.realisasiJp.toFloat() / skp.targetJp).coerceIn(0f, 1f) else 1f
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "SKP Tahun ${skp.tahun}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = ext.infoContainer
                                                ) {
                                                    Text(
                                                        text = "${skp.predikat} (${skp.nilaiKinerja})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ext.onInfoContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Realisasi Diklat: ${skp.realisasiJp}/${skp.targetJp} JP",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LinearProgressIndicator(
                                                progress = { ratio },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = if (skp.realisasiJp >= skp.targetJp) ext.success else ext.warning
                                            )
                                            if (skp.catatan.isNotBlank()) {
                                                Text(
                                                    text = skp.catatan,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (canEdit) {
                            FormSectionCard(
                                title = "Catat / Perbarui SKP Tahunan",
                                icon = Icons.Rounded.AddCircleOutline,
                                accentColor = ext.success
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = skpTahun,
                                        onValueChange = { skpTahun = it.filter { c -> c.isDigit() }.take(4) },
                                        label = { Text("Tahun") },
                                        singleLine = true,
                                        shape = SiasnInputShape,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    OutlinedTextField(
                                        value = skpNilai,
                                        onValueChange = { skpNilai = it.filter { c -> c.isDigit() }.take(3) },
                                        label = { Text("Nilai (0-100)") },
                                        singleLine = true,
                                        shape = SiasnInputShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SiasnDropdownField(
                                    label = "Predikat SKP",
                                    selectedValue = skpPredikat,
                                    options = SiasnEngine.PREDIKAT_SKP_OPTIONS.map { it to it },
                                    onSelect = { skpPredikat = it }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = skpTargetJp,
                                        onValueChange = { skpTargetJp = it.filter { c -> c.isDigit() }.take(3) },
                                        label = { Text("Target JP") },
                                        singleLine = true,
                                        shape = SiasnInputShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = skpRealJp,
                                        onValueChange = { skpRealJp = it.filter { c -> c.isDigit() }.take(3) },
                                        label = { Text("Realisasi JP") },
                                        singleLine = true,
                                        shape = SiasnInputShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = skpCatatan,
                                    onValueChange = { skpCatatan = it },
                                    label = { Text("Catatan Evaluasi Kinerja") },
                                    singleLine = true,
                                    shape = SiasnInputShape,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onAddSkp(
                                            SkpRecord(
                                                tahun = skpTahun.trim(),
                                                predikat = skpPredikat,
                                                nilaiKinerja = skpNilai.toIntOrNull()?.coerceIn(0, 120) ?: 85,
                                                targetJp = skpTargetJp.toIntOrNull()?.coerceIn(1, 500) ?: 20,
                                                realisasiJp = skpRealJp.toIntOrNull()?.coerceIn(0, 1000) ?: pegawai.jpDiklat,
                                                catatan = skpCatatan.trim()
                                            )
                                        )
                                        skpCatatan = ""
                                    },
                                    shape = SiasnButtonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("save_skp_button")
                                ) {
                                    Text("Simpan SKP Tahunan", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    "Diklat" -> {
                        FormSectionCard(
                            title = "Capaian Pelatihan (${pegawai.jpDiklat}/20 JP)",
                            icon = Icons.Rounded.School,
                            accentColor = ext.success
                        ) {
                            val jpProgress = (pegawai.jpDiklat / 20f).coerceIn(0f, 1f)
                            var jpPlayed by remember { mutableStateOf(false) }
                            LaunchedEffect(jpProgress) { jpPlayed = true }
                            val animatedJp by animateFloatAsState(
                                targetValue = if (jpPlayed) jpProgress else 0f,
                                animationSpec = tween(800, easing = SiasnSilkEasing),
                                label = "jp_diklat_progress"
                            )
                            LinearProgressIndicator(
                                progress = { animatedJp },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = ext.success,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                    if (pegawai.diklatList.isEmpty()) {
                        Text("Belum ada riwayat diklat tercatat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        pegawai.diklatList.forEach { d ->
                            Text("• ${d.nama} (${d.jp} JP, ${d.tahun})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(
                        onClick = { showPdmForm = "diklat" },
                        shape = SiasnButtonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah / Ajukan PDM Diklat")
                    }
                }

                FormSectionCard(
                    title = "Riwayat Pendidikan (${pegawai.pendidikanTerakhir})",
                    icon = Icons.Rounded.School,
                    accentColor = ext.info
                ) {
                    pegawai.pendidikanList.forEach { pd ->
                        Text("• ${pd.jenjang} — ${pd.prodi} (${pd.tahun})", style = MaterialTheme.typography.bodySmall)
                    }
                    if (canEdit) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newJenjang,
                                onValueChange = { newJenjang = it },
                                label = { Text("Jenjang") },
                                shape = SiasnInputShape,
                                modifier = Modifier.weight(0.75f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newProdi,
                                onValueChange = { newProdi = it },
                                label = { Text("Program Studi") },
                                shape = SiasnInputShape,
                                modifier = Modifier.weight(1.25f),
                                singleLine = true
                            )
                        }
                        Button(
                            onClick = {
                                if (newProdi.isNotBlank()) {
                                    onAddPendidikan(newJenjang, newProdi, newTahun)
                                    newProdi = ""
                                }
                            },
                            shape = SiasnButtonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) { Text("Tambah Pendidikan") }
                    }
                }
            }
            "KP4" -> {
                FormSectionCard(
                    title = "Data Keluarga (KP4)",
                    icon = Icons.Rounded.FamilyRestroom,
                    accentColor = ext.purple
                ) {
                    if (pegawai.keluargaList.isEmpty()) {
                        Text("Belum ada tanggungan keluarga tercatat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        pegawai.keluargaList.forEach { k ->
                            Text("• ${k.hubungan}: ${k.nama} (Lahir ${SiasnEngine.formatIndoShort(k.tglLahir)})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(
                        onClick = { showPdmForm = "keluarga" },
                        shape = SiasnButtonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah / Ajukan PDM Keluarga")
                    }
                }
            }
            else -> {
                FormSectionCard(
                    title = "Arsip e-File DMS ASN",
                    icon = Icons.Rounded.FolderOpen,
                    accentColor = ext.orange
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (gasDriveReady) ext.successContainer else ext.infoContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("arsip_drive_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (gasDriveReady) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (gasDriveReady) ext.onSuccessContainer else ext.onInfoContainer,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (gasDriveReady) "Auto-Upload Google Drive Aktif" else "Google Drive Belum Terhubung",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (gasDriveReady) ext.onSuccessContainer else ext.onInfoContainer
                                )
                                Text(
                                    text = if (gasDriveReady) {
                                        "Berkas PDF/Foto (maks 10 MB) otomatis diunggah ke Google Drive Anda via Apps Script."
                                    } else {
                                        "Aktifkan Konektor Apps Script di menu Pengaturan agar berkas otomatis terunggah ke Google Drive."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gasDriveReady) ext.onSuccessContainer else ext.onInfoContainer
                                )
                            }
                        }
                    }

                    if (isUploadingArsip) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Menyinkronkan berkas dengan Google Drive...",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.info
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }

                    if (arsipDriveFeedback != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (arsipDriveFeedback.isError) ext.dangerContainer else ext.successContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("arsip_drive_feedback_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = arsipDriveFeedback.message,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (arsipDriveFeedback.isError) ext.onDangerContainer else ext.onSuccessContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onDismissArsipFeedback,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Tutup Notifikasi",
                                            tint = if (arsipDriveFeedback.isError) ext.onDangerContainer else ext.onSuccessContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (arsipDriveFeedback.failedDeleteArsip != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { onDeleteArsip(arsipDriveFeedback.failedDeleteArsip) },
                                            enabled = !isUploadingArsip
                                        ) {
                                            Text(
                                                "Coba Hapus Drive Lagi",
                                                fontWeight = FontWeight.Bold,
                                                color = ext.onDangerContainer
                                            )
                                        }
                                        TextButton(
                                            onClick = { onForceDeleteArsipLocal(arsipDriveFeedback.failedDeleteArsip) },
                                            enabled = !isUploadingArsip
                                        ) {
                                            Text(
                                                "Hapus Lokal Saja",
                                                color = ext.onDangerContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = arsipJenis,
                        onValueChange = { arsipJenis = it },
                        label = { Text("Kategori Berkas") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                AutoLockGuard.beginExternalActivity()
                                pickDocLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            enabled = !isUploadingArsip,
                            shape = SiasnButtonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("arsip_upload_pdf_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF/Dok")
                        }
                        OutlinedButton(
                            onClick = {
                                AutoLockGuard.beginExternalActivity()
                                pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !isUploadingArsip,
                            shape = SiasnButtonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("arsip_upload_photo_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Foto")
                        }
                    }
                    if (pegawai.arsipList.isEmpty()) {
                        Text(
                            "Belum ada arsip digital tersimpan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pegawai.arsipList.forEach { a ->
                                val hasDriveUrl = GasApiClient.isSafeGoogleDriveUrl(a.driveUrl)
                                val fileIcon = when {
                                    a.mimeType.contains("pdf", ignoreCase = true) || a.fileName.endsWith(".pdf", ignoreCase = true) ->
                                        Icons.Rounded.PictureAsPdf
                                    a.mimeType.startsWith("image/", ignoreCase = true) ->
                                        Icons.Rounded.Image
                                    else -> Icons.Rounded.Description
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.35f else 0.45f),
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = fileIcon,
                                                contentDescription = null,
                                                tint = if (hasDriveUrl) ext.success else ext.orange,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = a.fileName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(a.jenis)
                                                        if (a.size.isNotBlank()) append(" • ${a.size}")
                                                        if (a.uploadedAt.isNotBlank()) append(" • ${a.uploadedAt}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteArsip(a) },
                                                enabled = !isUploadingArsip
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Hapus Arsip",
                                                    tint = ext.danger,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (hasDriveUrl) ext.successContainer else MaterialTheme.colorScheme.surface
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (hasDriveUrl) Icons.Rounded.CloudDone else Icons.Rounded.PhoneAndroid,
                                                        contentDescription = null,
                                                        tint = if (hasDriveUrl) ext.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = if (hasDriveUrl) "Google Drive" else "Lokal",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (hasDriveUrl) ext.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (hasDriveUrl) {
                                                TextButton(
                                                    onClick = {
                                                        AutoLockGuard.beginExternalActivity()
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.driveUrl)))
                                                        }.onFailure {
                                                            AutoLockGuard.clear()
                                                            onShowMessage("Tidak dapat membuka tautan Google Drive di perangkat.")
                                                        }
                                                    }
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Buka Drive", fontWeight = FontWeight.SemiBold)
                                                }
                                            } else if (gasDriveReady && a.uriString.isNotBlank()) {
                                                TextButton(
                                                    enabled = !isUploadingArsip,
                                                    onClick = {
                                                        scope.launch {
                                                            val uri = runCatching { Uri.parse(a.uriString) }.getOrNull()
                                                            val bytes = if (uri != null) readBoundedBytes(uri, -1L) else null
                                                            onRetryUploadArsip(a, bytes)
                                                        }
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Unggah ke Drive", fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                }
            }
        }
    }

    if (showPdmForm != null) {
        PdmSubmitDialog(
            category = showPdmForm!!,
            onDismiss = { showPdmForm = null },
            onSubmit = { dNama, dJp, dThn, kHub, kNama, kTgl ->
                onSubmitPdm(showPdmForm!!, dNama, dJp, dThn, kHub, kNama, kTgl)
                showPdmForm = null
            }
        )
    }
}

@Composable
private fun PdmSubmitDialog(
    category: String,
    onDismiss: () -> Unit,
    onSubmit: (String, Int, String, String, String, String) -> Unit
) {
    var diklatNama by remember { mutableStateOf("") }
    var diklatJp by remember { mutableStateOf("12") }
    var diklatTahun by remember { mutableStateOf("2026") }
    var kelHubungan by remember { mutableStateOf("Istri") }
    var kelNama by remember { mutableStateOf("") }
    var kelTgl by remember { mutableStateOf("1990-01-01") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val ext = SiasnTheme.colors
    val isDiklat = category == "diklat"

    SiasnFormSheet(
        title = if (isDiklat) "PDM Diklat / Seminar" else "PDM Keluarga (KP4)",
        subtitle = "Pemutakhiran data mandiri pegawai ASN",
        icon = if (isDiklat) Icons.Rounded.School else Icons.Rounded.FamilyRestroom,
        iconContainerColor = if (isDiklat) ext.successContainer else ext.purpleContainer,
        iconTint = if (isDiklat) ext.onSuccessContainer else ext.onPurpleContainer,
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
                        if (isDiklat && diklatNama.isBlank()) {
                            validationError = "Nama diklat wajib diisi."
                            return@Button
                        }
                        if (!isDiklat && kelNama.isBlank()) {
                            validationError = "Nama anggota keluarga wajib diisi."
                            return@Button
                        }
                        onSubmit(diklatNama.trim(), diklatJp.toIntOrNull() ?: 12, diklatTahun.trim(), kelHubungan, kelNama.trim(), kelTgl.trim())
                    },
                    shape = SiasnButtonShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("Simpan / Ajukan", fontWeight = FontWeight.SemiBold) }
            }
        }
    ) {
        if (!validationError.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(14.dp), color = ext.dangerContainer, modifier = Modifier.fillMaxWidth()) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = ext.onDangerContainer, modifier = Modifier.padding(12.dp))
            }
        }
        FormSectionCard(
            title = if (isDiklat) "Detail Pelatihan" else "Data Anggota Keluarga",
            icon = if (isDiklat) Icons.Rounded.School else Icons.Rounded.FamilyRestroom,
            accentColor = if (isDiklat) ext.success else ext.purple
        ) {
            if (isDiklat) {
                OutlinedTextField(
                    value = diklatNama,
                    onValueChange = { diklatNama = it; validationError = null },
                    label = { Text("Nama Diklat / Seminar *") },
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = diklatJp,
                        onValueChange = { diklatJp = it.filter { c -> c.isDigit() } },
                        label = { Text("Jumlah JP") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = diklatTahun,
                        onValueChange = { diklatTahun = it },
                        label = { Text("Tahun") },
                        singleLine = true,
                        shape = SiasnInputShape,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text("Hubungan Keluarga", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ModernSegmentedSelector(
                    options = listOf("Suami", "Istri", "Anak"),
                    selected = kelHubungan,
                    onSelect = { kelHubungan = it }
                )
                OutlinedTextField(
                    value = kelNama,
                    onValueChange = { kelNama = it; validationError = null },
                    label = { Text("Nama Lengkap *") },
                    singleLine = true,
                    shape = SiasnInputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                SiasnDateField(
                    value = kelTgl,
                    onValueChange = { kelTgl = it },
                    label = "Tanggal Lahir",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
