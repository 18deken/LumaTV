package com.atvluma.app.data.addons

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import android.content.Context
import java.util.concurrent.ConcurrentHashMap
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class DetailEpisode(
    val id: String,
    val title: String,
    val season: Int?,
    val episode: Int?,
    val released: String?,
    val overview: String?,
    val thumbnail: String?
)

data class AddonTitleDetail(
    val id: String,
    val type: String,
    val title: String,
    val poster: String?,
    val backdrop: String?,
    val year: String?,
    val runtime: String?,
    val genres: List<String>,
    val synopsis: String?,
    val rating: String?,
    val cast: List<String>,
    val videos: List<DetailEpisode>
)

data class StreamOption(
    val addonName: String,
    val addonUrl: String,
    val name: String?,
    val title: String?,
    val description: String?,
    val url: String?,
    val infoHash: String?,
    val fileIdx: Int?,
    val behaviorHints: JSONObject
) {
    val displayName: String get() = title?.takeIf { it.isNotBlank() }
        ?: name?.takeIf { it.isNotBlank() }
        ?: description?.takeIf { it.isNotBlank() }
        ?: addonName
}

data class StreamProviderResult(
    val addonName: String,
    val addonUrl: String,
    val streams: List<StreamOption>,
    val error: String? = null
)

class AddonDetailRepository(context: android.content.Context) {
    private val appContext = context.applicationContext
    private val cache = appContext.getSharedPreferences("luma_meta_cache", Context.MODE_PRIVATE)
    private val registry = AddonRegistry(context)
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun loadDetail(type: String, id: String): AddonTitleDetail = withContext(Dispatchers.IO) {
        val cacheKey = "meta|$type|$id"
        memoryCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.first < CACHE_TTL_MS }?.let { return@withContext it.second }
        readCachedDetail(cacheKey)?.let { cached ->
            memoryCache[cacheKey] = System.currentTimeMillis() to cached
            return@withContext cached
        }
        val addons = registry.installed().filter { it.supports("meta", type, id) }
        if (addons.isEmpty()) throw AddonProtocolException("Ningún addon instalado declara metadatos para este título.")
        val results = coroutineScope {
            addons.map { addon ->
                async(Dispatchers.IO) {
                    runCatching { fetchJson(addon.url, "meta", type, id).optJSONObject("meta") }
                        .getOrNull()
                        ?.let { parseDetail(it, type, id) }
                }
            }.awaitAll().filterNotNull()
        }
        val best = results.maxByOrNull { detail ->
            (if (!detail.synopsis.isNullOrBlank()) 2 else 0) +
                (if (!detail.backdrop.isNullOrBlank()) 1 else 0) +
                detail.videos.size + detail.cast.size
        } ?: throw AddonProtocolException("Los addons no devolvieron metadatos válidos para este título.")
        memoryCache[cacheKey] = System.currentTimeMillis() to best
        writeCachedDetail(cacheKey, best)
        best
    }


    private fun readCachedDetail(key: String): AddonTitleDetail? {
        return runCatching {
        val wrapper = cache.getString(key, null) ?: return null
        if (System.currentTimeMillis() - JSONObject(wrapper).optLong("savedAt") > CACHE_TTL_MS) {
            cache.edit().remove(key).apply()
            return null
        }
        val value = JSONObject(wrapper).getJSONObject("payload")
        val videosJson = value.optJSONArray("videos") ?: JSONArray()
        val videos = (0 until videosJson.length()).mapNotNull { index ->
            val episode = videosJson.optJSONObject(index) ?: return@mapNotNull null
            DetailEpisode(episode.optString("id"), episode.optString("title"),
                if (episode.has("season")) episode.optInt("season") else null,
                if (episode.has("episode")) episode.optInt("episode") else null,
                episode.optString("released").takeIf(String::isNotBlank),
                episode.optString("overview").takeIf(String::isNotBlank),
                episode.optString("thumbnail").takeIf(String::isNotBlank))
        }
        AddonTitleDetail(value.getString("id"), value.getString("type"), value.getString("title"),
            value.optString("poster").takeIf(String::isNotBlank), value.optString("backdrop").takeIf(String::isNotBlank),
            value.optString("year").takeIf(String::isNotBlank), value.optString("runtime").takeIf(String::isNotBlank),
            value.arrayStrings("genres"), value.optString("synopsis").takeIf(String::isNotBlank),
            value.optString("rating").takeIf(String::isNotBlank), value.arrayStrings("cast"), videos)
        }.getOrNull()
    }

    private fun writeCachedDetail(key: String, detail: AddonTitleDetail) {
        val videos = JSONArray().apply {
            detail.videos.forEach { episode ->
                put(JSONObject().put("id", episode.id).put("title", episode.title).put("season", episode.season)
                    .put("episode", episode.episode).put("released", episode.released).put("overview", episode.overview)
                    .put("thumbnail", episode.thumbnail))
            }
        }
        val payload = JSONObject().put("id", detail.id).put("type", detail.type).put("title", detail.title)
            .put("poster", detail.poster).put("backdrop", detail.backdrop).put("year", detail.year)
            .put("runtime", detail.runtime).put("genres", JSONArray(detail.genres)).put("synopsis", detail.synopsis)
            .put("rating", detail.rating).put("cast", JSONArray(detail.cast)).put("videos", videos)
        cache.edit().putString(key, JSONObject().put("savedAt", System.currentTimeMillis()).put("payload", payload).toString()).apply()
    }

    private fun JSONObject.arrayStrings(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).map { array.optString(it) }
    }

    fun streamResults(type: String, id: String): Flow<StreamProviderResult> = channelFlow {
        val addons = try {
            registry.installed().filter { it.supports("stream", type, id) }
        } catch (error: Exception) {
            trySend(StreamProviderResult("Luma", "", emptyList(), error.message ?: "No se pudieron cargar los addons."))
            close()
            return@channelFlow
        }
        if (addons.isEmpty()) {
            trySend(StreamProviderResult("Luma", "", emptyList(), "Ningún addon instalado ofrece streams para este contenido."))
            close()
            return@channelFlow
        }
        addons.forEach { addon ->
            launch(Dispatchers.IO) {
                val result = runCatching {
                    val array = fetchJson(addon.url, "stream", type, id).optJSONArray("streams") ?: JSONArray()
                    (0 until array.length()).mapNotNull { index ->
                        val value = array.optJSONObject(index) ?: return@mapNotNull null
                        StreamOption(
                            addonName = addon.name,
                            addonUrl = addon.url,
                            name = value.optString("name").takeIf(String::isNotBlank),
                            title = value.optString("title").takeIf(String::isNotBlank),
                            description = value.optString("description").takeIf(String::isNotBlank),
                            url = value.optString("url").takeIf(String::isNotBlank),
                            infoHash = value.optString("infoHash").takeIf(String::isNotBlank),
                            fileIdx = if (value.has("fileIdx")) value.optInt("fileIdx") else null,
                            behaviorHints = value.optJSONObject("behaviorHints") ?: JSONObject()
                        )
                    }
                }
                trySend(
                    result.fold(
                        onSuccess = { StreamProviderResult(addon.name, addon.url, it) },
                        onFailure = { StreamProviderResult(addon.name, addon.url, emptyList(), it.message ?: "Error consultando el addon.") }
                    )
                )
            }
        }
    }

    private fun fetchJson(manifestUrl: String, resource: String, type: String, id: String): JSONObject {
        val base = AddonUrlParser.addonBaseUrl(manifestUrl)
        val url = base.newBuilder()
            .addPathSegment(resource)
            .addPathSegment(type)
            .addPathSegment("$id.json")
            .build()
        val request = Request.Builder().url(url).header("Accept", "application/json").get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw AddonProtocolException("HTTP ${response.code} en $resource de $manifestUrl")
            val body = response.body?.string() ?: throw AddonProtocolException("Respuesta vacía de $manifestUrl")
            return JSONObject(body)
        }
    }

    private fun parseDetail(value: JSONObject, fallbackType: String, fallbackId: String): AddonTitleDetail {
        val videosArray = value.optJSONArray("videos") ?: JSONArray()
        val videos = (0 until videosArray.length()).mapNotNull { index ->
            val video = videosArray.optJSONObject(index) ?: return@mapNotNull null
            val videoId = video.optString("id")
            if (videoId.isBlank()) return@mapNotNull null
            DetailEpisode(
                id = videoId,
                title = video.optString("title").takeIf(String::isNotBlank) ?: "Episodio ${index + 1}",
                season = if (video.has("season")) video.optInt("season") else null,
                episode = if (video.has("episode")) video.optInt("episode") else null,
                released = video.optString("released").takeIf(String::isNotBlank),
                overview = video.optString("overview").takeIf(String::isNotBlank)
                    ?: video.optString("description").takeIf(String::isNotBlank),
                thumbnail = video.optString("thumbnail").takeIf(String::isNotBlank)
                    ?: video.optString("poster").takeIf(String::isNotBlank)
            )
        }
        return AddonTitleDetail(
            id = value.optString("id").takeIf(String::isNotBlank) ?: fallbackId,
            type = value.optString("type").takeIf(String::isNotBlank) ?: fallbackType,
            title = value.optString("name").takeIf(String::isNotBlank) ?: "Sin título",
            poster = value.optString("poster").takeIf(String::isNotBlank),
            backdrop = value.optString("background").takeIf(String::isNotBlank)
                ?: value.optString("backdrop").takeIf(String::isNotBlank),
            year = value.optString("releaseInfo").takeIf(String::isNotBlank),
            runtime = value.optString("runtime").takeIf(String::isNotBlank),
            genres = value.optJSONArray("genres").toStringList(),
            synopsis = value.optString("description").takeIf(String::isNotBlank)
                ?: value.optString("overview").takeIf(String::isNotBlank),
            rating = value.optString("imdbRating").takeIf(String::isNotBlank),
            cast = (value.optJSONArray("cast").toStringList() + value.optJSONArray("director").toStringList()).distinct(),
            videos = videos
        )
    }

    companion object {
        private const val CACHE_TTL_MS = 20L * 60L * 1000L
        private val memoryCache = ConcurrentHashMap<String, Pair<Long, AddonTitleDetail>>()
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
    }
}
