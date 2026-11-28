package com.example.util

import android.content.Context
import android.content.Intent
import com.example.auth.AutoLockGuard
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import com.example.data.BezetingSummaryRow
import com.example.data.PegawaiAsn
import com.example.data.PenugasanPlt
import com.example.data.PresensiRecord
import com.example.data.UsulanLayanan
import com.example.data.WorkspaceConfig
import com.example.domain.SiasnEngine
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

object PdfGenerator {

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        text.split("\n").forEach { para ->
            val words = para.split(" ")
            var current = ""
            words.forEach { w ->
                val test = if (current.isEmpty()) w else "$current $w"
                if (paint.measureText(test) <= maxWidth) {
                    current = test
                } else {
                    if (current.isNotEmpty()) lines += current
                    current = w
                }
            }
            if (current.isNotEmpty()) lines += current
        }
        return lines
    }

    private fun drawVerificationQrBox(canvas: Canvas, seed: String, x: Float, y: Float, size: Float) {
        val bgPaint = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
        val borderPaint = Paint().apply { color = "#0D1B47".toColorInt(); style = Paint.Style.STROKE; strokeWidth = 1.5f }
        val darkPaint = Paint().apply { color = "#0D1B47".toColorInt(); style = Paint.Style.FILL }
        canvas.drawRect(x, y, x + size, y + size, bgPaint)
        canvas.drawRect(x, y, x + size, y + size, borderPaint)

        val qrMatrix = QrCodeUtils.generateQrMatrix(seed)
        if (qrMatrix != null && qrMatrix.size > 0) {
            val pad = 3f
            val cell = (size - pad * 2f) / qrMatrix.size
            val startX = x + pad
            val startY = y + pad
            for (r in 0 until qrMatrix.size) {
                for (c in 0 until qrMatrix.size) {
                    if (qrMatrix.get(c, r)) {
                        canvas.drawRect(
                            startX + c * cell,
                            startY + r * cell,
                            startX + (c + 1) * cell + 0.15f,
                            startY + (r + 1) * cell + 0.15f,
                            darkPaint
                        )
                    }
                }
            }
            return
        }

        // Fallback visual grid if encoding fails
        val grid = 13
        val cell = (size - 8f) / grid
        val startX = x + 4f
        val startY = y + 4f
        val hash = seed.hashCode()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inCorner = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                val pseudoBit = ((hash xor (r * 31 + c * 17)) and 1) == 1
                if (inCorner || pseudoBit) {
                    canvas.drawRect(
                        startX + c * cell,
                        startY + r * cell,
                        startX + (c + 1) * cell - 0.5f,
                        startY + (r + 1) * cell - 0.5f,
                        darkPaint
                    )
                }
            }
        }
    }

    fun renderUsulanSkPdf(
        context: Context,
        usulan: UsulanLayanan,
        pegawai: PegawaiAsn?,
        config: WorkspaceConfig
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val navy = Paint().apply { color = "#0D1B47".toColorInt(); typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textSize = 13f }
        val sub = Paint().apply { color = "#334155".toColorInt(); typeface = Typeface.SERIF; textSize = 9.5f }
        val title = Paint().apply { color = Color.BLACK; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textSize = 13f; textAlign = Paint.Align.CENTER }
        val body = Paint().apply { color = Color.BLACK; typeface = Typeface.SERIF; textSize = 10.5f }
        val bold = Paint().apply { color = Color.BLACK; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textSize = 10.5f }
        val linePaint = Paint().apply { color = "#0D1B47".toColorInt(); strokeWidth = 2f }

        // Kop Surat
        navy.textAlign = Paint.Align.CENTER
        sub.textAlign = Paint.Align.CENTER
        c.drawText("PEMERINTAH REPUBLIK INDONESIA", 297.5f, 52f, navy)
        c.drawText(config.namaInstansi.uppercase(), 297.5f, 70f, navy)
        c.drawText(config.alamatInstansi, 297.5f, 86f, sub)
        c.drawLine(48f, 98f, 547f, 98f, linePaint)

        val nomorSk = usulan.nomorSk.ifBlank { "DRAFT/${usulan.kodeUsulan}/SIASN/2026" }
        val tmt = usulan.tmtBerlaku.ifBlank { SiasnEngine.todayYmd() }
        val tglCetak = usulan.tanggalCetak.ifBlank { SiasnEngine.todayYmd() }

        val heading = when {
            usulan.jenis.contains("KGB", ignoreCase = true) -> "SURAT PEMBERITAHUAN KENAIKAN GAJI BERKALA"
            usulan.jenis.contains("Cuti", ignoreCase = true) -> "SURAT IZIN CUTI PEGAWAI NEGERI SIPIL / ASN"
            else -> "SURAT KEPUTUSAN / PERTIMBANGAN TEKNIS KEPEGAWAIAN"
        }

        var y = 130f
        c.drawText(heading, 297.5f, y, title)
        y += 18f
        c.drawText("Nomor: $nomorSk", 297.5f, y, sub)

        y += 28f
        val pembuka = config.teksPembuka
            .replace("{{ID_USULAN}}", usulan.kodeUsulan)
            .replace("{{TANGGAL_USULAN}}", SiasnEngine.formatIndoLong(usulan.tanggal))
            .replace("{{JENIS_LAYANAN}}", usulan.jenis)
        wrapText(pembuka, body, 495f).forEach { ln ->
            c.drawText(ln, 50f, y, body)
            y += 16f
        }

        y += 12f
        val rows = mutableListOf(
            "Nama Lengkap" to usulan.nama,
            "NIP" to usulan.nip,
            "Status / Golongan" to "${pegawai?.status ?: "PNS"} • ${pegawai?.golongan ?: "-"}",
            "Jabatan" to (pegawai?.jabatan ?: "-"),
            "Unit Kerja" to (pegawai?.unitKerja ?: "-"),
            "Jenis Layanan" to usulan.jenis,
            "TMT Berlaku" to SiasnEngine.formatIndoLong(tmt)
        )
        if (usulan.jenis.contains("KGB", ignoreCase = true) && pegawai != null) {
            val mkgLama = (pegawai.mkgTahun - 2).coerceAtLeast(0)
            val gajiLama = SiasnEngine.hitungGajiPokokMkg(pegawai.golongan, mkgLama)
            val gajiBaru = SiasnEngine.hitungGajiPokokMkg(pegawai.golongan, pegawai.mkgTahun)
            rows += "Gaji Pokok Lama" to "${SiasnEngine.formatRupiah(gajiLama)} (MKG $mkgLama Thn)"
            rows += "Gaji Pokok Baru" to "${SiasnEngine.formatRupiah(gajiBaru)} (MKG ${pegawai.mkgTahun} Thn)"
        }
        if (usulan.jenis.contains("Cuti", ignoreCase = true) && usulan.cutiMulai.isNotBlank()) {
            rows += "Periode Cuti" to "${SiasnEngine.formatIndoLong(usulan.cutiMulai)} s.d. ${SiasnEngine.formatIndoLong(usulan.cutiSelesai)} (${usulan.cutiHariKerja} hari kerja)"
        }
        if (usulan.catatanSk.isNotBlank()) {
            rows += "Keterangan Penetapan" to usulan.catatanSk
        }

        rows.forEach { (k, v) ->
            c.drawText(k, 60f, y, bold)
            c.drawText(":", 205f, y, body)
            val wrapped = wrapText(v, body, 325f)
            wrapped.forEachIndexed { idx, wLine ->
                c.drawText(wLine, 218f, y + idx * 15f, body)
            }
            y += (wrapped.size.coerceAtLeast(1) * 15f) + 6f
        }

        y += 14f
        val penutup = config.teksPenutup
            .replace("{{NOMOR_SK}}", nomorSk)
            .replace("{{TMT_BERLAKU}}", SiasnEngine.formatIndoLong(tmt))
        wrapText(penutup, body, 495f).forEach { ln ->
            c.drawText(ln, 50f, y, body)
            y += 16f
        }

        // Signature + QR TTE
        val sigY = (y + 36f).coerceAtLeast(560f)
        drawVerificationQrBox(c, "$nomorSk|${usulan.nip}|${usulan.kodeUsulan}", 54f, sigY + 12f, 82f)
        val qrLabel = Paint().apply { color = "#059669".toColorInt(); typeface = Typeface.DEFAULT_BOLD; textSize = 8.5f }
        c.drawText("TERVERIFIKASI TTE ELEKTRONIK", 54f, sigY + 108f, qrLabel)
        c.drawText("Kode: ${usulan.kodeUsulan}", 54f, sigY + 120f, Paint().apply { textSize = 8.5f; color = Color.DKGRAY })

        c.drawText("Ditetapkan di ${config.kotaPenetapan}", 335f, sigY, body)
        c.drawText("Pada tanggal ${SiasnEngine.formatIndoLong(tglCetak)}", 335f, sigY + 16f, body)
        c.drawText(config.jabatanPejabat, 335f, sigY + 34f, bold)
        c.drawText("[Ditandatangani Secara Elektronik]", 335f, sigY + 72f, Paint().apply { textSize = 9f; color = "#0284C7".toColorInt() })
        c.drawText(config.namaPejabat, 335f, sigY + 104f, bold)
        c.drawText("NIP. ${config.nipPejabat}", 335f, sigY + 120f, body)

        doc.finishPage(page)
        val outFile = exportFile(context, "SK_${usulan.kodeUsulan}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun renderPltSprintPdf(context: Context, plt: PenugasanPlt, config: WorkspaceConfig): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        val navy = Paint().apply { color = "#0D1B47".toColorInt(); typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textSize = 13f; textAlign = Paint.Align.CENTER }
        val body = Paint().apply { color = Color.BLACK; typeface = Typeface.SERIF; textSize = 11f }
        val bold = Paint().apply { color = Color.BLACK; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textSize = 11f }
        val linePaint = Paint().apply { color = "#0D1B47".toColorInt(); strokeWidth = 2f }

        c.drawText(config.namaInstansi.uppercase(), 297.5f, 60f, navy)
        c.drawLine(48f, 80f, 547f, 80f, linePaint)

        c.drawText("SURAT PERINTAH PELAKSANA TUGAS (${plt.jenisTugas})", 297.5f, 118f, navy)
        c.drawText("Nomor: ${plt.nomorSprint}", 297.5f, 138f, Paint().apply { textSize = 11f; textAlign = Paint.Align.CENTER })

        var y = 180f
        c.drawText("Yang bertanda tangan di bawah ini memerintahkan kepada:", 52f, y, body)
        y += 28f
        val rows = listOf(
            "Nama" to plt.nama,
            "NIP" to plt.nip,
            "Golongan" to plt.golongan.ifBlank { "-" },
            "Jabatan Definitif" to plt.jabatanDefinitif,
            "Tugas Tambahan" to plt.jenisTugas,
            "Jabatan Rangkap" to plt.jabatanRangkap,
            "Unit Kerja" to plt.unitKerjaRangkap,
            "Masa Berlaku" to "${SiasnEngine.formatIndoLong(plt.tmtMulai)} s.d. ${SiasnEngine.formatIndoLong(plt.tmtSelesai)}"
        )
        rows.forEach { (k, v) ->
            c.drawText(k, 60f, y, bold)
            c.drawText(": $v", 200f, y, body)
            y += 22f
        }

        drawVerificationQrBox(c, plt.nomorSprint, 54f, 540f, 80f)
        c.drawText("${config.kotaPenetapan}, ${SiasnEngine.formatIndoLong(plt.tmtMulai)}", 335f, 545f, body)
        c.drawText(config.jabatanPejabat, 335f, 565f, bold)
        c.drawText(config.namaPejabat, 335f, 625f, bold)
        c.drawText("NIP. ${config.nipPejabat}", 335f, 643f, body)

        doc.finishPage(page)
        val outFile = exportFile(context, "Sprint_Plt_${plt.nomorSprint.replace("/", "_")}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun renderDukLandscapePdf(context: Context, pegawai: List<PegawaiAsn>, config: WorkspaceConfig): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(842, 595, 1).create())
        val c = page.canvas

        val header = Paint().apply { color = "#0D1B47".toColorInt(); typeface = Typeface.DEFAULT_BOLD; textSize = 13f }
        val cell = Paint().apply { color = Color.BLACK; textSize = 9f }
        val cellBold = Paint().apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textSize = 9f }
        val bar = Paint().apply { color = "#0D1B47".toColorInt() }
        val divider = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

        c.drawText("DAFTAR URUT KEPANGKATAN (DUK) ASN — ${config.namaInstansi}", 32f, 40f, header)
        c.drawText("Dicetak: ${SiasnEngine.formatIndoLong(SiasnEngine.todayYmd())} • Total: ${pegawai.size} Pegawai", 32f, 56f, cell)

        c.drawRect(30f, 70f, 812f, 92f, bar)
        c.drawText("No", 36f, 84f, cellBold)
        c.drawText("NIP", 62f, 84f, cellBold)
        c.drawText("Nama Pegawai", 185f, 84f, cellBold)
        c.drawText("Gol.", 360f, 84f, cellBold)
        c.drawText("Jabatan", 412f, 84f, cellBold)
        c.drawText("Unit Kerja", 595f, 84f, cellBold)
        c.drawText("Pensiun / Kontrak", 732f, 84f, cellBold)

        var y = 110f
        pegawai.take(22).forEachIndexed { idx, p ->
            val estLabel = if (p.status.equals("PPPK", ignoreCase = true)) {
                if (p.tmtAkhirKontrak.isNotBlank()) "Ktk ${SiasnEngine.formatIndoShort(p.tmtAkhirKontrak)}"
                else "Kontrak ${p.durasiKontrakTahun} Thn"
            } else {
                val tPen = SiasnEngine.hitungTmtPensiunDariNip(p.nip, p.bupUsia)
                if (tPen != null) SiasnEngine.formatIndoShort(SiasnEngine.toYmd(tPen)) else "-"
            }
            c.drawText("${idx + 1}", 36f, y, cell)
            c.drawText(p.nip, 62f, y, cell)
            c.drawText(p.nama.take(28), 185f, y, cell)
            c.drawText("${p.status} ${p.golongan}", 360f, y, cell)
            c.drawText(p.jabatan.take(30), 412f, y, cell)
            c.drawText(p.unitKerja.take(23), 595f, y, cell)
            c.drawText(estLabel, 732f, y, cell)
            c.drawLine(30f, y + 5f, 812f, y + 5f, divider)
            y += 20f
        }

        doc.finishPage(page)
        val outFile = exportFile(context, "Laporan_DUK_SIASN_${SiasnEngine.todayYmd()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun renderVirtualCardPdf(context: Context, pegawai: PegawaiAsn, config: WorkspaceConfig): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(460, 290, 1).create())
        val c = page.canvas

        val bg = Paint().apply { color = "#0D1B47".toColorInt() }
        val accent = Paint().apply { color = "#0284C7".toColorInt() }
        val white = Paint().apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textSize = 13f }
        val sub = Paint().apply { color = "#BAE6FD".toColorInt(); textSize = 10f }

        c.drawRoundRect(16f, 16f, 444f, 274f, 18f, 18f, bg)
        c.drawRect(16f, 74f, 444f, 77f, accent)
        c.drawText("REPUBLIK INDONESIA", 32f, 42f, sub)
        c.drawText("KARTU IDENTITAS ASN VIRTUAL • SNIPERS", 32f, 60f, white)

        val photoBitmap = PhotoUtils.decodeBase64ToBitmap(pegawai.photoBase64)
        val textX = if (photoBitmap != null) 118f else 32f
        if (photoBitmap != null) {
            val frameBg = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
            c.drawRoundRect(32f, 96f, 106f, 184f, 8f, 8f, frameBg)
            c.drawBitmap(photoBitmap, null, RectF(35f, 99f, 103f, 181f), null)
            photoBitmap.recycle()
        }

        c.drawText(pegawai.nama.take(30), textX, 114f, white)
        c.drawText("NIP. ${pegawai.nip}", textX, 134f, sub)
        c.drawText("${pegawai.status} • Golongan ${pegawai.golongan} (${pegawai.statusAktif})", textX, 156f, sub)
        c.drawText(pegawai.jabatan.take(36), textX, 178f, Paint().apply { color = Color.WHITE; textSize = 10f })
        c.drawText(pegawai.unitKerja.take(36), textX, 196f, sub)
        if (pegawai.status.equals("PPPK", ignoreCase = true) && pegawai.tmtAkhirKontrak.isNotBlank()) {
            c.drawText("Kontrak s.d. ${SiasnEngine.formatIndoShort(pegawai.tmtAkhirKontrak)}", textX, 214f, sub)
        }
        c.drawText(config.namaInstansi.take(52), 32f, 250f, Paint().apply { color = Color.LTGRAY; textSize = 8.5f })

        drawVerificationQrBox(c, pegawai.nip, 354f, 150f, 74f)

        doc.finishPage(page)
        val outFile = exportFile(context, "Karpeg_Virtual_${pegawai.nip}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun renderExecutiveReportPdf(
        context: Context,
        pegawai: List<PegawaiAsn>,
        layanan: List<UsulanLayanan>,
        bezetingSummary: List<BezetingSummaryRow>,
        presensi: List<PresensiRecord>,
        config: WorkspaceConfig
    ): File {
        val doc = PdfDocument()
        val page1 = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page1.canvas

        val navy = Paint().apply { color = "#0D1B47".toColorInt(); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 14f }
        val section = Paint().apply { color = "#0F172A".toColorInt(); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 11f }
        val body = Paint().apply { color = "#1E293B".toColorInt(); typeface = Typeface.SANS_SERIF; textSize = 9.5f }
        val muted = Paint().apply { color = "#64748B".toColorInt(); typeface = Typeface.SANS_SERIF; textSize = 8.5f }
        val barPaint = Paint().apply { color = "#0D1B47".toColorInt() }
        val lightBox = Paint().apply { color = "#F1F5F9".toColorInt() }
        val divider = Paint().apply { color = "#CBD5E1".toColorInt(); strokeWidth = 1f }

        c.drawRect(0f, 0f, 595f, 82f, barPaint)
        c.drawText("LAPORAN STATISTIK EKSEKUTIF KEPEGAWAIAN", 36f, 36f, Paint().apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textSize = 13.5f })
        c.drawText(config.namaInstansi.uppercase(), 36f, 54f, Paint().apply { color = "#CBD5E1".toColorInt(); textSize = 9.5f })
        c.drawText("Dicetak: ${SiasnEngine.formatIndoLong(SiasnEngine.todayYmd())} • SNIPERS System Information Personel", 36f, 69f, Paint().apply { color = "#94A3B8".toColorInt(); textSize = 8.5f })

        val aktif = pegawai.filter { !it.statusAktif.equals("Pensiun", ignoreCase = true) }
        val pns = aktif.count { it.status.equals("PNS", ignoreCase = true) }
        val pppk = aktif.count { it.status.equals("PPPK", ignoreCase = true) }
        val pensiun = pegawai.count { it.statusAktif.equals("Pensiun", ignoreCase = true) }
        val diklatOk = aktif.count { it.jpDiklat >= 20 }
        val totalAbk = bezetingSummary.sumOf { it.bezeting.kebutuhanAbk }
        val totalLowong = bezetingSummary.sumOf { it.selisih.coerceAtLeast(0) }
        val totalTpp = presensi.sumOf { it.tppBersih }

        // KPI Summary Cards Row
        var y = 102f
        val kpis = listOf(
            "Total ASN Aktif" to "${aktif.size} ($pns PNS / $pppk PPPK)",
            "Pensiun / Purna" to "$pensiun Pegawai",
            "Kepatuhan 20 JP" to "$diklatOk / ${aktif.size} ASN",
            "Formasi Lowong" to "$totalLowong dari $totalAbk ABK"
        )
        kpis.forEachIndexed { idx, (label, value) ->
            val left = 36f + (idx % 2) * 268f
            val top = y + (idx / 2) * 52f
            c.drawRoundRect(left, top, left + 255f, top + 44f, 8f, 8f, lightBox)
            c.drawText(label, left + 12f, top + 16f, muted)
            c.drawText(value, left + 12f, top + 34f, navy.apply { textSize = 11.5f })
        }

        // Section 1: Komposisi per Unit Kerja
        y = 222f
        c.drawText("1. KOMPOSISI ASN PER UNIT KERJA", 36f, y, section)
        y += 14f
        c.drawLine(36f, y, 559f, y, divider)
        y += 14f
        val byUnit = aktif.groupBy { it.unitKerja.ifBlank { "Lainnya" } }.entries.sortedByDescending { it.value.size }
        byUnit.take(8).forEach { (unit, list) ->
            val uPns = list.count { it.status.equals("PNS", ignoreCase = true) }
            val uPppk = list.count { it.status.equals("PPPK", ignoreCase = true) }
            c.drawText(unit.take(44), 40f, y, body)
            c.drawText("Total: ${list.size} (PNS $uPns, PPPK $uPppk)", 350f, y, body)
            y += 16f
        }

        // Section 2: Golongan & Pendidikan
        y += 12f
        c.drawText("2. DISTRIBUSI GOLONGAN & PENDIDIKAN", 36f, y, section)
        y += 14f
        c.drawLine(36f, y, 559f, y, divider)
        y += 15f
        val byGol = aktif.groupBy { "${it.status} ${it.golongan}" }.entries.sortedByDescending { it.value.size }
            .joinToString("  •  ") { "${it.key}: ${it.value.size}" }
        wrapText("Golongan: ${byGol.ifBlank { "-" }}", body, 515f).forEach { ln ->
            c.drawText(ln, 40f, y, body)
            y += 14f
        }
        y += 4f
        val byEdu = aktif.groupBy { it.pendidikanTerakhir.ifBlank { "-" } }.entries.sortedByDescending { it.value.size }
            .joinToString("  •  ") { "${it.key}: ${it.value.size}" }
        wrapText("Pendidikan: ${byEdu.ifBlank { "-" }}", body, 515f).forEach { ln ->
            c.drawText(ln, 40f, y, body)
            y += 14f
        }

        // Section 3: Proyeksi Pensiun BUP & Akhir Kontrak PPPK (5 Tahun Ke Depan)
        y += 14f
        c.drawText("3. PROYEKSI PENSIUN & AKHIR KONTRAK PPPK (5 TAHUN)", 36f, y, section)
        y += 14f
        c.drawLine(36f, y, 559f, y, divider)
        y += 15f
        val curYear = Calendar.getInstance().get(Calendar.YEAR)
        val projCounts = (curYear..(curYear + 4)).map { yr ->
            val pnsRetire = aktif.count { p ->
                !p.status.equals("PPPK", ignoreCase = true) &&
                    SiasnEngine.hitungTmtPensiunDariNip(p.nip, p.bupUsia)?.get(Calendar.YEAR) == yr
            }
            val pppkEnd = aktif.count { p ->
                p.status.equals("PPPK", ignoreCase = true) &&
                    SiasnEngine.parseYmd(p.tmtAkhirKontrak)?.get(Calendar.YEAR) == yr
            }
            "$yr: $pnsRetire Pensiun PNS, $pppkEnd Kontrak PPPK"
        }
        projCounts.forEach { ln ->
            c.drawText("• $ln", 42f, y, body)
            y += 15f
        }

        // Section 4: Rekap Bezeting & Layanan + TPP
        y += 12f
        c.drawText("4. REKAP BEZETING, LAYANAN & ANGGARAN TPP", 36f, y, section)
        y += 14f
        c.drawLine(36f, y, 559f, y, divider)
        y += 15f
        bezetingSummary.take(6).forEach { row ->
            val statusTxt = when {
                row.selisih > 0 -> "Lowong ${row.selisih}"
                row.selisih < 0 -> "Lebih ${-row.selisih}"
                else -> "Terpenuhi"
            }
            c.drawText("${row.bezeting.kodeFormasi} ${row.bezeting.jabatan.take(30)} (${row.bezeting.unitKerja.take(18)})", 40f, y, body)
            c.drawText("${row.eksisting}/${row.bezeting.kebutuhanAbk} ($statusTxt)", 430f, y, body)
            y += 15f
        }
        y += 6f
        val pertek = layanan.count { it.status == "Pertek Terbit" }
        val antre = layanan.count { it.status == "Menunggu Verifikasi" }
        c.drawText("Layanan Kepegawaian: ${layanan.size} total • $pertek Pertek Terbit • $antre Menunggu Verifikasi", 40f, y, body)
        y += 15f
        if (presensi.isNotEmpty()) {
            c.drawText("Rekap Presensi Tercatat: ${presensi.size} entri • Total Estimasi TPP Bersih: ${SiasnEngine.formatRupiah(totalTpp)}", 40f, y, body)
        }

        // Footer & Signature
        val sigY = 720f
        drawVerificationQrBox(c, "EXEC-RPT|${config.namaInstansi}|${SiasnEngine.todayYmd()}", 40f, sigY, 72f)
        c.drawText("${config.kotaPenetapan}, ${SiasnEngine.formatIndoLong(SiasnEngine.todayYmd())}", 340f, sigY + 10f, body)
        c.drawText(config.jabatanPejabat.take(40), 340f, sigY + 24f, section.apply { textSize = 9.5f })
        c.drawText(config.namaPejabat, 340f, sigY + 62f, section)
        c.drawText("NIP. ${config.nipPejabat}", 340f, sigY + 76f, muted)

        doc.finishPage(page1)
        val outFile = exportFile(context, "Laporan_Eksekutif_SNIPERS_${SiasnEngine.todayYmd()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun renderPresensiTppPdf(
        context: Context,
        bulanKey: String,
        records: List<PresensiRecord>,
        config: WorkspaceConfig
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(842, 595, 1).create())
        val c = page.canvas

        val header = Paint().apply { color = "#0D1B47".toColorInt(); typeface = Typeface.DEFAULT_BOLD; textSize = 13f }
        val cell = Paint().apply { color = Color.BLACK; textSize = 9f }
        val cellBold = Paint().apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textSize = 9f }
        val bar = Paint().apply { color = "#0D1B47".toColorInt() }
        val divider = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

        c.drawText("REKAP PRESENSI, DISIPLIN & ESTIMASI TPP ($bulanKey) — ${config.namaInstansi}", 32f, 40f, header)
        val totalBersih = records.sumOf { it.tppBersih }
        c.drawText("Dicetak: ${SiasnEngine.formatIndoLong(SiasnEngine.todayYmd())} • Total Pegawai: ${records.size} • Total TPP Bersih: ${SiasnEngine.formatRupiah(totalBersih)}", 32f, 56f, cell)

        c.drawRect(30f, 70f, 812f, 92f, bar)
        c.drawText("No", 36f, 84f, cellBold)
        c.drawText("NIP", 62f, 84f, cellBold)
        c.drawText("Nama Pegawai", 185f, 84f, cellBold)
        c.drawText("Hadir", 360f, 84f, cellBold)
        c.drawText("Alpa", 415f, 84f, cellBold)
        c.drawText("Telat", 458f, 84f, cellBold)
        c.drawText("TPP Dasar", 515f, 84f, cellBold)
        c.drawText("Pot.", 620f, 84f, cellBold)
        c.drawText("TPP Bersih", 675f, 84f, cellBold)

        var y = 110f
        records.take(22).forEachIndexed { idx, r ->
            c.drawText("${idx + 1}", 36f, y, cell)
            c.drawText(r.nip, 62f, y, cell)
            c.drawText(r.nama.take(26), 185f, y, cell)
            c.drawText("${r.hadir}/${r.hariKerja}", 360f, y, cell)
            c.drawText("${r.tanpaKeterangan} hr", 415f, y, cell)
            c.drawText("${r.terlambatMenit} m", 458f, y, cell)
            c.drawText(SiasnEngine.formatRupiah(r.tppDasar), 515f, y, cell)
            c.drawText("${r.potonganPersen}%", 620f, y, cell)
            c.drawText(SiasnEngine.formatRupiah(r.tppBersih), 675f, y, cell)
            c.drawLine(30f, y + 5f, 812f, y + 5f, divider)
            y += 20f
        }

        doc.finishPage(page)
        val outFile = exportFile(context, "Rekap_Presensi_TPP_${bulanKey}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun exportFile(context: Context, filename: String): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        return File(dir, filename)
    }

    fun sharePdf(context: Context, file: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan / Buka Dokumen PDF").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        AutoLockGuard.beginExternalActivity()
        context.startActivity(chooser)
    }
}

