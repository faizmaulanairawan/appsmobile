package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GasPullResult(
    val ok: Boolean,
    val message: String,
    val pegawai: List<PegawaiAsn> = emptyList(),
    val layanan: List<UsulanLayanan> = emptyList(),
    val bezeting: List<FormasiBezeting> = emptyList(),
    val pltList: List<PenugasanPlt> = emptyList(),
    val holidays: List<HariLibur> = emptyList(),
    val syncLogs: List<String> = emptyList()
)

data class GasSimpleResult(
    val ok: Boolean,
    val message: String,
    val syncLogs: List<String> = emptyList()
)

data class GasDriveUploadResult(
    val ok: Boolean,
    val message: String,
    val fileId: String = "",
    val fileUrl: String = "",
    val folderName: String = ""
)

class GasApiClient {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val uploadClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "text/plain; charset=utf-8".toMediaType()

    suspend fun ping(webAppUrl: String, secret: String): GasSimpleResult = withContext(Dispatchers.IO) {
        if (webAppUrl.isBlank()) return@withContext GasSimpleResult(false, "URL Web App GAS belum diisi.")
        try {
            val sep = if (webAppUrl.contains("?")) "&" else "?"
            val enc = URLEncoder.encode(secret, "UTF-8")
            val req = Request.Builder()
                .url("${webAppUrl.trim()}${sep}action=ping&secret=$enc")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext GasSimpleResult(false, "HTTP ${resp.code}: Gagal menghubungi Web App GAS.")
                }
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    GasSimpleResult(true, json.optString("message", "Koneksi Web App GAS aktif!"))
                } else {
                    GasSimpleResult(false, json.optString("error", "Secret Key tidak cocok atau endpoint menolak."))
                }
            }
        } catch (e: Exception) {
            GasSimpleResult(false, "Gagal terhubung ke GAS: ${e.localizedMessage ?: "Jaringan error"}")
        }
    }

    suspend fun syncFullState(
        webAppUrl: String,
        secret: String,
        pegawai: List<PegawaiAsn>,
        layanan: List<UsulanLayanan>,
        bezeting: List<FormasiBezeting>,
        pltList: List<PenugasanPlt>,
        holidays: List<HariLibur>,
        config: WorkspaceConfig
    ): GasSimpleResult = withContext(Dispatchers.IO) {
        if (webAppUrl.isBlank()) return@withContext GasSimpleResult(false, "URL Web App GAS belum diisi.")
        try {
            val payload = JSONObject().apply {
                put("action", "syncFullState")
                put("secret", secret)
                put("pegawai", JSONArray(pegawai.map { SiasnJsonCodec.pegawaiToJson(it) }))
                put("layanan", JSONArray(layanan.map { SiasnJsonCodec.layananToJson(it) }))
                put("bezeting", JSONArray(bezeting.map { SiasnJsonCodec.bezetingToJson(it) }))
                put("pltList", JSONArray(pltList.map { SiasnJsonCodec.pltToJson(it) }))
                put("holidays", JSONArray(holidays.map { SiasnJsonCodec.holidayToJson(it) }))
                put("config", SiasnJsonCodec.configToJson(config))
            }
            val req = Request.Builder()
                .url(webAppUrl.trim())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext GasSimpleResult(false, "HTTP ${resp.code} saat push ke Google Sheets.")
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                if (json?.optBoolean("ok", false) == true) {
                    GasSimpleResult(true, json.optString("message", "Data berhasil dikirim ke Google Sheets!"))
                } else {
                    GasSimpleResult(false, json?.optString("error") ?: "Gagal push ke Google Sheets.")
                }
            }
        } catch (e: Exception) {
            GasSimpleResult(false, "Gagal push ke GAS: ${e.localizedMessage ?: "Jaringan error"}")
        }
    }

    suspend fun getAllData(webAppUrl: String, secret: String): GasPullResult = withContext(Dispatchers.IO) {
        if (webAppUrl.isBlank()) return@withContext GasPullResult(false, "URL Web App GAS belum diisi.")
        try {
            val sep = if (webAppUrl.contains("?")) "&" else "?"
            val enc = URLEncoder.encode(secret, "UTF-8")
            val req = Request.Builder()
                .url("${webAppUrl.trim()}${sep}action=getAllData&secret=$enc")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext GasPullResult(false, "HTTP ${resp.code} saat menarik data dari GAS.")
                }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    return@withContext GasPullResult(false, json.optString("error", "Gagal menarik data dari Google Sheets."))
                }
                val pegawai = SiasnJsonCodec.parsePegawaiArray(json.optJSONArray("pegawai"))
                val layanan = SiasnJsonCodec.parseLayananArray(json.optJSONArray("layanan"))
                val bezeting = SiasnJsonCodec.parseBezetingArray(json.optJSONArray("bezeting"))
                val plt = SiasnJsonCodec.parsePltArray(json.optJSONArray("pltList"))
                val holidays = SiasnJsonCodec.parseHolidayArray(json.optJSONArray("holidays"))
                val syncLogsArr = json.optJSONArray("syncLogs")
                val syncLogs = buildList {
                    if (syncLogsArr != null) {
                        for (i in 0 until syncLogsArr.length()) {
                            val obj = syncLogsArr.optJSONObject(i)
                            if (obj != null) {
                                add("${obj.optString("waktu")} • ${obj.optString("aksi")} (${obj.optString("ringkasan")})")
                            }
                        }
                    }
                }
                GasPullResult(
                    ok = true,
                    message = "Berhasil menarik ${pegawai.size} ASN & ${layanan.size} Usulan dari Google Sheets!",
                    pegawai = pegawai,
                    layanan = layanan,
                    bezeting = bezeting,
                    pltList = plt,
                    holidays = holidays,
                    syncLogs = syncLogs
                )
            }
        } catch (e: Exception) {
            GasPullResult(false, "Gagal terhubung ke Web App GAS: ${e.localizedMessage ?: "Jaringan error"}")
        }
    }

    suspend fun triggerAutoScan(webAppUrl: String, secret: String): GasSimpleResult = withContext(Dispatchers.IO) {
        if (webAppUrl.isBlank()) return@withContext GasSimpleResult(false, "URL Web App GAS belum diisi.")
        try {
            val payload = JSONObject().apply {
                put("action", "triggerAutoScan")
                put("secret", secret)
            }
            val req = Request.Builder()
                .url(webAppUrl.trim())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext GasSimpleResult(false, "HTTP ${resp.code} saat memicu Cron Server GAS.")
                }
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    val resObj = json.optJSONObject("result")
                    val created = resObj?.optInt("created", 0) ?: 0
                    val emailSent = resObj?.optInt("emailSent", 0) ?: 0
                    GasSimpleResult(true, "Cron Server GAS selesai: $created usulan baru dibuat, $emailSent email terkirim.")
                } else {
                    GasSimpleResult(false, json.optString("error", "Gagal menjalankan cron server GAS."))
                }
            }
        } catch (e: Exception) {
            GasSimpleResult(false, "Gagal memicu cron server GAS: ${e.localizedMessage ?: "Jaringan error"}")
        }
    }

    suspend fun uploadArsipToDrive(
        webAppUrl: String,
        secret: String,
        nip: String,
        namaPegawai: String,
        jenis: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray
    ): GasDriveUploadResult = withContext(Dispatchers.IO) {
        val cleanUrl = webAppUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext GasDriveUploadResult(false, "URL Web App GAS belum diisi.")
        }
        if (!isSafeGasHttpsUrl(cleanUrl)) {
            return@withContext GasDriveUploadResult(false, "URL Web App GAS wajib menggunakan HTTPS yang valid (script.google.com).")
        }
        if (fileBytes.isEmpty()) {
            return@withContext GasDriveUploadResult(false, "Berkas kosong atau tidak dapat dibaca.")
        }
        if (fileBytes.size > MAX_DRIVE_UPLOAD_BYTES) {
            return@withContext GasDriveUploadResult(false, "Ukuran berkas melebihi batas maksimal 10 MB untuk unggah Apps Script.")
        }

        val safeFileName = sanitizeFileName(fileName)
        val safeNip = nip.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(30)
        val safeNama = namaPegawai.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
        val safeJenis = jenis.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60)
        val safeMime = mimeType.trim().ifBlank { "application/octet-stream" }.take(100)

        try {
            val base64Data = Base64.encodeToString(fileBytes, Base64.NO_WRAP)
            val payload = JSONObject().apply {
                put("action", "uploadDriveFile")
                put("secret", secret)
                put("nip", safeNip)
                put("namaPegawai", safeNama)
                put("jenis", safeJenis)
                put("fileName", safeFileName)
                put("mimeType", safeMime)
                put("base64Data", base64Data)
            }
            val req = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            uploadClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext GasDriveUploadResult(
                        false,
                        "HTTP ${resp.code} saat mengunggah berkas ke Google Drive."
                    )
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: return@withContext GasDriveUploadResult(
                        false,
                        "Respon Apps Script tidak valid. Pastikan Web App di-deploy ulang dengan izin Drive."
                    )
                if (json.optBoolean("ok", false)) {
                    val fileId = json.optString("fileId").trim().take(120)
                    val rawFileUrl = json.optString("fileUrl").trim().take(500)
                    val safeDriveUrl = if (isSafeGoogleDriveUrl(rawFileUrl)) {
                        rawFileUrl
                    } else if (fileId.isNotBlank()) {
                        "https://drive.google.com/file/d/$fileId/view"
                    } else {
                        ""
                    }
                    val folderName = json.optString("folderName").trim().take(120)
                    GasDriveUploadResult(
                        ok = true,
                        message = json.optString("message", "Berkas berhasil diunggah ke Google Drive!"),
                        fileId = fileId,
                        fileUrl = safeDriveUrl,
                        folderName = folderName
                    )
                } else {
                    val errText = json.optString("error", "Apps Script menolak unggahan.")
                    val hint = if (errText.contains("action", ignoreCase = true) || errText.contains("unknown", ignoreCase = true)) {
                        " Salin & deploy ulang skrip Drive terbaru di menu Konektor Apps Script."
                    } else {
                        ""
                    }
                    GasDriveUploadResult(false, errText + hint)
                }
            }
        } catch (e: Exception) {
            GasDriveUploadResult(
                false,
                "Gagal unggah ke Google Drive: ${e.localizedMessage ?: "Jaringan error"}"
            )
        }
    }

    suspend fun deleteArsipFromDrive(
        webAppUrl: String,
        secret: String,
        fileId: String,
        nip: String = "",
        namaPegawai: String = "",
        jenis: String = "",
        fileName: String = ""
    ): GasSimpleResult = withContext(Dispatchers.IO) {
        val cleanUrl = webAppUrl.trim()
        val safeFileId = fileId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(120)
        val safeNip = nip.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(30)
        val safeNama = namaPegawai.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
        val safeJenis = jenis.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60)
        val safeFileName = if (fileName.isNotBlank()) sanitizeFileName(fileName) else ""

        if (cleanUrl.isBlank()) {
            return@withContext GasSimpleResult(false, "URL Web App GAS belum diisi.")
        }
        if (!isSafeGasHttpsUrl(cleanUrl)) {
            return@withContext GasSimpleResult(false, "URL Web App GAS wajib menggunakan HTTPS yang valid.")
        }
        if (safeFileId.isBlank() && safeFileName.isBlank()) {
            return@withContext GasSimpleResult(false, "ID atau nama berkas Google Drive tidak ditemukan.")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "deleteDriveFile")
                put("secret", secret)
                put("fileId", safeFileId)
                put("nip", safeNip)
                put("namaPegawai", safeNama)
                put("jenis", safeJenis)
                put("fileName", safeFileName)
            }
            val req = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext GasSimpleResult(false, "HTTP ${resp.code} saat menghapus berkas di Google Drive.")
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: return@withContext GasSimpleResult(
                        false,
                        "Respon Apps Script tidak valid saat menghapus berkas Drive. Pastikan Web App di-deploy versi baru."
                    )
                if (json.optBoolean("ok", false)) {
                    GasSimpleResult(true, json.optString("message", "Berkas di Google Drive dipindahkan ke Sampah."))
                } else {
                    val errText = json.optString("error", "Apps Script menolak penghapusan berkas Drive.")
                    val hint = if (errText.contains("action", ignoreCase = true) ||
                        errText.contains("tidak dikenal", ignoreCase = true) ||
                        errText.contains("unknown", ignoreCase = true)
                    ) {
                        " Tempel kode deleteDriveFile di doPost(e) lalu Deploy → Manage deployments → Edit → New version."
                    } else {
                        ""
                    }
                    GasSimpleResult(false, errText + hint)
                }
            }
        } catch (e: Exception) {
            GasSimpleResult(false, "Gagal menghapus di Google Drive: ${e.localizedMessage ?: "Jaringan error"}")
        }
    }

    companion object {
        const val MAX_DRIVE_UPLOAD_BYTES = 10 * 1024 * 1024 // 10 MB

        fun isSafeGasHttpsUrl(rawUrl: String): Boolean {
            val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase() ?: return false
            if (host == "localhost" || host == "127.0.0.1" || host.startsWith("10.") ||
                host.startsWith("192.168.") || host.startsWith("169.254.")
            ) return false
            return host.isNotBlank()
        }

        fun isSafeGoogleDriveUrl(rawUrl: String): Boolean {
            val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase() ?: return false
            return host == "drive.google.com" || host == "docs.google.com"
        }

        fun extractGoogleDriveFileId(rawUrl: String): String {
            if (!isSafeGoogleDriveUrl(rawUrl)) return ""
            val match = Regex("/d/([a-zA-Z0-9_\\-]{10,120})").find(rawUrl)
                ?: Regex("[?&]id=([a-zA-Z0-9_\\-]{10,120})").find(rawUrl)
            return match?.groupValues?.getOrNull(1).orEmpty()
        }

        fun sanitizeFileName(raw: String): String {
            val base = raw.trim().substringAfterLast('/').substringAfterLast('\\')
            val cleaned = base.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").trim()
            return cleaned.take(150).ifBlank { "Dokumen_ASN.pdf" }
        }

        val GAS_DRIVE_UPLOAD_SNIPPET = """
            // Tempel di dalam fungsi doPost(e) setelah pengecekan secret key:
            var _dmsPayload = JSON.parse(e.postData.contents);
            if (_dmsPayload.action === "uploadDriveFile") {
              var rootName = "SIASN_DMS_ASN";
              var rootIter = DriveApp.getFoldersByName(rootName);
              var rootFolder = rootIter.hasNext() ? rootIter.next() : DriveApp.createFolder(rootName);
              var subName = (_dmsPayload.nip || "ASN") + " - " + (_dmsPayload.namaPegawai || "Pegawai");
              var subIter = rootFolder.getFoldersByName(subName);
              var asnFolder = subIter.hasNext() ? subIter.next() : rootFolder.createFolder(subName);
              var bytes = Utilities.base64Decode(_dmsPayload.base64Data);
              var prefix = _dmsPayload.jenis ? "[" + _dmsPayload.jenis + "] " : "";
              var blob = Utilities.newBlob(bytes, _dmsPayload.mimeType || "application/octet-stream", prefix + (_dmsPayload.fileName || "Dokumen_ASN.pdf"));
              var file = asnFolder.createFile(blob);
              return ContentService.createTextOutput(JSON.stringify({
                ok: true,
                message: "Berkas tersimpan di Google Drive (" + subName + ")",
                fileId: file.getId(),
                fileUrl: file.getUrl(),
                folderName: subName
              })).setMimeType(ContentService.MimeType.JSON);
            }
            if (_dmsPayload.action === "deleteDriveFile") {
              var targetId = (_dmsPayload.fileId || "").trim();
              var trashedCount = 0;
              if (targetId) {
                try {
                  DriveApp.getFileById(targetId).setTrashed(true);
                  trashedCount++;
                } catch (idErr) {
                  var idMsg = String(idErr);
                  if (idMsg.indexOf("No item with the given ID") < 0 && idMsg.indexOf("not found") < 0) {
                    return ContentService.createTextOutput(JSON.stringify({
                      ok: false,
                      error: idMsg
                    })).setMimeType(ContentService.MimeType.JSON);
                  }
                }
              }
              if (trashedCount === 0 && _dmsPayload.fileName) {
                var rIter = DriveApp.getFoldersByName("SIASN_DMS_ASN");
                if (rIter.hasNext()) {
                  var rFolder = rIter.next();
                  var sName = (_dmsPayload.nip || "ASN") + " - " + (_dmsPayload.namaPegawai || "Pegawai");
                  var sIter = rFolder.getFoldersByName(sName);
                  if (sIter.hasNext()) {
                    var aFolder = sIter.next();
                    var pfx = _dmsPayload.jenis ? "[" + _dmsPayload.jenis + "] " : "";
                    var namesToTry = [pfx + _dmsPayload.fileName, _dmsPayload.fileName];
                    for (var i = 0; i < namesToTry.length; i++) {
                      var fIter = aFolder.getFilesByName(namesToTry[i]);
                      while (fIter.hasNext()) {
                        fIter.next().setTrashed(true);
                        trashedCount++;
                      }
                    }
                  }
                }
              }
              return ContentService.createTextOutput(JSON.stringify({
                ok: true,
                message: trashedCount > 0 ? "Berkas di Google Drive dipindahkan ke Sampah (" + trashedCount + ")." : "Berkas sudah tidak ada di Google Drive."
              })).setMimeType(ContentService.MimeType.JSON);
            }
            if (_dmsPayload.action === "sendEmail") {
              var toAddr = (_dmsPayload.to || "").trim();
              var subj = (_dmsPayload.subject || "[SNIPERS] Pemberitahuan").trim();
              var bodyTxt = (_dmsPayload.body || "").trim();
              if (!toAddr || toAddr.indexOf("@") < 1) {
                return ContentService.createTextOutput(JSON.stringify({
                  ok: false,
                  error: "Alamat email tujuan tidak valid."
                })).setMimeType(ContentService.MimeType.JSON);
              }
              MailApp.sendEmail({
                to: toAddr,
                subject: subj,
                body: bodyTxt
              });
              return ContentService.createTextOutput(JSON.stringify({
                ok: true,
                message: "Email berhasil dikirim ke " + toAddr
              })).setMimeType(ContentService.MimeType.JSON);
            }
        """.trimIndent()
    }
}

