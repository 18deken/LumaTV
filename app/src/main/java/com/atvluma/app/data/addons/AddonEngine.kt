package com.atvluma.app.data.addons

import android.content.Context
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class AddonResource(val name: String, val types: List<String> = emptyList(), val idPrefixes: List<String> = emptyList())
data class AddonExtra(val name: String, val options: List<String> = emptyList(), val isRequired: Boolean = false)
data class AddonCatalog(val type: String, val id: String, val name: String, val extra: List<AddonExtra> = emptyList())
data class AddonManifest(
    val id: String, val name: String, val description: String, val version: String, val url: String,
    val resources: List<AddonResource>, val types: List<String>, val catalogs: List<AddonCatalog>, val idPrefixes: List<String>
) {
    fun supports(resource: String, type: String? = null, itemId: String? = null): Boolean {
        val declaration = resources.firstOrNull { it.name == resource } ?: return false
        if (declaration.types.isNotEmpty() && type != null && type !in declaration.types) return false
        if (declaration.idPrefixes.isNotEmpty() && itemId != null && declaration.idPrefixes.none { itemId.startsWith(it) }) return false
        return true
    }
}
data class AddonMetaPreview(
    val id: String, val type: String, val name: String, val poster: String?, val background: String?,
    val description: String?, val releaseInfo: String?, val imdbRating: String?, val genres: List<String> = emptyList()
)
data class AddonMeta(val item: AddonMetaPreview, val videos: List<AddonVideo>)
data class AddonVideo(val id: String, val title: String, val season: Int?, val episode: Int?, val released: String?)
data class AddonStream(
    val name: String?, val title: String?, val url: String?, val infoHash: String?, val fileIdx: Int?,
    val behaviorHints: JSONObject
)
data class AddonSubtitle(val id: String?, val url: String?, val lang: String?, val label: String?)

class AddonProtocolException(message: String, cause: Throwable? = null) : IOException(message, cause)

object AddonUrlParser {
    fun manifestUrl(input: String): String {
        val raw = input.trim()
        require(raw.isNotEmpty()) { "Escribe la URL del addon." }
        val withScheme = if (raw.startsWith("https://", true) || raw.startsWith("http://", true)) raw else "https://" + raw
        val parsed = try { withScheme.toHttpUrl() } catch (error: Exception) {
            throw IllegalArgumentException("La URL del addon no es válida.", error)
        }
        require(parsed.username.isEmpty() && parsed.password.isEmpty()) { "No incluyas credenciales en la URL." }
        require(parsed.host.isNotBlank()) { "La URL debe incluir un servidor." }
        require(parsed.isHttps) { "Por seguridad, ATV Luma requiere HTTPS para addons remotos." }
        val path = parsed.encodedPath.trimEnd('/')
        val builder = parsed.newBuilder()
        if (!path.endsWith("/manifest.json", true)) builder.encodedPath((if (path.isEmpty()) "" else path) + "/manifest.json")
        return builder.fragment(null).build().toString()
    }

    fun addonBaseUrl(manifestUrl: String): HttpUrl {
        val url = manifestUrl.toHttpUrl()
        return url.newBuilder().encodedPath(url.encodedPath.removeSuffix("manifest.json")).fragment(null).build()
    }
}

class AddonHttpClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true).build()
) {
    suspend fun fetchManifest(input: String): AddonManifest = withContext(Dispatchers.IO) {
        val url = AddonUrlParser.manifestUrl(input)
        parseManifest(getJson(url), url)
    }

    suspend fun catalog(addon: AddonManifest, type: String, id: String, extra: Map<String, String> = emptyMap()): List<AddonMetaPreview> =
        withContext(Dispatchers.IO) {
            require(addon.supports("catalog", type)) { "El addon no declara catálogo para " + type + "." }
            parseMetas(getJson(resourceUrl(addon, "catalog", type, id, extra)).optJSONArray("metas"))
        }

    suspend fun meta(addon: AddonManifest, type: String, id: String): AddonMeta? = withContext(Dispatchers.IO) {
        require(addon.supports("meta", type, id)) { "El addon no declara metadatos para este contenido." }
        val root = getJson(resourceUrl(addon, "meta", type, id))
        val metaObject = root.optJSONObject("meta") ?: return@withContext null
        val item = parseMetaPreview(metaObject) ?: return@withContext null
        val videos = mutableListOf<AddonVideo>()
        val array = metaObject.optJSONArray("videos")
        if (array != null) for (i in 0 until array.length()) {
            val video = array.optJSONObject(i) ?: continue
            videos += AddonVideo(
                video.optString("id"),
                video.optString("title", video.optString("name", "Episodio " + (i + 1))),
                if (video.has("season")) video.optInt("season") else null,
                if (video.has("episode")) video.optInt("episode") else null,
                video.optString("released").takeIf { it.isNotBlank() }
            )
        }
        AddonMeta(item, videos)
    }

    suspend fun streams(addon: AddonManifest, type: String, id: String): List<AddonStream> = withContext(Dispatchers.IO) {
        require(addon.supports("stream", type, id)) { "El addon no declara streams para este contenido." }
        val array = getJson(resourceUrl(addon, "stream", type, id)).optJSONArray("streams") ?: JSONArray()
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            AddonStream(
                item.optString("name").takeIf { it.isNotBlank() }, item.optString("title").takeIf { it.isNotBlank() },
                item.optString("url").takeIf { it.isNotBlank() }, item.optString("infoHash").takeIf { it.isNotBlank() },
                if (item.has("fileIdx")) item.optInt("fileIdx") else null,
                item.optJSONObject("behaviorHints") ?: JSONObject()
            )
        }
    }

    suspend fun subtitles(addon: AddonManifest, type: String, id: String, extra: Map<String, String> = emptyMap()): List<AddonSubtitle> =
        withContext(Dispatchers.IO) {
            require(addon.supports("subtitles", type, id)) { "El addon no declara subtítulos." }
            val array = getJson(resourceUrl(addon, "subtitles", type, id, extra)).optJSONArray("subtitles") ?: JSONArray()
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                AddonSubtitle(
                    item.optString("id").takeIf { it.isNotBlank() }, item.optString("url").takeIf { it.isNotBlank() },
                    item.optString("lang").takeIf { it.isNotBlank() }, item.optString("label").takeIf { it.isNotBlank() }
                )
            }
        }

    private fun resourceUrl(addon: AddonManifest, resource: String, type: String, id: String, extra: Map<String, String> = emptyMap()): String {
        val base = AddonUrlParser.addonBaseUrl(addon.url)
        val path = base.encodedPath.trimEnd('/') + "/" + resource + "/" + encodePath(type) + "/" + encodePath(id)
        val extraPath = if (extra.isEmpty()) "" else "/" + extra.entries.joinToString("&") {
            encodeQuery(it.key) + "=" + encodeQuery(it.value)
        }
        return base.newBuilder().encodedPath(path + extraPath + ".json").build().toString()
    }

    private fun encodePath(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    private fun encodeQuery(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun getJson(url: String): JSONObject {
        val request = Request.Builder().url(url).header("Accept", "application/json").get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw AddonProtocolException("El servidor respondió HTTP " + response.code + ".")
            val body = response.body?.string() ?: throw AddonProtocolException("El addon devolvió una respuesta vacía.")
            return try { JSONObject(body) } catch (error: Exception) {
                throw AddonProtocolException("La respuesta del addon no contiene JSON válido.", error)
            }
        }
    }

    private fun parseManifest(json: JSONObject, url: String): AddonManifest {
        val id = json.optString("id")
        val name = json.optString("name")
        val version = json.optString("version")
        require(id.isNotBlank() && name.isNotBlank() && version.isNotBlank()) { "El manifest debe incluir id, name y version." }
        val resourceArray = json.optJSONArray("resources") ?: JSONArray()
        val resources = (0 until resourceArray.length()).mapNotNull { index ->
            when (val value = resourceArray.opt(index)) {
                is String -> AddonResource(value)
                is JSONObject -> {
                    val resourceName = value.optString("name")
                    if (resourceName.isBlank()) null else AddonResource(resourceName, value.optStringArray("types"), value.optStringArray("idPrefixes"))
                }
                else -> null
            }
        }
        if (resources.isEmpty()) throw AddonProtocolException("El manifest no declara recursos compatibles.")
        val catalogsArray = json.optJSONArray("catalogs") ?: JSONArray()
        val catalogs = (0 until catalogsArray.length()).mapNotNull { index ->
            val item = catalogsArray.optJSONObject(index) ?: return@mapNotNull null
            val type = item.optString("type")
            val catalogId = item.optString("id")
            if (type.isBlank() || catalogId.isBlank()) null else AddonCatalog(
                type, catalogId, item.optString("name", catalogId), item.optJSONArray("extra").extraList()
            )
        }
        return AddonManifest(
            id, name, json.optString("description"), version, url, resources,
            json.optStringArray("types"), catalogs, json.optStringArray("idPrefixes")
        )
    }

    private fun JSONArray?.extraList(): List<AddonExtra> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            val item = optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name")
            if (name.isBlank()) null else AddonExtra(name, item.optStringArray("options"), item.optBoolean("isRequired"))
        }
    }

    private fun JSONObject.optStringArray(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf { value -> value.isNotBlank() } }
    }

    private fun parseMetas(array: JSONArray?): List<AddonMetaPreview> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { parseMetaPreview(array.optJSONObject(it)) }
    }

    private fun parseMetaPreview(item: JSONObject?): AddonMetaPreview? {
        if (item == null) return null
        val id = item.optString("id")
        val type = item.optString("type")
        val name = item.optString("name")
        if (id.isBlank() || type.isBlank() || name.isBlank()) return null
        return AddonMetaPreview(
            id, type, name,
            item.optString("poster").takeIf { it.isNotBlank() },
            item.optString("background").takeIf { it.isNotBlank() },
            item.optString("description").takeIf { it.isNotBlank() },
            item.optString("releaseInfo").takeIf { it.isNotBlank() },
            item.optString("imdbRating").takeIf { it.isNotBlank() },
            item.optStringArray("genres")
        )
    }
}

