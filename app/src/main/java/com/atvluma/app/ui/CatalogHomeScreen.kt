package com.atvluma.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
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
import kotlinx.coroutines.launch

@Composable
fun CatalogHomeScreen(
    modifier: Modifier = Modifier,
    onOpenFeed: (CatalogFeed) -> Unit = {},
    onOpenItem: (AddonMetaPreview) -> Unit = {},
    onResume: (PlaybackRequest) -> Unit = {},
    onNavigate: (Int) -> Unit = {}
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
        modifier = modifier.background(com.atvluma.app.ui.theme.LumaBackground),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(painterResource(com.atvluma.app.R.drawable.luma_logo), contentDescription = "LUMA", modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Text("LUMA", color = Color(0xFFE8C073), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onNavigate(1) }) { Icon(Icons.Default.Search, "Buscar", tint = LumaGold) }
                IconButton(onClick = { onNavigate(3) }) { Icon(Icons.Default.Extension, "Addons", tint = LumaGold) }
            }
        }
        if (continueWatching.isNotEmpty()) item { ContinueWatchingRow(continueWatching, onResume) }
        item { FeaturedHero(featured, loading) { featured?.let(onOpenItem) } }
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
    val context = LocalContext.current
    val library = remember(context) { LibraryDatabase(context) }
    val scope = rememberCoroutineScope()
    var inWatchlist by remember(item?.id) { mutableStateOf(false) }
    LaunchedEffect(item?.id, item?.type) {
        inWatchlist = item?.let { library.isInWatchlist(it.type, it.id) } ?: false
    }
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(250.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1C1D22), Color(0xFF0B0B0D))))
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
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.08f), Color(0xFF0B0B0D).copy(alpha = 0.96f)))))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(22.dp)) {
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
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDFB464), contentColor = Color(0xFF0B0B0D))) {
                        Text("▶  REPRODUCIR", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val selected = item
                            if (selected != null) scope.launch {
                                if (inWatchlist) library.removeFromWatchlist(selected.type, selected.id)
                                else library.addToWatchlist(selected.type, selected.id, selected.name, selected.poster, selected.background)
                                inWatchlist = !inWatchlist
                            }
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, LumaGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text(if (inWatchlist) "✓ MI LISTA" else "＋ MI LISTA", fontSize = 11.sp) }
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
            Modifier.fillMaxWidth().height(183.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF141519))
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
    val transition = rememberInfiniteTransition(label = "luma-shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(tween(1_350, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer-shift"
    )
    val shimmer = Brush.linearGradient(
        colors = listOf(Color(0xFF141519), Color(0xFF24252B), Color(0xFF141519)),
        start = androidx.compose.ui.geometry.Offset(shift, 0f),
        end = androidx.compose.ui.geometry.Offset(shift + 260f, 180f)
    )
    Column(Modifier.padding(top = 22.dp)) {
        Box(Modifier.padding(start = 20.dp).width(150.dp).height(17.dp).clip(RoundedCornerShape(5.dp)).background(shimmer))
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) {
                Box(Modifier.width(122.dp).height(183.dp).clip(RoundedCornerShape(12.dp)).background(shimmer))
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
                    Box(Modifier.fillMaxWidth().height(174.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF141519))) {
                        if (!entry.poster.isNullOrBlank()) AsyncImage(entry.poster, entry.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        LinearProgressIndicator(progress = { entry.progress }, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(5.dp),
                            color = LumaGold, trackColor = Color(0xFF262420))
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