object SiasnJsonCodec {
    fun pegawaiToJson(p: PegawaiAsn): JSONObject = JSONObject().apply {
        put("nip", p.nip)
        put("nama", p.nama)
        put("status", p.status)
        put("golongan", p.golongan)
        put("jabatan", p.jabatan)
        put("unitKerja", p.unitKerja)
        put("tmtJabatan", p.tmtJabatan)
        put("email", p.email)
        put("tmtPangkat", p.tmtPangkat)
        put("tmtAkhirKontrak", p.tmtAkhirKontrak)
        put("tmtKgb", p.tmtKgb)
        put("bupUsia", p.bupUsia)
        put("durasiKontrakTahun", p.durasiKontrakTahun)
        put("kuotaCutiTahunan", p.kuotaCutiTahunan)
        put("mkgTahun", p.mkgTahun)
        put("statusAktif", p.statusAktif)
        put("jalurKp", p.jalurKp)
        put("pendidikanTerakhir", p.pendidikanTerakhir)
        put("predikatSkp", p.predikatSkp)
        put("angkaKredit", p.angkaKredit)
        put("targetAngkaKredit", p.targetAngkaKredit)
        put("jpDiklat", p.jpDiklat)
        put("hukdisAktif", p.hukdisAktif)
        put("hukdisTingkat", p.hukdisTingkat)
        put("hukdisTglSelesai", p.hukdisTglSelesai)
        put("hukdisKeterangan", p.hukdisKeterangan)
        put("photoBase64", p.photoBase64)
        put("skpHistory", JSONArray(p.skpHistory.map {
            JSONObject().apply {
                put("tahun", it.tahun)
                put("predikat", it.predikat)
                put("nilaiKinerja", it.nilaiKinerja)
                put("targetJp", it.targetJp)
                put("realisasiJp", it.realisasiJp)
                put("catatan", it.catatan)
            }
        }))
        put("pendidikanList", JSONArray(p.pendidikanList.map {
            JSONObject().apply { put("jenjang", it.jenjang); put("prodi", it.prodi); put("tahun", it.tahun) }
        }))
        put("diklatList", JSONArray(p.diklatList.map {
            JSONObject().apply { put("nama", it.nama); put("jp", it.jp); put("tahun", it.tahun) }
        }))
        put("keluargaList", JSONArray(p.keluargaList.map {
            JSONObject().apply { put("hubungan", it.hubungan); put("nama", it.nama); put("tglLahir", it.tglLahir) }
        }))
        put("arsipList", JSONArray(p.arsipList.map {
            JSONObject().apply {
                put("jenis", it.jenis)
                put("fileName", it.fileName)
                put("size", it.size)
                put("mimeType", it.mimeType)
                put("driveFileId", it.driveFileId)
                put("driveUrl", it.driveUrl)
                put("uploadedAt", it.uploadedAt)
            }
        }))
        put("riwayatKarier", JSONArray(p.riwayatKarier.map {
            JSONObject().apply { put("tanggal", it.tanggal); put("jenis", it.jenis); put("keterangan", it.keterangan) }
        }))
    }

