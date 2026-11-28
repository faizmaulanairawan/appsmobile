package com.example.domain

import com.example.data.DiklatItem
import com.example.data.FormasiBezeting
import com.example.data.HariLibur
import com.example.data.KeluargaItem
import com.example.data.LogAktivitas
import com.example.data.KalenderBulanItem
import com.example.data.PegawaiAsn
import com.example.data.PenugasanPlt
import com.example.data.RadarEvent
import com.example.data.RiwayatKarierItem
import com.example.data.SiasnJsonCodec
import com.example.data.UsulanLayanan
import com.example.data.WorkspaceConfig
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class GajiRef(val base: Long, val step2Th: Long)

data class MasaKerjaInfo(
    val tahunPengangkatan: Int,
    val bulanPengangkatan: Int,
    val masaKerjaTahun: Int
)

data class SyncMasterOutcome(
    val updatedPegawai: PegawaiAsn?,
    val auditSummary: String
)

data class ParsedBackupData(
    val pegawai: List<PegawaiAsn>,
    val layanan: List<UsulanLayanan>,
    val bezeting: List<FormasiBezeting>,
    val pltList: List<PenugasanPlt>,
    val holidays: List<HariLibur>,
    val configUpdates: Map<String, Any>?
)

object SiasnEngine {
    const val LEAD_TIME_HARI = 90
    const val LEAD_TIME_KGB_HARI = 60
    const val LEAD_TIME_PENSIUN_HARI = 365
    const val INTERVAL_KP_TAHUN = 4
    const val INTERVAL_KGB_TAHUN = 2

    val GOLONGAN_ORDER = listOf(
        "I/a", "I/b", "I/c", "I/d",
        "II/a", "II/b", "II/c", "II/d",
        "III/a", "III/b", "III/c", "III/d",
        "IV/a", "IV/b", "IV/c", "IV/d", "IV/e"
    )

    val GOLONGAN_PPPK_ORDER = listOf(
        "I", "II", "III", "IV", "V", "VI", "VII", "VIII",
        "IX", "X", "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII"
    )

    val GOLONGAN_PPPK_LABELS = mapOf(
        "I" to "I — SD / Sederajat",
        "IV" to "IV — SMP / Sederajat",
        "V" to "V — SMA / SLTA / D-I",
        "VI" to "VI — D-II",
        "VII" to "VII — D-III",
        "IX" to "IX — S1 / D-IV",
        "X" to "X — S2 / Magister",
        "XI" to "XI — S3 / Doktor"
    )

    val PENDIDIKAN_OPTIONS = listOf("SMA", "D-II", "D-III", "D-IV", "S1", "S2", "S3")
    val PREDIKAT_SKP_OPTIONS = listOf("Sangat Baik", "Baik", "Butuh Perbaikan", "Kurang", "Sangat Kurang")

    val PERIODE_KP_BKN_BULAN = setOf(2, 4, 6, 8, 10, 12)

    val BATAS_PANGKAT_PENDIDIKAN = mapOf(
        "SMA" to "III/b",
        "D-II" to "III/b",
        "D-III" to "III/c",
        "D-IV" to "III/d",
        "S1" to "III/d",
        "S2" to "IV/a",
        "S3" to "IV/b"
    )

    // Referensi PP No. 5/2024 (PNS) & Perpres No. 11/2024 (PPPK)
    val TABEL_GAJI_BASE = mapOf(
        "I/a" to GajiRef(1685700L, 53100L),
        "I/b" to GajiRef(1840800L, 58000L),
        "I/c" to GajiRef(1918700L, 60400L),
        "I/d" to GajiRef(1999900L, 63000L),
        "II/a" to GajiRef(2184000L, 68800L),
        "II/b" to GajiRef(2385000L, 75100L),
        "II/c" to GajiRef(2485900L, 78200L),
        "II/d" to GajiRef(2591100L, 81500L),
        "III/a" to GajiRef(2785700L, 87700L),
        "III/b" to GajiRef(2903600L, 91400L),
        "III/c" to GajiRef(3026400L, 95300L),
        "III/d" to GajiRef(3154400L, 99300L),
        "IV/a" to GajiRef(3287800L, 103500L),
        "IV/b" to GajiRef(3426900L, 107900L),
        "IV/c" to GajiRef(3571900L, 112500L),
        "IV/d" to GajiRef(3723000L, 117200L),
        "IV/e" to GajiRef(3880400L, 122200L),
        "I" to GajiRef(1938500L, 61000L),
        "II" to GajiRef(2116900L, 66700L),
        "III" to GajiRef(2206500L, 69500L),
        "IV" to GajiRef(2299800L, 72400L),
        "V" to GajiRef(2511500L, 79100L),
        "VI" to GajiRef(2742800L, 86400L),
        "VII" to GajiRef(2858800L, 90000L),
        "VIII" to GajiRef(2979700L, 93800L),
        "IX" to GajiRef(3203600L, 100900L),
        "X" to GajiRef(3339100L, 105100L),
        "XI" to GajiRef(3480300L, 109600L),
        "XII" to GajiRef(3627500L, 114200L),
        "XIII" to GajiRef(3781000L, 119100L),
        "XIV" to GajiRef(3940900L, 124100L),
        "XV" to GajiRef(4107600L, 129400L),
        "XVI" to GajiRef(4281400L, 134800L),
        "XVII" to GajiRef(4462500L, 140500L)
    )

    fun defaultGolonganForPendidikan(status: String, pendidikan: String): String {
        val pend = pendidikan.trim().uppercase(Locale.US)
        return if (status.equals("PPPK", ignoreCase = true)) {
            when {
                pend.contains("S3") -> "XI"
                pend.contains("S2") -> "X"
                pend.contains("S1") || pend.contains("D-IV") || pend.contains("D4") -> "IX"
                pend.contains("D-III") || pend.contains("D3") -> "VII"
                pend.contains("D-II") || pend.contains("D2") -> "VI"
                else -> "V" // SMA / SLTA / Sederajat
            }
        } else {
            when {
                pend.contains("S3") -> "III/c"
                pend.contains("S2") -> "III/b"
                pend.contains("S1") || pend.contains("D-IV") || pend.contains("D4") -> "III/a"
                pend.contains("D-III") || pend.contains("D3") -> "II/c"
                else -> "II/a"
            }
        }
    }

