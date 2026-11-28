package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class PortalRole(val label: String, val badge: String) {
    Admin("Admin Instansi", "Super Admin"),
    Verifikator("Verifikator Berkas", "Verifikator"),
    PejabatTTE("Pejabat TTE", "Pejabat Penandatangan"),
    ASN("Pegawai ASN", "Portal Mandiri");

    companion object {
        fun fromRaw(raw: String?): PortalRole {
            return entries.firstOrNull { it.name == raw } ?: Admin
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PendidikanItem(
    val jenjang: String = "",
    val prodi: String = "",
    val tahun: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "jenjang" to jenjang,
        "prodi" to prodi,
        "tahun" to tahun
    )
}

@Keep
@IgnoreExtraProperties
data class DiklatItem(
    val nama: String = "",
    val jp: Int = 0,
    val tahun: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "nama" to nama,
        "jp" to jp,
        "tahun" to tahun
    )
}

@Keep
@IgnoreExtraProperties
data class KeluargaItem(
    val hubungan: String = "",
    val nama: String = "",
    val tglLahir: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "hubungan" to hubungan,
        "nama" to nama,
        "tglLahir" to tglLahir
    )
}

@Keep
@IgnoreExtraProperties
data class ArsipItem(
    val jenis: String = "",
    val fileName: String = "",
    val size: String = "",
    val mimeType: String = "",
    val uriString: String = "",
    val driveFileId: String = "",
    val driveUrl: String = "",
    val uploadedAt: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "jenis" to jenis.take(120),
        "fileName" to fileName.take(200),
        "size" to size.take(40),
        "mimeType" to mimeType.take(100),
        "uriString" to uriString.take(500),
        "driveFileId" to driveFileId.take(120),
        "driveUrl" to driveUrl.take(500),
        "uploadedAt" to uploadedAt.take(40)
    )
}

@Keep
@IgnoreExtraProperties
data class RiwayatKarierItem(
    val tanggal: String = "",
    val jenis: String = "",
    val keterangan: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "tanggal" to tanggal,
        "jenis" to jenis,
        "keterangan" to keterangan
    )
}

@Keep
@IgnoreExtraProperties
data class SkpRecord(
    val tahun: String = "",
    val predikat: String = "Baik",
    val nilaiKinerja: Int = 85,
    val targetJp: Int = 20,
    val realisasiJp: Int = 0,
    val catatan: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "tahun" to tahun.take(10),
        "predikat" to predikat.take(40),
        "nilaiKinerja" to nilaiKinerja.coerceIn(0, 120),
        "targetJp" to targetJp.coerceIn(0, 500),
        "realisasiJp" to realisasiJp.coerceIn(0, 1000),
        "catatan" to catatan.take(300)
    )
}

@Keep
@IgnoreExtraProperties
data class WorkspaceMember(
    val email: String = "",
    val displayName: String = "",
    val role: String = PortalRole.Verifikator.name,
    val linkedNip: String = "",
    val active: Boolean = true,
    val invitedAt: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "email" to email.trim().lowercase().take(150),
        "displayName" to displayName.trim().take(150),
        "role" to PortalRole.fromRaw(role).name,
        "linkedNip" to linkedNip.trim().take(30),
        "active" to active,
        "invitedAt" to invitedAt.take(30)
    )
}

@Keep
@IgnoreExtraProperties
data class WorkspaceInvite(
    @DocumentId val id: String = "",
    val workspaceOwnerUid: String = "",
    val instansiName: String = "",
    val memberEmail: String = "",
    val displayName: String = "",
    val role: String = PortalRole.Verifikator.name,
    val linkedNip: String = "",
    val invitedByEmail: String = "",
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "workspaceOwnerUid" to workspaceOwnerUid.take(128),
        "instansiName" to instansiName.take(200),
        "memberEmail" to memberEmail.trim().lowercase().take(150),
        "displayName" to displayName.trim().take(150),
        "role" to PortalRole.fromRaw(role).name,
        "linkedNip" to linkedNip.trim().take(30),
        "invitedByEmail" to invitedByEmail.trim().lowercase().take(150),
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SlotBerkas(
    val label: String = "",
    val uploaded: Boolean = false,
    val fileName: String = "",
    val fileSize: String = "",
    val uriString: String = "",
    val driveFileId: String = "",
    val driveUrl: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "label" to label.take(150),
        "uploaded" to uploaded,
        "fileName" to fileName.take(200),
        "fileSize" to fileSize.take(40),
        "uriString" to uriString.take(500),
        "driveFileId" to driveFileId.take(120),
        "driveUrl" to driveUrl.take(500)
    )
}

