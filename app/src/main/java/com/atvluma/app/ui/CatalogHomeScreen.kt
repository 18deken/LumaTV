package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.atvluma.app.data.addons.AddonMetaPreview
import com.atvluma.app.data.addons.AddonCatalogRepository
import com.atvluma.app.data.addons.CatalogFeed
import com.atvluma.app.data.addons.HomeCatalogSection
import com.atvluma.app.ui.theme.LumaGold
import com.atvluma.app.data.library.LibraryDatabase
import com.atvluma.app.data.library.LibraryEntry
import kotlinx.coroutines.CancellationException

@Composable
fun CatalogHomeScreen(
    modifier: Modifier = Modifier,
    onOpenFeed: (CatalogFeed) -> Unit = {},
    onOpenItem: (AddonMetaPreview) -> Unit = {},
    onResume: (PlaybackRequest) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember(context) { AddonCatalogRepository(context) }
    val library = remember(context) { LibraryDatabase(context) }
    var continueWatching by remember { mutableStateOf<List<LibraryEntry>>(emptyList()) }
    LaunchedEffect(library) { continueWatching = library.continueWatching() }
    var sections by remember { mutableStateOf<List<HomeCatalogSection>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(repository, reloadKey) {
        loading = true
        error = null
        try {
            sections = repository.loadHomeSections()
            if (sections.isEmpty()) error = "No hay catálogos disponibles. Revisa los addons instalados."
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            error = exception.message ?: "No fue posible cargar los catálogos."
        } finally {
            loading = false
        }
    }

    val featured = sections.firstOrNull { it.feed.catalog.type == "movie" }?.items?.firstOrNull()
        ?: sections.firstOrNull()?.items?.firstOrNull()

    LazyColumn(
        modifier = modifier.background(Color(0xFF090A0D)),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("◉", color = LumaGold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(9.dp))
                Text("LUMA", color = LumaGold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                Spacer(Modifier.weight(1f))
                Text("DESCUBRE", color = Color.Gray, fontSize = 10.sp, letterSpacing = 2.sp)
            }
        }
        item { FeaturedHero(featured, loading) { featured?.let(onOpenItem) } }
        if (continueWatching.isNotEmpty()) item { ContinueWatchingRow(continueWatching, onResume) }
        if (loading && sections.isEmpty()) {
            item {
                Column(Modifier.padding(top = 18.dp)) {
                    repeat(2) { SkeletonCatalogRow() }
                    Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = LumaGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Cargando catálogos de tus addons...", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
            }
        }
        if (error != null) {
            item {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error.orEmpty(), color = Color(0xFFFFC07A), fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { reloadKey++ }, colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black)) {
                        Text("Reintentar")
                    }
                }
            }
        }
        items(sections, key = { it.feed.addon.url + "|" + it.feed.catalog.type + "|" + it.feed.catalog.id }) { section ->
            CatalogCarousel(section, onOpenFeed, onOpenItem)
        }
    }
}

@Composable
private fun FeaturedHero(item: AddonMetaPreview?, loading: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(250.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF39444C), Color(0xFF15191F))))
            .clickable(enabled = item != null, onClick = onClick).lumaTvFocusable()
    ) {
        if (!item?.background.isNullOrBlank()) {
            AsyncImage(
                model = item?.background,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (!item?.poster.isNullOrBlank()) {
            AsyncImage(
                model = item?.poster,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.9f), Color.Black.copy(alpha = 0.12f)))))
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.82f).padding(22.dp)) {
            Text("DESTACADO", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                item?.name ?: if (loading) "Preparando tu catálogo..." else "Historias para descubrir",
                color = Color.White,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            if (item != null) {
                Text(metaLine(item), color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp)
                if (!item.description.isNullOrBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(item.description, color = Color.White.copy(alpha = 0.76f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text("Películas, series y más desde tus addons", color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CatalogCarousel(section: HomeCatalogSection, onOpenFeed: (CatalogFeed) -> Unit, onOpenItem: (AddonMetaPreview) -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(section.feed.catalog.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(section.feed.addon.name, color = Color.Gray, fontSize = 10.sp)
            }
            TextButton(onClick = { onOpenFeed(section.feed) }) {
                Text("VER TODO", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            section.items.forEach { item -> CatalogPoster(item, onOpenItem) }
        }
    }
}

@Composable
private fun CatalogPoster(item: AddonMetaPreview, onOpenItem: (AddonMetaPreview) -> Unit) {
    Column(Modifier.width(122.dp).clickable { onOpenItem(item) }.lumaTvFocusable()) {
        Box(
            Modifier.fillMaxWidth().height(174.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF20232A))
        ) {
            if (!item.poster.isNullOrBlank()) {
                AsyncImage(
                    model = item.poster,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center).padding(8.dp))
            }
            if (!item.imdbRating.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text("★ " + item.imdbRating, color = LumaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(item.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(metaLine(item), color = Color.Gray, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun SkeletonCatalogRow() {
    Column(Modifier.padding(top = 22.dp)) {
        Box(Modifier.padding(start = 20.dp).width(150.dp).height(17.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF292C33)))
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) {
                Box(Modifier.width(122.dp).height(174.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C2027)))
            }
        }
    }
}

internal fun metaLine(item: AddonMetaPreview): String {
    val year = item.releaseInfo?.take(4).orEmpty()
    val rating = item.imdbRating?.let { "★ $it" }.orEmpty()
    return listOf(year, rating).filter { it.isNotBlank() }.joinToString("  ·  ")
}


@Composable
private fun ContinueWatchingRow(entries: List<LibraryEntry>, onResume: (PlaybackRequest) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("SEGUIR VIENDO", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("CONTINUAR", color = LumaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            entries.forEach { entry ->
                val request = entry.playbackRequest()
                if (request != null) Column(Modifier.width(122.dp).clickable { onResume(request) }.lumaTvFocusable()) {
                    Box(Modifier.fillMaxWidth().height(174.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF20232A))) {
                        if (!entry.poster.isNullOrBlank()) AsyncImage(entry.poster, entry.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        LinearProgressIndicator(progress = { entry.progress }, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(5.dp),
                            color = LumaGold, trackColor = Color(0xFF3A3D44))
                        Surface(Modifier.align(Alignment.BottomEnd).padding(7.dp), color = Color.Black.copy(alpha = .75f), shape = RoundedCornerShape(5.dp)) {
                            Text("REANUDAR", color = LumaGold, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp))
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(entry.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${(entry.progress * 100).toInt()}% visto", color = Color.Gray, fontSize = 9.sp)
                }
            }
        }
    }
}