    fun hitungAkhirKontrakPppk(tmtMulaiYmd: String, durasiTahun: Int = 5): String {
        val base = parseYmd(tmtMulaiYmd) ?: Calendar.getInstance()
        val years = durasiTahun.coerceIn(1, 10)
        return toYmd((base.clone() as Calendar).apply { add(Calendar.YEAR, years) })
    }

    fun defaultTppDasarForGolongan(golongan: String, status: String): Long {
        val g = golongan.trim().uppercase(Locale.US)
        return if (status.equals("PPPK", ignoreCase = true)) {
            when (g) {
                "I", "II", "III", "IV" -> 2_250_000L
                "V", "VI" -> 2_750_000L
                "VII", "VIII" -> 3_250_000L
                "IX" -> 4_000_000L
                "X", "XI" -> 4_750_000L
                else -> 5_500_000L
            }
        } else {
            when {
                g.startsWith("IV/") -> 6_500_000L
                g.startsWith("III/C") || g.startsWith("III/D") -> 4_800_000L
                g.startsWith("III/") -> 4_000_000L
                g.startsWith("II/") -> 3_000_000L
                else -> 2_400_000L
            }
        }
    }

    /**
     * Computes discipline deduction (%) and net monthly TPP.
     * Rules: Alpa -3%/day, Lateness -0.5% per 30 mins (rounded), Active Hukdis (-25% Ringan, -50% Sedang, -100% Berat).
     */
    fun hitungEstimasiTpp(
        tppDasar: Long,
        tanpaKeterangan: Int,
        terlambatMenit: Int,
        hukdisAktif: Boolean,
        hukdisTingkat: String = ""
    ): Pair<Int, Long> {
        val alpaPct = (tanpaKeterangan.coerceAtLeast(0) * 3)
        val telatPct = ((terlambatMenit.coerceAtLeast(0) / 30) * 0.5).toInt()
        val hukdisPct = if (hukdisAktif) {
            when {
                hukdisTingkat.contains("Berat", ignoreCase = true) -> 100
                hukdisTingkat.contains("Sedang", ignoreCase = true) -> 50
                else -> 25
            }
        } else 0
        val totalPotongan = (alpaPct + telatPct + hukdisPct).coerceIn(0, 100)
        val bersih = ((tppDasar.coerceAtLeast(0L) * (100 - totalPotongan)) / 100L).coerceAtLeast(0L)
        return totalPotongan to bersih
    }

    val SYARAT_BERKAS_MAP: Map<String, List<String>> = mapOf(
        "Kenaikan Pangkat" to listOf("SK Pangkat Terakhir", "SKP 2 Tahun Terakhir (Min. Baik)", "SK Jabatan & Ijazah Terakhir"),
        "Perpanjangan Kontrak PPPK" to listOf("SK Pengangkatan / Kontrak PPPK Terakhir", "Penilaian Kinerja (SKP) Tahunan", "Surat Rekomendasi Atasan Langsung"),
        "Kenaikan Gaji Berkala (KGB)" to listOf("SK KGB / SK Pangkat Terakhir", "SKP 2 Tahun Terakhir", "Rincian Masa Kerja Golongan"),
        "Pensiun BUP" to listOf("SK CPNS, PNS & Pangkat Terakhir", "Kartu Keluarga, Akta Nikah & Pas Foto", "DPCP & Surat Bebas Hukdis"),
        "Pensiun APS (Pensiun Dini)" to listOf("Surat Permohonan Pensiun Dini Bermaterai", "SK CPNS, PNS & Pangkat Terakhir (Min. 20 Thn MK)", "Surat Persetujuan Pejabat Pembina Kepegawaian"),
        "Pensiun Janda / Duda" to listOf("Surat Keterangan Kematian / Akta Kematian", "Akta Nikah & Kartu Keluarga (KP4)", "SK CPNS, PNS & Pangkat Terakhir Almarhum/ah"),
        "Satyalancana Karya Satya" to listOf("SK CPNS / Pengangkatan Pertama", "SK Pangkat Terakhir", "Daftar Riwayat Hidup & Bebas Hukdis"),
        "Peremajaan Data Mandiri (PDM)" to listOf("Bukti Sertifikat / Akta / Dokumen Pendukung"),
        "e-Cuti Tahunan" to listOf("Formulir Permohonan Cuti", "Persetujuan Atasan Langsung"),
        "e-Cuti Besar" to listOf("Formulir Permohonan Cuti Besar", "SK Pengangkatan (Min. 5 Thn Masa Kerja)"),
        "Cuti Alasan Penting" to listOf("Surat Permohonan CAP", "Surat Keterangan Keluarga / Instansi Berwenang"),
        "Cuti Sakit" to listOf("Surat Keterangan Dokter", "Formulir Permohonan Cuti Sakit"),
        "Cuti Melahirkan" to listOf("Surat Keterangan Perkiraan Lahir (HPL)", "Formulir Permohonan Cuti Melahirkan"),
        "Pencantuman Gelar" to listOf("Ijazah & Transkrip Nilai Legalisir", "Surat Tugas / Izin Belajar", "SK Pangkat Terakhir"),
        "Mutasi / Pindah Instansi" to listOf("Surat Permohonan & Rekomendasi Asal", "Analisis Jabatan & Beban Kerja", "SK Pangkat & SKP 2 Tahun Terakhir")
    )