@Keep
@IgnoreExtraProperties
data class WorkspaceConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val namaInstansi: String = "BADAN KEPEGAWAIAN DAN PENGEMBANGAN SUMBER DAYA MANUSIA",
    val alamatInstansi: String = "Jl. Merdeka Selatan No. 8–9, Jakarta Pusat 10110 • Laman: siasn.instansi.go.id",
    val namaPejabat: String = "Drs. Hendra Wijaya, M.Si.",
    val jabatanPejabat: String = "Kepala Biro Sumber Daya Manusia Aparatur",
    val nipPejabat: String = "197201051998031002",
    val kotaPenetapan: String = "Jakarta",
    val passphraseTte: String = "TTE2026",
    val teksPembuka: String = "Berdasarkan hasil verifikasi administrasi melalui Sistem Informasi Aparatur Sipil Negara (SIASN) atas usulan nomor {{ID_USULAN}} tanggal {{TANGGAL_USULAN}} mengenai {{JENIS_LAYANAN}}, dengan ini ditetapkan Pertimbangan Teknis / Surat Keputusan bagi Aparatur Sipil Negara tersebut di bawah ini:",
    val teksPenutup: String = "Demikian Surat Keputusan / Pertimbangan Teknis nomor {{NOMOR_SK}} ini ditetapkan mulai berlaku terhitung sejak {{TMT_BERLAKU}}, untuk dipergunakan sebagaimana mestinya.",
    val enableEmail: Boolean = true,
    val enableTelegram: Boolean = true,
    val botToken: String = "7492018412:AAH-demoSIASNBotTokenXYZ99",
    val chatId: String = "-100294810293",
    val portalUrl: String = "https://siasn.instansi.go.id/verify",
    val emailQuota: Int = 100,
    val gasEnabled: Boolean = false,
    val gasWebAppUrl: String = "",
    val gasSecretKey: String = "SIASN-SECRET-2026",
    val activePortalRole: String = PortalRole.Admin.name,
    val activePortalNip: String = "",
    val seeded: Boolean = true,
    val masterUnitKerja: List<String> = emptyList(),
    val masterJabatan: List<String> = emptyList(),
    val memberEmails: List<String> = emptyList(),
    val members: List<WorkspaceMember> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "namaInstansi" to namaInstansi.take(200),
        "alamatInstansi" to alamatInstansi.take(300),
        "namaPejabat" to namaPejabat.take(150),
        "jabatanPejabat" to jabatanPejabat.take(200),
        "nipPejabat" to nipPejabat.take(30),
        "kotaPenetapan" to kotaPenetapan.take(80),
        "passphraseTte" to passphraseTte.take(64),
        "teksPembuka" to teksPembuka.take(2000),
        "teksPenutup" to teksPenutup.take(2000),
        "enableEmail" to enableEmail,
        "enableTelegram" to enableTelegram,
        "botToken" to botToken.take(200),
        "chatId" to chatId.take(100),
        "portalUrl" to portalUrl.take(300),
        "emailQuota" to emailQuota.coerceIn(0, 10000),
        "gasEnabled" to gasEnabled,
        "gasWebAppUrl" to gasWebAppUrl.take(400),
        "gasSecretKey" to gasSecretKey.take(120),
        "activePortalRole" to (PortalRole.fromRaw(activePortalRole).name),
        "activePortalNip" to activePortalNip.take(30),
        "seeded" to seeded,
        "masterUnitKerja" to masterUnitKerja.distinct().take(100),
        "masterJabatan" to masterJabatan.distinct().take(150),
        "memberEmails" to memberEmails.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct().take(50),
        "members" to members.take(50).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PegawaiAsn(
    @DocumentId val id: String = "",
    val nip: String = "",
    val nama: String = "",
    val status: String = "PNS",
    val golongan: String = "III/a",
    val jabatan: String = "",
    val unitKerja: String = "",
    val tmtJabatan: String = "",
    val email: String = "",
    val tmtPangkat: String = "",
    val tmtAkhirKontrak: String = "",
    val tmtKgb: String = "",
    val bupUsia: Int = 58,
    val durasiKontrakTahun: Int = 5,
    val kuotaCutiTahunan: Int = 12,
    val mkgTahun: Int = 0,
    val statusAktif: String = "Aktif",
    val jalurKp: String = "Reguler",
    val pendidikanTerakhir: String = "S1",
    val predikatSkp: String = "Baik",
    val angkaKredit: Int = 0,
    val targetAngkaKredit: Int = 0,
    val jpDiklat: Int = 0,
    val hukdisAktif: Boolean = false,
    val hukdisTingkat: String = "",
    val hukdisTglSelesai: String = "",
    val hukdisKeterangan: String = "",
    val photoBase64: String = "",
    val skpHistory: List<SkpRecord> = emptyList(),
    val pendidikanList: List<PendidikanItem> = emptyList(),
    val diklatList: List<DiklatItem> = emptyList(),
    val keluargaList: List<KeluargaItem> = emptyList(),
    val arsipList: List<ArsipItem> = emptyList(),
    val riwayatKarier: List<RiwayatKarierItem> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toMutableMap(): Map<String, Any> = mapOf(
        "nip" to nip.take(30),
        "nama" to nama.take(150),
        "status" to if (status.equals("PPPK", ignoreCase = true)) "PPPK" else "PNS",
        "golongan" to golongan.take(20),
        "jabatan" to jabatan.take(180),
        "unitKerja" to unitKerja.take(180),
        "tmtJabatan" to tmtJabatan.take(20),
        "email" to email.take(150),
        "tmtPangkat" to tmtPangkat.take(20),
        "tmtAkhirKontrak" to tmtAkhirKontrak.take(20),
        "tmtKgb" to tmtKgb.take(20),
        "bupUsia" to bupUsia.coerceIn(50, 75),
        "durasiKontrakTahun" to durasiKontrakTahun.coerceIn(1, 10),
        "kuotaCutiTahunan" to kuotaCutiTahunan.coerceIn(0, 60),
        "mkgTahun" to mkgTahun.coerceIn(0, 60),
        "statusAktif" to if (statusAktif.equals("Pensiun", ignoreCase = true)) "Pensiun" else "Aktif",
        "jalurKp" to jalurKp.take(30),
        "pendidikanTerakhir" to pendidikanTerakhir.take(30),
        "predikatSkp" to predikatSkp.take(40),
        "angkaKredit" to angkaKredit.coerceIn(0, 10000),
        "targetAngkaKredit" to targetAngkaKredit.coerceIn(0, 10000),
        "jpDiklat" to jpDiklat.coerceIn(0, 1000),
        "hukdisAktif" to hukdisAktif,
        "hukdisTingkat" to hukdisTingkat.take(40),
        "hukdisTglSelesai" to hukdisTglSelesai.take(20),
        "hukdisKeterangan" to hukdisKeterangan.take(300),
        "photoBase64" to photoBase64.take(65000),
        "skpHistory" to skpHistory.take(20).map { it.toMap() },
        "pendidikanList" to pendidikanList.take(20).map { it.toMap() },
        "diklatList" to diklatList.take(50).map { it.toMap() },
        "keluargaList" to keluargaList.take(20).map { it.toMap() },
        "arsipList" to arsipList.take(30).map { it.toMap() },
        "riwayatKarier" to riwayatKarier.take(50).map { it.toMap() }
    )

    fun toCreateMap(): Map<String, Any> = toMutableMap() + mapOf(
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toMutableMap() + mapOf(
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UsulanLayanan(
    @DocumentId val id: String = "",
    val kodeUsulan: String = "",
    val tanggal: String = "",
    val nip: String = "",
    val nama: String = "",
    val jenis: String = "",
    val status: String = "Menunggu Verifikasi",
    val catatan: String = "",
    val autoGenerated: Boolean = false,
    val slots: List<SlotBerkas> = emptyList(),
    val cutiMulai: String = "",
    val cutiSelesai: String = "",
    val cutiHariKerja: Int = 0,
    val mutasiUnitTujuan: String = "",
    val mutasiJabatanTujuan: String = "",
    val pdmCategory: String = "",
    val pdmSummary: String = "",
    val pdmJson: String = "",
    val nomorSk: String = "",
    val tmtBerlaku: String = "",
    val catatanSk: String = "",
    val tanggalCetak: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "kodeUsulan" to kodeUsulan.take(40),
        "tanggal" to tanggal.take(20),
        "nip" to nip.take(30),
        "nama" to nama.take(150),
        "jenis" to jenis.take(80),
        "status" to status,
        "catatan" to catatan.take(2000),
        "autoGenerated" to autoGenerated,
        "slots" to slots.take(15).map { it.toMap() },
        "cutiMulai" to cutiMulai.take(20),
        "cutiSelesai" to cutiSelesai.take(20),
        "cutiHariKerja" to cutiHariKerja.coerceIn(0, 365),
        "mutasiUnitTujuan" to mutasiUnitTujuan.take(180),
        "mutasiJabatanTujuan" to mutasiJabatanTujuan.take(180),
        "pdmCategory" to pdmCategory.take(40),
        "pdmSummary" to pdmSummary.take(400),
        "pdmJson" to pdmJson.take(1000),
        "nomorSk" to nomorSk.take(100),
        "tmtBerlaku" to tmtBerlaku.take(20),
        "catatanSk" to catatanSk.take(2000),
        "tanggalCetak" to tanggalCetak.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FormasiBezeting(
    @DocumentId val id: String = "",
    val kodeFormasi: String = "",
    val unitKerja: String = "",
    val jabatan: String = "",
    val kelasJabatan: Int = 8,
    val kebutuhanAbk: Int = 1,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "kodeFormasi" to kodeFormasi.take(40),
        "unitKerja" to unitKerja.take(180),
        "jabatan" to jabatan.take(180),
        "kelasJabatan" to kelasJabatan.coerceIn(1, 17),
        "kebutuhanAbk" to kebutuhanAbk.coerceIn(1, 500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PenugasanPlt(
    @DocumentId val id: String = "",
    val nomorSprint: String = "",
    val jenisTugas: String = "",
    val nip: String = "",
    val nama: String = "",
    val golongan: String = "",
    val jabatanDefinitif: String = "",
    val jabatanRangkap: String = "",
    val unitKerjaRangkap: String = "",
    val tmtMulai: String = "",
    val tmtSelesai: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "nomorSprint" to nomorSprint.take(100),
        "jenisTugas" to jenisTugas.take(80),
        "nip" to nip.take(30),
        "nama" to nama.take(150),
        "golongan" to golongan.take(20),
        "jabatanDefinitif" to jabatanDefinitif.take(180),
        "jabatanRangkap" to jabatanRangkap.take(180),
        "unitKerjaRangkap" to unitKerjaRangkap.take(180),
        "tmtMulai" to tmtMulai.take(20),
        "tmtSelesai" to tmtSelesai.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class HariLibur(
    @DocumentId val id: String = "",
    val tanggal: String = "",
    val nama: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "tanggal" to tanggal.take(20),
        "nama" to nama.take(150),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PresensiRecord(
    @DocumentId val id: String = "",
    val bulanKey: String = "",
    val nip: String = "",
    val nama: String = "",
    val hariKerja: Int = 22,
    val hadir: Int = 22,
    val terlambatMenit: Int = 0,
    val izinSakit: Int = 0,
    val cuti: Int = 0,
    val tanpaKeterangan: Int = 0,
    val tppDasar: Long = 3500000L,
    val potonganPersen: Int = 0,
    val tppBersih: Long = 3500000L,
    val catatan: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toMutableMap(): Map<String, Any> = mapOf(
        "bulanKey" to bulanKey.take(10),
        "nip" to nip.take(30),
        "nama" to nama.take(150),
        "hariKerja" to hariKerja.coerceIn(1, 31),
        "hadir" to hadir.coerceIn(0, 31),
        "terlambatMenit" to terlambatMenit.coerceIn(0, 10000),
        "izinSakit" to izinSakit.coerceIn(0, 31),
        "cuti" to cuti.coerceIn(0, 31),
        "tanpaKeterangan" to tanpaKeterangan.coerceIn(0, 31),
        "tppDasar" to tppDasar.coerceIn(0L, 200_000_000L),
        "potonganPersen" to potonganPersen.coerceIn(0, 100),
        "tppBersih" to tppBersih.coerceIn(0L, 200_000_000L),
        "catatan" to catatan.take(300)
    )

    fun toCreateMap(): Map<String, Any> = toMutableMap() + mapOf(
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = toMutableMap() + mapOf(
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LogAktivitas(
    @DocumentId val id: String = "",
    val kategori: String = "SECURITY", // AUDIT_SYNC, NOTIF_EMAIL, NOTIF_TELEGRAM, SECURITY
    val waktu: String = "",
    val judul: String = "",
    val subjudul: String = "",
    val detail: String = "",
    val refId: String = "",
    val nip: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "kategori" to kategori,
        "waktu" to waktu.take(40),
        "judul" to judul.take(200),
        "subjudul" to subjudul.take(200),
        "detail" to detail.take(3000),
        "refId" to refId.take(60),
        "nip" to nip.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

// Computed domain models (in-memory only)
data class RadarEvent(
    val pegawai: PegawaiAsn,
    val jenis: String,
    val shortLabel: String,
    val targetDate: String,
    val sisaHari: Int,
    val blockedByGuardrail: Boolean,
    val blockReason: String,
    val catatan: String,
    val alreadyQueued: Boolean
)

data class KalenderBulanItem(
    val monthKey: String,
    val label: String,
    val isPeriodeKpBkn: Boolean,
    val events: List<RadarEvent>
)

data class BezetingSummaryRow(
    val bezeting: FormasiBezeting,
    val eksisting: Int,
    val selisih: Int
)