    fun layananToJson(l: UsulanLayanan): JSONObject = JSONObject().apply {
        put("kodeUsulan", l.kodeUsulan)
        put("tanggal", l.tanggal)
        put("nip", l.nip)
        put("nama", l.nama)
        put("jenis", l.jenis)
        put("status", l.status)
        put("catatan", l.catatan)
        put("autoGenerated", l.autoGenerated)
        put("cutiMulai", l.cutiMulai)
        put("cutiSelesai", l.cutiSelesai)
        put("cutiHariKerja", l.cutiHariKerja)
        put("mutasiUnitTujuan", l.mutasiUnitTujuan)
        put("mutasiJabatanTujuan", l.mutasiJabatanTujuan)
        put("pdmCategory", l.pdmCategory)
        put("pdmSummary", l.pdmSummary)
        put("pdmJson", l.pdmJson)
        put("nomorSk", l.nomorSk)
        put("tmtBerlaku", l.tmtBerlaku)
        put("catatanSk", l.catatanSk)
        put("tanggalCetak", l.tanggalCetak)
        put("slots", JSONArray(l.slots.map {
            JSONObject().apply {
                put("label", it.label); put("uploaded", it.uploaded)
                put("fileName", it.fileName); put("fileSize", it.fileSize)
                put("driveFileId", it.driveFileId); put("driveUrl", it.driveUrl)
            }
        }))
    }

