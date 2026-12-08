package com.atvluma.app.data.addons

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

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

class AddonCatalogRepository(context: Context) {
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
                    val items = runCatching { loadCatalogPage(feed, 0).items }
                        .getOrDefault(emptyList())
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
        val args = linkedMapOf<String, String>()
        args["skip"] = skip.coerceAtLeast(0).toString()
        val genreExtra = feed.catalog.extra.firstOrNull { it.name.equals("genre", ignoreCase = true) }
        if (!genre.isNullOrBlank() && genreExtra != null) {
            if (genreExtra.options.isEmpty() || genre in genreExtra.options) args["genre"] = genre
        }
        val results = client.catalog(feed.addon, feed.catalog.type, feed.catalog.id, args)
        val pageItems = results.take(pageSize)
        return CatalogPage(
            items = pageItems,
            nextSkip = skip.coerceAtLeast(0) + pageItems.size,
            hasMore = results.size >= pageSize
        )
    }

    suspend fun searchAll(query: String): List<AddonSearchGroup> {
        val term = query.trim()
        if (term.length < 2) return emptyList()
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
        return allResults.groupBy { (feed, item) ->
            Triple(feed.addon.url, feed.addon.name, item.type)
        }.map { (key, matches) ->
            AddonSearchGroup(
                addonName = key.second,
                addonUrl = key.first,
                type = key.third,
                items = matches.map { it.second }.distinctBy { it.id }
            )
        }.sortedWith(compareBy<AddonSearchGroup> { it.type }.thenBy { it.addonName.lowercase() })
    }
}
