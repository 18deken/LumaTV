package com.atvluma.app.data.addons

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class CatalogFeed(
    val addon: AddonManifest,
    val catalog: AddonCatalog,
    val title: String
)

data class HomeCatalogSection(
    val feed: CatalogFeed,
    val items: List<AddonMetaPreview>
) {
    val title: String get() = feed.title
}

data class CatalogPage(
    val items: List<AddonMetaPreview>,
    val nextSkip: Int,
    val hasMore: Boolean
)

data class AddonSearchGroup(
    val addonName: String,
    val addonUrl: String,
    val type: String,
    val items: List<AddonMetaPreview>
)

private object AddonCatalogMemoryCache {
    val values = ConcurrentHashMap<String, String>()
}

class AddonCatalogRepository(context: Context) {
    private val cache = context.applicationContext.getSharedPreferences("luma_catalog_cache", Context.MODE_PRIVATE)
    private val memoryCache = AddonCatalogMemoryCache.values
    private val cacheTtlMs = 20L * 60L * 1000L
    private val client = AddonHttpClient()
    private val registry = AddonRegistry(context, client)

    suspend fun installedFeeds(): List<CatalogFeed> {
        return registry.installed().flatMap { addon ->
            addon.catalogs
                .filter { addon.supports("catalog", it.type) }
                .map { catalog ->
                    CatalogFeed(addon, catalog, catalog.name + " · " + addon.name)
                }
        }.distinctBy { it.addon.url + "|" + it.catalog.type + "|" + it.catalog.id }
    }

    suspend fun loadHomeSections(): List<HomeCatalogSection> {
        val feeds = installedFeeds()
        return coroutineScope {
            feeds.map { feed ->
                async {
                    val items = runCatching { loadCatalogPage(feed, 0).items }.getOrDefault(emptyList())
                    HomeCatalogSection(feed, items)
                }
            }.awaitAll().filter { it.items.isNotEmpty() }
        }
    }

    suspend fun loadCatalogPage(
        feed: CatalogFeed,
        skip: Int,
        genre: String? = null,
        pageSize: Int = 30
    ): CatalogPage {
        val cacheKey = "catalog|" + feed.addon.url + "|" + feed.catalog.type + "|" + feed.catalog.id + "|" + skip + "|" + (genre ?: "")
        readCache(cacheKey)?.let { json ->
            val items = decodeMetas(json.optJSONArray("items"))
            return CatalogPage(items, json.optInt("nextSkip", skip + items.size), json.optBoolean("hasMore", false))
        }
        val args = linkedMapOf<String, String>()
        args["skip"] = skip.coerceAtLeast(0).toString()
        val genreExtra = feed.catalog.extra.firstOrNull { it.name.equals("genre", ignoreCase = true) }
        if (!genre.isNullOrBlank() && genreExtra != null) {
            if (genreExtra.options.isEmpty() || genre in genreExtra.options) args["genre"] = genre
        }
        val results = client.catalog(feed.addon, feed.catalog.type, feed.catalog.id, args)
        val pageItems = results.take(pageSize)
        val page = CatalogPage(
            items = pageItems,
            nextSkip = skip.coerceAtLeast(0) + pageItems.size,
            hasMore = results.size >= pageSize
        )
        val json = JSONObject().put("items", encodeMetas(page.items)).put("nextSkip", page.nextSkip).put("hasMore", page.hasMore)
        writeCache(cacheKey, json)
        return page
    }

    private fun readCache(key: String): JSONObject? {
        val raw = memoryCache[key] ?: cache.getString(key, null) ?: return null
        return runCatching {
            val value = JSONObject(raw)
            if (System.currentTimeMillis() - value.optLong("savedAt") > cacheTtlMs) {
                memoryCache.remove(key)
                cache.edit().remove(key).apply()
                null
            } else value.optJSONObject("payload")
        }.getOrNull()
    }

    private fun writeCache(key: String, payload: JSONObject) {
        val raw = JSONObject().put("savedAt", System.currentTimeMillis()).put("payload", payload).toString()
        memoryCache[key] = raw
        cache.edit().putString(key, raw).apply()
    }

    private fun encodeMetas(items: List<AddonMetaPreview>): JSONArray = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject().put("id", item.id).put("type", item.type).put("name", item.name)
                .put("poster", item.poster).put("background", item.background).put("description", item.description)
                .put("releaseInfo", item.releaseInfo).put("imdbRating", item.imdbRating)
                .put("genres", JSONArray(item.genres)))
        }
    }

    private fun decodeMetas(array: JSONArray?): List<AddonMetaPreview> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id")
            val type = item.optString("type")
            val name = item.optString("name")
            if (id.isBlank() || type.isBlank() || name.isBlank()) null else AddonMetaPreview(
                id, type, name, item.optString("poster").takeIf(String::isNotBlank),
                item.optString("background").takeIf(String::isNotBlank),
                item.optString("description").takeIf(String::isNotBlank),
                item.optString("releaseInfo").takeIf(String::isNotBlank),
                item.optString("imdbRating").takeIf(String::isNotBlank),
                (0 until (item.optJSONArray("genres")?.length() ?: 0)).map { item.optJSONArray("genres")!!.optString(it) }
            )
        }
    }

    suspend fun searchAll(query: String): List<AddonSearchGroup> {
        val term = query.trim()
        if (term.length < 2) return emptyList()
        val searchCacheKey = "search|$term"
        readCache(searchCacheKey)?.optJSONArray("groups")?.let { groups ->
            return (0 until groups.length()).mapNotNull { index ->
                val group = groups.optJSONObject(index) ?: return@mapNotNull null
                AddonSearchGroup(group.optString("addonName"), group.optString("addonUrl"), group.optString("type"),
                    decodeMetas(group.optJSONArray("items")))
            }
        }
        val feeds = installedFeeds().filter { feed ->
            feed.catalog.extra.any { it.name.equals("search", ignoreCase = true) }
        }
        if (feeds.isEmpty()) return emptyList()
        val resultsByFeed = coroutineScope {
            feeds.map { feed ->
                async {
                    runCatching {
                        client.catalog(
                            feed.addon,
                            feed.catalog.type,
                            feed.catalog.id,
                            mapOf("search" to term, "skip" to "0")
                        )
                    }.map { items -> feed to items }
                }
            }.awaitAll()
        }
        val successful = resultsByFeed.mapNotNull { it.getOrNull() }
        if (successful.isEmpty()) throw AddonProtocolException("No fue posible conectar con los addons de búsqueda.")
        val allResults = successful.flatMap { (feed, items) -> items.map { feed to it } }
        val groups = allResults.groupBy { (feed, item) ->
            Triple(feed.addon.url, feed.addon.name, item.type)
        }.map { (key, matches) ->
            AddonSearchGroup(
                addonName = key.second,
                addonUrl = key.first,
                type = key.third,
                items = matches.map { it.second }.distinctBy { it.id }
            )
        }.sortedWith(compareBy<AddonSearchGroup> { it.type }.thenBy { it.addonName.lowercase() })
        writeCache(searchCacheKey, JSONObject().put("groups", JSONArray().apply {
            groups.forEach { group ->
                put(JSONObject().put("addonName", group.addonName).put("addonUrl", group.addonUrl)
                    .put("type", group.type).put("items", encodeMetas(group.items)))
            }
        }))
        return groups
    }
}