    val ALL_JENIS_LAYANAN = listOf(
        "Kenaikan Pangkat",
        "Kenaikan Gaji Berkala (KGB)",
        "Perpanjangan Kontrak PPPK",
        "e-Cuti Tahunan",
        "e-Cuti Besar",
        "Cuti Alasan Penting",
        "Cuti Sakit",
        "Cuti Melahirkan",
        "Pensiun BUP",
        "Pensiun APS (Pensiun Dini)",
        "Pensiun Janda / Duda",
        "Satyalancana Karya Satya",
        "Pencantuman Gelar",
        "Mutasi / Pindah Instansi"
    )

    val ALL_STATUS_LAYANAN = listOf(
        "Menunggu Verifikasi",
        "Diverifikasi Verifikator",
        "BTL (Berkas Tidak Lengkap)",
        "Proses BKN",
        "Pertek Terbit",
        "Ditolak"
    )

    private val BULAN_SHORT = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val BULAN_LONG = arrayOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
    private val TITLE_PREFIX_REGEX = Regex("(Drs\\.|Ir\\.|dr\\.|Prof\\.)", RegexOption.IGNORE_CASE)
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val ID_LOCALE = Locale.forLanguageTag("id-ID")

    fun hitungGajiPokokMkg(golongan: String, mkgTahun: Int): Long {
        val ref = TABEL_GAJI_BASE[golongan.trim()] ?: GajiRef(2903600L, 91400L)
        val steps = (mkgTahun.coerceAtLeast(0)) / 2
        return ref.base + (steps * ref.step2Th)
    }

    fun formatRupiah(amount: Long): String {
        val negative = amount < 0
        val digits = kotlin.math.abs(amount).toString()
        val sb = StringBuilder(digits.length + digits.length / 3 + 5)
        sb.append(if (negative) "Rp -" else "Rp ")
        val firstGroup = digits.length % 3
        for (i in digits.indices) {
            if (i > 0 && (i - firstGroup) % 3 == 0) sb.append('.')
            sb.append(digits[i])
        }
        return sb.toString()
    }