    fun bezetingToJson(b: FormasiBezeting): JSONObject = JSONObject().apply {
        put("kodeFormasi", b.kodeFormasi)
        put("unitKerja", b.unitKerja)
        put("jabatan", b.jabatan)
        put("kelasJabatan", b.kelasJabatan)
        put("kebutuhanAbk", b.kebutuhanAbk)
    }

    fun pltToJson(p: PenugasanPlt): JSONObject = JSONObject().apply {
        put("nomorSprint", p.nomorSprint)
        put("jenisTugas", p.jenisTugas)
        put("nip", p.nip)
        put("nama", p.nama)
        put("golongan", p.golongan)
        put("jabatanDefinitif", p.jabatanDefinitif)
        put("jabatanRangkap", p.jabatanRangkap)
        put("unitKerjaRangkap", p.unitKerjaRangkap)
        put("tmtMulai", p.tmtMulai)
        put("tmtSelesai", p.tmtSelesai)
    }

    fun holidayToJson(h: HariLibur): JSONObject = JSONObject().apply {
        put("tanggal", h.tanggal)
        put("nama", h.nama)
    }

    fun configToJson(c: WorkspaceConfig): JSONObject = JSONObject().apply {
        put("namaInstansi", c.namaInstansi)
        put("alamatInstansi", c.alamatInstansi)
        put("namaPejabat", c.namaPejabat)
        put("jabatanPejabat", c.jabatanPejabat)
        put("nipPejabat", c.nipPejabat)
        put("kotaPenetapan", c.kotaPenetapan)
        put("passphraseTte", c.passphraseTte)
        put("teksPembuka", c.teksPembuka)
        put("teksPenutup", c.teksPenutup)
    }

