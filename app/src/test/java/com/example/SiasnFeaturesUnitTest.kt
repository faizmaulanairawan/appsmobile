package com.example

import com.example.data.NotificationDispatcher
import com.example.data.PegawaiAsn
import com.example.data.SiasnJsonCodec
import com.example.data.SkpRecord
import com.example.data.SlotBerkas
import com.example.data.UsulanLayanan
import com.example.domain.SiasnEngine
import com.example.ui.components.LayananSortOption
import com.example.ui.components.PegawaiSortOption
import com.example.ui.components.SiasnToastTone
import com.example.ui.components.asnGolonganRank
import com.example.ui.components.classifyToastTone
import com.example.ui.components.shouldCelebrateToast
import com.example.ui.components.sortLayananList
import com.example.ui.components.sortPegawaiList
import com.example.ui.theme.SiasnThemeMode
import com.example.util.QrCodeUtils
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SiasnFeaturesUnitTest {

    @Test
    fun qrCodeUtils_generatesValidRealQrMatrix() {
        val matrix = QrCodeUtils.generateQrMatrix("800.1.4/USL-2026-002/SIASN/2026|198504122010011001|USL-2026-002")
        assertNotNull(matrix)
        assertTrue(matrix!!.size >= 21)
        assertTrue(matrix.modules.any { it })
        assertTrue(matrix.modules.any { !it })
    }

    @Test
    fun qrCodeUtils_parsesPipeUrlAndRawSkPayloads() {
        assertEquals(
            "800.1.4/USL-2026-002/SIASN/2026",
            QrCodeUtils.parseScannedSkCode("800.1.4/USL-2026-002/SIASN/2026|198504122010011001|USL-2026-002")
        )
        assertEquals(
            "800.1.4/USL-2026-002/SIASN/2026",
            QrCodeUtils.parseScannedSkCode("https://siasn.instansi.go.id/verify?sk=800.1.4%2FUSL-2026-002%2FSIASN%2F2026")
        )
        assertEquals(
            "USL-2026-005",
            QrCodeUtils.parseScannedSkCode("  USL-2026-005  ")
        )
    }

    @Test
    fun notificationDispatcher_validatesTelegramAndEmailInputsSafely() {
        assertTrue(NotificationDispatcher.isDemoBotToken("7492018412:AAH-demoSIASNBotTokenXYZ99"))
        assertTrue(NotificationDispatcher.isValidTelegramBotToken("123456789:AAH_abcdefghijklmnopqrstuvwxyz12345"))
        assertFalse(NotificationDispatcher.isValidTelegramBotToken("invalid-token"))

        assertTrue(NotificationDispatcher.isValidTelegramChatId("-100294810293"))
        assertTrue(NotificationDispatcher.isValidTelegramChatId("@admin_siasn"))
        assertFalse(NotificationDispatcher.isValidTelegramChatId("abc def"))

        assertTrue(NotificationDispatcher.isValidEmail("pegawai.asn@instansi.go.id"))
        assertFalse(NotificationDispatcher.isValidEmail("bukan-email"))

        val secretToken = "987654321:AAHSecretTokenValue1234567890"
        val redacted = NotificationDispatcher.redactToken("Error calling https://api.telegram.org/bot$secretToken/sendMessage", secretToken)
        assertFalse(redacted.contains(secretToken))
        assertTrue(redacted.contains("[TOKEN_DISEMBUNYIKAN]"))
    }

    @Test
    fun slotBerkasDriveFields_roundTripInSiasnJsonCodec() {
        val usulan = UsulanLayanan(
            kodeUsulan = "USL-2026-099",
            tanggal = "2026-11-25",
            nip = "198504122010011001",
            nama = "Budi Santoso",
            jenis = "Kenaikan Pangkat",
            status = "Menunggu Verifikasi",
            slots = listOf(
                SlotBerkas(
                    label = "SK Pangkat Terakhir",
                    uploaded = true,
                    fileName = "SK_Pangkat.pdf",
                    fileSize = "320 KB",
                    driveFileId = "1AbCdEfGhIjKlMnOpQrStUv",
                    driveUrl = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUv/view"
                )
            )
        )
        val arr = JSONArray().apply { put(SiasnJsonCodec.layananToJson(usulan)) }
        val parsed = SiasnJsonCodec.parseLayananArray(arr)
        assertEquals(1, parsed.size)
        val slot = parsed.first().slots.first()
        assertEquals("1AbCdEfGhIjKlMnOpQrStUv", slot.driveFileId)
        assertEquals("https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUv/view", slot.driveUrl)
    }

    @Test
    fun themeMode_cyclesAndParsesPersistedModesCorrectly() {
        assertEquals(SiasnThemeMode.DARK, SiasnThemeMode.LIGHT.next())
        assertEquals(SiasnThemeMode.AURORA, SiasnThemeMode.DARK.next())
        assertEquals(SiasnThemeMode.LIGHT, SiasnThemeMode.AURORA.next())

        assertEquals(SiasnThemeMode.AURORA, SiasnThemeMode.fromStored("AURORA", systemDark = false))
        assertEquals(SiasnThemeMode.LIGHT, SiasnThemeMode.fromStored("light", systemDark = true))
        assertEquals(SiasnThemeMode.DARK, SiasnThemeMode.fromStored(null, systemDark = true))
        assertEquals(SiasnThemeMode.LIGHT, SiasnThemeMode.fromStored(null, systemDark = false))
    }

    @Test
    fun toastToneClassifier_mapsSuccessErrorWarningAndInfoAccurately() {
        assertEquals(SiasnToastTone.SUCCESS, classifyToastTone("Berkas berhasil diunggah ke Google Drive."))
        assertEquals(SiasnToastTone.ERROR, classifyToastTone("Gagal sinkronisasi: API Secret Key tidak valid."))
        assertEquals(SiasnToastTone.WARNING, classifyToastTone("Daftarkan sidik jari terlebih dahulu."))
        assertEquals(SiasnToastTone.INFO, classifyToastTone("Menampilkan detail pegawai."))
    }

    @Test
    fun powerUxHelpers_sortPegawaiLayananAndDetectCelebrationToasts() {
        assertTrue(asnGolonganRank("IV/e") > asnGolonganRank("IV/a"))
        assertTrue(asnGolonganRank("IV/a") > asnGolonganRank("III/d"))
        assertTrue(asnGolonganRank("III/d") > asnGolonganRank("IX"))

        val pegawaiList = listOf(
            PegawaiAsn(nip = "1", nama = "Citra", golongan = "III/d", unitKerja = "Bidang B"),
            PegawaiAsn(nip = "2", nama = "Andi", golongan = "IV/e", unitKerja = "Bidang C"),
            PegawaiAsn(nip = "3", nama = "Budi", golongan = "IX", unitKerja = "Bidang A")
        )
        val byGolongan = sortPegawaiList(pegawaiList, PegawaiSortOption.GOLONGAN_DESC)
        assertEquals(listOf("Andi", "Citra", "Budi"), byGolongan.map { it.nama })

        val byUnit = sortPegawaiList(pegawaiList, PegawaiSortOption.UNIT_ASC)
        assertEquals(listOf("Budi", "Citra", "Andi"), byUnit.map { it.nama })

        val layananList = listOf(
            UsulanLayanan(kodeUsulan = "USL-1", tanggal = "2026-11-20", nama = "Andi", jenis = "KGB", status = "Pertek Terbit"),
            UsulanLayanan(kodeUsulan = "USL-2", tanggal = "2026-11-22", nama = "Budi", jenis = "KP", status = "Menunggu Verifikasi"),
            UsulanLayanan(kodeUsulan = "USL-3", tanggal = "2026-11-21", nama = "Citra", jenis = "Cuti", status = "BTL (Berkas Tidak Lengkap)")
        )
        val byPriority = sortLayananList(layananList, LayananSortOption.PRIORITAS_BTL)
        assertEquals(listOf("USL-3", "USL-2", "USL-1"), byPriority.map { it.kodeUsulan })

        val byNewest = sortLayananList(layananList, LayananSortOption.TERBARU)
        assertEquals(listOf("USL-2", "USL-3", "USL-1"), byNewest.map { it.kodeUsulan })

        assertTrue(shouldCelebrateToast("SK & Pertek USL-2026-001 berhasil diterbitkan."))
        assertTrue(shouldCelebrateToast("Sinkronisasi berhasil: 3 usulan otomatis baru dibuat."))
        assertFalse(shouldCelebrateToast("NIP tersalin: 198504122010011001"))
    }

    @Test
    fun pppkGolonganVAndFiveYearContract_calculateCorrectly() {
        assertTrue(SiasnEngine.GOLONGAN_PPPK_ORDER.contains("V"))
        assertEquals("V", SiasnEngine.defaultGolonganForPendidikan("PPPK", "SMA"))
        assertEquals("V", SiasnEngine.defaultGolonganForPendidikan("PPPK", "SLTA"))
        assertEquals("IX", SiasnEngine.defaultGolonganForPendidikan("PPPK", "S1"))

        val gajiGolV = SiasnEngine.hitungGajiPokokMkg("V", 0)
        assertTrue("Gaji PPPK Gol. V harus >= 2.5 juta", gajiGolV >= 2_500_000L)

        assertEquals("2030-03-01", SiasnEngine.hitungAkhirKontrakPppk("2025-03-01", 5))
        assertEquals("2028-03-01", SiasnEngine.hitungAkhirKontrakPppk("2025-03-01", 3))
    }

    @Test
    fun tppCalculator_appliesAlpaLatenessAndHukdisDeductions() {
        val (pct0, bersih0) = SiasnEngine.hitungEstimasiTpp(
            tppDasar = 4_000_000L,
            tanpaKeterangan = 0,
            terlambatMenit = 0,
            hukdisAktif = false,
            hukdisTingkat = ""
        )
        assertEquals(0, pct0)
        assertEquals(4_000_000L, bersih0)

        // 2 days alpa (6%) + 60 min late (1%) + Hukdis Ringan (25%) = 32%
        val (pct1, bersih1) = SiasnEngine.hitungEstimasiTpp(
            tppDasar = 4_000_000L,
            tanpaKeterangan = 2,
            terlambatMenit = 60,
            hukdisAktif = true,
            hukdisTingkat = "Ringan"
        )
        assertEquals(32, pct1)
        assertEquals(2_720_000L, bersih1)
    }

    @Test
    fun pegawaiEnterpriseFields_roundTripInSiasnJsonCodec() {
        val pppk = PegawaiAsn(
            nip = "199605142025211005",
            nama = "Dedi Pratama",
            status = "PPPK",
            golongan = "V",
            pendidikanTerakhir = "SMA",
            tmtPangkat = "2025-03-01",
            tmtAkhirKontrak = "2030-03-01",
            durasiKontrakTahun = 5,
            photoBase64 = "ZmFrZV9iYXNlNjRfcGhvdG8=",
            skpHistory = listOf(
                SkpRecord(
                    tahun = "2025",
                    predikat = "Sangat Baik",
                    nilaiKinerja = 95,
                    targetJp = 20,
                    realisasiJp = 24,
                    catatan = "100% layanan administrasi tepat waktu"
                )
            )
        )
        val arr = JSONArray().apply { put(SiasnJsonCodec.pegawaiToJson(pppk)) }
        val parsed = SiasnJsonCodec.parsePegawaiArray(arr)
        assertEquals(1, parsed.size)
        val restored = parsed.first()
        assertEquals("PPPK", restored.status)
        assertEquals("V", restored.golongan)
        assertEquals(5, restored.durasiKontrakTahun)
        assertEquals("2030-03-01", restored.tmtAkhirKontrak)
        assertEquals("ZmFrZV9iYXNlNjRfcGhvdG8=", restored.photoBase64)
        assertEquals(1, restored.skpHistory.size)
        assertEquals("2025", restored.skpHistory.first().tahun)
        assertEquals("Sangat Baik", restored.skpHistory.first().predikat)
        assertEquals(24, restored.skpHistory.first().realisasiJp)
    }
}
