package com.atvluma.app.data.addons

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class HomeCatalogSection(
    val title: String,
    val items: List<AddonMetaPreview>
)

data class AddonSearchHit(
    val item: AddonMetaPreview,
    val addonName: String
)

class AddonCatalogRepository(context: Context) {
    private val client = AddonHttpClient()
    private val registry = AddonRegistry(context, client)

    suspend fun loadHomeSections(): List<HomeCatalogSection> {
        val addons = registry.installed()
        val selectedCatalogs = addons.flatMap { addon ->
            val catalogs = addon.catalogs.filter { addon.supports("catalog", it.type) }
            val movie = catalogs.firstOrNull { it.type == "movie" && it.matchesPopular() }
                ?: catalogs.firstOrNull { it.type == "movie" }
            val series = catalogs.firstOrNull { it.type == "series" && it.matchesPopular() }
                ?: catalogs.firstOrNull { it.type == "series" }
            val trending = catalogs.firstOrNull { it.matchesTrending() } ?: movie ?: series
            listOfNotNull(
                movie?.let { Triple(addon, it, "Películas") },
                series?.let { Triple(addon, it, "Series") },
                trending?.let { Triple(addon, it, "Tendencias") }
            )
        }.distinctBy { (addon, catalog, section) -> addon.url + "|" + catalog.type + "|" + catalog.id + "|" + section }

        val fetched = coroutineScope {
            selectedCatalogs.map { (addon, catalog, section) ->
                async {
                    val results = runCatching {
                        client.catalog(addon, catalog.type, catalog.id)
                    }.getOrDefault(emptyList())
                    Triple(section, results, addon.name)
                }
            }.awaitAll()
        }

        return listOf("Películas", "Series", "Tendencias").mapNotNull { section ->
            val items = fetched.asSequence()
                .filter { it.first == section }
                .flatMap { it.second.asSequence() }
                .distinctBy { it.type + "|" + it.id }
                .take(30)
                .toList()
            items.takeIf { it.isNotEmpty() }?.let { HomeCatalogSection(section, it) }
        }
    }

    suspend fun searchAll(query: String): List<AddonSearchHit> {
        val term = query.trim()
        if (term.length < 2) return emptyList()
        val addons = registry.installed()
        val requests = addons.flatMap { addon ->
            addon.catalogs
                .filter { catalog ->
                    catalog.extra.any { it.equals("search", ignoreCase = true) } &&
                        addon.supports("catalog", catalog.type)
                }
                .map { catalog -> addon to catalog }
        }

        val hits = coroutineScope {
            requests.map { (addon, catalog) ->
                async {
                    runCatching {
                        client.catalog(addon, catalog.type, catalog.id, mapOf("search" to term))
                            .map { AddonSearchHit(it, addon.name) }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()
        }

        return hits.distinctBy { it.item.type + "|" + it.item.id }
            .sortedWith(compareBy<AddonSearchHit> { it.item.type }.thenBy { it.item.name.lowercase() })
            .take(100)
    }

    private fun AddonCatalog.matchesPopular(): Boolean {
        val value = (id + " " + name).lowercase()
        return listOf("top", "popular", "popular", "trending", "trend").any { value.contains(it) }
    }

    private fun AddonCatalog.matchesTrending(): Boolean {
        val value = (id + " " + name).lowercase()
        return listOf("trending", "trend", "popular").any { value.contains(it) }
    }
}
