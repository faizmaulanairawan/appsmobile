package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ArsipItem
import com.example.data.BezetingSummaryRow
import com.example.data.DiklatItem
import com.example.data.FormasiBezeting
import com.example.data.GasApiClient
import com.example.data.GasDriveUploadResult
import com.example.data.HariLibur
import com.example.data.KalenderBulanItem
import com.example.data.KeluargaItem
import com.example.data.LogAktivitas
import com.example.data.NotificationDispatcher
import com.example.data.PegawaiAsn
import com.example.data.PendidikanItem
import com.example.data.PenugasanPlt
import com.example.data.PortalRole
import com.example.data.PresensiRecord
import com.example.data.RadarEvent
import com.example.data.SiasnRepository
import com.example.data.SkpRecord
import com.example.data.SlotBerkas
import com.example.data.UsulanLayanan
import com.example.data.WorkspaceConfig
import com.example.data.WorkspaceInvite
import com.example.data.WorkspaceMember
import com.example.domain.SiasnEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class ArsipDriveFeedback(
    val isError: Boolean,
    val message: String,
    val failedDeleteArsip: ArsipItem? = null
)

sealed interface SiasnDataState {
    data object Loading : SiasnDataState
    data class Error(val message: String) : SiasnDataState
    data class Ready(
        val config: WorkspaceConfig,
        val pegawai: List<PegawaiAsn>,
        val layanan: List<UsulanLayanan>,
        val bezeting: List<FormasiBezeting>,
        val pltList: List<PenugasanPlt>,
        val holidays: List<HariLibur>,
        val logs: List<LogAktivitas>,
        val presensi: List<PresensiRecord> = emptyList(),
        val myInvites: List<WorkspaceInvite> = emptyList(),
        val outgoingInvites: List<WorkspaceInvite> = emptyList(),
        val masterUnitKerja: List<String> = emptyList(),
        val masterJabatan: List<String> = emptyList(),
        val isSharedWorkspace: Boolean = false,
        val activeWorkspaceOwnerUid: String = "",
        val effectiveRole: PortalRole = PortalRole.fromRaw(config.activePortalRole),
        val effectivePortalNip: String = config.activePortalNip,
        val radarEvents: List<RadarEvent>,
        val kalender12Bulan: List<KalenderBulanItem>,
        val bezetingSummary: List<BezetingSummaryRow>,
        val estimasiDampakGajiBulanan: Long
    ) : SiasnDataState
}

private sealed interface StreamPacket<out T> {
    data class Ok<T>(val data: T) : StreamPacket<T>
    data class Err(val message: String) : StreamPacket<Nothing>
}

private fun <T> Flow<T>.wrapStream(): Flow<StreamPacket<T>> =
    map<T, StreamPacket<T>> { StreamPacket.Ok(it) }
        .catch { err ->
            val fsEx = generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsEx != null) {
                emit(StreamPacket.Err(fsEx.localizedMessage ?: "Gagal memuat data Firestore."))
            } else if (err is CancellationException) {
                throw err
            } else {
                emit(StreamPacket.Err(err.localizedMessage ?: "Terjadi kesalahan membaca data."))
            }
        }

