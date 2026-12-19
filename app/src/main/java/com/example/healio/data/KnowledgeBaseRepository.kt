package com.example.healio.data

import android.content.Context
import com.example.healio.data.remote.HealioApi
import com.example.healio.domain.RED_FLAG_CODES
import com.example.healio.domain.engine.ForwardChainingEngine
import com.example.healio.domain.model.KnowledgeBase
import com.example.healio.domain.model.ScreeningInput
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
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
                }.getOrNull()?.takeIf { it.version > bundled.version && isSafe(it) }
                val kb = synced ?: bundled
                (kb to ForwardChainingEngine(kb)).also { cached = it }
            }
        }
    }

    suspend fun sync(baseUrl: String): SyncResult = withContext(Dispatchers.IO) {
        try {
            val api = HealioApi.create(baseUrl, gson)
            val local = current()
            val remote = api.version()
            if (remote.version <= local.version) return@withContext SyncResult.UpToDate(local.version)
            val kb = api.knowledgeBase()
            if (kb.version != remote.version || kb.rules.isEmpty()) {
                return@withContext SyncResult.Failed("Data basis pengetahuan dari server tidak konsisten.")
            }
            if (!isSafe(kb)) {
                return@withContext SyncResult.Failed("Basis pengetahuan dari server gagal pemeriksaan keselamatan red flag — tidak dipakai.")
            }
            val tmp = File(context.filesDir, "knowledge_base.json.tmp")
            tmp.writeText(gson.toJson(kb))
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(tmp.readText())
                tmp.delete()
            }
            mutex.withLock { cached = kb to ForwardChainingEngine(kb) }
            SyncResult.Updated(local.version, kb.version)
        } catch (e: Exception) {
            SyncResult.Failed("Tidak dapat terhubung ke server (${e.javaClass.simpleName}). Aplikasi tetap memakai basis pengetahuan offline.")
        }
    }

    companion object {
        /** Setiap tanda bahaya tunggal wajib menghasilkan T1 (sensitivitas red flag 100%). */
        fun isSafe(kb: KnowledgeBase): Boolean = runCatching {
            val engine = ForwardChainingEngine(kb)
            RED_FLAG_CODES.all { code ->
                engine.infer(ScreeningInput(mapOf(code to true), 1, false, false)).triageCode == "T1"
            }
        }.getOrDefault(false)
    }
}
