const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

// --- 1. UNAUTHENTICATED DENIALS ---
test("Unauthenticated user: denied across root and all subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      namaInstansi: "PEMERINTAH KABUPATEN NUSANTARA",
      namaPejabat: "Dr. H. Ahmad Fauzi",
      passphraseTte: "TTE2026",
      activePortalRole: "Admin",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("pegawai").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("layanan").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bezeting").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("plt").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("holidays").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("logs").get()
  );
});

// --- 2. WORKSPACE CONFIG (/users/{userId}) ---
test("WorkspaceConfig: owner create, partial update, immutable & validation checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // List top-level users must fail
  await assertFails(aliceDb.collection("users").get());

  // Valid create matching Kotlin WorkspaceConfig.toCreateMap()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      namaInstansi: "PEMERINTAH KABUPATEN NUSANTARA",
      alamatInstansi: "Jl. Jenderal Sudirman No. 1",
      namaPejabat: "Dr. H. Ahmad Fauzi, M.Si.",
      jabatanPejabat: "Kepala BKPSDM",
      nipPejabat: "197201011998031005",
      kotaPenetapan: "Nusantara",
      passphraseTte: "TTE2026",
      teksPembuka: "Membaca dan menimbang...",
      teksPenutup: "Demikian surat keputusan ini ditetapkan.",
      enableEmail: true,
      enableTelegram: false,
      botToken: "",
      chatId: "",
      portalUrl: "https://siasn.instansi.go.id/verify",
      emailQuota: 100,
      gasEnabled: false,
      gasWebAppUrl: "",
      gasSecretKey: "",
      activePortalRole: "Admin",
      activePortalNip: "",
      seeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activePortalRole: "Verifikator",
      passphraseTte: "TTE2027",
      updatedAt: pastDate(1000),
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activePortalRole: "Admin",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Invalid role fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activePortalRole: "SuperUser",
      updatedAt: pastDate(1000),
    })
  );

  // Mutating createdAt or userId fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      namaInstansi: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
});