class SiasnViewModel(
    private val uid: String,
    private val repository: SiasnRepository,
    private val gasApiClient: GasApiClient = GasApiClient(),
    private val notificationDispatcher: NotificationDispatcher = NotificationDispatcher()
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy

    private val _selectedBatchIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedBatchIds: StateFlow<Set<String>> = _selectedBatchIds

    private val _gasServerLogs = MutableStateFlow<List<String>>(emptyList())
    val gasServerLogs: StateFlow<List<String>> = _gasServerLogs

    private val _isGasSyncing = MutableStateFlow(false)
    val isGasSyncing: StateFlow<Boolean> = _isGasSyncing

    private val _isUploadingArsip = MutableStateFlow(false)
    val isUploadingArsip: StateFlow<Boolean> = _isUploadingArsip

    private val _arsipDriveFeedback = MutableStateFlow<ArsipDriveFeedback?>(null)
    val arsipDriveFeedback: StateFlow<ArsipDriveFeedback?> = _arsipDriveFeedback

    private val _notifTestFeedback = MutableStateFlow<String?>(null)
    val notifTestFeedback: StateFlow<String?> = _notifTestFeedback

    private val _lastGasSyncInfo = MutableStateFlow<String?>(null)
    val lastGasSyncInfo: StateFlow<String?> = _lastGasSyncInfo

    private var autoGasSyncJob: Job? = null
    private val gasSyncMutex = Mutex()

    private val _selectedProfileNip = MutableStateFlow<String?>(null)
    val selectedProfileNip: StateFlow<String?> = _selectedProfileNip

    private val _activeWorkspaceUid = MutableStateFlow(uid)
    val activeWorkspaceUid: StateFlow<String> = _activeWorkspaceUid

    val currentUserEmail: String
        get() = repository.currentUserEmail()

    private fun workspaceUid(): String = _activeWorkspaceUid.value

    private fun isOwnerWorkspace(): Boolean = _activeWorkspaceUid.value == uid

    init {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.ensureWorkspaceSeeded()
            _isBusy.value = false
            res.onFailure { _toastMessage.value = "Gagal inisialisasi workspace: ${it.localizedMessage}" }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val coreBundleFlow = _activeWorkspaceUid.flatMapLatest { targetUid ->
        combine(
            repository.observeConfig(targetUid).wrapStream(),
            repository.observePegawai(targetUid).wrapStream(),
            repository.observeLayanan(targetUid).wrapStream(),
            repository.observeBezeting(targetUid).wrapStream()
        ) { cfg, peg, lay, bez ->
            Quad(cfg, peg, lay, bez)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val secondaryBundleFlow = _activeWorkspaceUid.flatMapLatest { targetUid ->
        combine(
            repository.observePlt(targetUid).wrapStream(),
            repository.observeHolidays(targetUid).wrapStream(),
            repository.observeLogs(targetUid).wrapStream(),
            repository.observePresensi(targetUid).wrapStream()
        ) { plt, hol, log, pres ->
            Quad(plt, hol, log, pres)
        }
    }

    private val invitesBundleFlow = combine(
        repository.observeMyInvites(repository.currentUserEmail()).catch { emit(emptyList()) },
        repository.observeOutgoingInvites(uid).catch { emit(emptyList()) }
    ) { myInv, outInv ->
        myInv to outInv
    }

    val dataState: StateFlow<SiasnDataState> = combine(
        _activeWorkspaceUid,
        coreBundleFlow,
        secondaryBundleFlow,
        invitesBundleFlow
    ) { targetUid, c, s, invPair ->
        val errors = listOfNotNull(
            (c.first as? StreamPacket.Err)?.message,
            (c.second as? StreamPacket.Err)?.message,
            (c.third as? StreamPacket.Err)?.message,
            (c.fourth as? StreamPacket.Err)?.message,
            (s.first as? StreamPacket.Err)?.message,
            (s.second as? StreamPacket.Err)?.message,
            (s.third as? StreamPacket.Err)?.message,
            (s.fourth as? StreamPacket.Err)?.message
        )
        if (errors.isNotEmpty()) {
            return@combine SiasnDataState.Error(errors.first())
        }

        val cfg = (c.first as? StreamPacket.Ok)?.data ?: return@combine SiasnDataState.Loading
        val peg = (c.second as StreamPacket.Ok).data
        val lay = (c.third as StreamPacket.Ok).data
        val bez = (c.fourth as StreamPacket.Ok).data
        val plt = (s.first as StreamPacket.Ok).data
        val hol = (s.second as StreamPacket.Ok).data
        val log = (s.third as StreamPacket.Ok).data
        val pres = (s.fourth as StreamPacket.Ok).data
        val (myInvites, outgoingInvites) = invPair

        val isShared = targetUid != uid
        val activeInvite = if (isShared) {
            myInvites.firstOrNull { it.workspaceOwnerUid == targetUid }
        } else null
        val effectiveRole = if (isShared) {
            PortalRole.fromRaw(activeInvite?.role ?: PortalRole.Verifikator.name)
        } else {
            PortalRole.fromRaw(cfg.activePortalRole)
        }
        val effectivePortalNip = if (isShared) {
            activeInvite?.linkedNip.orEmpty()
        } else {
            cfg.activePortalNip
        }

        val mergedUnits = (cfg.masterUnitKerja + peg.map { it.unitKerja } + bez.map { it.unitKerja })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.US) }
            .sorted()

        val mergedJabatans = (cfg.masterJabatan + peg.map { it.jabatan } + bez.map { it.jabatan })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.US) }
            .sorted()

        val dupKeys = SiasnEngine.buildDuplicateKeySet(lay)
        val radar = peg.flatMap { SiasnEngine.evaluateEmployeeTriggers(it, dupKeys) }
        val kalender = SiasnEngine.buildKalenderProyeksi12Bulan(peg, lay)

        val bezSummary = bez.map { bz ->
            val eks = peg.count { p ->
                !p.statusAktif.equals("Pensiun", ignoreCase = true) &&
                    p.unitKerja.equals(bz.unitKerja, ignoreCase = true) &&
                    p.jabatan.equals(bz.jabatan, ignoreCase = true)
            }
            BezetingSummaryRow(bz, eks, bz.kebutuhanAbk - eks)
        }

        val pegByNip = peg.associateBy { it.nip }
        val budgetImpact = lay
            .filter { it.jenis == "Kenaikan Gaji Berkala (KGB)" && it.status != "Ditolak" }
            .sumOf { u ->
                val p = pegByNip[u.nip] ?: return@sumOf 0L
                val gajiLama = SiasnEngine.hitungGajiPokokMkg(p.golongan, p.mkgTahun)
                val gajiBaru = SiasnEngine.hitungGajiPokokMkg(p.golongan, p.mkgTahun + 2)
                (gajiBaru - gajiLama).coerceAtLeast(0L)
            }

        SiasnDataState.Ready(
            config = cfg,
            pegawai = peg,
            layanan = lay,
            bezeting = bez,
            pltList = plt,
            holidays = hol,
            logs = log,
            presensi = pres,
            myInvites = myInvites,
            outgoingInvites = outgoingInvites,
            masterUnitKerja = mergedUnits,
            masterJabatan = mergedJabatans,
            isSharedWorkspace = isShared,
            activeWorkspaceOwnerUid = targetUid,
            effectiveRole = effectiveRole,
            effectivePortalNip = effectivePortalNip,
            radarEvents = radar,
            kalender12Bulan = kalender,
            bezetingSummary = bezSummary,
            estimasiDampakGajiBulanan = budgetImpact
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SiasnDataState.Loading
    )

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun openProfileSheet(nip: String?) {
        _arsipDriveFeedback.value = null
        _selectedProfileNip.value = nip
    }

    fun clearArsipDriveFeedback() {
        _arsipDriveFeedback.value = null
    }

    fun clearNotifTestFeedback() {
        _notifTestFeedback.value = null
    }

    suspend fun uploadUsulanSlotToDrive(
        nip: String,
        namaPegawai: String,
        jenisLayanan: String,
        slotLabel: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray
    ): GasDriveUploadResult {
        val ready = dataState.value as? SiasnDataState.Ready
            ?: return GasDriveUploadResult(false, "Workspace belum siap.")
        if (!ready.config.gasEnabled || ready.config.gasWebAppUrl.isBlank()) {
            return GasDriveUploadResult(false, "Konektor GAS nonaktif (berkas tersimpan lokal).")
        }
        val tagJenis = "USULAN_${jenisLayanan.take(24)}_${slotLabel.take(24)}"
        return gasApiClient.uploadArsipToDrive(
            webAppUrl = ready.config.gasWebAppUrl,
            secret = ready.config.gasSecretKey,
            nip = nip,
            namaPegawai = namaPegawai,
            jenis = tagJenis,
            fileName = fileName,
            mimeType = mimeType,
            fileBytes = fileBytes
        )
    }

    fun toggleBatchSelection(kodeUsulan: String) {
        val current = _selectedBatchIds.value
        _selectedBatchIds.value = if (kodeUsulan in current) current - kodeUsulan else current + kodeUsulan
    }

    fun clearBatchSelection() {
        _selectedBatchIds.value = emptySet()
    }

    fun switchPortalRole(role: PortalRole, portalNip: String = "") {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        if (ready.isSharedWorkspace) {
            _toastMessage.value = "Peran pada ruang kerja bersama ditetapkan oleh Admin Instansi (${ready.effectiveRole.label})."
            return
        }
        viewModelScope.launch {
            val res = repository.updateWorkspaceConfig(
                mapOf(
                    "activePortalRole" to role.name,
                    "activePortalNip" to portalNip
                )
            )
            res.onSuccess {
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "SECURITY",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Pergantian Peran Portal",
                            subjudul = role.label,
                            detail = "Peran aktif diubah menjadi ${role.label}${if (portalNip.isNotBlank()) " ($portalNip)" else ""}",
                            nip = portalNip
                        )
                    ),
                    targetUid = workspaceUid()
                )
                _toastMessage.value = "Mode portal aktif: ${role.label}"
            }.onFailure {
                _toastMessage.value = "Gagal mengganti peran: ${it.localizedMessage}"
            }
        }
    }

    fun switchActiveWorkspace(ownerUid: String?) {
        val next = ownerUid?.takeIf { it.isNotBlank() } ?: uid
        _selectedProfileNip.value = null
        _selectedBatchIds.value = emptySet()
        _activeWorkspaceUid.value = next
        _toastMessage.value = if (next == uid) {
            "Kembali ke Ruang Kerja Instansi Anda sendiri."
        } else {
            "Berpindah ke Ruang Kerja Instansi Bersama..."
        }
    }

    fun jalankanSinkronOtomatis(filterNip: String? = null) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        val role = ready.effectiveRole
        if (filterNip == null && role !in listOf(PortalRole.Admin, PortalRole.Verifikator)) {
            _toastMessage.value = "Sinkronisasi massal khusus peran Admin / Verifikator."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val expiredHukdisPegawai = mutableListOf<PegawaiAsn>()
            val recoveryLogs = mutableListOf<LogAktivitas>()
            ready.pegawai.forEach { p ->
                if (p.hukdisAktif && p.hukdisTglSelesai.isNotBlank()) {
                    val end = SiasnEngine.parseYmd(p.hukdisTglSelesai)
                    if (end != null && end.before(today)) {
                        expiredHukdisPegawai += p.copy(hukdisAktif = false)
                        recoveryLogs += LogAktivitas(
                            kategori = "AUDIT_SYNC",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Pemulihan Hukdis",
                            subjudul = p.nama,
                            detail = "Masa Hukdis berakhir (${p.hukdisTglSelesai}) — Guardrail dicabut otomatis",
                            refId = "AUTO-HUKDIS",
                            nip = p.nip
                        )
                    }
                }
            }
            if (expiredHukdisPegawai.isNotEmpty()) {
                repository.upsertPegawaiBatch(expiredHukdisPegawai, targetUid = workspaceUid())
            }

            val dupKeys = SiasnEngine.buildDuplicateKeySet(ready.layanan).toMutableSet()
            val todayStr = SiasnEngine.todayYmd()
            val yr = Calendar.getInstance().get(Calendar.YEAR)
            var maxNum = ready.layanan.maxOfOrNull { item ->
                Regex("(\\d+)$").find(item.kodeUsulan)?.value?.toIntOrNull() ?: 0
            } ?: 0

            val targets = if (filterNip != null) ready.pegawai.filter { it.nip == filterNip } else ready.pegawai
            val newUsulanList = mutableListOf<UsulanLayanan>()
            val notifLogs = mutableListOf<LogAktivitas>()
            var remainingQuota = ready.config.emailQuota

            targets.forEach { p ->
                val effectiveP = expiredHukdisPegawai.firstOrNull { it.nip == p.nip } ?: p
                SiasnEngine.evaluateEmployeeTriggers(effectiveP, dupKeys).forEach { ev ->
                    if (ev.blockedByGuardrail || ev.alreadyQueued) return@forEach
                    val kActive = "${p.nip}|${ev.jenis}|ACTIVE"
                    val kTarget = "${p.nip}|${ev.jenis}|${ev.targetDate}"
                    if (kActive in dupKeys || kTarget in dupKeys) return@forEach

                    maxNum++
                    val kode = "USL-$yr-${String.format(Locale.US, "%03d", maxNum)}"
                    val fullCatatan = "${ev.catatan} [Jatuh Tempo: ${ev.targetDate}]"
                    val slots = (SiasnEngine.SYARAT_BERKAS_MAP[ev.jenis] ?: listOf("Dokumen Pendukung")).map { lbl ->
                        val keyword = lbl.lowercase(Locale.US).split(" ").getOrElse(1) { lbl.lowercase(Locale.US) }
                        val matchArsip = p.arsipList.firstOrNull { it.jenis.lowercase(Locale.US).contains(keyword) }
                        SlotBerkas(
                            label = lbl,
                            uploaded = matchArsip != null,
                            fileName = if (matchArsip != null) "[e-File] ${matchArsip.fileName}" else "",
                            fileSize = matchArsip?.size ?: "",
                            uriString = matchArsip?.uriString ?: "",
                            driveFileId = matchArsip?.driveFileId ?: "",
                            driveUrl = matchArsip?.driveUrl ?: ""
                        )
                    }
                    val usulan = UsulanLayanan(
                        kodeUsulan = kode,
                        tanggal = todayStr,
                        nip = p.nip,
                        nama = p.nama,
                        jenis = ev.jenis,
                        status = "Menunggu Verifikasi",
                        catatan = fullCatatan,
                        autoGenerated = true,
                        slots = slots
                    )
                    newUsulanList += usulan
                    dupKeys += kActive
                    dupKeys += kTarget

                    if (ready.config.enableEmail && NotificationDispatcher.isValidEmail(p.email) && remainingQuota > 0) {
                        val subject = "[SIASN] Usulan Otomatis ${ev.jenis} - ${p.nama} ($kode)"
                        val emailBody = SiasnEngine.buildSimulasiEmailBody(usulan, ready.config, ev.targetDate, ev.sisaHari)
                        val gasReady = ready.config.gasEnabled && ready.config.gasWebAppUrl.isNotBlank()
                        val deliveryStatus = if (gasReady) {
                            val sendRes = notificationDispatcher.sendEmailViaGas(
                                webAppUrl = ready.config.gasWebAppUrl,
                                secret = ready.config.gasSecretKey,
                                toEmail = p.email,
                                subject = subject,
                                body = emailBody
                            )
                            if (sendRes.ok) {
                                remainingQuota--
                                "[TERKIRIM NYATA]"
                            } else {
                                "[GAGAL KIRIM: ${sendRes.message}]"
                            }
                        } else {
                            "[ARSIP LOG — Aktifkan Konektor GAS untuk kirim email nyata]"
                        }
                        notifLogs += LogAktivitas(
                            kategori = "NOTIF_EMAIL",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = subject,
                            subjudul = "Kepada: ${p.email} • $deliveryStatus",
                            detail = emailBody,
                            refId = kode,
                            nip = p.nip
                        )
                    }
                }
            }

            if (newUsulanList.isNotEmpty()) {
                val batchRes = repository.createLayananBatch(newUsulanList, targetUid = workspaceUid())
                if (batchRes.isFailure) {
                    _isBusy.value = false
                    _toastMessage.value = "Gagal menyimpan usulan otomatis: ${batchRes.exceptionOrNull()?.localizedMessage}"
                    return@launch
                }
                if (ready.config.enableTelegram && ready.config.botToken.isNotBlank() && ready.config.chatId.isNotBlank()) {
                    val teleBody = SiasnEngine.buildTelegramNotifText(newUsulanList)
                    val teleRes = notificationDispatcher.sendTelegramMessage(
                        botToken = ready.config.botToken,
                        chatId = ready.config.chatId,
                        text = teleBody
                    )
                    val statusTag = if (teleRes.ok) "TERKIRIM NYATA" else "GAGAL: ${teleRes.message}"
                    notifLogs += LogAktivitas(
                        kategori = "NOTIF_TELEGRAM",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = "USULAN OTOMATIS SIASN (${newUsulanList.size} Baru)",
                        subjudul = "Chat ID: ${ready.config.chatId} • $statusTag",
                        detail = teleBody
                    )
                }
                if (remainingQuota != ready.config.emailQuota && isOwnerWorkspace()) {
                    repository.updateWorkspaceConfig(mapOf("emailQuota" to remainingQuota))
                }
            }

            val allLogs = recoveryLogs + notifLogs
            if (allLogs.isNotEmpty()) {
                repository.appendLogs(allLogs, targetUid = workspaceUid())
            }
            _isBusy.value = false

            _toastMessage.value = if (newUsulanList.isNotEmpty()) {
                "${newUsulanList.size} usulan otomatis dibuat & notifikasi diproses!"
            } else {
                "Semua jadwal KP, Kontrak PPPK, KGB, Pensiun BUP & SLKS sudah sinkron."
            }
            if (newUsulanList.isNotEmpty() || expiredHukdisPegawai.isNotEmpty()) {
                scheduleAutoPushGas()
            }
        }
    }

    fun savePegawai(pegawai: PegawaiAsn, isNew: Boolean) {
        if (pegawai.nip.trim().length !in 8..30 || pegawai.nama.trim().length !in 2..150) {
            _toastMessage.value = "NIP (min 8 karakter) dan Nama lengkap (min 2 karakter) wajib diisi."
            return
        }
        if (pegawai.jabatan.trim().length < 2 || pegawai.unitKerja.trim().length < 2) {
            _toastMessage.value = "Jabatan dan Unit Kerja (masing-masing min 2 karakter) wajib diisi."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertPegawai(pegawai, isNew, targetUid = workspaceUid())
            if (res.isSuccess) {
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "SECURITY",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = if (isNew) "Tambah Data ASN" else "Perbarui Data ASN",
                            subjudul = pegawai.nama,
                            detail = "${pegawai.nip} • ${pegawai.status} ${pegawai.golongan} (${pegawai.jabatan})",
                            nip = pegawai.nip
                        )
                    ),
                    targetUid = workspaceUid()
                )
                _toastMessage.value = if (isNew) "Pegawai ${pegawai.status} baru berhasil ditambahkan." else "Data pegawai diperbarui."
                scheduleAutoPushGas()
            } else {
                _toastMessage.value = "Gagal menyimpan data ASN: ${res.exceptionOrNull()?.localizedMessage}"
            }
            _isBusy.value = false
        }
    }

    fun updatePegawaiPhoto(pegawai: PegawaiAsn, photoBase64: String) {
        viewModelScope.launch {
            val updated = pegawai.copy(photoBase64 = photoBase64.take(65000))
            repository.upsertPegawai(updated, isNew = false, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = if (photoBase64.isBlank()) "Foto profil dihapus." else "Foto profil resmi ${pegawai.nama} diperbarui."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan foto profil: ${it.localizedMessage}"
            }
        }
    }

    fun addSkpRecord(pegawai: PegawaiAsn, record: SkpRecord) {
        val cleanYear = record.tahun.trim()
        if (cleanYear.length != 4) {
            _toastMessage.value = "Tahun SKP harus 4 digit (contoh: 2026)."
            return
        }
        val merged = (listOf(record.copy(tahun = cleanYear)) + pegawai.skpHistory.filterNot { it.tahun == cleanYear })
            .sortedByDescending { it.tahun }
        val latestPredikat = merged.firstOrNull()?.predikat ?: pegawai.predikatSkp
        val updated = pegawai.copy(
            skpHistory = merged,
            predikatSkp = latestPredikat
        )
        savePegawai(updated, isNew = false)
    }

    fun saveMasterLists(units: List<String>, jabatans: List<String>) {
        if (!isOwnerWorkspace()) {
            _toastMessage.value = "Master Unit Kerja & Jabatan hanya dapat diubah oleh Admin Pemilik Workspace."
            return
        }
        val cleanUnits = units.map { it.trim() }.filter { it.length >= 2 }.distinctBy { it.lowercase(Locale.US) }.sorted().take(100)
        val cleanJabatans = jabatans.map { it.trim() }.filter { it.length >= 2 }.distinctBy { it.lowercase(Locale.US) }.sorted().take(150)
        viewModelScope.launch {
            repository.updateWorkspaceConfig(
                mapOf(
                    "masterUnitKerja" to cleanUnits,
                    "masterJabatan" to cleanJabatans
                )
            ).onSuccess {
                _toastMessage.value = "Master Unit Kerja (${cleanUnits.size}) & Jabatan (${cleanJabatans.size}) disimpan."
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan master struktur: ${it.localizedMessage}"
            }
        }
    }

    fun savePresensi(record: PresensiRecord) {
        if (record.nip.isBlank() || record.bulanKey.length < 7) {
            _toastMessage.value = "Pilih pegawai dan periode bulan (YYYY-MM) terlebih dahulu."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.upsertPresensi(record, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Rekap presensi & TPP ${record.nama} (${record.bulanKey}) tersimpan."
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan presensi: ${it.localizedMessage}"
            }
            _isBusy.value = false
        }
    }

    fun deletePresensi(record: PresensiRecord) {
        val docId = record.id.ifBlank { "${record.bulanKey}_${record.nip}" }
        viewModelScope.launch {
            repository.deletePresensi(docId, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Catatan presensi ${record.nama} (${record.bulanKey}) dihapus."
            }.onFailure {
                _toastMessage.value = "Gagal menghapus presensi: ${it.localizedMessage}"
            }
        }
    }

    fun inviteTeamMember(email: String, displayName: String, role: PortalRole, linkedNip: String) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        if (!isOwnerWorkspace()) {
            _toastMessage.value = "Hanya Admin Pemilik Workspace yang dapat mengundang anggota tim."
            return
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (!NotificationDispatcher.isValidEmail(cleanEmail)) {
            _toastMessage.value = "Masukkan alamat email Google yang valid."
            return
        }
        if (cleanEmail == currentUserEmail) {
            _toastMessage.value = "Email Anda sudah menjadi Admin Pemilik Workspace ini."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val nowText = SiasnEngine.nowTimestampText()
            val newMember = WorkspaceMember(
                email = cleanEmail,
                displayName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") },
                role = role.name,
                linkedNip = linkedNip.trim(),
                active = true,
                invitedAt = nowText
            )
            val updatedMembers = (ready.config.members.filterNot { it.email.equals(cleanEmail, ignoreCase = true) } + newMember)
                .take(50)
            val updatedEmails = updatedMembers.map { it.email.trim().lowercase(Locale.US) }.distinct().take(50)

            val cfgRes = repository.updateWorkspaceConfig(
                mapOf(
                    "memberEmails" to updatedEmails,
                    "members" to updatedMembers.map { it.toMap() }
                )
            )
            if (cfgRes.isFailure) {
                _isBusy.value = false
                _toastMessage.value = "Gagal memperbarui daftar anggota: ${cfgRes.exceptionOrNull()?.localizedMessage}"
                return@launch
            }
            val invRes = repository.upsertWorkspaceInvite(
                WorkspaceInvite(
                    workspaceOwnerUid = uid,
                    instansiName = ready.config.namaInstansi,
                    memberEmail = cleanEmail,
                    displayName = newMember.displayName,
                    role = role.name,
                    linkedNip = linkedNip.trim(),
                    invitedByEmail = currentUserEmail,
                    active = true
                )
            )
            if (invRes.isSuccess) {
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "SECURITY",
                            waktu = nowText,
                            judul = "Undang Anggota Tim Instansi",
                            subjudul = "$cleanEmail • ${role.label}",
                            detail = "Akses ruang kerja diberikan kepada ${newMember.displayName} ($cleanEmail) sebagai ${role.label}."
                        )
                    ),
                    targetUid = workspaceUid()
                )
                _toastMessage.value = "Undangan RBAC aktif untuk $cleanEmail (${role.label})."
            } else {
                _toastMessage.value = "Gagal membuat undangan RBAC: ${invRes.exceptionOrNull()?.localizedMessage}"
            }
            _isBusy.value = false
        }
    }

    fun removeTeamMember(email: String) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        if (!isOwnerWorkspace()) {
            _toastMessage.value = "Hanya Admin Pemilik Workspace yang dapat mencabut akses anggota."
            return
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        viewModelScope.launch {
            _isBusy.value = true
            val updatedMembers = ready.config.members.filterNot { it.email.equals(cleanEmail, ignoreCase = true) }
            val updatedEmails = updatedMembers.map { it.email.trim().lowercase(Locale.US) }.distinct()
            repository.updateWorkspaceConfig(
                mapOf(
                    "memberEmails" to updatedEmails,
                    "members" to updatedMembers.map { it.toMap() }
                )
            )
            repository.deleteWorkspaceInvite(cleanEmail)
            repository.appendLogs(
                listOf(
                    LogAktivitas(
                        kategori = "SECURITY",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = "Cabut Akses Tim Instansi",
                        subjudul = cleanEmail,
                        detail = "Akses multi-akun untuk $cleanEmail telah dicabut oleh Admin Pemilik."
                    )
                ),
                targetUid = workspaceUid()
            )
            _isBusy.value = false
            _toastMessage.value = "Akses $cleanEmail telah dicabut."
        }
    }

    fun deletePegawai(pegawai: PegawaiAsn) {
        viewModelScope.launch {
            val docId = pegawai.id.ifBlank { pegawai.nip }
            val res = repository.deletePegawai(docId, targetUid = workspaceUid())
            res.onSuccess {
                _selectedProfileNip.value = null
                _toastMessage.value = "Data ${pegawai.nama} berhasil dihapus."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menghapus data ASN."
            }
        }
    }

    fun importPegawaiCsv(rawCsv: String) {
        val parsed = SiasnEngine.parseImportCsv(rawCsv)
        if (parsed.isEmpty()) {
            _toastMessage.value = "Tidak ada baris CSV valid ditemukan. Periksa format kolom."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertPegawaiBatch(parsed, targetUid = workspaceUid())
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Import massal berhasil: ${parsed.size} data ASN diproses."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal import CSV: ${it.localizedMessage}"
            }
        }
    }

    fun addPendidikanToPegawai(pegawai: PegawaiAsn, jenjang: String, prodi: String, tahun: String) {
        if (prodi.isBlank()) return
        val updated = pegawai.copy(
            pendidikanTerakhir = jenjang,
            pendidikanList = listOf(PendidikanItem(jenjang, prodi.trim(), tahun.trim())) + pegawai.pendidikanList
        )
        savePegawai(updated, isNew = false)
    }

    fun addArsipToPegawai(
        pegawai: PegawaiAsn,
        jenis: String,
        fileName: String,
        size: String,
        mimeType: String,
        uriString: String,
        fileBytes: ByteArray? = null
    ) {
        val ready = dataState.value as? SiasnDataState.Ready
        val gasActive = ready != null &&
            ready.config.gasEnabled &&
            ready.config.gasWebAppUrl.isNotBlank()

        viewModelScope.launch {
            val timestamp = SiasnEngine.nowTimestampText()
            var driveFileId = ""
            var driveUrl = ""
            var feedbackIsError = false
            var toastText = "Arsip \"$fileName\" tersimpan lokal. Aktifkan Konektor Apps Script untuk unggah otomatis ke Google Drive."

            if (gasActive && fileBytes != null && fileBytes.isNotEmpty()) {
                _arsipDriveFeedback.value = null
                _isUploadingArsip.value = true
                _isBusy.value = true
                val uploadRes = gasApiClient.uploadArsipToDrive(
                    webAppUrl = ready.config.gasWebAppUrl,
                    secret = ready.config.gasSecretKey,
                    nip = pegawai.nip,
                    namaPegawai = pegawai.nama,
                    jenis = jenis,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileBytes = fileBytes
                )
                _isUploadingArsip.value = false
                _isBusy.value = false

                if (uploadRes.ok) {
                    driveFileId = uploadRes.fileId
                    driveUrl = uploadRes.fileUrl
                    toastText = "Berkas \"$fileName\" berhasil diunggah ke Google Drive!"
                    repository.appendLogs(
                        listOf(
                            LogAktivitas(
                                kategori = "AUDIT_SYNC",
                                waktu = timestamp,
                                judul = "Unggah e-File DMS ke Google Drive",
                                subjudul = "${pegawai.nama} • $jenis",
                                detail = "Berkas $fileName ($size) tersimpan otomatis di Google Drive${if (uploadRes.folderName.isNotBlank()) " folder ${uploadRes.folderName}" else ""}.",
                                nip = pegawai.nip
                            )
                        ),
                        targetUid = workspaceUid()
                    )
                } else {
                    feedbackIsError = true
                    toastText = "Tersimpan lokal (Upload Drive gagal: ${uploadRes.message})"
                }
            } else if (gasActive && fileBytes == null) {
                feedbackIsError = true
                toastText = "Tersimpan lokal (file melebihi 10 MB atau tidak dapat dibaca untuk upload Drive)."
            }

            val latestPeg = (dataState.value as? SiasnDataState.Ready)
                ?.pegawai
                ?.firstOrNull { it.nip == pegawai.nip }
                ?: pegawai
            val newItem = ArsipItem(
                jenis = jenis,
                fileName = fileName,
                size = size,
                mimeType = mimeType,
                uriString = uriString,
                driveFileId = driveFileId,
                driveUrl = driveUrl,
                uploadedAt = timestamp
            )
            val updated = latestPeg.copy(
                arsipList = listOf(newItem) + latestPeg.arsipList
            )
            repository.upsertPegawai(updated, isNew = false, targetUid = workspaceUid()).onSuccess {
                _arsipDriveFeedback.value = ArsipDriveFeedback(isError = feedbackIsError, message = toastText)
                _toastMessage.value = toastText
                scheduleAutoPushGas()
            }.onFailure { err ->
                val msg = "Gagal menyimpan catatan arsip: ${err.localizedMessage}"
                _arsipDriveFeedback.value = ArsipDriveFeedback(isError = true, message = msg)
                _toastMessage.value = msg
            }
        }
    }

    fun retryUploadArsipToDrive(pegawai: PegawaiAsn, arsip: ArsipItem, fileBytes: ByteArray?) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        if (!ready.config.gasEnabled || ready.config.gasWebAppUrl.isBlank()) {
            val msg = "Aktifkan Konektor Apps Script terlebih dahulu untuk unggah ke Google Drive."
            _arsipDriveFeedback.value = ArsipDriveFeedback(isError = true, message = msg)
            _toastMessage.value = msg
            return
        }
        if (fileBytes == null || fileBytes.isEmpty()) {
            val msg = "File lokal tidak lagi dapat diakses atau melebihi 10 MB. Pilih ulang berkas."
            _arsipDriveFeedback.value = ArsipDriveFeedback(isError = true, message = msg)
            _toastMessage.value = msg
            return
        }
        viewModelScope.launch {
            _arsipDriveFeedback.value = null
            _isUploadingArsip.value = true
            _isBusy.value = true
            val uploadRes = gasApiClient.uploadArsipToDrive(
                webAppUrl = ready.config.gasWebAppUrl,
                secret = ready.config.gasSecretKey,
                nip = pegawai.nip,
                namaPegawai = pegawai.nama,
                jenis = arsip.jenis,
                fileName = arsip.fileName,
                mimeType = arsip.mimeType,
                fileBytes = fileBytes
            )
            _isUploadingArsip.value = false
            _isBusy.value = false

            if (!uploadRes.ok) {
                val msg = "Gagal unggah ke Google Drive: ${uploadRes.message}"
                _arsipDriveFeedback.value = ArsipDriveFeedback(isError = true, message = msg)
                _toastMessage.value = msg
                return@launch
            }

            val timestamp = SiasnEngine.nowTimestampText()
            val latestPeg = (dataState.value as? SiasnDataState.Ready)
                ?.pegawai
                ?.firstOrNull { it.nip == pegawai.nip }
                ?: pegawai
            var replaced = false
            val updatedList = latestPeg.arsipList.map { item ->
                if (!replaced && item == arsip) {
                    replaced = true
                    item.copy(
                        driveFileId = uploadRes.fileId,
                        driveUrl = uploadRes.fileUrl,
                        uploadedAt = timestamp
                    )
                } else {
                    item
                }
            }
            repository.upsertPegawai(latestPeg.copy(arsipList = updatedList), isNew = false, targetUid = workspaceUid()).onSuccess {
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "AUDIT_SYNC",
                            waktu = timestamp,
                            judul = "Unggah e-File DMS ke Google Drive",
                            subjudul = "${pegawai.nama} • ${arsip.jenis}",
                            detail = "Berkas ${arsip.fileName} (${arsip.size}) berhasil diunggah ke Google Drive.",
                            nip = pegawai.nip
                        )
                    ),
                    targetUid = workspaceUid()
                )
                val msg = "Berkas \"${arsip.fileName}\" berhasil diunggah ke Google Drive!"
                _arsipDriveFeedback.value = ArsipDriveFeedback(isError = false, message = msg)
                _toastMessage.value = msg
                scheduleAutoPushGas()
            }.onFailure { err ->
                val msg = "Gagal memperbarui tautan Drive: ${err.localizedMessage}"
                _arsipDriveFeedback.value = ArsipDriveFeedback(isError = true, message = msg)
                _toastMessage.value = msg
            }
        }
    }

    fun deleteArsipFromPegawai(pegawai: PegawaiAsn, arsip: ArsipItem, forceLocalOnly: Boolean = false) {
        val ready = dataState.value as? SiasnDataState.Ready
        val gasActive = ready != null &&
            ready.config.gasEnabled &&
            ready.config.gasWebAppUrl.isNotBlank()
        val targetDriveFileId = arsip.driveFileId.trim()
            .ifBlank { GasApiClient.extractGoogleDriveFileId(arsip.driveUrl) }
        val hasDriveCopy = targetDriveFileId.isNotBlank() || GasApiClient.isSafeGoogleDriveUrl(arsip.driveUrl)

        viewModelScope.launch {
            _arsipDriveFeedback.value = null
            var deletedOnDrive = false

            if (!forceLocalOnly && gasActive && hasDriveCopy) {
                _isUploadingArsip.value = true
                _isBusy.value = true
                val delRes = gasApiClient.deleteArsipFromDrive(
                    webAppUrl = ready.config.gasWebAppUrl,
                    secret = ready.config.gasSecretKey,
                    fileId = targetDriveFileId,
                    nip = pegawai.nip,
                    namaPegawai = pegawai.nama,
                    jenis = arsip.jenis,
                    fileName = arsip.fileName
                )
                _isUploadingArsip.value = false
                _isBusy.value = false

                if (delRes.ok) {
                    deletedOnDrive = true
                } else {
                    val errMsg = "Gagal menghapus berkas di Google Drive: ${delRes.message}"
                    _arsipDriveFeedback.value = ArsipDriveFeedback(
                        isError = true,
                        message = errMsg,
                        failedDeleteArsip = arsip
                    )
                    _toastMessage.value = errMsg
                    return@launch
                }
            }

            val latestPeg = (dataState.value as? SiasnDataState.Ready)
                ?.pegawai
                ?.firstOrNull { it.nip == pegawai.nip }
                ?: pegawai
            var removed = false
            val remaining = latestPeg.arsipList.filter { item ->
                if (!removed && item == arsip) {
                    removed = true
                    false
                } else {
                    true
                }
            }
            repository.upsertPegawai(latestPeg.copy(arsipList = remaining), isNew = false, targetUid = workspaceUid()).onSuccess {
                if (deletedOnDrive) {
                    repository.appendLogs(
                        listOf(
                            LogAktivitas(
                                kategori = "AUDIT_SYNC",
                                waktu = SiasnEngine.nowTimestampText(),
                                judul = "Hapus e-File DMS di Google Drive",
                                subjudul = "${pegawai.nama} • ${arsip.jenis}",
                                detail = "Berkas ${arsip.fileName} dihapus dari aplikasi dan dipindahkan ke Sampah Google Drive.",
                                nip = pegawai.nip
                            )
                        ),
                        targetUid = workspaceUid()
                    )
                    val msg = "Arsip \"${arsip.fileName}\" dihapus dari aplikasi & dipindahkan ke Sampah Google Drive."
                    _arsipDriveFeedback.value = ArsipDriveFeedback(isError = false, message = msg)
                    _toastMessage.value = msg
                } else {
                    val msg = if (forceLocalOnly && hasDriveCopy) {
                        "Arsip \"${arsip.fileName}\" dihapus hanya dari aplikasi (file di Drive tidak diubah)."
                    } else {
                        "Arsip \"${arsip.fileName}\" dihapus dari daftar e-File."
                    }
                    _arsipDriveFeedback.value = ArsipDriveFeedback(isError = false, message = msg)
                    _toastMessage.value = msg
                }
                scheduleAutoPushGas()
            }.onFailure { err ->
                val msg = "Gagal menghapus arsip: ${err.localizedMessage}"
                _arsipDriveFeedback.value = ArsipDriveFeedback(isError = true, message = msg)
                _toastMessage.value = msg
            }
        }
    }

    fun submitPdm(
        pegawai: PegawaiAsn,
        category: String,
        diklatNama: String,
        diklatJp: Int,
        diklatTahun: String,
        kelHubungan: String,
        kelNama: String,
        kelTglLahir: String
    ) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        val role = ready.effectiveRole
        viewModelScope.launch {
            if (role == PortalRole.Admin) {
                val updated = if (category == "diklat") {
                    pegawai.copy(
                        diklatList = listOf(DiklatItem(diklatNama.trim(), diklatJp.coerceAtLeast(1), diklatTahun)) + pegawai.diklatList,
                        jpDiklat = pegawai.jpDiklat + diklatJp.coerceAtLeast(1)
                    )
                } else {
                    pegawai.copy(
                        keluargaList = pegawai.keluargaList + KeluargaItem(kelHubungan, kelNama.trim(), kelTglLahir)
                    )
                }
                repository.upsertPegawai(updated, isNew = false, targetUid = workspaceUid()).onSuccess {
                    _toastMessage.value = "PDM langsung diterapkan ke Master ASN."
                    scheduleAutoPushGas()
                }.onFailure {
                    _toastMessage.value = "Gagal menerapkan PDM: ${it.localizedMessage}"
                }
            } else {
                val yr = Calendar.getInstance().get(Calendar.YEAR)
                val maxNum = ready.layanan.maxOfOrNull { Regex("(\\d+)$").find(it.kodeUsulan)?.value?.toIntOrNull() ?: 0 } ?: 0
                val kode = "USL-$yr-${String.format(Locale.US, "%03d", maxNum + 1)}"
                val (summary, jsonStr) = if (category == "diklat") {
                    "PDM Diklat: $diklatNama (+$diklatJp JP)" to
                        JSONObject().apply {
                            put("nama", diklatNama.trim())
                            put("jp", diklatJp.coerceAtLeast(1))
                            put("tahun", diklatTahun)
                        }.toString()
                } else {
                    "PDM Keluarga (KP4): $kelHubungan — $kelNama" to
                        JSONObject().apply {
                            put("hubungan", kelHubungan)
                            put("nama", kelNama.trim())
                            put("tglLahir", kelTglLahir)
                        }.toString()
                }
                val usulan = UsulanLayanan(
                    kodeUsulan = kode,
                    tanggal = SiasnEngine.todayYmd(),
                    nip = pegawai.nip,
                    nama = pegawai.nama,
                    jenis = "Peremajaan Data Mandiri (PDM)",
                    status = "Menunggu Verifikasi",
                    catatan = summary,
                    pdmCategory = category,
                    pdmSummary = summary,
                    pdmJson = jsonStr,
                    slots = listOf(SlotBerkas("Bukti Sertifikat / Akta / Dokumen Pendukung", true, "Lampiran_PDM.pdf", "420 KB"))
                )
                repository.createLayanan(usulan, targetUid = workspaceUid()).onSuccess {
                    _toastMessage.value = "Usulan PDM ($kode) dikirim ke antrean Verifikator."
                    scheduleAutoPushGas()
                }.onFailure {
                    _toastMessage.value = "Gagal mengajukan PDM: ${it.localizedMessage}"
                }
            }
        }
    }

    fun submitUsulanBaru(
        pegawai: PegawaiAsn,
        jenis: String,
        catatan: String,
        slots: List<SlotBerkas>,
        cutiMulai: String = "",
        cutiSelesai: String = "",
        cutiHariKerja: Int = 0,
        mutasiUnitTujuan: String = "",
        mutasiJabatanTujuan: String = ""
    ) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        viewModelScope.launch {
            val yr = Calendar.getInstance().get(Calendar.YEAR)
            val maxNum = ready.layanan.maxOfOrNull { Regex("(\\d+)$").find(it.kodeUsulan)?.value?.toIntOrNull() ?: 0 } ?: 0
            val kode = "USL-$yr-${String.format(Locale.US, "%03d", maxNum + 1)}"
            val usulan = UsulanLayanan(
                kodeUsulan = kode,
                tanggal = SiasnEngine.todayYmd(),
                nip = pegawai.nip,
                nama = pegawai.nama,
                jenis = jenis,
                status = "Menunggu Verifikasi",
                catatan = catatan.ifBlank { "Pengajuan layanan $jenis oleh ${pegawai.nama}" },
                autoGenerated = false,
                slots = slots,
                cutiMulai = cutiMulai,
                cutiSelesai = cutiSelesai,
                cutiHariKerja = cutiHariKerja,
                mutasiUnitTujuan = mutasiUnitTujuan,
                mutasiJabatanTujuan = mutasiJabatanTujuan
            )
            val res = repository.createLayanan(usulan, targetUid = workspaceUid())
            res.onSuccess {
                _toastMessage.value = "Usulan $kode berhasil diajukan."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal mengajukan usulan: ${it.localizedMessage}"
            }
        }
    }

    fun submitRevisiBtl(usulan: UsulanLayanan, updatedSlots: List<SlotBerkas>, catatanRevisi: String) {
        viewModelScope.launch {
            val docId = usulan.id.ifBlank { usulan.kodeUsulan }
            val res = repository.updateLayananFields(
                docId,
                mapOf(
                    "slots" to updatedSlots.map { it.toMap() },
                    "status" to "Menunggu Verifikasi",
                    "catatan" to "[Revisi BTL] ${catatanRevisi.trim()}"
                ),
                targetUid = workspaceUid()
            )
            res.onSuccess {
                _toastMessage.value = "Revisi berkas ${usulan.kodeUsulan} dikirim ulang ke Verifikator."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal mengirim revisi BTL."
            }
        }
    }

    fun verifikasiUsulan(
        usulan: UsulanLayanan,
        statusBaru: String,
        catatanBaru: String,
        durasiKontrakTahun: Int = 5
    ) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val docId = usulan.id.ifBlank { usulan.kodeUsulan }
            val res = repository.updateLayananFields(
                docId,
                mapOf(
                    "status" to statusBaru,
                    "catatan" to catatanBaru.trim()
                ),
                targetUid = workspaceUid()
            )
            if (res.isFailure) {
                _isBusy.value = false
                _toastMessage.value = "Gagal memperbarui status usulan."
                return@launch
            }

            val extraLogs = mutableListOf<LogAktivitas>()
            var syncMsg = ""
            if (statusBaru == "Pertek Terbit") {
                val peg = ready.pegawai.firstOrNull { it.nip == usulan.nip }
                if (peg != null) {
                    val outcome = SiasnEngine.computeMasterSyncChanges(
                        usulan = usulan,
                        pegawai = peg,
                        existingLogs = ready.logs,
                        durasiKontrakTahun = durasiKontrakTahun
                    )
                    if (outcome.updatedPegawai != null) {
                        repository.upsertPegawai(outcome.updatedPegawai, isNew = false, targetUid = workspaceUid())
                        syncMsg = " • Sync Master: ${outcome.auditSummary}"
                        extraLogs += LogAktivitas(
                            kategori = "AUDIT_SYNC",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Sync Master ${usulan.jenis}",
                            subjudul = usulan.nama,
                            detail = outcome.auditSummary,
                            refId = usulan.kodeUsulan,
                            nip = usulan.nip
                        )
                    }
                }
            }

            if (statusBaru in listOf("BTL (Berkas Tidak Lengkap)", "Pertek Terbit", "Ditolak")) {
                val peg = ready.pegawai.firstOrNull { it.nip == usulan.nip }
                val gasReady = ready.config.gasEnabled && ready.config.gasWebAppUrl.isNotBlank()
                if (ready.config.enableEmail && peg != null && NotificationDispatcher.isValidEmail(peg.email)) {
                    val subject = "[SIASN] Status ${usulan.jenis} (${usulan.kodeUsulan}) -> $statusBaru"
                    val emailBody = buildString {
                        appendLine("Yth. ${peg.nama} (NIP ${peg.nip}),")
                        appendLine()
                        appendLine("Status usulan layanan Anda telah diperbarui:")
                        appendLine("- Kode Usulan: ${usulan.kodeUsulan}")
                        appendLine("- Jenis Layanan: ${usulan.jenis}")
                        appendLine("- Status Baru: $statusBaru")
                        appendLine("- Catatan: ${catatanBaru.ifBlank { "-" }}")
                        appendLine()
                        append("Salam,\n${ready.config.namaInstansi}")
                    }
                    val statusTag = if (gasReady && ready.config.emailQuota > 0) {
                        val resEmail = notificationDispatcher.sendEmailViaGas(
                            webAppUrl = ready.config.gasWebAppUrl,
                            secret = ready.config.gasSecretKey,
                            toEmail = peg.email,
                            subject = subject,
                            body = emailBody
                        )
                        if (resEmail.ok) {
                            if (isOwnerWorkspace()) {
                                repository.updateWorkspaceConfig(mapOf("emailQuota" to (ready.config.emailQuota - 1).coerceAtLeast(0)))
                            }
                            "TERKIRIM NYATA"
                        } else {
                            "GAGAL: ${resEmail.message}"
                        }
                    } else {
                        "ARSIP LOG"
                    }
                    extraLogs += LogAktivitas(
                        kategori = "NOTIF_EMAIL",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = subject,
                        subjudul = "Kepada: ${peg.email} • $statusTag",
                        detail = emailBody,
                        refId = usulan.kodeUsulan,
                        nip = usulan.nip
                    )
                }
                if (ready.config.enableTelegram && ready.config.botToken.isNotBlank() && ready.config.chatId.isNotBlank()) {
                    val teleText = "[SIASN INSTANSI] UPDATE STATUS: $statusBaru\n" +
                        "Usulan: ${usulan.kodeUsulan} — ${usulan.jenis}\n" +
                        "ASN: ${usulan.nama} (${usulan.nip})\n" +
                        "Catatan: ${catatanBaru.ifBlank { "-" }}"
                    val teleRes = notificationDispatcher.sendTelegramMessage(
                        botToken = ready.config.botToken,
                        chatId = ready.config.chatId,
                        text = teleText
                    )
                    val tag = if (teleRes.ok) "TERKIRIM NYATA" else "GAGAL: ${teleRes.message}"
                    extraLogs += LogAktivitas(
                        kategori = "NOTIF_TELEGRAM",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = "UPDATE STATUS: $statusBaru",
                        subjudul = "${usulan.nama} (${usulan.kodeUsulan}) • $tag",
                        detail = teleText,
                        refId = usulan.kodeUsulan,
                        nip = usulan.nip
                    )
                }
            }

            if (extraLogs.isNotEmpty()) repository.appendLogs(extraLogs, targetUid = workspaceUid())
            _isBusy.value = false
            _toastMessage.value = "Status ${usulan.kodeUsulan} diubah menjadi $statusBaru$syncMsg"
            scheduleAutoPushGas()
        }
    }

    fun terbitkanSkPdf(
        usulan: UsulanLayanan,
        nomorSk: String,
        tmtBerlaku: String,
        catatanSk: String,
        passphraseInput: String
    ): Boolean {
        val ready = dataState.value as? SiasnDataState.Ready ?: return false
        if (nomorSk.trim().length < 3 || tmtBerlaku.trim().length < 8) {
            _toastMessage.value = "Nomor SK dan TMT Berlaku (YYYY-MM-DD) wajib diisi."
            return false
        }
        if (passphraseInput != ready.config.passphraseTte) {
            _toastMessage.value = "Passphrase TTE tidak valid! Default: ${ready.config.passphraseTte}"
            return false
        }
        viewModelScope.launch {
            _isBusy.value = true
            val docId = usulan.id.ifBlank { usulan.kodeUsulan }
            val today = SiasnEngine.todayYmd()
            val updateRes = repository.updateLayananFields(
                docId,
                mapOf(
                    "status" to "Pertek Terbit",
                    "nomorSk" to nomorSk.trim().take(100),
                    "tmtBerlaku" to tmtBerlaku.trim().take(20),
                    "catatanSk" to catatanSk.trim().take(2000),
                    "tanggalCetak" to today
                ),
                targetUid = workspaceUid()
            )
            if (updateRes.isFailure) {
                _isBusy.value = false
                _toastMessage.value = "Gagal menerbitkan SK: ${updateRes.exceptionOrNull()?.localizedMessage}"
                return@launch
            }
            val peg = ready.pegawai.firstOrNull { it.nip == usulan.nip }
            val logs = mutableListOf(
                LogAktivitas(
                    kategori = "SECURITY",
                    waktu = SiasnEngine.nowTimestampText(),
                    judul = "Penandatanganan TTE SK",
                    subjudul = nomorSk,
                    detail = "SK ${usulan.jenis} (${usulan.kodeUsulan}) disahkan TTE oleh ${ready.config.namaPejabat}",
                    refId = usulan.kodeUsulan,
                    nip = usulan.nip
                )
            )
            if (peg != null) {
                val outcome = SiasnEngine.computeMasterSyncChanges(
                    usulan = usulan,
                    pegawai = peg,
                    existingLogs = ready.logs,
                    tmtBerlakuInput = tmtBerlaku
                )
                if (outcome.updatedPegawai != null) {
                    repository.upsertPegawai(outcome.updatedPegawai, isNew = false, targetUid = workspaceUid())
                    logs += LogAktivitas(
                        kategori = "AUDIT_SYNC",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = "Sync Master SK TTE",
                        subjudul = peg.nama,
                        detail = outcome.auditSummary,
                        refId = usulan.kodeUsulan,
                        nip = peg.nip
                    )
                }
                if (ready.config.enableEmail && NotificationDispatcher.isValidEmail(peg.email) &&
                    ready.config.gasEnabled && ready.config.gasWebAppUrl.isNotBlank() && ready.config.emailQuota > 0
                ) {
                    val subject = "[SIASN] SK TTE Terbit: $nomorSk (${usulan.jenis})"
                    val body = "Yth. ${peg.nama},\n\nDokumen ${usulan.jenis} Anda telah disahkan secara elektronik (TTE) dengan Nomor SK $nomorSk (TMT ${SiasnEngine.formatIndoLong(tmtBerlaku)}).\n\nSalam,\n${ready.config.namaInstansi}"
                    val resEmail = notificationDispatcher.sendEmailViaGas(
                        webAppUrl = ready.config.gasWebAppUrl,
                        secret = ready.config.gasSecretKey,
                        toEmail = peg.email,
                        subject = subject,
                        body = body
                    )
                    if (resEmail.ok && isOwnerWorkspace()) {
                        repository.updateWorkspaceConfig(mapOf("emailQuota" to (ready.config.emailQuota - 1).coerceAtLeast(0)))
                    }
                    logs += LogAktivitas(
                        kategori = "NOTIF_EMAIL",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = subject,
                        subjudul = "Kepada: ${peg.email} • ${if (resEmail.ok) "TERKIRIM NYATA" else "GAGAL: ${resEmail.message}"}",
                        detail = body,
                        refId = usulan.kodeUsulan,
                        nip = peg.nip
                    )
                }
            }
            if (ready.config.enableTelegram && ready.config.botToken.isNotBlank() && ready.config.chatId.isNotBlank()) {
                val teleText = "[SIASN INSTANSI] SK TTE DITERBITKAN\n" +
                    "Nomor SK: $nomorSk\n" +
                    "ASN: ${usulan.nama} (${usulan.nip})\n" +
                    "Layanan: ${usulan.jenis}\n" +
                    "TMT: ${SiasnEngine.formatIndoLong(tmtBerlaku)}"
                val teleRes = notificationDispatcher.sendTelegramMessage(
                    botToken = ready.config.botToken,
                    chatId = ready.config.chatId,
                    text = teleText
                )
                logs += LogAktivitas(
                    kategori = "NOTIF_TELEGRAM",
                    waktu = SiasnEngine.nowTimestampText(),
                    judul = "SK TTE TERBIT: $nomorSk",
                    subjudul = "${usulan.nama} • ${if (teleRes.ok) "TERKIRIM NYATA" else "GAGAL: ${teleRes.message}"}",
                    detail = teleText,
                    refId = usulan.kodeUsulan,
                    nip = usulan.nip
                )
            }
            repository.appendLogs(logs, targetUid = workspaceUid())
            _isBusy.value = false
            _toastMessage.value = "SK TTE $nomorSk berhasil diterbitkan!"
            scheduleAutoPushGas()
        }
        return true
    }

    fun batchVerifikasiProsesBkn() {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        val ids = _selectedBatchIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            var count = 0
            ready.layanan.filter { it.kodeUsulan in ids }.forEach { u ->
                val docId = u.id.ifBlank { u.kodeUsulan }
                repository.updateLayananFields(
                    docId,
                    mapOf(
                        "status" to "Proses BKN",
                        "catatan" to "${u.catatan} [Batch Verifikasi -> Proses BKN]"
                    ),
                    targetUid = workspaceUid()
                )
                count++
            }
            _selectedBatchIds.value = emptySet()
            _isBusy.value = false
            _toastMessage.value = "$count usulan diperbarui massal ke Proses BKN."
            if (count > 0) scheduleAutoPushGas()
        }
    }

    fun batchTerbitkanSkKgb(passphraseInput: String) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        if (passphraseInput != ready.config.passphraseTte) {
            _toastMessage.value = "Passphrase TTE tidak cocok."
            return
        }
        val ids = _selectedBatchIds.value
        val targets = ready.layanan.filter { it.kodeUsulan in ids && it.jenis == "Kenaikan Gaji Berkala (KGB)" }
        if (targets.isEmpty()) {
            _toastMessage.value = "Pilih minimal 1 usulan KGB untuk penerbitan SK massal."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val existingIssued = ready.layanan.count { it.nomorSk.isNotBlank() }
            val today = SiasnEngine.todayYmd()
            val logs = mutableListOf<LogAktivitas>()
            val updatedPegawaiList = mutableListOf<PegawaiAsn>()
            targets.forEachIndexed { idx, u ->
                val nomor = SiasnEngine.generateNextNomorSk(u.jenis, existingIssued + idx, ready.pltList.size)
                val tmt = SiasnEngine.ekstrakJatuhTempo(u.catatan).ifBlank { today }
                val docId = u.id.ifBlank { u.kodeUsulan }
                repository.updateLayananFields(
                    docId,
                    mapOf(
                        "status" to "Pertek Terbit",
                        "nomorSk" to nomor,
                        "tmtBerlaku" to tmt,
                        "catatanSk" to "Penetapan KGB Massal via TTE Elektronik",
                        "tanggalCetak" to today
                    ),
                    targetUid = workspaceUid()
                )
                val peg = ready.pegawai.firstOrNull { it.nip == u.nip }
                if (peg != null) {
                    val outcome = SiasnEngine.computeMasterSyncChanges(u, peg, ready.logs + logs, tmt)
                    if (outcome.updatedPegawai != null) {
                        updatedPegawaiList += outcome.updatedPegawai
                        logs += LogAktivitas(
                            kategori = "AUDIT_SYNC",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Batch SK KGB TTE",
                            subjudul = peg.nama,
                            detail = outcome.auditSummary,
                            refId = u.kodeUsulan,
                            nip = peg.nip
                        )
                    }
                }
            }
            if (updatedPegawaiList.isNotEmpty()) repository.upsertPegawaiBatch(updatedPegawaiList, targetUid = workspaceUid())
            if (logs.isNotEmpty()) repository.appendLogs(logs, targetUid = workspaceUid())
            _selectedBatchIds.value = emptySet()
            _isBusy.value = false
            _toastMessage.value = "${targets.size} SK KGB Massal berhasil diterbitkan & Sync Master!"
            scheduleAutoPushGas()
        }
    }

    fun deleteUsulan(usulan: UsulanLayanan) {
        viewModelScope.launch {
            val docId = usulan.id.ifBlank { usulan.kodeUsulan }
            repository.deleteLayanan(docId, targetUid = workspaceUid()).onSuccess {
                _selectedBatchIds.value = _selectedBatchIds.value - usulan.kodeUsulan
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "SECURITY",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Hapus Usulan Layanan",
                            subjudul = usulan.kodeUsulan,
                            detail = "Usulan ${usulan.jenis} atas nama ${usulan.nama} (${usulan.nip}) dihapus dari daftar.",
                            refId = usulan.kodeUsulan,
                            nip = usulan.nip
                        )
                    ),
                    targetUid = workspaceUid()
                )
                _toastMessage.value = "Usulan ${usulan.kodeUsulan} berhasil dihapus."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menghapus usulan: ${it.localizedMessage}"
            }
        }
    }

    fun batchDeleteUsulan() {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        val ids = _selectedBatchIds.value
        val targets = ready.layanan.filter { it.kodeUsulan in ids }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val docIds = targets.map { it.id.ifBlank { it.kodeUsulan } }
            repository.deleteLayananBatch(docIds, targetUid = workspaceUid()).onSuccess {
                _selectedBatchIds.value = emptySet()
                val previewCodes = targets.take(5).joinToString(", ") { it.kodeUsulan }
                val suffix = if (targets.size > 5) " dan ${targets.size - 5} lainnya" else ""
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "SECURITY",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Hapus Massal Usulan",
                            subjudul = "${targets.size} usulan",
                            detail = "Menghapus ${targets.size} usulan layanan ($previewCodes$suffix)."
                        )
                    ),
                    targetUid = workspaceUid()
                )
                _toastMessage.value = "${targets.size} usulan berhasil dihapus."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menghapus usulan terpilih: ${it.localizedMessage}"
            }
            _isBusy.value = false
        }
    }

    fun deleteLog(log: LogAktivitas) {
        if (log.id.isBlank()) {
            _toastMessage.value = "ID catatan riwayat tidak ditemukan."
            return
        }
        viewModelScope.launch {
            repository.deleteLog(log.id, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Riwayat \"${log.judul}\" berhasil dihapus."
            }.onFailure {
                _toastMessage.value = "Gagal menghapus riwayat: ${it.localizedMessage}"
            }
        }
    }

    fun deleteLogsBatch(logs: List<LogAktivitas>, tabLabel: String) {
        val docIds = logs.map { it.id }.filter { it.isNotBlank() }
        if (docIds.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteLogsBatch(docIds, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "${docIds.size} riwayat $tabLabel berhasil dibersihkan."
            }.onFailure {
                _toastMessage.value = "Gagal membersihkan riwayat: ${it.localizedMessage}"
            }
            _isBusy.value = false
        }
    }

    fun logBiometricEvent(judul: String, detail: String) {
        viewModelScope.launch {
            repository.appendLogs(
                listOf(
                    LogAktivitas(
                        kategori = "SECURITY",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = judul,
                        subjudul = "BiometricPrompt",
                        detail = detail
                    )
                ),
                targetUid = workspaceUid()
            )
        }
    }

    fun addFormasiBezeting(unitKerja: String, jabatan: String, kelasJabatan: Int, kebutuhanAbk: Int) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        if (unitKerja.trim().length < 2 || jabatan.trim().length < 2) {
            _toastMessage.value = "Unit Kerja dan Nama Jabatan (min 2 karakter) wajib diisi."
            return
        }
        viewModelScope.launch {
            val maxNum = ready.bezeting.maxOfOrNull {
                Regex("(\\d+)$").find(it.kodeFormasi)?.value?.toIntOrNull() ?: 0
            } ?: 0
            val kode = "BZ-${String.format(Locale.US, "%02d", maxNum + 1)}"
            val item = FormasiBezeting(
                kodeFormasi = kode,
                unitKerja = unitKerja.trim(),
                jabatan = jabatan.trim(),
                kelasJabatan = kelasJabatan.coerceIn(1, 17),
                kebutuhanAbk = kebutuhanAbk.coerceIn(1, 500)
            )
            repository.addBezeting(item, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Formasi $kode ditambahkan ke Peta Jabatan."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan formasi: ${it.localizedMessage}"
            }
        }
    }

    fun deleteBezeting(item: FormasiBezeting) {
        viewModelScope.launch {
            repository.deleteBezeting(item.id.ifBlank { item.kodeFormasi }, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Formasi ${item.kodeFormasi} dihapus."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menghapus formasi: ${it.localizedMessage}"
            }
        }
    }

    fun addPenugasanPlt(
        jenisTugas: String,
        pegawai: PegawaiAsn,
        formasi: FormasiBezeting,
        tmtMulai: String,
        tmtSelesai: String
    ) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        viewModelScope.launch {
            val existingSprints = ready.pltList.map { it.nomorSprint }.toSet()
            val issued = ready.layanan.count { it.nomorSk.isNotBlank() }
            var offset = ready.pltList.size
            var nomor = SiasnEngine.generateNextNomorSk(jenisTugas, issued, offset)
            while (nomor in existingSprints) {
                offset++
                nomor = SiasnEngine.generateNextNomorSk(jenisTugas, issued, offset)
            }
            val plt = PenugasanPlt(
                nomorSprint = nomor,
                jenisTugas = jenisTugas,
                nip = pegawai.nip,
                nama = pegawai.nama,
                golongan = pegawai.golongan,
                jabatanDefinitif = pegawai.jabatan,
                jabatanRangkap = formasi.jabatan,
                unitKerjaRangkap = formasi.unitKerja,
                tmtMulai = tmtMulai.trim(),
                tmtSelesai = tmtSelesai.trim()
            )
            repository.addPlt(plt, targetUid = workspaceUid()).onSuccess {
                repository.appendLogs(
                    listOf(
                        LogAktivitas(
                            kategori = "SECURITY",
                            waktu = SiasnEngine.nowTimestampText(),
                            judul = "Terbit Sprint $jenisTugas",
                            subjudul = nomor,
                            detail = "${pegawai.nama} ditunjuk sebagai $jenisTugas ${formasi.jabatan} (${formasi.unitKerja})",
                            nip = pegawai.nip
                        )
                    ),
                    targetUid = workspaceUid()
                )
                _toastMessage.value = "Sprint $nomor diterbitkan!"
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menerbitkan Sprint Plt./Plh.: ${it.localizedMessage}"
            }
        }
    }

    fun deletePlt(plt: PenugasanPlt) {
        viewModelScope.launch {
            repository.deletePlt(plt.id.ifBlank { plt.nomorSprint }, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Penugasan ${plt.nomorSprint} dicabut."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal mencabut penugasan: ${it.localizedMessage}"
            }
        }
    }

    fun addHoliday(tanggal: String, nama: String) {
        if (tanggal.trim().length < 8 || nama.trim().length < 2) {
            _toastMessage.value = "Tanggal (YYYY-MM-DD) dan nama libur (min 2 karakter) wajib diisi."
            return
        }
        viewModelScope.launch {
            repository.addHoliday(HariLibur(tanggal = tanggal.trim(), nama = nama.trim()), targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Hari libur ${tanggal.trim()} ditambahkan."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menambah hari libur: ${it.localizedMessage}"
            }
        }
    }

    fun deleteHoliday(holiday: HariLibur) {
        viewModelScope.launch {
            repository.deleteHoliday(holiday.id.ifBlank { holiday.tanggal }, targetUid = workspaceUid()).onSuccess {
                _toastMessage.value = "Hari libur ${holiday.tanggal} dihapus."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menghapus hari libur: ${it.localizedMessage}"
            }
        }
    }

    fun saveTemplateConfig(
        namaInstansi: String,
        alamatInstansi: String,
        namaPejabat: String,
        jabatanPejabat: String,
        nipPejabat: String,
        kotaPenetapan: String,
        passphraseTte: String,
        teksPembuka: String,
        teksPenutup: String
    ) {
        if (!isOwnerWorkspace()) {
            _toastMessage.value = "Pengaturan template SK hanya dapat diubah oleh pemilik workspace."
            return
        }
        if (namaInstansi.trim().length < 2 || namaPejabat.trim().length < 2 || passphraseTte.trim().length < 4) {
            _toastMessage.value = "Nama instansi, pejabat, dan passphrase (min 4 karakter) wajib diisi."
            return
        }
        viewModelScope.launch {
            repository.updateWorkspaceConfig(
                mapOf(
                    "namaInstansi" to namaInstansi.trim().take(200),
                    "alamatInstansi" to alamatInstansi.trim().take(300),
                    "namaPejabat" to namaPejabat.trim().take(150),
                    "jabatanPejabat" to jabatanPejabat.trim().take(200),
                    "nipPejabat" to nipPejabat.trim().take(30),
                    "kotaPenetapan" to kotaPenetapan.trim().take(80),
                    "passphraseTte" to passphraseTte.trim().take(64),
                    "teksPembuka" to teksPembuka.trim().take(2000),
                    "teksPenutup" to teksPenutup.trim().take(2000)
                )
            ).onSuccess {
                _toastMessage.value = "Konfigurasi Template & Pejabat SK tersimpan."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan template SK: ${it.localizedMessage}"
            }
        }
    }

    fun saveNotifConfig(
        enableEmail: Boolean,
        enableTelegram: Boolean,
        botToken: String,
        chatId: String,
        portalUrl: String,
        sendRealTest: Boolean = false,
        testEmailTo: String = ""
    ) {
        if (!isOwnerWorkspace()) {
            _toastMessage.value = "Pengaturan notifikasi hanya dapat diubah oleh pemilik workspace."
            return
        }
        val ready = dataState.value as? SiasnDataState.Ready
        val cleanToken = botToken.trim().take(200)
        val cleanChatId = chatId.trim().take(100)
        val cleanPortal = portalUrl.trim().take(300)

        viewModelScope.launch {
            _isBusy.value = true
            _notifTestFeedback.value = null
            val saveRes = repository.updateWorkspaceConfig(
                mapOf(
                    "enableEmail" to enableEmail,
                    "enableTelegram" to enableTelegram,
                    "botToken" to cleanToken,
                    "chatId" to cleanChatId,
                    "portalUrl" to cleanPortal
                )
            )
            if (saveRes.isFailure) {
                _isBusy.value = false
                _toastMessage.value = "Gagal menyimpan pengaturan notifikasi: ${saveRes.exceptionOrNull()?.localizedMessage}"
                return@launch
            }

            if (!sendRealTest) {
                _isBusy.value = false
                _toastMessage.value = "Pengaturan Email & Telegram disimpan."
                return@launch
            }

            val feedbackLines = mutableListOf<String>()
            val logs = mutableListOf<LogAktivitas>()
            val instansi = ready?.config?.namaInstansi ?: "SNIPERS (System Information Personel)"

            if (enableTelegram) {
                val teleMsg = "[TES NYATA SNIPERS]\n" +
                    "Koneksi Bot Telegram aktif untuk $instansi.\n" +
                    "Waktu: ${SiasnEngine.nowTimestampText()}"
                val teleRes = notificationDispatcher.sendTelegramMessage(cleanToken, cleanChatId, teleMsg)
                feedbackLines += if (teleRes.ok) "Telegram: Terkirim nyata" else "Telegram: Gagal (${teleRes.message})"
                logs += LogAktivitas(
                    kategori = "NOTIF_TELEGRAM",
                    waktu = SiasnEngine.nowTimestampText(),
                    judul = if (teleRes.ok) "TES NYATA TELEGRAM BERHASIL" else "TES NYATA TELEGRAM GAGAL",
                    subjudul = "Chat ID: ${cleanChatId.ifBlank { "-" }}",
                    detail = teleRes.message
                )
            }

            if (enableEmail) {
                val targetEmail = testEmailTo.trim().ifBlank {
                    ready?.pegawai?.firstOrNull { NotificationDispatcher.isValidEmail(it.email) }?.email.orEmpty()
                }
                val gasUrl = ready?.config?.gasWebAppUrl.orEmpty()
                val gasSecret = ready?.config?.gasSecretKey.orEmpty()
                if (targetEmail.isBlank()) {
                    feedbackLines += "Email: Gagal (Isi alamat Email Tujuan Tes terlebih dahulu)"
                } else {
                    val emailRes = notificationDispatcher.sendEmailViaGas(
                        webAppUrl = gasUrl,
                        secret = gasSecret,
                        toEmail = targetEmail,
                        subject = "[SNIPERS] Tes Pengiriman Email Nyata",
                        body = "Halo,\n\nIni adalah email pengujian nyata dari aplikasi SNIPERS — System Information Personel ($instansi) pada ${SiasnEngine.nowTimestampText()}.\n\nKoneksi MailApp Apps Script berjalan normal."
                    )
                    if (emailRes.ok && ready != null) {
                        repository.updateWorkspaceConfig(mapOf("emailQuota" to (ready.config.emailQuota - 1).coerceAtLeast(0)))
                    }
                    feedbackLines += if (emailRes.ok) "Email ($targetEmail): Terkirim nyata" else "Email: Gagal (${emailRes.message})"
                    logs += LogAktivitas(
                        kategori = "NOTIF_EMAIL",
                        waktu = SiasnEngine.nowTimestampText(),
                        judul = if (emailRes.ok) "TES NYATA EMAIL BERHASIL" else "TES NYATA EMAIL GAGAL",
                        subjudul = "Kepada: $targetEmail",
                        detail = emailRes.message
                    )
                }
            }

            if (!enableEmail && !enableTelegram) {
                feedbackLines += "Aktifkan minimal satu kanal (Email atau Telegram) untuk mengirim tes nyata."
            }

            if (logs.isNotEmpty()) repository.appendLogs(logs)
            _isBusy.value = false
            val summary = feedbackLines.joinToString("\n")
            _notifTestFeedback.value = summary
            _toastMessage.value = feedbackLines.joinToString(" • ")
        }
    }

    fun saveGasConfig(enabled: Boolean, webAppUrl: String, secretKey: String) {
        if (!isOwnerWorkspace()) {
            _toastMessage.value = "Konektor Google Sheets hanya dapat diubah oleh pemilik workspace."
            return
        }
        val cleanUrl = webAppUrl.trim().take(400)
        val cleanSecret = secretKey.trim().take(120)
        viewModelScope.launch {
            repository.updateWorkspaceConfig(
                mapOf(
                    "gasEnabled" to enabled,
                    "gasWebAppUrl" to cleanUrl,
                    "gasSecretKey" to cleanSecret
                )
            ).onSuccess {
                _toastMessage.value = if (enabled && cleanUrl.isNotBlank()) {
                    "Konfigurasi GAS disimpan. Auto-sync Spreadsheet aktif!"
                } else {
                    "Konfigurasi Konektor API GAS disimpan."
                }
                if (enabled && cleanUrl.isNotBlank()) {
                    scheduleAutoPushGas(overrideUrl = cleanUrl, overrideSecret = cleanSecret, forceEnabled = true)
                }
            }.onFailure {
                _toastMessage.value = "Gagal menyimpan konfigurasi GAS: ${it.localizedMessage}"
            }
        }
    }

    fun pingGas(webAppUrl: String, secretKey: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = gasApiClient.ping(webAppUrl, secretKey)
            _isBusy.value = false
            _toastMessage.value = res.message
        }
    }

    fun pushToGas(webAppUrl: String, secretKey: String) {
        val ready = dataState.value as? SiasnDataState.Ready ?: return
        viewModelScope.launch {
            gasSyncMutex.withLock {
                _isBusy.value = true
                _isGasSyncing.value = true
                val res = gasApiClient.syncFullState(
                    webAppUrl, secretKey,
                    ready.pegawai, ready.layanan, ready.bezeting, ready.pltList, ready.holidays, ready.config
                )
                _isGasSyncing.value = false
                _isBusy.value = false
                if (res.ok) {
                    val ts = SiasnEngine.nowTimestampText()
                    _lastGasSyncInfo.value = "Tersinkron manual • $ts"
                    _gasServerLogs.value = (listOf("$ts • MANUAL_PUSH (${ready.pegawai.size} ASN, ${ready.layanan.size} Usulan)") + _gasServerLogs.value).take(20)
                } else {
                    _lastGasSyncInfo.value = "Gagal push: ${res.message}"
                }
                _toastMessage.value = res.message
            }
        }
    }

    fun pullFromGas(webAppUrl: String, secretKey: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = gasApiClient.getAllData(webAppUrl, secretKey)
            if (res.ok) {
                _gasServerLogs.value = res.syncLogs
                val ready = dataState.value as? SiasnDataState.Ready
                repository.restoreFullSnapshot(
                    pegawai = res.pegawai.ifEmpty { ready?.pegawai.orEmpty() },
                    layanan = res.layanan.ifEmpty { ready?.layanan.orEmpty() },
                    bezeting = res.bezeting.ifEmpty { ready?.bezeting.orEmpty() },
                    pltList = res.pltList.ifEmpty { ready?.pltList.orEmpty() },
                    holidays = res.holidays.ifEmpty { ready?.holidays.orEmpty() },
                    configUpdates = null
                )
                _lastGasSyncInfo.value = "Tarik data berhasil • ${SiasnEngine.nowTimestampText()}"
            }
            _isBusy.value = false
            _toastMessage.value = res.message
        }
    }

    fun triggerGasCron(webAppUrl: String, secretKey: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = gasApiClient.triggerAutoScan(webAppUrl, secretKey)
            _isBusy.value = false
            _toastMessage.value = res.message
            if (res.ok) pullFromGas(webAppUrl, secretKey)
        }
    }

    private fun scheduleAutoPushGas(
        overrideUrl: String? = null,
        overrideSecret: String? = null,
        forceEnabled: Boolean = false
    ) {
        autoGasSyncJob?.cancel()
        autoGasSyncJob = viewModelScope.launch {
            // Debounce agar snapshot Firestore terbaru sudah diterima & perubahan beruntun digabung
            delay(900L)
            val ready = dataState.value as? SiasnDataState.Ready ?: return@launch
            val enabled = forceEnabled || ready.config.gasEnabled
            val url = (overrideUrl ?: ready.config.gasWebAppUrl).trim()
            val secret = (overrideSecret ?: ready.config.gasSecretKey).trim()
            if (!enabled || url.isBlank()) return@launch

            gasSyncMutex.withLock {
                _isGasSyncing.value = true
                val latest = dataState.value as? SiasnDataState.Ready ?: ready
                val res = gasApiClient.syncFullState(
                    url, secret,
                    latest.pegawai, latest.layanan, latest.bezeting, latest.pltList, latest.holidays, latest.config
                )
                _isGasSyncing.value = false
                val ts = SiasnEngine.nowTimestampText()
                if (res.ok) {
                    _lastGasSyncInfo.value = "Auto-sync berhasil • $ts"
                    _gasServerLogs.value = (listOf("$ts • AUTO_SYNC (${latest.pegawai.size} ASN, ${latest.layanan.size} Usulan)") + _gasServerLogs.value).take(20)
                    _toastMessage.value = "Otomatis tersinkron ke Google Sheets."
                } else {
                    _lastGasSyncInfo.value = "Auto-sync gagal • ${res.message}"
                    _toastMessage.value = "Auto-sync Spreadsheet gagal: ${res.message}"
                }
            }
        }
    }

    fun restoreFromJson(rawJson: String) {
        val parsed = SiasnEngine.parseBackupJson(rawJson)
        if (parsed == null) {
            _toastMessage.value = "File JSON backup tidak valid."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.restoreFullSnapshot(
                parsed.pegawai,
                parsed.layanan,
                parsed.bezeting,
                parsed.pltList,
                parsed.holidays,
                parsed.configUpdates
            )
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Restore JSON berhasil (${parsed.pegawai.size} ASN, ${parsed.layanan.size} Usulan)."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal restore snapshot: ${it.localizedMessage}"
            }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.resetDemoData()
            _selectedBatchIds.value = emptySet()
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.value = "Data demo SNIPERS berhasil dipulihkan."
                scheduleAutoPushGas()
            }.onFailure {
                _toastMessage.value = "Gagal mereset data: ${it.localizedMessage}"
            }
        }
    }
}

class SiasnViewModelFactory(
    private val uid: String,
    private val repository: SiasnRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SiasnViewModel(uid = uid, repository = repository) as T
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