    fun todayYmd(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun nowTimestampText(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

    fun parseYmd(raw: String?): Calendar? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply {
            set(y, m - 1, d, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun toYmd(cal: Calendar): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

    fun formatIndoShort(ymd: String?): String {
        if (ymd.isNullOrBlank()) return "-"
        val parts = ymd.trim().split("-")
        if (parts.size != 3) return ymd
        val m = parts[1].toIntOrNull() ?: return ymd
        val d = parts[2].toIntOrNull() ?: return ymd
        val monthName = if (m in 1..12) BULAN_SHORT[m - 1] else parts[1]
        return "$d $monthName ${parts[0]}"
    }

    fun formatIndoLong(ymd: String?): String {
        if (ymd.isNullOrBlank()) return "-"
        val parts = ymd.trim().split("-")
        if (parts.size != 3) return ymd
        val m = parts[1].toIntOrNull() ?: return ymd
        val d = parts[2].toIntOrNull() ?: return ymd
        val monthName = if (m in 1..12) BULAN_LONG[m - 1] else parts[1]
        return "$d $monthName ${parts[0]}"
    }

    fun getInitials(name: String): String {
        val clean = name.replace(TITLE_PREFIX_REGEX, "").trim()
        val parts = clean.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "AS"
            parts.size == 1 -> parts[0].take(2).uppercase(ID_LOCALE)
            else -> "${parts[0].first()}${parts[1].first()}".uppercase(ID_LOCALE)
        }
    }

    fun getNextGolongan(gol: String): String? {
        val idx = GOLONGAN_ORDER.indexOf(gol.trim())
        return if (idx in 0 until GOLONGAN_ORDER.lastIndex) GOLONGAN_ORDER[idx + 1] else null
    }

    fun deteksiBupUsia(jabatan: String): Int {
        val j = jabatan.lowercase(Locale.US)
        return when {
            j.contains("ahli utama") || j.contains("peneliti utama") -> 65
            j.contains("ahli madya") || j.contains("kepala biro") || j.contains("direktur") || j.contains("kepala pusat") -> 60
            else -> 58
        }
    }

    fun hitungTmtPensiunDariNip(nip: String, bupUsia: Int): Calendar? {
        val clean = nip.filter { it.isDigit() }
        if (clean.length < 8) return null
        val y = clean.substring(0, 4).toIntOrNull() ?: return null
        val m = clean.substring(4, 6).toIntOrNull() ?: return null
        val d = clean.substring(6, 8).toIntOrNull() ?: return null
        if (y !in 1940..2015 || m !in 1..12 || d !in 1..31) return null
        // TMT Pensiun is 1st of month AFTER birth month
        return Calendar.getInstance().apply {
            set(y + (if (bupUsia > 0) bupUsia else 58), m - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
        }
    }

    fun hitungUsiaDariNip(nip: String): Int? {
        val clean = nip.filter { it.isDigit() }
        if (clean.length < 8) return null
        val y = clean.substring(0, 4).toIntOrNull() ?: return null
        if (y !in 1940..2015) return null
        return Calendar.getInstance().get(Calendar.YEAR) - y
    }

    fun hitungMasaKerjaDariNip(nip: String): MasaKerjaInfo? {
        val clean = nip.filter { it.isDigit() }
        if (clean.length < 14) return null
        val y = clean.substring(8, 12).toIntOrNull() ?: return null
        val m = clean.substring(12, 14).toIntOrNull() ?: return null
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        if (y !in 1970..currentYear || m !in 1..12) return null
        return MasaKerjaInfo(y, m, currentYear - y)
    }

    fun snapToPeriodeKpBkn(cal: Calendar): Calendar {
        val m = cal.get(Calendar.MONTH) + 1
        val y = cal.get(Calendar.YEAR)
        val nextM = PERIODE_KP_BKN_BULAN.firstOrNull { it >= m }
        return Calendar.getInstance().apply {
            if (nextM != null) set(y, nextM - 1, 1, 0, 0, 0)
            else set(y + 1, 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun hitungHariKerjaEfektif(startStr: String, endStr: String, holidays: List<HariLibur>): Pair<Int, Int> {
        val s = parseYmd(startStr)
        val e = parseYmd(endStr)
        if (s == null || e == null || e.before(s)) return 1 to 0
        val holSet = holidays.map { it.tanggal }.toSet()
        var kerja = 0
        var libur = 0
        val cur = s.clone() as Calendar
        while (!cur.after(e)) {
            val dow = cur.get(Calendar.DAY_OF_WEEK)
            val ymd = toYmd(cur)
            if (dow == Calendar.SUNDAY || dow == Calendar.SATURDAY || ymd in holSet) {
                libur++
            } else {
                kerja++
            }
            cur.add(Calendar.DAY_OF_MONTH, 1)
        }
        return kerja.coerceAtLeast(1) to libur
    }

    private fun daysBetween(from: Calendar, to: Calendar): Int {
        val diffMs = to.timeInMillis - from.timeInMillis
        return kotlin.math.ceil(diffMs / 86_400_000.0).toInt()
    }

    fun ekstrakJatuhTempo(catatan: String): String {
        val match = Regex("\\[Jatuh Tempo:\\s*(\\d{4}-\\d{2}-\\d{2})]").find(catatan)
        return match?.groupValues?.getOrNull(1) ?: ""
    }

    fun buildDuplicateKeySet(layanan: List<UsulanLayanan>): Set<String> {
        val set = mutableSetOf<String>()
        val activeStatuses = setOf(
            "Menunggu Verifikasi",
            "Diverifikasi Verifikator",
            "BTL (Berkas Tidak Lengkap)",
            "Proses BKN"
        )
        layanan.forEach { l ->
            if (l.status in activeStatuses) {
                set += "${l.nip}|${l.jenis}|ACTIVE"
            }
            val jt = ekstrakJatuhTempo(l.catatan)
            if (jt.isNotBlank()) {
                set += "${l.nip}|${l.jenis}|$jt"
            }
        }
        return set
    }

    fun evaluateEmployeeTriggers(p: PegawaiAsn, dupKeys: Set<String> = emptySet()): List<RadarEvent> {
        if (p.statusAktif == "Pensiun") return emptyList()
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val events = mutableListOf<RadarEvent>()
        var hasHukdis = p.hukdisAktif
        if (hasHukdis && p.hukdisTglSelesai.isNotBlank()) {
            val endHuk = parseYmd(p.hukdisTglSelesai)
            if (endHuk != null && endHuk.before(today)) {
                hasHukdis = false
            }
        }
        val skpBuruk = p.predikatSkp in listOf("Kurang", "Sangat Kurang", "Butuh Perbaikan")
        val akKurang = p.targetAngkaKredit > 0 && p.angkaKredit < p.targetAngkaKredit
        val isJf2Thn = p.jalurKp == "Fungsional"
        val kpInterval = if (isJf2Thn) 2 else INTERVAL_KP_TAHUN

        fun checkQueued(jenis: String, targetDate: String): Boolean =
            "${p.nip}|$jenis|ACTIVE" in dupKeys || "${p.nip}|$jenis|$targetDate" in dupKeys

        // 1. Kenaikan Pangkat PNS
        if (p.status == "PNS" && p.tmtPangkat.isNotBlank()) {
            val base = parseYmd(p.tmtPangkat)
            val nextGol = getNextGolongan(p.golongan)
            if (base != null && nextGol != null) {
                val rawTarget = (base.clone() as Calendar).apply { add(Calendar.YEAR, kpInterval) }
                val target = snapToPeriodeKpBkn(rawTarget)
                val diff = daysBetween(today, target)
                if (diff <= LEAD_TIME_HARI) {
                    val pend = p.pendidikanTerakhir.ifBlank { "S1" }
                    val maxGolPend = BATAS_PANGKAT_PENDIDIKAN[pend] ?: "IV/e"
                    val overEdu = !isJf2Thn && GOLONGAN_ORDER.indexOf(nextGol) > GOLONGAN_ORDER.indexOf(maxGolPend)
                    val blockReason = when {
                        hasHukdis -> "Hukdis Aktif"
                        skpBuruk -> "SKP ${p.predikatSkp}"
                        akKurang -> "AK ${p.angkaKredit}/${p.targetAngkaKredit}"
                        overEdu -> "Batas Ijazah $pend ($maxGolPend)"
                        else -> ""
                    }
                    val targetYmd = toYmd(target)
                    events += RadarEvent(
                        pegawai = p,
                        jenis = "Kenaikan Pangkat",
                        shortLabel = if (isJf2Thn) "KP JF" else "KP",
                        targetDate = targetYmd,
                        sisaHari = diff,
                        blockedByGuardrail = blockReason.isNotEmpty(),
                        blockReason = blockReason,
                        catatan = "Usulan Otomatis KP (${if (isJf2Thn) "Pilihan JF 2 Thn" else "Reguler 4 Thn"}): ${p.golongan} ke $nextGol",
                        alreadyQueued = checkQueued("Kenaikan Pangkat", targetYmd)
                    )
                }
            }
        }

        // 2. Perpanjangan Kontrak PPPK
        if (p.status == "PPPK" && p.tmtAkhirKontrak.isNotBlank()) {
            val end = parseYmd(p.tmtAkhirKontrak)
            if (end != null) {
                val diff = daysBetween(today, end)
                if (diff <= LEAD_TIME_HARI) {
                    val targetYmd = toYmd(end)
                    events += RadarEvent(
                        pegawai = p,
                        jenis = "Perpanjangan Kontrak PPPK",
                        shortLabel = "Kontrak",
                        targetDate = targetYmd,
                        sisaHari = diff,
                        blockedByGuardrail = false,
                        blockReason = "",
                        catatan = "Usulan Otomatis Perpanjangan Kontrak PPPK (Gol. ${p.golongan})",
                        alreadyQueued = checkQueued("Perpanjangan Kontrak PPPK", targetYmd)
                    )
                }
            }
        }

        // 3. KGB (+2 thn, H-60)
        if (p.tmtKgb.isNotBlank()) {
            val base = parseYmd(p.tmtKgb)
            if (base != null) {
                val target = (base.clone() as Calendar).apply { add(Calendar.YEAR, INTERVAL_KGB_TAHUN) }
                val diff = daysBetween(today, target)
                if (diff <= LEAD_TIME_KGB_HARI) {
                    val blockReason = when {
                        hasHukdis -> "Hukdis Aktif"
                        skpBuruk -> "SKP ${p.predikatSkp}"
                        else -> ""
                    }
                    val targetYmd = toYmd(target)
                    events += RadarEvent(
                        pegawai = p,
                        jenis = "Kenaikan Gaji Berkala (KGB)",
                        shortLabel = "KGB",
                        targetDate = targetYmd,
                        sisaHari = diff,
                        blockedByGuardrail = blockReason.isNotEmpty(),
                        blockReason = blockReason,
                        catatan = "Usulan Otomatis KGB 2 Tahunan (${p.status} Gol. ${p.golongan})",
                        alreadyQueued = checkQueued("Kenaikan Gaji Berkala (KGB)", targetYmd)
                    )
                }
            }
        }

        // 4. Pensiun BUP (H-365) — khusus PNS (PPPK mengikuti siklus kontrak 5 tahun)
        if (p.status != "PPPK") {
            val bup = if (p.bupUsia > 0) p.bupUsia else deteksiBupUsia(p.jabatan)
            val tPensiun = hitungTmtPensiunDariNip(p.nip, bup)
            if (tPensiun != null) {
                val diff = daysBetween(today, tPensiun)
                if (diff <= LEAD_TIME_PENSIUN_HARI) {
                    val targetYmd = toYmd(tPensiun)
                    events += RadarEvent(
                        pegawai = p,
                        jenis = "Pensiun BUP",
                        shortLabel = "BUP $bup",
                        targetDate = targetYmd,
                        sisaHari = diff,
                        blockedByGuardrail = false,
                        blockReason = "",
                        catatan = "Usulan Otomatis Pensiun BUP Usia $bup Thn (dari NIP)",
                        alreadyQueued = checkQueued("Pensiun BUP", targetYmd)
                    )
                }
            }
        }

        // 5. Satyalancana Karya Satya
        if (p.status == "PNS") {
            val mk = hitungMasaKerjaDariNip(p.nip)
            if (mk != null && mk.masaKerjaTahun in listOf(10, 20, 30)) {
                val targetSlks = "${today.get(Calendar.YEAR)}-08-17"
                val slksCal = parseYmd(targetSlks)
                val diff = if (slksCal != null) daysBetween(today, slksCal) else 0
                val blockReason = when {
                    hasHukdis -> "Hukdis Aktif"
                    skpBuruk -> "SKP ${p.predikatSkp}"
                    else -> ""
                }
                events += RadarEvent(
                    pegawai = p,
                    jenis = "Satyalancana Karya Satya",
                    shortLabel = "SLKS ${mk.masaKerjaTahun} Thn",
                    targetDate = targetSlks,
                    sisaHari = diff,
                    blockedByGuardrail = blockReason.isNotEmpty(),
                    blockReason = blockReason,
                    catatan = "Usulan Otomatis Satyalancana Karya Satya ${mk.masaKerjaTahun} Tahun (CPNS ${mk.tahunPengangkatan})",
                    alreadyQueued = checkQueued("Satyalancana Karya Satya", targetSlks)
                )
            }
        }

        return events
    }

    fun buildKalenderProyeksi12Bulan(pegawai: List<PegawaiAsn>, layanan: List<UsulanLayanan>): List<KalenderBulanItem> {
        val dupKeys = buildDuplicateKeySet(layanan)
        val allEvents = pegawai.flatMap { evaluateEmployeeTriggers(it, dupKeys) }
        val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val now = Calendar.getInstance()
        return (0 until 12).map { offset ->
            val cal = (now.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
            val yr = cal.get(Calendar.YEAR)
            val m1 = cal.get(Calendar.MONTH) + 1
            val key = String.format(Locale.US, "%04d-%02d", yr, m1)
            val label = "${monthNames[m1 - 1]} $yr"
            val matched = allEvents.filter { it.targetDate.startsWith(key) }
            KalenderBulanItem(
                monthKey = key,
                label = label,
                isPeriodeKpBkn = m1 in PERIODE_KP_BKN_BULAN,
                events = matched
            )
        }
    }

    fun generateNextNomorSk(jenis: String, existingIssuedCount: Int, pltCount: Int): String {
        val yr = Calendar.getInstance().get(Calendar.YEAR)
        val prefixMap = mapOf(
            "Kenaikan Pangkat" to "823",
            "Kenaikan Gaji Berkala (KGB)" to "822.3",
            "Perpanjangan Kontrak PPPK" to "814.1",
            "Pensiun BUP" to "882",
            "Pensiun APS (Pensiun Dini)" to "882.1",
            "Pensiun Janda / Duda" to "882.2",
            "Satyalancana Karya Satya" to "861.1",
            "Pelaksana Tugas (Plt.)" to "821.2",
            "Pelaksana Harian (Plh.)" to "821.2"
        )
        val kode = prefixMap[jenis] ?: "800.1"
        val agenda = existingIssuedCount + pltCount + 1
        return "$kode/${String.format(Locale.US, "%03d", agenda)}/BKPSDM/$yr"
    }

    fun computeMasterSyncChanges(
        usulan: UsulanLayanan,
        pegawai: PegawaiAsn,
        existingLogs: List<LogAktivitas>,
        tmtBerlakuInput: String = "",
        durasiKontrakTahun: Int = 5
    ): SyncMasterOutcome {
        if (existingLogs.any { it.kategori == "AUDIT_SYNC" && it.refId == usulan.kodeUsulan }) {
            return SyncMasterOutcome(null, "")
        }

        val tmtCal = parseYmd(tmtBerlakuInput)
            ?: parseYmd(ekstrakJatuhTempo(usulan.catatan))
            ?: Calendar.getInstance()
        val tmtStr = toYmd(tmtCal)
        val changes = mutableListOf<String>()
        var updated = pegawai

        when (usulan.jenis) {
            "Kenaikan Pangkat" -> {
                val golLama = pegawai.golongan
                val golBaru = getNextGolongan(golLama)
                val targetCal = parseYmd(tmtBerlakuInput)
                    ?: parseYmd(ekstrakJatuhTempo(usulan.catatan))
                    ?: parseYmd(pegawai.tmtPangkat)?.apply { add(Calendar.YEAR, INTERVAL_KP_TAHUN) }
                    ?: Calendar.getInstance()
                val newTmt = toYmd(targetCal)
                val finalGol = golBaru ?: golLama
                if (golBaru != null) changes += "Golongan $golLama -> $golBaru"
                changes += "TMT Pangkat -> $newTmt"
                updated = pegawai.copy(
                    golongan = finalGol,
                    tmtPangkat = newTmt,
                    riwayatKarier = listOf(
                        RiwayatKarierItem(newTmt, "Kenaikan Pangkat (Auto-Sync)", "Naik pangkat dari $golLama ke $finalGol (${usulan.kodeUsulan})")
                    ) + pegawai.riwayatKarier
                )
            }
            "Kenaikan Gaji Berkala (KGB)" -> {
                val targetCal = parseYmd(tmtBerlakuInput)
                    ?: parseYmd(ekstrakJatuhTempo(usulan.catatan))
                    ?: parseYmd(pegawai.tmtKgb)?.apply { add(Calendar.YEAR, INTERVAL_KGB_TAHUN) }
                    ?: Calendar.getInstance()
                val newTmt = toYmd(targetCal)
                val mkgLama = pegawai.mkgTahun
                val mkgBaru = mkgLama + 2
                val gajiLama = hitungGajiPokokMkg(pegawai.golongan, mkgLama)
                val gajiBaru = hitungGajiPokokMkg(pegawai.golongan, mkgBaru)
                changes += "TMT KGB -> $newTmt, MKG $mkgLama->$mkgBaru Thn (${formatRupiah(gajiLama)} -> ${formatRupiah(gajiBaru)})"
                updated = pegawai.copy(
                    mkgTahun = mkgBaru,
                    tmtKgb = newTmt,
                    riwayatKarier = listOf(
                        RiwayatKarierItem(newTmt, "Kenaikan Gaji Berkala (KGB)", "KGB Gol. ${pegawai.golongan} MKG $mkgBaru Thn: ${formatRupiah(gajiBaru)} (${usulan.kodeUsulan})")
                    ) + pegawai.riwayatKarier
                )
            }
            "Perpanjangan Kontrak PPPK" -> {
                val durasi = if (durasiKontrakTahun > 0) durasiKontrakTahun else 5
                val base = parseYmd(tmtBerlakuInput)
                    ?: parseYmd(ekstrakJatuhTempo(usulan.catatan))
                    ?: parseYmd(pegawai.tmtAkhirKontrak)
                    ?: Calendar.getInstance()
                val baseYmd = toYmd(base)
                val akhirCal = (base.clone() as Calendar).apply { add(Calendar.YEAR, durasi) }
                val akhirStr = toYmd(akhirCal)
                changes += "TMT Akhir Kontrak -> $akhirStr (+$durasi thn)"
                updated = pegawai.copy(
                    tmtAkhirKontrak = akhirStr,
                    riwayatKarier = listOf(
                        RiwayatKarierItem(baseYmd, "Perpanjangan Kontrak PPPK (+$durasi Thn)", "Berlaku hingga $akhirStr (${usulan.kodeUsulan})")
                    ) + pegawai.riwayatKarier
                )
            }
            "Pensiun BUP", "Pensiun APS (Pensiun Dini)", "Pensiun Janda / Duda" -> {
                changes += "Status Kedinasan -> ${usulan.jenis} / Purna Tugas (TMT $tmtStr, +1 Formasi Lowong Bezeting)"
                updated = pegawai.copy(
                    statusAktif = "Pensiun",
                    riwayatKarier = listOf(
                        RiwayatKarierItem(tmtStr, usulan.jenis, "Purna Tugas pada Golongan ${pegawai.golongan} (${usulan.kodeUsulan})")
                    ) + pegawai.riwayatKarier
                )
            }
            "Mutasi / Pindah Instansi" -> {
                val unitLama = pegawai.unitKerja
                val newUnit = usulan.mutasiUnitTujuan.ifBlank { pegawai.unitKerja }
                val newJab = usulan.mutasiJabatanTujuan.ifBlank { pegawai.jabatan }
                changes += "Mutasi Unit: $unitLama -> $newUnit ($newJab)"
                updated = pegawai.copy(
                    unitKerja = newUnit,
                    jabatan = newJab,
                    tmtJabatan = tmtStr,
                    riwayatKarier = listOf(
                        RiwayatKarierItem(tmtStr, "Mutasi / Alih Tugas", "$newJab pada $newUnit (${usulan.kodeUsulan})")
                    ) + pegawai.riwayatKarier
                )
            }
            "e-Cuti Tahunan" -> {
                val hari = if (usulan.cutiHariKerja > 0) usulan.cutiHariKerja else 1
                val sisaAwal = pegawai.kuotaCutiTahunan
                val sisaBaru = (sisaAwal - hari).coerceAtLeast(0)
                changes += "Kuota Cuti Tahunan $sisaAwal -> $sisaBaru hari (-$hari hari kerja)"
                updated = pegawai.copy(kuotaCutiTahunan = sisaBaru)
            }
            "Peremajaan Data Mandiri (PDM)" -> {
                val json = runCatching { JSONObject(usulan.pdmJson) }.getOrNull()
                if (usulan.pdmCategory == "diklat" && json != null) {
                    val namaDiklat = json.optString("nama", usulan.pdmSummary)
                    val jp = json.optInt("jp", 0).coerceAtLeast(0)
                    val tahun = json.optString("tahun", Calendar.getInstance().get(Calendar.YEAR).toString())
                    changes += "PDM Diklat Disetujui: +$jp JP ($namaDiklat)"
                    updated = pegawai.copy(
                        diklatList = listOf(DiklatItem(namaDiklat, jp, tahun)) + pegawai.diklatList,
                        jpDiklat = pegawai.jpDiklat + jp
                    )
                } else if (usulan.pdmCategory == "keluarga" && json != null) {
                    val hub = json.optString("hubungan", "Keluarga")
                    val nm = json.optString("nama", usulan.pdmSummary)
                    val tgl = json.optString("tglLahir", "")
                    changes += "PDM Keluarga (KP4) Disetujui: $hub — $nm"
                    updated = pegawai.copy(
                        keluargaList = pegawai.keluargaList + KeluargaItem(hub, nm, tgl)
                    )
                }
            }
        }

        return if (changes.isEmpty()) SyncMasterOutcome(null, "")
        else SyncMasterOutcome(updated, changes.joinToString(", "))
    }

    fun buildSimulasiEmailBody(usulan: UsulanLayanan, config: WorkspaceConfig, jatuhTempo: String, sisaHari: Int): String {
        val syarat = (SYARAT_BERKAS_MAP[usulan.jenis] ?: listOf("Dokumen pendukung layanan")).joinToString("\n• ", prefix = "• ")
        val waktu = if (sisaHari <= 0) "Sudah Jatuh Tempo" else "H-$sisaHari hari"
        return buildString {
            appendLine(config.namaInstansi)
            appendLine("Yth. ${usulan.nama} (NIP. ${usulan.nip}),")
            appendLine("Sistem mendeteksi jadwal layanan Anda memasuki masa persiapan ($waktu) dan telah didaftarkan otomatis:")
            appendLine("ID Usulan: ${usulan.kodeUsulan} | Layanan: ${usulan.jenis} | Jatuh Tempo: ${formatIndoLong(jatuhTempo)}")
            appendLine("Persyaratan Dokumen:")
            append(syarat)
        }
    }

    fun buildTelegramNotifText(created: List<UsulanLayanan>): String = buildString {
        appendLine("Terdeteksi ${created.size} usulan otomatis masuk antrean verifikasi:")
        created.forEachIndexed { idx, u ->
            appendLine("${idx + 1}. ${u.nama} (${u.nip}) — ${u.jenis} [${u.kodeUsulan}]")
        }
    }.trim()

    fun parseImportCsv(rawCsv: String): List<PegawaiAsn> {
        val lines = rawCsv.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val startIndex = if (lines.first().lowercase(Locale.US).startsWith("nip")) 1 else 0
        return lines.drop(startIndex).mapNotNull { line ->
            val cols = line.split(",").map { it.trim().trim('"') }
            if (cols.size < 6) return@mapNotNull null
            val nip = cols[0]
            val nama = cols[1]
            if (nip.length < 8 || nama.length < 2) return@mapNotNull null
            val status = if (cols.getOrNull(2).equals("PPPK", ignoreCase = true)) "PPPK" else "PNS"
            val golongan = cols.getOrNull(3).orEmpty().ifBlank { if (status == "PPPK") "IX" else "III/a" }
            val jabatan = cols.getOrNull(4).orEmpty().ifBlank { "Staf Pelaksana" }
            val unitKerja = cols.getOrNull(5).orEmpty().ifBlank { "Unit Umum" }
            val tmtJabatan = cols.getOrNull(6).orEmpty()
            val email = cols.getOrNull(7).orEmpty()
            val tmtPangkat = cols.getOrNull(8).orEmpty()
            val tmtAkhirKontrak = cols.getOrNull(9).orEmpty()
            val tmtKgb = cols.getOrNull(10).orEmpty()
            val bup = cols.getOrNull(11)?.toIntOrNull()?.coerceIn(50, 75) ?: deteksiBupUsia(jabatan)
            PegawaiAsn(
                nip = nip,
                nama = nama,
                status = status,
                golongan = golongan,
                jabatan = jabatan,
                unitKerja = unitKerja,
                tmtJabatan = tmtJabatan,
                email = email,
                tmtPangkat = tmtPangkat,
                tmtAkhirKontrak = tmtAkhirKontrak,
                tmtKgb = tmtKgb,
                bupUsia = bup,
                statusAktif = "Aktif"
            )
        }
    }

    fun exportDukCsv(pegawai: List<PegawaiAsn>): String = buildString {
        appendLine("nip,nama,status,golongan,jabatan,unitKerja,tmtJabatan,email,tmtPangkat,tmtAkhirKontrak,tmtKgb,bupUsia,durasiKontrakTahun")
        pegawai.forEach { p ->
            fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
            appendLine(
                listOf(
                    esc(p.nip), esc(p.nama), esc(p.status), esc(p.golongan), esc(p.jabatan),
                    esc(p.unitKerja), esc(p.tmtJabatan), esc(p.email), esc(p.tmtPangkat),
                    esc(p.tmtAkhirKontrak), esc(p.tmtKgb), p.bupUsia.toString(), p.durasiKontrakTahun.toString()
                ).joinToString(",")
            )
        }
    }

    fun exportExecutiveExcelCsv(
        pegawai: List<PegawaiAsn>,
        bezetingSummary: List<com.example.data.BezetingSummaryRow>,
        presensi: List<com.example.data.PresensiRecord>,
        config: WorkspaceConfig
    ): String = buildString {
        fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
        append('\uFEFF') // UTF-8 BOM for Microsoft Excel compatibility
        appendLine("LAPORAN STATISTIK EKSEKUTIF KEPEGAWAIAN,${esc(config.namaInstansi)}")
        appendLine("Tanggal Cetak,${esc(formatIndoLong(todayYmd()))}")
        appendLine()

        val aktif = pegawai.filter { !it.statusAktif.equals("Pensiun", ignoreCase = true) }
        val pns = aktif.count { it.status.equals("PNS", ignoreCase = true) }
        val pppk = aktif.count { it.status.equals("PPPK", ignoreCase = true) }
        val pensiun = pegawai.count { it.statusAktif.equals("Pensiun", ignoreCase = true) }
        appendLine("RINGKASAN KOMPOSISI ASN,Jumlah")
        appendLine("Total Master ASN,${pegawai.size}")
        appendLine("PNS Aktif,$pns")
        appendLine("PPPK Aktif,$pppk")
        appendLine("Purna Tugas / Pensiun,$pensiun")
        appendLine("Kepatuhan Diklat >= 20 JP,${aktif.count { it.jpDiklat >= 20 }}")
        appendLine("Guardrail Hukdis Aktif,${aktif.count { it.hukdisAktif }}")
        appendLine()

        appendLine("KOMPOSISI PER UNIT KERJA,Total ASN,PNS,PPPK")
        aktif.groupBy { it.unitKerja.ifBlank { "Lainnya" } }.toSortedMap().forEach { (unit, list) ->
            appendLine("${esc(unit)},${list.size},${list.count { it.status == "PNS" }},${list.count { it.status == "PPPK" }}")
        }
        appendLine()

        appendLine("KOMPOSISI PER GOLONGAN,Jumlah")
        aktif.groupBy { "${it.status} ${it.golongan}" }.toSortedMap().forEach { (gol, list) ->
            appendLine("${esc(gol)},${list.size}")
        }
        appendLine()

        appendLine("KOMPOSISI PER PENDIDIKAN,Jumlah")
        aktif.groupBy { it.pendidikanTerakhir.ifBlank { "-" } }.toSortedMap().forEach { (pend, list) ->
            appendLine("${esc(pend)},${list.size}")
        }
        appendLine()

        appendLine("REKAP BEZETING / FORMASI ABK,Unit Kerja,Jabatan,Kebutuhan ABK,Terisi,Selisih")
        bezetingSummary.forEach { row ->
            appendLine(
                "${esc(row.bezeting.kodeFormasi)},${esc(row.bezeting.unitKerja)},${esc(row.bezeting.jabatan)},${row.bezeting.kebutuhanAbk},${row.eksisting},${row.selisih}"
            )
        }
        if (presensi.isNotEmpty()) {
            appendLine()
            appendLine("REKAP PRESENSI & TPP,Bulan,NIP,Nama,Hadir,Hari Kerja,Alpa,Telat (Mnt),Potongan %,TPP Bersih")
            presensi.forEach { pr ->
                appendLine(
                    "${esc(pr.bulanKey)},${esc(pr.nip)},${esc(pr.nama)},${pr.hadir},${pr.hariKerja},${pr.tanpaKeterangan},${pr.terlambatMenit},${pr.potonganPersen},${pr.tppBersih}"
                )
            }
        }
    }

    fun exportJsonBackup(
        pegawai: List<PegawaiAsn>,
        layanan: List<UsulanLayanan>,
        bezeting: List<FormasiBezeting>,
        pltList: List<PenugasanPlt>,
        holidays: List<HariLibur>,
        config: WorkspaceConfig
    ): String = JSONObject().apply {
        put("app", "SNIPERS (System Information Personel)")
        put("exportedAt", nowTimestampText())
        put("pegawai", JSONArray(pegawai.map { SiasnJsonCodec.pegawaiToJson(it) }))
        put("layanan", JSONArray(layanan.map { SiasnJsonCodec.layananToJson(it) }))
        put("bezeting", JSONArray(bezeting.map { SiasnJsonCodec.bezetingToJson(it) }))
        put("pltList", JSONArray(pltList.map { SiasnJsonCodec.pltToJson(it) }))
        put("holidays", JSONArray(holidays.map { SiasnJsonCodec.holidayToJson(it) }))
        put("config", SiasnJsonCodec.configToJson(config))
    }.toString(2)

    fun parseBackupJson(rawJson: String): ParsedBackupData? {
        return runCatching {
            val root = JSONObject(rawJson)
            val pegawai = SiasnJsonCodec.parsePegawaiArray(root.optJSONArray("pegawai"))
            val layanan = SiasnJsonCodec.parseLayananArray(root.optJSONArray("layanan"))
            val bezeting = SiasnJsonCodec.parseBezetingArray(root.optJSONArray("bezeting"))
            val plt = SiasnJsonCodec.parsePltArray(root.optJSONArray("pltList"))
            val holidays = SiasnJsonCodec.parseHolidayArray(root.optJSONArray("holidays"))
            val cfgObj = root.optJSONObject("config")
            val cfgMap = cfgObj?.let { c ->
                mapOf(
                    "namaInstansi" to c.optString("namaInstansi").takeIf { it.length >= 2 },
                    "alamatInstansi" to c.optString("alamatInstansi"),
                    "namaPejabat" to c.optString("namaPejabat").takeIf { it.length >= 2 },
                    "jabatanPejabat" to c.optString("jabatanPejabat"),
                    "nipPejabat" to c.optString("nipPejabat"),
                    "kotaPenetapan" to c.optString("kotaPenetapan"),
                    "passphraseTte" to c.optString("passphraseTte").takeIf { it.length >= 4 },
                    "teksPembuka" to c.optString("teksPembuka"),
                    "teksPenutup" to c.optString("teksPenutup")
                ).filterValues { it != null }.mapValues { it.value!! }
            }
            ParsedBackupData(pegawai, layanan, bezeting, plt, holidays, cfgMap)
        }.getOrNull()
    }
}