    fun parsePegawaiArray(arr: JSONArray?): List<PegawaiAsn> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val nip = o.optString("nip").trim()
                val nama = o.optString("nama").trim()
                if (nip.length < 8 || nama.length < 2) continue
                val hukObj = o.optJSONObject("hukdis")
                val pendidikanList = buildList {
                    val a = o.optJSONArray("pendidikanList")
                    if (a != null) {
                        for (j in 0 until a.length()) {
                            val item = a.optJSONObject(j) ?: continue
                            add(PendidikanItem(item.optString("jenjang"), item.optString("prodi"), item.optString("tahun")))
                        }
                    }
                }
                val diklatList = buildList {
                    val a = o.optJSONArray("diklatList")
                    if (a != null) {
                        for (j in 0 until a.length()) {
                            val item = a.optJSONObject(j) ?: continue
                            add(DiklatItem(item.optString("nama"), item.optInt("jp", 0), item.optString("tahun")))
                        }
                    }
                }
                val keluargaList = buildList {
                    val a = o.optJSONArray("keluargaList")
                    if (a != null) {
                        for (j in 0 until a.length()) {
                            val item = a.optJSONObject(j) ?: continue
                            add(KeluargaItem(item.optString("hubungan"), item.optString("nama"), item.optString("tglLahir")))
                        }
                    }
                }
                val arsipList = buildList {
                    val a = o.optJSONArray("arsipList")
                    if (a != null) {
                        for (j in 0 until a.length()) {
                            val item = a.optJSONObject(j) ?: continue
                            add(
                                ArsipItem(
                                    jenis = item.optString("jenis"),
                                    fileName = item.optString("fileName"),
                                    size = item.optString("size"),
                                    mimeType = item.optString("mimeType"),
                                    driveFileId = item.optString("driveFileId"),
                                    driveUrl = item.optString("driveUrl"),
                                    uploadedAt = item.optString("uploadedAt")
                                )
                            )
                        }
                    }
                }
                val riwayatKarier = buildList {
                    val a = o.optJSONArray("riwayatKarier")
                    if (a != null) {
                        for (j in 0 until a.length()) {
                            val item = a.optJSONObject(j) ?: continue
                            add(RiwayatKarierItem(item.optString("tanggal"), item.optString("jenis"), item.optString("keterangan")))
                        }
                    }
                }
                val skpHistory = buildList {
                    val a = o.optJSONArray("skpHistory")
                    if (a != null) {
                        for (j in 0 until a.length()) {
                            val item = a.optJSONObject(j) ?: continue
                            add(
                                SkpRecord(
                                    tahun = item.optString("tahun"),
                                    predikat = item.optString("predikat", "Baik"),
                                    nilaiKinerja = item.optInt("nilaiKinerja", 85),
                                    targetJp = item.optInt("targetJp", 20),
                                    realisasiJp = item.optInt("realisasiJp", 0),
                                    catatan = item.optString("catatan")
                                )
                            )
                        }
                    }
                }
                add(
                    PegawaiAsn(
                        nip = nip,
                        nama = nama,
                        status = if (o.optString("status").equals("PPPK", ignoreCase = true)) "PPPK" else "PNS",
                        golongan = o.optString("golongan", "III/a").trim().ifBlank { "III/a" },
                        jabatan = o.optString("jabatan", "Staf Pelaksana").trim().let { if (it.length >= 2) it else "Staf Pelaksana" },
                        unitKerja = o.optString("unitKerja", "Unit Umum").trim().let { if (it.length >= 2) it else "Unit Umum" },
                        tmtJabatan = o.optString("tmtJabatan"),
                        email = o.optString("email"),
                        tmtPangkat = o.optString("tmtPangkat"),
                        tmtAkhirKontrak = o.optString("tmtAkhirKontrak"),
                        tmtKgb = o.optString("tmtKgb"),
                        bupUsia = o.optInt("bupUsia", 58).coerceIn(50, 75),
                        durasiKontrakTahun = o.optInt("durasiKontrakTahun", 5).coerceIn(1, 10),
                        kuotaCutiTahunan = o.optInt("kuotaCutiTahunan", 12).coerceIn(0, 60),
                        mkgTahun = o.optInt("mkgTahun", 0).coerceIn(0, 60),
                        statusAktif = if (o.optString("statusAktif").equals("Pensiun", ignoreCase = true)) "Pensiun" else "Aktif",
                        jalurKp = o.optString("jalurKp", "Reguler"),
                        pendidikanTerakhir = o.optString("pendidikanTerakhir", "S1"),
                        predikatSkp = o.optString("predikatSkp", "Baik"),
                        angkaKredit = o.optInt("angkaKredit", 0).coerceIn(0, 10000),
                        targetAngkaKredit = o.optInt("targetAngkaKredit", 0).coerceIn(0, 10000),
                        jpDiklat = o.optInt("jpDiklat", 0).coerceIn(0, 1000),
                        hukdisAktif = hukObj?.optBoolean("aktif", false) ?: o.optBoolean("hukdisAktif", false),
                        hukdisTingkat = hukObj?.optString("tingkat") ?: o.optString("hukdisTingkat"),
                        hukdisTglSelesai = hukObj?.optString("tglSelesai") ?: o.optString("hukdisTglSelesai"),
                        hukdisKeterangan = hukObj?.optString("keterangan") ?: o.optString("hukdisKeterangan"),
                        photoBase64 = o.optString("photoBase64"),
                        skpHistory = skpHistory,
                        pendidikanList = pendidikanList,
                        diklatList = diklatList,
                        keluargaList = keluargaList,
                        arsipList = arsipList,
                        riwayatKarier = riwayatKarier
                    )
                )
            }
        }
    }

    private val validLayananStatuses = setOf(
        "Menunggu Verifikasi",
        "Diverifikasi Verifikator",
        "BTL (Berkas Tidak Lengkap)",
        "Proses BKN",
        "Pertek Terbit",
        "Ditolak"
    )

    fun parseLayananArray(arr: JSONArray?): List<UsulanLayanan> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val kode = o.optString("kodeUsulan").ifBlank { o.optString("id") }.trim()
                val nip = o.optString("nip").trim()
                val nama = o.optString("nama").trim()
                if (kode.length < 3 || nip.length < 8 || nama.length < 2) continue
                val rawStatus = o.optString("status", "Menunggu Verifikasi").trim()
                val safeStatus = if (rawStatus in validLayananStatuses) rawStatus else "Menunggu Verifikasi"
                val safeTanggal = o.optString("tanggal", "2026-01-01").trim().let { if (it.length >= 8) it else "2026-01-01" }
                val safeJenis = o.optString("jenis", "Kenaikan Pangkat").trim().let { if (it.length >= 2) it else "Kenaikan Pangkat" }
                val pdfObj = o.optJSONObject("pdfData")
                val slotsArr = o.optJSONArray("slots")
                val slots = buildList {
                    if (slotsArr != null) {
                        for (j in 0 until slotsArr.length()) {
                            val s = slotsArr.optJSONObject(j) ?: continue
                            val fn = s.optString("fileName")
                            add(
                                SlotBerkas(
                                    label = s.optString("label"),
                                    uploaded = s.optBoolean("uploaded", fn.isNotBlank()),
                                    fileName = fn,
                                    fileSize = s.optString("fileSize"),
                                    driveFileId = s.optString("driveFileId"),
                                    driveUrl = s.optString("driveUrl")
                                )
                            )
                        }
                    }
                }
                add(
                    UsulanLayanan(
                        kodeUsulan = kode,
                        tanggal = safeTanggal,
                        nip = nip,
                        nama = nama,
                        jenis = safeJenis,
                        status = safeStatus,
                        catatan = o.optString("catatan"),
                        autoGenerated = o.optBoolean("autoGenerated", o.optBoolean("isAuto", false)),
                        slots = slots,
                        cutiMulai = o.optString("cutiMulai"),
                        cutiSelesai = o.optString("cutiSelesai"),
                        cutiHariKerja = o.optInt("cutiHariKerja", 0).coerceIn(0, 365),
                        mutasiUnitTujuan = o.optString("mutasiUnitTujuan"),
                        mutasiJabatanTujuan = o.optString("mutasiJabatanTujuan"),
                        pdmCategory = o.optString("pdmCategory"),
                        pdmSummary = o.optString("pdmSummary"),
                        pdmJson = o.optString("pdmJson"),
                        nomorSk = pdfObj?.optString("nomorSk") ?: o.optString("nomorSk"),
                        tmtBerlaku = pdfObj?.optString("tmtBerlaku") ?: o.optString("tmtBerlaku"),
                        catatanSk = pdfObj?.optString("catatanSk") ?: o.optString("catatanSk"),
                        tanggalCetak = pdfObj?.optString("tanggalCetak") ?: o.optString("tanggalCetak")
                    )
                )
            }
        }
    }

    fun parseBezetingArray(arr: JSONArray?): List<FormasiBezeting> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val kode = o.optString("kodeFormasi").ifBlank { o.optString("id") }.trim()
                val unit = o.optString("unitKerja").trim()
                val jab = o.optString("jabatan").trim()
                if (kode.length < 2 || unit.length < 2 || jab.length < 2) continue
                add(
                    FormasiBezeting(
                        kodeFormasi = kode,
                        unitKerja = unit,
                        jabatan = jab,
                        kelasJabatan = o.optInt("kelasJabatan", 8).coerceIn(1, 17),
                        kebutuhanAbk = o.optInt("kebutuhanAbk", 1).coerceIn(1, 500)
                    )
                )
            }
        }
    }

    fun parsePltArray(arr: JSONArray?): List<PenugasanPlt> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sprint = o.optString("nomorSprint").trim()
                val nip = o.optString("nip").trim()
                val nama = o.optString("nama").trim()
                val jabRangkap = o.optString("jabatanRangkap").trim()
                val unitRangkap = o.optString("unitKerjaRangkap").trim()
                if (sprint.length < 3 || nip.length < 8 || nama.length < 2 || jabRangkap.length < 2 || unitRangkap.length < 2) continue
                add(
                    PenugasanPlt(
                        nomorSprint = sprint,
                        jenisTugas = o.optString("jenisTugas", "Pelaksana Tugas (Plt.)").trim().let { if (it.length >= 3) it else "Pelaksana Tugas (Plt.)" },
                        nip = nip,
                        nama = nama,
                        golongan = o.optString("golongan"),
                        jabatanDefinitif = o.optString("jabatanDefinitif"),
                        jabatanRangkap = jabRangkap,
                        unitKerjaRangkap = unitRangkap,
                        tmtMulai = o.optString("tmtMulai"),
                        tmtSelesai = o.optString("tmtSelesai")
                    )
                )
            }
        }
    }

    fun parseHolidayArray(arr: JSONArray?): List<HariLibur> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val tgl = o.optString("tanggal").trim()
                val nama = o.optString("nama").trim()
                if (tgl.length >= 8 && nama.length >= 2) {
                    add(HariLibur(tanggal = tgl, nama = nama))
                }
            }
        }
    }
}