// --- 3. PEGAWAI SUBCOLLECTION ---
test("Pegawai: owner CRUD, empty list, partial update, @DocumentId id rejection, cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const pegawaiRef = aliceDb.collection("users").doc(ALICE_UID).collection("pegawai");

  // Empty list query succeeds (no existing() in allow list)
  await assertSucceeds(pegawaiRef.get());

  const created = pastDate(10000);
  await assertSucceeds(
    pegawaiRef.doc("199004122018031001").set({
      nip: "199004122018031001",
      nama: "Budi Santoso, S.Kom.",
      status: "PNS",
      golongan: "III/b",
      jabatan: "Pranata Komputer Ahli Pertama",
      unitKerja: "Dinas Komunikasi dan Informatika",
      tmtJabatan: "2022-04-01",
      email: "budi.santoso@instansi.go.id",
      tmtPangkat: "2022-04-01",
      tmtAkhirKontrak: "",
      tmtKgb: "2024-04-01",
      bupUsia: 58,
      kuotaCutiTahunan: 12,
      mkgTahun: 8,
      statusAktif: "Aktif",
      jalurKp: "Fungsional",
      pendidikanTerakhir: "S1",
      predikatSkp: "Baik",
      angkaKredit: 112,
      targetAngkaKredit: 100,
      jpDiklat: 24,
      hukdisAktif: false,
      hukdisTingkat: "",
      hukdisTglSelesai: "",
      hukdisKeterangan: "",
      pendidikanList: [],
      diklatList: [],
      keluargaList: [],
      arsipList: [],
      riwayatKarier: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // List non-empty succeeds
  await assertSucceeds(pegawaiRef.get());

  // Partial update succeeds
  await assertSucceeds(
    pegawaiRef.doc("199004122018031001").update({
      golongan: "III/c",
      tmtPangkat: "2026-04-01",
      updatedAt: pastDate(1000),
    })
  );

  // Reject extra `id` field (@DocumentId guard)
  await assertFails(
    pegawaiRef.doc("199004122018031002").set({
      id: "199004122018031002",
      nip: "199004122018031002",
      nama: "Siti Aminah",
      status: "PNS",
      golongan: "III/a",
      jabatan: "Analis SDM",
      unitKerja: "BKPSDM",
      statusAktif: "Aktif",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid status enum or invalid bupUsia bounds
  await assertFails(
    pegawaiRef.doc("199004122018031003").set({
      nip: "199004122018031003",
      nama: "Invalid Status",
      status: "HONORER",
      golongan: "III/a",
      jabatan: "Analis",
      unitKerja: "BKPSDM",
      statusAktif: "Aktif",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    pegawaiRef.doc("199004122018031001").update({
      bupUsia: 99,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot list, read, write, or delete Alice's pegawai
  const bobViewOfAlice = bobDb.collection("users").doc(ALICE_UID).collection("pegawai");
  await assertFails(bobViewOfAlice.get());
  await assertFails(bobViewOfAlice.doc("199004122018031001").get());
  await assertFails(bobViewOfAlice.doc("199004122018031001").delete());
});

// --- 4. LAYANAN SUBCOLLECTION ---
test("Layanan: owner create, status progression, kodeUsulan immutability, enum guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const layananRef = aliceDb.collection("users").doc(ALICE_UID).collection("layanan");
  const created = pastDate(10000);

  await assertSucceeds(layananRef.get());

  await assertSucceeds(
    layananRef.doc("USL-2026-001").set({
      kodeUsulan: "USL-2026-001",
      tanggal: "2026-03-01",
      nip: "199004122018031001",
      nama: "Budi Santoso, S.Kom.",
      jenis: "Kenaikan Pangkat",
      status: "Menunggu Verifikasi",
      catatan: "Usulan KP periode April",
      autoGenerated: true,
      slots: [{ label: "SK Pangkat Terakhir", uploaded: true, fileName: "sk_kp.pdf" }],
      cutiMulai: "",
      cutiSelesai: "",
      cutiHariKerja: 0,
      mutasiUnitTujuan: "",
      mutasiJabatanTujuan: "",
      pdmCategory: "",
      pdmSummary: "",
      pdmJson: "",
      nomorSk: "",
      tmtBerlaku: "",
      catatanSk: "",
      tanggalCetak: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update to Pertek Terbit
  await assertSucceeds(
    layananRef.doc("USL-2026-001").update({
      status: "Pertek Terbit",
      nomorSk: "823/001/BKPSDM/2026",
      tmtBerlaku: "2026-04-01",
      tanggalCetak: "2026-03-20",
      updatedAt: pastDate(1000),
    })
  );

  // Mutating kodeUsulan must fail
  await assertFails(
    layananRef.doc("USL-2026-001").update({
      kodeUsulan: "USL-2026-999",
      updatedAt: pastDate(500),
    })
  );

  // Invalid status must fail
  await assertFails(
    layananRef.doc("USL-2026-001").update({
      status: "Approved",
      updatedAt: pastDate(500),
    })
  );
});

// --- 5. BEZETING, PLT, HOLIDAYS, LOGS SUBCOLLECTIONS ---
test("Bezeting, Plt, Holidays, Logs: CRUD & immutability rules match Kotlin repositories", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Bezeting
  const bezRef = aliceDb.collection("users").doc(ALICE_UID).collection("bezeting");
  await assertSucceeds(bezRef.get());
  await assertSucceeds(
    bezRef.doc("BZ-01").set({
      kodeFormasi: "BZ-01",
      unitKerja: "Dinas Komunikasi dan Informatika",
      jabatan: "Pranata Komputer Ahli Pertama",
      kelasJabatan: 8,
      kebutuhanAbk: 3,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bezRef.doc("BZ-01").update({ kebutuhanAbk: 4, updatedAt: pastDate(500) })
  );
  await assertFails(
    bezRef.doc("BZ-01").update({ kelasJabatan: 20, updatedAt: pastDate(500) })
  );

  // Plt
  const pltRef = aliceDb.collection("users").doc(ALICE_UID).collection("plt");
  await assertSucceeds(pltRef.get());
  await assertSucceeds(
    pltRef.doc("PLT-01").set({
      nomorSprint: "800/12/PLT/2026",
      jenisTugas: "Plt. (Pelaksana Tugas)",
      nip: "198507152012121002",
      nama: "Drs. Hendra Wijaya",
      golongan: "IV/a",
      jabatanDefinitif: "Sekretaris Dinas",
      jabatanRangkap: "Kepala Dinas Kominfo",
      unitKerjaRangkap: "Dinas Komunikasi dan Informatika",
      tmtMulai: "2026-02-01",
      tmtSelesai: "2026-05-01",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    pltRef.doc("PLT-01").update({ tmtSelesai: "2026-06-01", updatedAt: pastDate(500) })
  );

  // Holidays
  const holRef = aliceDb.collection("users").doc(ALICE_UID).collection("holidays");
  await assertSucceeds(holRef.get());
  await assertSucceeds(
    holRef.doc("2026-01-01").set({
      tanggal: "2026-01-01",
      nama: "Tahun Baru 2026 Masehi",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(holRef.doc("2026-01-01").delete());

  // Logs (append-only, update must fail!)
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("logs");
  await assertSucceeds(logRef.get());
  await assertSucceeds(
    logRef.doc("LOG-001").set({
      kategori: "AUDIT_SYNC",
      waktu: "2026-03-20 09:30",
      judul: "Sync Master Golongan & TMT",
      subjudul: "USL-2026-001",
      detail: "Golongan III/b -> III/c untuk Budi Santoso",
      refId: "USL-2026-001",
      nip: "199004122018031001",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    logRef.doc("LOG-001").update({ judul: "Tampered Log", updatedAt: pastDate(500) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("logs").get()
  );
});

// --- 6. PPPK FIELDS, PHOTO, SKP HISTORY & PRESENSI/TPP ---
test("Pegawai PPPK Gol. V, durasiKontrakTahun, photoBase64, skpHistory & Presensi CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@instansi.go.id" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@other.go.id" }).firestore();
  const created = pastDate(10000);

  const pegawaiRef = aliceDb.collection("users").doc(ALICE_UID).collection("pegawai");
  await assertSucceeds(
    pegawaiRef.doc("199508172024011005").set({
      nip: "199508172024011005",
      nama: "Dedi Kurniawan",
      status: "PPPK",
      golongan: "V",
      jabatan: "Pengadministrasi Perkantoran",
      unitKerja: "Sekretariat Utama",
      tmtJabatan: "2024-01-01",
      email: "dedi@instansi.go.id",
      tmtPangkat: "",
      tmtAkhirKontrak: "2029-01-01",
      tmtKgb: "2024-01-01",
      bupUsia: 58,
      durasiKontrakTahun: 5,
      kuotaCutiTahunan: 12,
      mkgTahun: 2,
      statusAktif: "Aktif",
      jalurKp: "Reguler",
      pendidikanTerakhir: "SMA",
      predikatSkp: "Sangat Baik",
      angkaKredit: 0,
      targetAngkaKredit: 0,
      jpDiklat: 20,
      hukdisAktif: false,
      hukdisTingkat: "",
      hukdisTglSelesai: "",
      hukdisKeterangan: "",
      photoBase64: "iVBORw0KGgoAAAANSUhEUg==",
      skpHistory: [{ tahun: "2025", predikat: "Sangat Baik", nilaiKinerja: 95, targetJp: 20, realisasiJp: 20, catatan: "Kinerja optimal" }],
      pendidikanList: [],
      diklatList: [],
      keluargaList: [],
      arsipList: [],
      riwayatKarier: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid durasiKontrakTahun fails
  await assertFails(
    pegawaiRef.doc("199508172024011005").update({
      durasiKontrakTahun: 25,
      updatedAt: pastDate(500),
    })
  );

  // Presensi & TPP CRUD
  const presensiRef = aliceDb.collection("users").doc(ALICE_UID).collection("presensi");
  await assertSucceeds(presensiRef.get());
  await assertSucceeds(
    presensiRef.doc("2026-11_199508172024011005").set({
      bulanKey: "2026-11",
      nip: "199508172024011005",
      nama: "Dedi Kurniawan",
      hariKerja: 22,
      hadir: 21,
      terlambatMenit: 15,
      izinSakit: 1,
      cuti: 0,
      tanpaKeterangan: 0,
      tppDasar: 3500000,
      potonganPersen: 0,
      tppBersih: 3500000,
      catatan: "Disiplin baik",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    presensiRef.doc("2026-11_199508172024011005").update({
      hadir: 20,
      tanpaKeterangan: 1,
      potonganPersen: 3,
      tppBersih: 3395000,
      updatedAt: pastDate(500),
    })
  );
  // Cross-user presensi denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("presensi").get());
});

// --- 7. MULTI-ACCOUNT RBAC WORKSPACE INVITES & SHARED ACCESS ---
test("Multi-Account RBAC: owner invites colleague by email, colleague reads shared workspace, cannot escalate root config", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@instansi.go.id" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@instansi.go.id" }).firestore();
  const eveDb = testEnv.authenticatedContext("eve_789", { email: "eve@outsider.id" }).firestore();
  const created = pastDate(10000);

  // Alice creates workspace with Bob in memberEmails + master lists
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      namaInstansi: "KEMHAN RI",
      namaPejabat: "Dr. Ahmad",
      passphraseTte: "TTE2026",
      activePortalRole: "Admin",
      masterUnitKerja: ["Sekretariat Utama", "Biro SDM"],
      masterJabatan: ["Analis SDM Aparatur", "Pranata Komputer"],
      memberEmails: ["bob@instansi.go.id"],
      members: [{ email: "bob@instansi.go.id", displayName: "Bob", role: "Verifikator", linkedNip: "", active: true, invitedAt: "2026-11-27" }],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice creates workspace invite for Bob
  await assertSucceeds(
    aliceDb.collection("workspaceInvites").doc("inv_alice_bob").set({
      workspaceOwnerUid: ALICE_UID,
      instansiName: "KEMHAN RI",
      memberEmail: "bob@instansi.go.id",
      displayName: "Bob Verifikator",
      role: "Verifikator",
      linkedNip: "",
      invitedByEmail: "alice@instansi.go.id",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can query his own invites and read Alice's shared workspace + pegawai
  await assertSucceeds(
    bobDb.collection("workspaceInvites").where("memberEmail", "==", "bob@instansi.go.id").get()
  );
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("pegawai").get());

  // Bob CANNOT mutate Alice's root WorkspaceConfig (prevents privilege escalation)
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      namaInstansi: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Eve (not invited) is denied from invites and Alice's workspace
  await assertFails(eveDb.collection("workspaceInvites").doc("inv_alice_bob").get());
  await assertFails(eveDb.collection("users").doc(ALICE_UID).get());
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("pegawai").get());
});

