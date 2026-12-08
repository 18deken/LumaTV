package com.atvluma.app.data.addons

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class ExternalSubtitle(
    val addonName: String,
    val id: String?,
    val url: String,
    val language: String?,
    val label: String?,
    val mimeType: String
)

class AddonSubtitleRepository(context: Context) {
    private val registry = AddonRegistry(context.applicationContext)
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun load(type: String, id: String): List<ExternalSubtitle> = withContext(Dispatchers.IO) {
        val addons = registry.installed().filter { it.supports("subtitles", type, id) }
        addons.map { addon ->
            async {
                runCatching {
                    val array = AddonHttpClient().subtitles(addon, type, id)
                    array.mapNotNull { subtitle ->
                        val url = subtitle.url?.takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
                            ?: return@mapNotNull null
                        val extension = url.substringBefore('?').substringAfterLast('.', "").lowercase()
                        val mime = when (extension) {
                            "vtt" -> "text/vtt"
                            "srt" -> "application/x-subrip"
                            else -> return@mapNotNull null
                        }
                        ExternalSubtitle(
                            addonName = addon.name,
                            id = subtitle.id,
                            url = url,
                            language = subtitle.lang,
                            label = subtitle.label?.takeIf { it.isNotBlank() } ?: subtitle.lang ?: addon.name,
                            mimeType = mime
                        )
                    }
                }.getOrDefault(emptyList())
            }
        }.awaitAll().flatten()
    }

    suspend fun download(subtitle: ExternalSubtitle): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(subtitle.url).header("Accept", "text/vtt, application/x-subrip, text/plain, */*").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw AddonProtocolException("No se pudo descargar el subtítulo: HTTP ${response.code}.")
            response.body?.string()?.takeIf { it.isNotBlank() }
                ?: throw AddonProtocolException("El archivo de subtítulos está vacío.")
        }
    }
}
