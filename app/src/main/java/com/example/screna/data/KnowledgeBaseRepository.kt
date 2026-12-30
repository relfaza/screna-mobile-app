package com.example.screna.data

import android.content.Context
import com.example.screna.data.observability.AppLogger
import com.example.screna.data.remote.ScrenaApi
import com.example.screna.domain.RED_FLAG_CODES
import com.example.screna.domain.engine.ForwardChainingEngine
import com.example.screna.domain.engine.HybridScreeningEvaluator
import com.example.screna.domain.engine.HybridScreeningInput
import com.example.screna.domain.engine.SymptomAnswer
import com.example.screna.domain.model.KnowledgeBase
import com.example.screna.domain.model.ScreeningInput
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

sealed interface SyncResult {
    data class Updated(val from: Int, val to: Int) : SyncResult
    data class UpToDate(val version: Int) : SyncResult
    data class Failed(val message: String) : SyncResult
}

/**
 * Basis pengetahuan offline-first:
 *  1. KB bawaan di assets (disalin dari folder kb/ saat build),
 *  2. KB tersinkron dari server disimpan di filesDir dan dipakai bila versinya lebih baru.
 * KB unduhan hanya diterima bila lolos pemeriksaan keselamatan (setiap red flag tunggal → T1).
 */
class KnowledgeBaseRepository(
    private val context: Context,
    private val gson: Gson,
) {
    private val cacheFile = File(context.filesDir, "knowledge_base.json")
    private val mutex = Mutex()
    @Volatile private var cached: Pair<KnowledgeBase, ForwardChainingEngine>? = null
    private val _knowledgeBaseFlow = MutableStateFlow<KnowledgeBase?>(null)

    /** Stream reaktif KB aktif agar Tab Edukasi & layar lain otomatis diperbarui saat KB v2 terbit. */
    val knowledgeBaseFlow: StateFlow<KnowledgeBase?> = _knowledgeBaseFlow.asStateFlow()

    suspend fun current(): KnowledgeBase = load().first

    suspend fun engine(): ForwardChainingEngine = load().second

    private suspend fun load(): Pair<KnowledgeBase, ForwardChainingEngine> {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: withContext(Dispatchers.IO) {
                val bundled = context.assets.open("knowledge_base.json").bufferedReader().use {
                    gson.fromJson(it, KnowledgeBase::class.java)
                }
                val synced = runCatching {
                    if (cacheFile.exists()) gson.fromJson(cacheFile.readText(), KnowledgeBase::class.java) else null
                }.getOrNull()?.takeIf {
                    (it.version > bundled.version ||
                        (it.version == bundled.version &&
                            !it.updatedAt.isNullOrBlank() &&
                            it.updatedAt != bundled.updatedAt)) &&
                        isSafe(it)
                }
                val kb = synced ?: bundled
                _knowledgeBaseFlow.value = kb
                (kb to ForwardChainingEngine(kb)).also { cached = it }
            }
        }
    }

    suspend fun sync(baseUrl: String, force: Boolean = false): SyncResult = withContext(Dispatchers.IO) {
        try {
            val api = ScrenaApi.create(baseUrl, gson)
            val local = current()
            val remote = api.version()
            val isSameTimestamp = remote.updatedAt != null && remote.updatedAt == local.updatedAt
            if (!force && remote.version <= local.version && (remote.version < local.version || isSameTimestamp)) {
                return@withContext SyncResult.UpToDate(local.version)
            }
            if (force && remote.version < local.version) {
                return@withContext SyncResult.UpToDate(local.version)
            }
            val kb = api.knowledgeBase()
            if (kb.version != remote.version || kb.rules.isEmpty()) {
                return@withContext SyncResult.Failed("Data basis pengetahuan dari server tidak konsisten.")
            }
            if (!isSafe(kb)) {
                return@withContext SyncResult.Failed("Basis pengetahuan dari server gagal pemeriksaan keselamatan red flag, sehingga tidak dipakai.")
            }
            if (!force && remote.version == local.version && isSameTimestamp) {
                return@withContext SyncResult.UpToDate(local.version)
            }
            val tmp = File(context.filesDir, "knowledge_base.json.tmp")
            tmp.writeText(gson.toJson(kb))
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(tmp.readText())
                tmp.delete()
            }
            mutex.withLock {
                cached = kb to ForwardChainingEngine(kb)
                _knowledgeBaseFlow.value = kb
            }
            SyncResult.Updated(local.version, kb.version)
        } catch (e: Exception) {
            AppLogger.current.w("KbRepo", "Sinkronisasi KB gagal (${e.javaClass.simpleName})")
            SyncResult.Failed("Tidak dapat terhubung ke server (${e.javaClass.simpleName}). Aplikasi tetap memakai basis pengetahuan offline.")
        }
    }

    companion object {
        private val ALL_RED_FLAG_CODES = listOf("G17", "G18", "G19", "G20", "G21", "G22", "G23")

        /**
         * Cek keselamatan klinis (K9 + K10 + FUNC-01):
         * Setiap tanda bahaya tunggal G17–G20 wajib T1 pada ForwardChainingEngine v1,
         * DAN setiap tanda bahaya G17–G23 wajib T1 pada HybridScreeningEvaluator (sensitivitas 100%).
         */
        fun isSafe(kb: KnowledgeBase): Boolean = runCatching {
            val legacyEngine = ForwardChainingEngine(kb)
            val legacySafe = RED_FLAG_CODES.all { code ->
                legacyEngine.infer(ScreeningInput(mapOf(code to true), 1, false, false)).triageCode == "T1"
            }
            val hybridEvaluator = HybridScreeningEvaluator(kb)
            val hybridSafe = ALL_RED_FLAG_CODES.all { code ->
                val ans = mapOf(code to SymptomAnswer("yes", "Ya", cfUser = 1.0))
                hybridEvaluator.evaluate(HybridScreeningInput(ans, 1, false, false)).triageCode == "T1"
            }
            legacySafe && hybridSafe
        }.getOrDefault(false)
    }
}
