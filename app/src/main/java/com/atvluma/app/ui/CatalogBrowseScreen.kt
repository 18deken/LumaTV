package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atvluma.app.data.addons.AddonCatalogRepository
import com.atvluma.app.data.addons.AddonMetaPreview
import com.atvluma.app.data.addons.CatalogFeed
import com.atvluma.app.ui.theme.LumaGold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect

@Composable
fun CatalogBrowseScreen(
    feed: CatalogFeed,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenItem: (AddonMetaPreview) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repository = remember(context) { AddonCatalogRepository(context) }
    val listState = rememberLazyListState()
    var selectedGenre by remember(feed) { mutableStateOf<String?>(null) }
    var items by remember(feed) { mutableStateOf<List<AddonMetaPreview>>(emptyList()) }
    val genreExtra = feed.catalog.extra.firstOrNull { it.name.equals("genre", true) }
    val genres = genreExtra?.options?.ifEmpty { items.flatMap { it.genres }.distinct().sorted() }.orEmpty()
    var initialLoading by remember(feed) { mutableStateOf(true) }
    var loadingMore by remember(feed) { mutableStateOf(false) }
    var hasMore by remember(feed) { mutableStateOf(false) }
    var error by remember(feed) { mutableStateOf<String?>(null) }
    var retryKey by remember(feed) { mutableIntStateOf(0) }

    LaunchedEffect(feed, selectedGenre, retryKey) {
        initialLoading = true
        loadingMore = false
        error = null
        items = emptyList()
        hasMore = false
        listState.scrollToItem(0)
        var nextSkip = 0
        var canLoadMore = false
        try {
            val firstPage = repository.loadCatalogPage(feed, 0, selectedGenre)
            items = firstPage.items
            nextSkip = firstPage.nextSkip
            canLoadMore = firstPage.hasMore
            hasMore = firstPage.hasMore
            if (items.isEmpty()) error = "Este catálogo no devolvió resultados."
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            error = exception.message ?: "No fue posible cargar este catálogo."
        } finally {
            initialLoading = false
        }

        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                if (canLoadMore && !loadingMore && !initialLoading && items.isNotEmpty() && lastVisible >= items.size - 3) {
                    loadingMore = true
                    try {
                        val page = repository.loadCatalogPage(feed, nextSkip, selectedGenre)
                        val previousCount = items.size
                        items = (items + page.items).distinctBy { it.type + "|" + it.id }
                        nextSkip = page.nextSkip
                        canLoadMore = page.hasMore && items.size > previousCount
                        hasMore = canLoadMore
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        error = exception.message ?: "No fue posible cargar más resultados."
                        canLoadMore = false
                        hasMore = false
                    } finally {
                        loadingMore = false
                    }
                }
            }
    }

    Column(modifier.fillMaxSize().background(Color(0xFF0B0B0D))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ Volver", color = LumaGold) }
            Column(Modifier.weight(1f)) {
                Text(feed.catalog.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(feed.addon.name, color = Color.Gray, fontSize = 11.sp)
            }
        }
        if (genres.isNotEmpty()) {
            Column {
                Text("GÉNERO", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGenre == null,
                        onClick = { selectedGenre = null },
                        label = { Text("Todos") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LumaGold, selectedLabelColor = Color.Black)
                    )
                    genres.forEach { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { selectedGenre = if (selectedGenre == genre) null else genre },
                            label = { Text(genre) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LumaGold, selectedLabelColor = Color.Black)
                        )
                    }
                }
            }
        }
        when {
            initialLoading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = LumaGold)
                    Spacer(Modifier.height(12.dp))
                    Text("Cargando catálogo...", color = Color.LightGray)
                }
            }
            error != null && items.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text(error.orEmpty(), color = Color(0xFFFFC07A))
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { retryKey++ }, colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black)) {
                        Text("Reintentar")
                    }
                }
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { feed.addon.url + "|" + it.type + "|" + it.id }) { item ->
                    SearchCatalogRow(item, onOpenItem)
                }
                if (loadingMore) {
                    item { Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = LumaGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } }
                }
                if (error != null && items.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text(error.orEmpty(), color = Color(0xFFFFC07A), fontSize = 11.sp)
                            TextButton(onClick = { retryKey++ }) { Text("Reintentar", color = LumaGold) }
                        }
                    }
                }
                if (!hasMore && items.isNotEmpty() && !loadingMore) {
                    item { Text("No hay más resultados", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(16.dp)) }
                }
            }
        }
    }
}

@Composable
internal fun SearchCatalogRow(item: AddonMetaPreview, onOpenItem: (AddonMetaPreview) -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF1C1D22), RoundedCornerShape(12.dp)).clickable { onOpenItem(item) }.lumaTvFocusable().padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.width(76.dp).height(108.dp).background(Color(0xFF141519), RoundedCornerShape(8.dp))
        ) {
            if (!item.poster.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = item.poster,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Text(item.name, color = Color.White, modifier = Modifier.align(Alignment.Center).padding(5.dp), fontSize = 10.sp)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(item.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(metaLine(item), color = LumaGold, fontSize = 11.sp)
            if (!item.genres.isNullOrEmpty()) Text(item.genres.joinToString(" · "), color = Color.Gray, fontSize = 10.sp)
            if (!item.description.isNullOrBlank()) Text(item.description, color = Color.LightGray, fontSize = 11.sp, maxLines = 2)
        }
    }
}