class AddonRegistry(context: Context, private val client: AddonHttpClient = AddonHttpClient()) {
    private val preferences = context.applicationContext.getSharedPreferences("luma_addons", Context.MODE_PRIVATE)

    suspend fun installed(): List<AddonManifest> {
        val urls = preferences.getStringSet(KEY_URLS, emptySet()).orEmpty().toMutableSet()
        if (urls.add(DEFAULT_CINEMETA)) saveUrls(urls)
        return coroutineScope {
            urls.map { url ->
                async {
                    runCatching { client.fetchManifest(url) }.getOrNull()
                }
            }.awaitAll().filterNotNull()
        }
    }

    suspend fun install(input: String): AddonManifest {
        val manifestUrl = AddonUrlParser.manifestUrl(input)
        val manifest = client.fetchManifest(manifestUrl)
        val urls = preferences.getStringSet(KEY_URLS, emptySet()).orEmpty().toMutableSet()
        urls.add(manifestUrl)
        saveUrls(urls)
        return manifest
    }

    fun uninstall(manifestUrl: String) {
        if (manifestUrl == DEFAULT_CINEMETA) return
        val urls = preferences.getStringSet(KEY_URLS, emptySet()).orEmpty().toMutableSet()
        urls.remove(manifestUrl)
        saveUrls(urls)
    }

    private fun saveUrls(urls: Set<String>) {
        preferences.edit().putStringSet(KEY_URLS, urls).apply()
    }

    companion object {
        const val DEFAULT_CINEMETA = "https://v3-cinemeta.strem.io/manifest.json"
        private const val KEY_URLS = "manifest_urls"
    }
}
