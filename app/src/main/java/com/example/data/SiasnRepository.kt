package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SiasnRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna belum masuk ke akun Google.")

    fun currentUserEmail(): String = auth.currentUser?.email?.trim()?.lowercase().orEmpty()

    private fun resolveWorkspaceUid(targetUid: String?): String =
        targetUid?.takeIf { it.isNotBlank() } ?: requireUid()

    private fun userRoot(uid: String) = firestore.collection("users").document(uid)

    private fun invitesCol() = firestore.collection("workspaceInvites")

    fun observeConfig(uid: String): Flow<WorkspaceConfig?> =
        userRoot(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(
                    WorkspaceConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observePegawai(uid: String): Flow<List<PegawaiAsn>> =
        userRoot(uid).collection("pegawai")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        PegawaiAsn::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedBy { it.nama }
            }

    fun observeLayanan(uid: String): Flow<List<UsulanLayanan>> =
        userRoot(uid).collection("layanan")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        UsulanLayanan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.kodeUsulan }
            }

    fun observeBezeting(uid: String): Flow<List<FormasiBezeting>> =
        userRoot(uid).collection("bezeting")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        FormasiBezeting::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedBy { it.kodeFormasi }
            }

    fun observePlt(uid: String): Flow<List<PenugasanPlt>> =
        userRoot(uid).collection("plt")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        PenugasanPlt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.nomorSprint }
            }

    fun observeHolidays(uid: String): Flow<List<HariLibur>> =
        userRoot(uid).collection("holidays")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        HariLibur::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedBy { it.tanggal }
            }

    fun observeLogs(uid: String): Flow<List<LogAktivitas>> =
        userRoot(uid).collection("logs")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        LogAktivitas::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.waktu }
            }

    fun observePresensi(uid: String): Flow<List<PresensiRecord>> =
        userRoot(uid).collection("presensi")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        PresensiRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedWith(compareByDescending<PresensiRecord> { it.bulanKey }.thenBy { it.nama })
            }

    fun observeMyInvites(memberEmail: String): Flow<List<WorkspaceInvite>> {
        val clean = memberEmail.trim().lowercase()
        if (clean.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return invitesCol()
            .whereEqualTo("memberEmail", clean)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        WorkspaceInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.filter { it.active }
            }
    }

    fun observeOutgoingInvites(ownerUid: String): Flow<List<WorkspaceInvite>> =
        invitesCol()
            .whereEqualTo("workspaceOwnerUid", ownerUid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(
                        WorkspaceInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedBy { it.memberEmail }
            }

    suspend fun ensureWorkspaceSeeded(): Result<Unit> = runCatchingFirestore(OperationType.WRITE, "users") {
        val uid = requireUid()
        val rootRef = userRoot(uid)
        val snap = rootRef.get().await()
        if (!snap.exists()) {
            val batch = firestore.batch()
            batch.set(rootRef, SiasnSeedData.defaultConfig(uid).toCreateMap())
            SiasnSeedData.initialPegawai().forEach { p ->
                val docId = sanitizeDocId(p.nip)
                batch.set(rootRef.collection("pegawai").document(docId), p.toCreateMap())
            }
            SiasnSeedData.initialLayanan().forEach { l ->
                val docId = sanitizeDocId(l.kodeUsulan)
                batch.set(rootRef.collection("layanan").document(docId), l.toCreateMap())
            }
            SiasnSeedData.initialBezeting().forEach { b ->
                val docId = sanitizeDocId(b.kodeFormasi)
                batch.set(rootRef.collection("bezeting").document(docId), b.toCreateMap())
            }
            SiasnSeedData.initialHolidays().forEach { h ->
                val docId = sanitizeDocId(h.tanggal)
                batch.set(rootRef.collection("holidays").document(docId), h.toCreateMap())
            }
            batch.commit().await()
        }
    }

    suspend fun resetDemoData(): Result<Unit> = runCatchingFirestore(OperationType.WRITE, "users/reset") {
        val uid = requireUid()
        val rootRef = userRoot(uid)
        // Delete subcollections first
        listOf("pegawai", "layanan", "bezeting", "plt", "holidays", "logs").forEach { sub ->
            val docs = rootRef.collection(sub).get().await().documents
            docs.chunked(400).forEach { chunk ->
                val delBatch = firestore.batch()
                chunk.forEach { delBatch.delete(it.reference) }
                delBatch.commit().await()
            }
        }
        val batch = firestore.batch()
        val existingConfig = rootRef.get().await()
        val seedCfg = SiasnSeedData.defaultConfig(uid)
        if (existingConfig.exists()) {
            batch.update(
                rootRef,
                mapOf(
                    "namaInstansi" to seedCfg.namaInstansi,
                    "alamatInstansi" to seedCfg.alamatInstansi,
                    "namaPejabat" to seedCfg.namaPejabat,
                    "jabatanPejabat" to seedCfg.jabatanPejabat,
                    "nipPejabat" to seedCfg.nipPejabat,
                    "kotaPenetapan" to seedCfg.kotaPenetapan,
                    "passphraseTte" to seedCfg.passphraseTte,
                    "teksPembuka" to seedCfg.teksPembuka,
                    "teksPenutup" to seedCfg.teksPenutup,
                    "enableEmail" to seedCfg.enableEmail,
                    "enableTelegram" to seedCfg.enableTelegram,
                    "emailQuota" to seedCfg.emailQuota,
                    "activePortalRole" to PortalRole.Admin.name,
                    "activePortalNip" to "",
                    "seeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(rootRef, seedCfg.toCreateMap())
        }
        SiasnSeedData.initialPegawai().forEach { p ->
            batch.set(rootRef.collection("pegawai").document(sanitizeDocId(p.nip)), p.toCreateMap())
        }
        SiasnSeedData.initialLayanan().forEach { l ->
            batch.set(rootRef.collection("layanan").document(sanitizeDocId(l.kodeUsulan)), l.toCreateMap())
        }
        SiasnSeedData.initialBezeting().forEach { b ->
            batch.set(rootRef.collection("bezeting").document(sanitizeDocId(b.kodeFormasi)), b.toCreateMap())
        }
        SiasnSeedData.initialHolidays().forEach { h ->
            batch.set(rootRef.collection("holidays").document(sanitizeDocId(h.tanggal)), h.toCreateMap())
        }
        batch.commit().await()
    }

    suspend fun updateWorkspaceConfig(updates: Map<String, Any>): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/config") {
            val uid = requireUid()
            val clean = updates.filterKeys { it != "id" && it != "userId" && it != "createdAt" } +
                ("updatedAt" to FieldValue.serverTimestamp())
            userRoot(uid).update(clean).await()
        }

    suspend fun upsertPegawai(pegawai: PegawaiAsn, isNew: Boolean, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(if (isNew) OperationType.CREATE else OperationType.UPDATE, "pegawai/${pegawai.nip}") {
            val uid = resolveWorkspaceUid(targetUid)
            val docId = sanitizeDocId(pegawai.id.ifBlank { pegawai.nip })
            val ref = userRoot(uid).collection("pegawai").document(docId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(pegawai.toCreateMap()).await()
            } else {
                ref.update(pegawai.toUpdateMap()).await()
            }
        }

    suspend fun upsertPegawaiBatch(items: List<PegawaiAsn>, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "pegawai/batch") {
            val uid = resolveWorkspaceUid(targetUid)
            val existingIds = userRoot(uid).collection("pegawai").get().await().documents.map { it.id }.toSet()
            items.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { p ->
                    val docId = sanitizeDocId(p.id.ifBlank { p.nip })
                    val ref = userRoot(uid).collection("pegawai").document(docId)
                    if (docId in existingIds) batch.update(ref, p.toUpdateMap())
                    else batch.set(ref, p.toCreateMap())
                }
                batch.commit().await()
            }
        }

    suspend fun deletePegawai(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "pegawai/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("pegawai").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun upsertPresensi(record: PresensiRecord, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "presensi/${record.bulanKey}_${record.nip}") {
            val uid = resolveWorkspaceUid(targetUid)
            val docId = sanitizeDocId(record.id.ifBlank { "${record.bulanKey}_${record.nip}" })
            val ref = userRoot(uid).collection("presensi").document(docId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(record.toCreateMap()).await()
            } else {
                ref.update(record.toUpdateMap()).await()
            }
        }

    suspend fun deletePresensi(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "presensi/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("presensi").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun upsertWorkspaceInvite(invite: WorkspaceInvite): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "workspaceInvites/${invite.memberEmail}") {
            val ownerUid = requireUid()
            val cleanEmail = invite.memberEmail.trim().lowercase()
            val docId = sanitizeDocId("${ownerUid}_${cleanEmail.replace("@", "_at_").replace(".", "_")}")
            val ref = invitesCol().document(docId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(invite.copy(workspaceOwnerUid = ownerUid, memberEmail = cleanEmail).toCreateMap()).await()
            } else {
                ref.update(
                    mapOf(
                        "instansiName" to invite.instansiName.take(200),
                        "displayName" to invite.displayName.trim().take(150),
                        "role" to PortalRole.fromRaw(invite.role).name,
                        "linkedNip" to invite.linkedNip.trim().take(30),
                        "active" to invite.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteWorkspaceInvite(memberEmail: String): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "workspaceInvites/$memberEmail") {
            val ownerUid = requireUid()
            val cleanEmail = memberEmail.trim().lowercase()
            val docId = sanitizeDocId("${ownerUid}_${cleanEmail.replace("@", "_at_").replace(".", "_")}")
            invitesCol().document(docId).delete().await()
        }

    suspend fun createLayanan(usulan: UsulanLayanan, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "layanan/${usulan.kodeUsulan}") {
            val uid = resolveWorkspaceUid(targetUid)
            val docId = sanitizeDocId(usulan.kodeUsulan)
            userRoot(uid).collection("layanan").document(docId).set(usulan.toCreateMap()).await()
        }

    suspend fun createLayananBatch(items: List<UsulanLayanan>, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "layanan/batch") {
            val uid = resolveWorkspaceUid(targetUid)
            items.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { u ->
                    val docId = sanitizeDocId(u.kodeUsulan)
                    batch.set(userRoot(uid).collection("layanan").document(docId), u.toCreateMap())
                }
                batch.commit().await()
            }
        }

    suspend fun updateLayananFields(docId: String, updates: Map<String, Any>, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "layanan/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            val allowed = setOf(
                "nama", "status", "catatan", "slots", "cutiMulai", "cutiSelesai",
                "cutiHariKerja", "mutasiUnitTujuan", "mutasiJabatanTujuan",
                "nomorSk", "tmtBerlaku", "catatanSk", "tanggalCetak"
            )
            val clean = updates.filterKeys { it in allowed } + ("updatedAt" to FieldValue.serverTimestamp())
            userRoot(uid).collection("layanan").document(sanitizeDocId(docId)).update(clean).await()
        }

    suspend fun deleteLayanan(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "layanan/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("layanan").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun deleteLayananBatch(docIds: List<String>, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "layanan/batch") {
            val cleanIds = docIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (cleanIds.isEmpty()) return@runCatchingFirestore
            val uid = resolveWorkspaceUid(targetUid)
            cleanIds.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { id ->
                    batch.delete(userRoot(uid).collection("layanan").document(sanitizeDocId(id)))
                }
                batch.commit().await()
            }
        }

    suspend fun addBezeting(item: FormasiBezeting, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "bezeting/${item.kodeFormasi}") {
            val uid = resolveWorkspaceUid(targetUid)
            val docId = sanitizeDocId(item.kodeFormasi)
            userRoot(uid).collection("bezeting").document(docId).set(item.toCreateMap()).await()
        }

    suspend fun deleteBezeting(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "bezeting/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("bezeting").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun addPlt(item: PenugasanPlt, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "plt/${item.nomorSprint}") {
            val uid = resolveWorkspaceUid(targetUid)
            val docId = sanitizeDocId(item.nomorSprint)
            userRoot(uid).collection("plt").document(docId).set(item.toCreateMap()).await()
        }

    suspend fun deletePlt(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "plt/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("plt").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun addHoliday(item: HariLibur, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "holidays/${item.tanggal}") {
            val uid = resolveWorkspaceUid(targetUid)
            val docId = sanitizeDocId(item.tanggal)
            userRoot(uid).collection("holidays").document(docId).set(item.toCreateMap()).await()
        }

    suspend fun deleteHoliday(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "holidays/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("holidays").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun appendLogs(logs: List<LogAktivitas>, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "logs/batch") {
            if (logs.isEmpty()) return@runCatchingFirestore
            val uid = resolveWorkspaceUid(targetUid)
            val baseTime = System.currentTimeMillis()
            logs.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEachIndexed { idx, log ->
                    val rawId = log.id.ifBlank { "${log.kategori}_${baseTime}_$idx" }
                    val docId = sanitizeDocId(rawId)
                    batch.set(userRoot(uid).collection("logs").document(docId), log.toCreateMap())
                }
                batch.commit().await()
            }
        }

    suspend fun deleteLog(docId: String, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "logs/$docId") {
            val uid = resolveWorkspaceUid(targetUid)
            userRoot(uid).collection("logs").document(sanitizeDocId(docId)).delete().await()
        }

    suspend fun deleteLogsBatch(docIds: List<String>, targetUid: String? = null): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "logs/batch") {
            val cleanIds = docIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (cleanIds.isEmpty()) return@runCatchingFirestore
            val uid = resolveWorkspaceUid(targetUid)
            cleanIds.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { id ->
                    batch.delete(userRoot(uid).collection("logs").document(sanitizeDocId(id)))
                }
                batch.commit().await()
            }
        }

    suspend fun restoreFullSnapshot(
        pegawai: List<PegawaiAsn>,
        layanan: List<UsulanLayanan>,
        bezeting: List<FormasiBezeting>,
        pltList: List<PenugasanPlt>,
        holidays: List<HariLibur>,
        configUpdates: Map<String, Any>?
    ): Result<Unit> = runCatchingFirestore(OperationType.WRITE, "users/restore") {
        val uid = requireUid()
        val rootRef = userRoot(uid)
        listOf("pegawai", "layanan", "bezeting", "plt", "holidays").forEach { sub ->
            val docs = rootRef.collection(sub).get().await().documents
            docs.chunked(400).forEach { chunk ->
                val delBatch = firestore.batch()
                chunk.forEach { delBatch.delete(it.reference) }
                delBatch.commit().await()
            }
        }
        val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
        pegawai.forEach { p ->
            writes += rootRef.collection("pegawai").document(sanitizeDocId(p.nip)) to p.toCreateMap()
        }
        layanan.forEach { l ->
            writes += rootRef.collection("layanan").document(sanitizeDocId(l.kodeUsulan)) to l.toCreateMap()
        }
        bezeting.forEach { b ->
            writes += rootRef.collection("bezeting").document(sanitizeDocId(b.kodeFormasi)) to b.toCreateMap()
        }
        pltList.forEach { p ->
            writes += rootRef.collection("plt").document(sanitizeDocId(p.nomorSprint)) to p.toCreateMap()
        }
        holidays.forEach { h ->
            writes += rootRef.collection("holidays").document(sanitizeDocId(h.tanggal)) to h.toCreateMap()
        }
        writes.chunked(400).forEach { chunk ->
            val b = firestore.batch()
            chunk.forEach { (ref, map) -> b.set(ref, map) }
            b.commit().await()
        }
        if (!configUpdates.isNullOrEmpty()) {
            val clean = configUpdates.filterKeys { it != "id" && it != "userId" && it != "createdAt" } +
                ("updatedAt" to FieldValue.serverTimestamp())
            rootRef.update(clean).await()
        }
    }

    private suspend inline fun runCatchingFirestore(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    companion object {
        fun sanitizeDocId(raw: String): String {
            val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            return cleaned.take(120).ifEmpty { "doc_${System.currentTimeMillis()}" }
        }
    }
}
