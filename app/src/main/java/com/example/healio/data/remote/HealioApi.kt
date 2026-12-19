package com.example.healio.data.remote

import com.example.healio.domain.model.KnowledgeBase
import com.google.gson.Gson
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class KbVersionDto(
    val version: Int,
    val updatedAt: String?,
    val status: String?,
    val rulesCount: Int?,
)

/** Endpoint publik server Healio (Elysia) untuk sinkronisasi basis pengetahuan offline. */
interface HealioApi {
    @GET("kb/version.json")
    suspend fun version(): KbVersionDto

    @GET("kb/knowledge_base.json")
    suspend fun knowledgeBase(): KnowledgeBase

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim()
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }

        fun create(baseUrl: String, gson: Gson): HealioApi = Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(baseUrl))
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(HealioApi::class.java)
    }
}
