package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object SiasnSeedData {

    private fun ymdOffset(yearOffset: Int, dayOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.YEAR, yearOffset)
        cal.add(Calendar.DAY_OF_MONTH, dayOffset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun buildDynamicBupNip(usiaBup: Int, bulanSisa: Int): String {
        val target = Calendar.getInstance()
        target.add(Calendar.MONTH, bulanSisa)
        val birthYear = target.get(Calendar.YEAR) - usiaBup
        var birthMonth = target.get(Calendar.MONTH) // 0-indexed -> 0 means Dec prev year
        var adjYear = birthYear
        if (birthMonth == 0) {
            birthMonth = 12
            adjYear -= 1
        }
        return String.format(Locale.US, "%04d%02d151995031003", adjYear, birthMonth)
    }

    fun defaultConfig(uid: String): WorkspaceConfig = WorkspaceConfig(
        userId = uid,
        activePortalRole = PortalRole.Admin.name,
        seeded = true
    )

    fun initialHolidays(): List<HariLibur> = listOf(
        HariLibur(tanggal = "2026-01-01", nama = "Tahun Baru 2026 Masehi"),
        HariLibur(tanggal = "2026-02-17", nama = "Tahun Baru Imlek 2577"),
        HariLibur(tanggal = "2026-03-19", nama = "Hari Suci Nyepi"),
        HariLibur(tanggal = "2026-03-20", nama = "Hari Raya Idul Fitri 1447 H"),
        HariLibur(tanggal = "2026-03-21", nama = "Hari Raya Idul Fitri 1447 H"),
        HariLibur(tanggal = "2026-04-03", nama = "Wafat Yesus Kristus"),
        HariLibur(tanggal = "2026-05-01", nama = "Hari Buruh Internasional"),
        HariLibur(tanggal = "2026-05-14", nama = "Kenaikan Yesus Kristus"),
        HariLibur(tanggal = "2026-05-27", nama = "Hari Raya Idul Adha 1447 H"),
        HariLibur(tanggal = "2026-06-01", nama = "Hari Lahir Pancasila"),
        HariLibur(tanggal = "2026-06-16", nama = "Tahun Baru Islam 1448 H"),
        HariLibur(tanggal = "2026-08-17", nama = "Hari Kemerdekaan RI ke-81"),
        HariLibur(tanggal = "2026-08-25", nama = "Maulid Nabi Muhammad SAW"),
        HariLibur(tanggal = "2026-12-25", nama = "Hari Raya Natal")
    )

    fun initialBezeting(): List<FormasiBezeting> = listOf(
        FormasiBezeting(kodeFormasi = "BZ-01", unitKerja = "Pusat Data dan Informasi ASN", jabatan = "Pranata Komputer Ahli Muda", kelasJabatan = 10, kebutuhanAbk = 2),
        FormasiBezeting(kodeFormasi = "BZ-02", unitKerja = "Biro Sumber Daya Manusia", jabatan = "Analis SDM Aparatur Ahli Pertama", kelasJabatan = 8, kebutuhanAbk = 3),
        FormasiBezeting(kodeFormasi = "BZ-03", unitKerja = "Direktorat Kearsipan Kepegawaian", jabatan = "Arsiparis Ahli Pertama", kelasJabatan = 8, kebutuhanAbk = 2),
        FormasiBezeting(kodeFormasi = "BZ-04", unitKerja = "Sekretariat Utama", jabatan = "Kepala Bagian Tata Usaha", kelasJabatan = 12, kebutuhanAbk = 1),
        FormasiBezeting(kodeFormasi = "BZ-05", unitKerja = "Biro Hukum dan Organisasi", jabatan = "Perancang Peraturan Perundang-undangan Muda", kelasJabatan = 10, kebutuhanAbk = 2),
        FormasiBezeting(kodeFormasi = "BZ-06", unitKerja = "Biro Keuangan dan BMN", jabatan = "Analis Pengelolaan Keuangan APBN Pertama", kelasJabatan = 8, kebutuhanAbk = 2),
        FormasiBezeting(kodeFormasi = "BZ-07", unitKerja = "Pusat Penilaian Kompetensi ASN", jabatan = "Asesor SDM Aparatur Ahli Pertama", kelasJabatan = 8, kebutuhanAbk = 2)
    )

    fun initialPegawai(): List<PegawaiAsn> {
        val seniorNip = buildDynamicBupNip(58, 7)
        val cpns10Year = Calendar.getInstance().get(Calendar.YEAR) - 10
        return listOf(
            PegawaiAsn(
                nip = "198504122010011001",
                nama = "Budi Santoso, S.Kom., M.TI",
                status = "PNS",
                golongan = "III/d",
                jabatan = "Pranata Komputer Ahli Muda",
                unitKerja = "Pusat Data dan Informasi ASN",
                tmtJabatan = "2022-04-01",
                email = "budi.santoso@instansi.go.id",
                tmtPangkat = ymdOffset(-2, -10),
                tmtAkhirKontrak = "",
                tmtKgb = ymdOffset(-2, 24),
                bupUsia = 58,
                kuotaCutiTahunan = 12,
                mkgTahun = 14,
                statusAktif = "Aktif",
                jalurKp = "Fungsional",
                pendidikanTerakhir = "S2",
                predikatSkp = "Sangat Baik",
                angkaKredit = 215,
                targetAngkaKredit = 200,
                jpDiklat = 24,
                hukdisAktif = false,
                pendidikanList = listOf(
                    PendidikanItem("S1", "Teknik Informatika", "2008"),
                    PendidikanItem("S2", "Magister Teknologi Informasi", "2025")
                ),
                diklatList = listOf(
                    DiklatItem("Arsitektur SPBE & Keamanan Informasi Nasional", 16, "2026"),
                    DiklatItem("Workshop Tata Kelola Data ASN Terintegrasi", 8, "2026")
                ),
                keluargaList = listOf(
                    KeluargaItem("Istri", "Rina Maharani, S.Pd.", "1987-09-12"),
                    KeluargaItem("Anak", "Rafa Pratama Santoso", "2014-03-21")
                ),
                arsipList = listOf(
                    ArsipItem("SK CPNS & PNS", "SK_PNS_BudiSantoso.pdf", "620 KB"),
                    ArsipItem("SK Pangkat Terakhir", "SK_Pangkat_IIId_Budi.pdf", "540 KB"),
                    ArsipItem("SKP 2 Tahun Terakhir", "SKP_SangatBaik_Budi.pdf", "480 KB")
                ),
                riwayatKarier = listOf(
                    RiwayatKarierItem("2010-01-01", "Pengangkatan CPNS", "Golongan III/a — Penata Muda"),
                    RiwayatKarierItem(ymdOffset(-2, -10), "Kenaikan Pangkat", "Golongan III/d — Penata Tingkat I")
                )
            ),
            PegawaiAsn(
                nip = "19900815${cpns10Year}032004",
                nama = "Siti Aminah, S.E., M.M.",
                status = "PNS",
                golongan = "III/b",
                jabatan = "Analis SDM Aparatur Ahli Pertama",
                unitKerja = "Biro Sumber Daya Manusia",
                tmtJabatan = "2023-10-01",
                email = "siti.aminah@instansi.go.id",
                tmtPangkat = ymdOffset(-4, 42),
                tmtAkhirKontrak = "",
                tmtKgb = ymdOffset(-1, 20),
                bupUsia = 58,
                kuotaCutiTahunan = 10,
                mkgTahun = 10,
                statusAktif = "Aktif",
                jalurKp = "Reguler",
                pendidikanTerakhir = "S2",
                predikatSkp = "Baik",
                angkaKredit = 110,
                targetAngkaKredit = 100,
                jpDiklat = 20,
                hukdisAktif = false,
                pendidikanList = listOf(
                    PendidikanItem("S1", "Manajemen SDM", "2012"),
                    PendidikanItem("S2", "Magister Manajemen", "2021")
                ),
                diklatList = listOf(DiklatItem("Diklat Teknis Analis Kepegawaian", 20, "2026")),
                keluargaList = listOf(KeluargaItem("Suami", "Dimas Prasetyo, S.T.", "1989-02-11")),
                arsipList = listOf(
                    ArsipItem("SK CPNS & PNS", "SK_PNS_SitiAminah.pdf", "510 KB"),
                    ArsipItem("SK Pangkat Terakhir", "SK_Pangkat_IIIb_Siti.pdf", "430 KB")
                ),
                riwayatKarier = listOf(
                    RiwayatKarierItem("${cpns10Year}-03-01", "Pengangkatan CPNS", "Golongan III/a — Penata Muda"),
                    RiwayatKarierItem(ymdOffset(-4, 42), "Kenaikan Pangkat", "Golongan III/b — Penata Muda Tk. I")
                )
            ),
            PegawaiAsn(
                nip = "199511202023211009",
                nama = "Rizky Pratama, S.T.",
                status = "PPPK",
                golongan = "IX",
                jabatan = "Arsiparis Ahli Pertama",
                unitKerja = "Direktorat Kearsipan Kepegawaian",
                tmtJabatan = "2023-06-01",
                email = "rizky.pratama@instansi.go.id",
                tmtPangkat = "",
                tmtAkhirKontrak = ymdOffset(0, 34),
                tmtKgb = ymdOffset(-1, 45),
                bupUsia = 58,
                kuotaCutiTahunan = 12,
                mkgTahun = 3,
                statusAktif = "Aktif",
                jalurKp = "Reguler",
                pendidikanTerakhir = "S1",
                predikatSkp = "Baik",
                angkaKredit = 0,
                targetAngkaKredit = 0,
                jpDiklat = 16,
                hukdisAktif = false,
                pendidikanList = listOf(PendidikanItem("S1", "Sistem Informasi", "2018")),
                diklatList = listOf(DiklatItem("Bimtek Kearsipan Elektronik SRIKANDI", 16, "2026")),
                arsipList = listOf(ArsipItem("SK CPNS & PNS", "SK_Pengangkatan_PPPK_Rizky.pdf", "590 KB")),
                riwayatKarier = listOf(RiwayatKarierItem("2023-06-01", "Pengangkatan PPPK", "Golongan IX — Kontrak Awal"))
            ),
            PegawaiAsn(
                nip = seniorNip,
                nama = "Drs. Bambang Sutrisno, M.AP.",
                status = "PNS",
                golongan = "IV/a",
                jabatan = "Kepala Bagian Tata Usaha",
                unitKerja = "Sekretariat Utama",
                tmtJabatan = "2021-01-04",
                email = "bambang.sutrisno@instansi.go.id",
                tmtPangkat = ymdOffset(-2, 10),
                tmtAkhirKontrak = "",
                tmtKgb = ymdOffset(-1, 50),
                bupUsia = 58,
                kuotaCutiTahunan = 12,
                mkgTahun = 28,
                statusAktif = "Aktif",
                jalurKp = "Reguler",
                pendidikanTerakhir = "S2",
                predikatSkp = "Baik",
                angkaKredit = 0,
                targetAngkaKredit = 0,
                jpDiklat = 20,
                hukdisAktif = false,
                pendidikanList = listOf(PendidikanItem("S2", "Magister Administrasi Publik", "2006")),
                diklatList = listOf(DiklatItem("Diklat Kepemimpinan Administrator", 20, "2026")),
                keluargaList = listOf(KeluargaItem("Istri", "Dra. Sri Wahyuni", "1970-05-19")),
                arsipList = listOf(ArsipItem("SK CPNS & PNS", "SK_PNS_Bambang.pdf", "710 KB")),
                riwayatKarier = listOf(
                    RiwayatKarierItem("1995-03-01", "Pengangkatan CPNS", "Golongan III/a — Penata Muda"),
                    RiwayatKarierItem(ymdOffset(-2, 10), "Kenaikan Pangkat", "Golongan IV/a — Pembina")
                )
            ),
            PegawaiAsn(
                nip = "198806242014022003",
                nama = "Dewi Kartika Sari, S.H., M.H.",
                status = "PNS",
                golongan = "III/c",
                jabatan = "Perancang Peraturan Perundang-undangan Muda",
                unitKerja = "Biro Hukum dan Organisasi",
                tmtJabatan = "2022-10-01",
                email = "dewi.kartika@instansi.go.id",
                tmtPangkat = ymdOffset(-4, 15),
                tmtAkhirKontrak = "",
                tmtKgb = ymdOffset(-1, 10),
                bupUsia = 58,
                kuotaCutiTahunan = 9,
                mkgTahun = 12,
                statusAktif = "Aktif",
                jalurKp = "Fungsional",
                pendidikanTerakhir = "S2",
                predikatSkp = "Sangat Baik",
                angkaKredit = 205,
                targetAngkaKredit = 200,
                jpDiklat = 22,
                hukdisAktif = false,
                pendidikanList = listOf(PendidikanItem("S2", "Magister Ilmu Hukum", "2018")),
                diklatList = listOf(DiklatItem("Pelatihan Legal Drafting Peraturan ASN", 22, "2026")),
                arsipList = listOf(ArsipItem("SK Pangkat Terakhir", "SK_Pangkat_IIIc_Dewi.pdf", "540 KB")),
                riwayatKarier = listOf(
                    RiwayatKarierItem("2014-02-01", "Pengangkatan CPNS", "Golongan III/a — Penata Muda"),
                    RiwayatKarierItem(ymdOffset(-4, 15), "Kenaikan Pangkat", "Golongan III/c — Penata")
                )
            ),
            PegawaiAsn(
                nip = "197201051998031002",
                nama = "Drs. Hendra Wijaya, M.Si.",
                status = "PNS",
                golongan = "IV/b",
                jabatan = "Kepala Biro Sumber Daya Manusia Aparatur",
                unitKerja = "Sekretariat Utama",
                tmtJabatan = "2020-01-02",
                email = "hendra.wijaya@instansi.go.id",
                tmtPangkat = ymdOffset(-1, 0),
                tmtAkhirKontrak = "",
                tmtKgb = ymdOffset(-1, 30),
                bupUsia = 60,
                kuotaCutiTahunan = 12,
                mkgTahun = 26,
                statusAktif = "Aktif",
                jalurKp = "Reguler",
                pendidikanTerakhir = "S2",
                predikatSkp = "Sangat Baik",
                angkaKredit = 0,
                targetAngkaKredit = 0,
                jpDiklat = 30,
                hukdisAktif = false,
                pendidikanList = listOf(PendidikanItem("S2", "Magister Ilmu Administrasi", "2008")),
                diklatList = listOf(DiklatItem("Pelatihan Kepemimpinan Nasional Tk. II", 30, "2026")),
                riwayatKarier = listOf(
                    RiwayatKarierItem("1998-03-01", "Pengangkatan CPNS", "Golongan III/a — Penata Muda"),
                    RiwayatKarierItem(ymdOffset(-1, 0), "Kenaikan Pangkat", "Golongan IV/b — Pembina Tingkat I")
                )
            ),
            PegawaiAsn(
                nip = "199303182019032011",
                nama = "Nadia Putri Rahmawati, S.Psi.",
                status = "PNS",
                golongan = "III/b",
                jabatan = "Asesor SDM Aparatur Ahli Pertama",
                unitKerja = "Pusat Penilaian Kompetensi ASN",
                tmtJabatan = "2021-03-01",
                email = "nadia.putri@instansi.go.id",
                tmtPangkat = ymdOffset(-4, 20),
                tmtAkhirKontrak = "",
                tmtKgb = ymdOffset(-2, 10),
                bupUsia = 58,
                kuotaCutiTahunan = 12,
                mkgTahun = 6,
                statusAktif = "Aktif",
                jalurKp = "Reguler",
                pendidikanTerakhir = "S1",
                predikatSkp = "Butuh Perbaikan",
                angkaKredit = 75,
                targetAngkaKredit = 100,
                jpDiklat = 8,
                hukdisAktif = true,
                hukdisTingkat = "Sedang",
                hukdisTglSelesai = ymdOffset(1, 0),
                hukdisKeterangan = "Penundaan KGB & KP selama 1 tahun (PP 94/2021)",
                pendidikanList = listOf(PendidikanItem("S1", "Psikologi", "2016")),
                diklatList = listOf(DiklatItem("Workshop Assessment Center ASN", 8, "2026")),
                riwayatKarier = listOf(
                    RiwayatKarierItem("2019-03-01", "Pengangkatan CPNS", "Golongan III/a — Penata Muda"),
                    RiwayatKarierItem(ymdOffset(-4, 20), "Kenaikan Pangkat", "Golongan III/b — Penata Muda Tk. I")
                )
            )
        )
    }

    fun initialLayanan(): List<UsulanLayanan> {
        val targetDewiKp = ymdOffset(0, 15)
        return listOf(
            UsulanLayanan(
                kodeUsulan = "USL-2026-003",
                tanggal = ymdOffset(0, -5),
                nip = "198806242014022003",
                nama = "Dewi Kartika Sari, S.H., M.H.",
                jenis = "Kenaikan Pangkat",
                status = "Proses BKN",
                catatan = "Usulan Otomatis KP: III/c ke III/d [Jatuh Tempo: $targetDewiKp] — Siap diterbitkan Pertek untuk uji Sync Master otomatis.",
                autoGenerated = true,
                slots = listOf(
                    SlotBerkas("SK Pangkat Terakhir", true, "SK_Pangkat_IIIc.pdf", "540 KB"),
                    SlotBerkas("SKP 2 Tahun Terakhir (Min. Baik)", true, "SKP_2024_2025.pdf", "480 KB"),
                    SlotBerkas("SK Jabatan & Ijazah Terakhir", true, "Ijazah_MH_Dewi.pdf", "310 KB")
                )
            ),
            UsulanLayanan(
                kodeUsulan = "USL-2026-002",
                tanggal = ymdOffset(0, -14),
                nip = "198504122010011001",
                nama = "Budi Santoso, S.Kom., M.TI",
                jenis = "Pencantuman Gelar",
                status = "Pertek Terbit",
                catatan = "Persetujuan pencantuman gelar Magister Teknologi Informasi (M.TI) pada database SIASN Nasional.",
                autoGenerated = false,
                slots = listOf(
                    SlotBerkas("Ijazah & Transkrip Nilai Legalisir", true, "Ijazah_S2_MTI_BudiSantoso.pdf", "1.4 MB"),
                    SlotBerkas("Surat Tugas / Izin Belajar", true, "Izin_Belajar_Budi.pdf", "320 KB"),
                    SlotBerkas("SK Pangkat Terakhir", true, "SK_Pangkat_IIId.pdf", "410 KB")
                ),
                nomorSk = "800.1.4/USL-2026-002/SIASN/2026",
                tmtBerlaku = ymdOffset(0, -10),
                catatanSk = "Disetujui pencantuman gelar akademik Strata-2 Magister Teknologi Informasi (M.TI).",
                tanggalCetak = ymdOffset(0, -10)
            ),
            UsulanLayanan(
                kodeUsulan = "USL-2026-001",
                tanggal = ymdOffset(0, -20),
                nip = "199303182019032011",
                nama = "Nadia Putri Rahmawati, S.Psi.",
                jenis = "Mutasi / Pindah Instansi",
                status = "BTL (Berkas Tidak Lengkap)",
                catatan = "Berkas Analisis Jabatan & Beban Kerja unit tujuan belum dilampirkan. Mohon unggah ulang pada slot berkas.",
                autoGenerated = false,
                slots = listOf(
                    SlotBerkas("Surat Permohonan & Rekomendasi Asal", true, "Surat_Rekomendasi_Nadia.pdf", "820 KB"),
                    SlotBerkas("Analisis Jabatan & Beban Kerja", false, "", ""),
                    SlotBerkas("SK Pangkat & SKP 2 Tahun Terakhir", true, "SKP_Nadia.pdf", "490 KB")
                )
            )
        )
    }
}
