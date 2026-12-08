package com.atvluma.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.atvluma.app.data.addons.*
import com.atvluma.app.ui.theme.LumaGold
import com.atvluma.app.data.library.LibraryDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import java.util.Locale

data class NextEpisodePlayback(val id: String, val title: String, val season: Int?, val episode: Int?)

data class PlaybackRequest(
    val streamUrl: String, val title: String, val mediaType: String, val mediaId: String,
    val poster: String?, val backdrop: String?, val episodeId: String? = null,
    val season: Int? = null, val episode: Int? = null, val requestHeaders: Map<String, String> = emptyMap(),
    val nextEpisodeId: String? = null, val nextEpisodeTitle: String? = null,
    val resumePositionMs: Long = 0L,
    val nextEpisodes: List<NextEpisodePlayback> = emptyList()
)

@Composable
fun DetailScreen(item: AddonMetaPreview, modifier: Modifier = Modifier, onBack: () -> Unit, onOpenPlayer: (PlaybackRequest) -> Unit) {
    val context = LocalContext.current
    val repository = remember(context) { AddonDetailRepository(context) }
    val library = remember(context) { LibraryDatabase(context) }
    val scope = rememberCoroutineScope()
    var inWatchlist by remember(item.id, item.type) { mutableStateOf(false) }
    var detail by remember(item.id) { mutableStateOf<AddonTitleDetail?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var error by remember(item.id) { mutableStateOf<String?>(null) }
    var season by remember { mutableIntStateOf(0) }
    var seasonMenu by remember { mutableStateOf(false) }
    var streamEpisode by remember { mutableStateOf<DetailEpisode?>(null) }
    var batches by remember { mutableStateOf<List<StreamProviderResult>>(emptyList()) }
    var loadingStreams by remember { mutableStateOf(false) }
    var addonFilter by remember { mutableStateOf("Todos") }
    var resolutionFilter by remember { mutableStateOf("Todas") }
    var languageFilter by remember { mutableStateOf("Todos") }
    var addonMenu by remember { mutableStateOf(false) }
    var resolutionMenu by remember { mutableStateOf(false) }

    LaunchedEffect(item.id, item.type) {
        inWatchlist = library.isInWatchlist(item.type, item.id)
        loading = true
        try { detail = repository.loadDetail(item.type, item.id) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message ?: "No fue posible cargar el detalle." }
        finally { loading = false }
    }
    LaunchedEffect(streamEpisode, detail) {
        val episode = streamEpisode ?: return@LaunchedEffect
        val meta = detail ?: return@LaunchedEffect
        batches = emptyList()
        loadingStreams = true
        addonFilter = "Todos"
        resolutionFilter = "Todas"
        languageFilter = "Todos"
        try {
            val type = if (meta.type.equals("series", true)) "series" else meta.type
            repository.streamResults(type, episode.id).collect { batches = batches + it }
        } catch (e: CancellationException) { throw e }
        finally { loadingStreams = false }
    }

    val meta = detail
    val seasons = meta?.videos.orEmpty().mapNotNull { it.season }.distinct().sorted()
    val chosenSeason = seasons.getOrNull(season) ?: seasons.firstOrNull()
    val episodes = meta?.videos.orEmpty().filter { it.season == chosenSeason }.sortedBy { it.episode ?: Int.MAX_VALUE }
    val orderedEpisodes = meta?.videos.orEmpty().sortedWith(compareBy({ it.season ?: 0 }, { it.episode ?: 0 }))
    val nextEpisode = streamEpisode?.let { current ->
        val index = orderedEpisodes.indexOfFirst { it.id == current.id }
        if (index >= 0) orderedEpisodes.getOrNull(index + 1) else null
    }
    val streams = batches.flatMap { it.streams }
    val addons = listOf("Todos") + streams.map { it.addonName }.distinct().sorted()
    val filtered = streams.filter {
        (addonFilter == "Todos" || addonFilter == it.addonName) &&
            (resolutionFilter == "Todas" || streamResolution(it) == resolutionFilter) &&
            (languageFilter == "Todos" || streamLanguage(it) == languageFilter)
    }

    Box(modifier.fillMaxSize().background(Color(0xFF0B0B0D))) {
        when {
            loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = LumaGold)
            meta == null -> Column(Modifier.align(Alignment.Center).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error ?: "No se encontraron metadatos.", color = Color.White)
                TextButton(onClick = onBack) { Text("Volver", color = LumaGold) }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                item {
                    Box(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF1B1D22))) {
                        val hero = meta.backdrop ?: meta.poster ?: item.background ?: item.poster
                        if (!hero.isNullOrBlank()) AsyncImage(hero, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.15f), Color(0xFF0B0B0D)))))
                        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) { Text("‹ Volver", color = Color.White) }
                        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
                            if (!meta.poster.isNullOrBlank()) AsyncImage(meta.poster, meta.title, Modifier.width(100.dp).height(148.dp), contentScale = ContentScale.Crop)
                            Column(Modifier.weight(1f)) {
                                Text(meta.title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 29.sp)
                                Text(listOfNotNull(meta.year, meta.runtime, meta.rating?.let { "★ $it" }).joinToString(" · "), color = LumaGold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    Column(Modifier.padding(20.dp)) {
                        if (meta.genres.isNotEmpty()) Text(meta.genres.joinToString(" · "), color = LumaGold, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(meta.synopsis ?: "Sin sinopsis disponible.", color = Color(0xFFE2E2E2), fontSize = 14.sp, lineHeight = 21.sp)
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(onClick = {
                            scope.launch {
                                if (inWatchlist) library.removeFromWatchlist(meta.type, meta.id)
                                else library.addToWatchlist(meta.type, meta.id, meta.title, meta.poster, meta.backdrop)
                                inWatchlist = !inWatchlist
                            }
                        }) { Text(if (inWatchlist) "✓ En mi lista" else "＋ Agregar a mi lista", color = LumaGold) }
                        if (meta.cast.isNotEmpty()) {
                            Spacer(Modifier.height(15.dp))
                            Text("REPARTO PRINCIPAL", color = LumaGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(meta.cast.take(12).joinToString(" · "), color = Color.LightGray, fontSize = 12.sp)
                        }
                        if (meta.type.equals("series", true) && meta.videos.isNotEmpty()) {
                            Spacer(Modifier.height(22.dp))
                            Text("TEMPORADAS Y EPISODIOS", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Box {
                                TextButton(onClick = { seasonMenu = true }) { Text("Temporada ${chosenSeason ?: 1} ▾", color = LumaGold) }
                                DropdownMenu(expanded = seasonMenu, onDismissRequest = { seasonMenu = false }) {
                                    seasons.forEachIndexed { index, value ->
                                        DropdownMenuItem(text = { Text("Temporada $value") }, onClick = { season = index; seasonMenu = false })
                                    }
                                }
                            }
                        }
                    }
                }
                if (meta.type.equals("series", true)) {
                    items(episodes, key = { it.id }) { episode ->
                        Row(Modifier.fillMaxWidth().clickable { streamEpisode = episode }.lumaTvFocusable().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(112.dp, 66.dp).background(Color(0xFF141519), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                                if (!episode.thumbnail.isNullOrBlank()) AsyncImage(episode.thumbnail, episode.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                else Text("▶", color = LumaGold)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("E${episode.episode ?: "—"} · ${episode.title}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 2)
                                Text(episode.released ?: "Fecha no disponible", color = LumaGold, fontSize = 10.sp)
                                if (!episode.overview.isNullOrBlank()) Text(episode.overview, color = Color.LightGray, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else item {
                    Button(onClick = { streamEpisode = DetailEpisode(meta.id, meta.title, null, null, null, null, null) }, Modifier.fillMaxWidth().padding(horizontal = 20.dp), colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black)) {
                        Text("▶  REPRODUCIR", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (streamEpisode != null && meta != null) {
        AlertDialog(
            onDismissRequest = { streamEpisode = null }, containerColor = Color(0xFF1C1D22),
            title = { Column { Text("Seleccionar fuente", color = Color.White, fontWeight = FontWeight.Bold); Text(streamEpisode?.title ?: meta.title, color = Color.LightGray, fontSize = 12.sp) } },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 470.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Todos", "4K", "1080p", "Latino", "Español").forEach { filter ->
                            FilterChip(
                                selected = when (filter) {
                                    "Todos" -> resolutionFilter == "Todas" && languageFilter == "Todos"
                                    "4K", "1080p" -> resolutionFilter == filter
                                    else -> languageFilter == filter
                                },
                                onClick = {
                                    when (filter) {
                                        "Todos" -> { resolutionFilter = "Todas"; languageFilter = "Todos" }
                                        "4K", "1080p" -> { resolutionFilter = filter; languageFilter = "Todos" }
                                        else -> { languageFilter = filter; resolutionFilter = "Todas" }
                                    }
                                },
                                label = { Text(filter, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFDFB464),
                                    selectedLabelColor = Color(0xFF0B0B0D),
                                    containerColor = Color(0xFF141519),
                                    labelColor = Color(0xFFF5F5F7)
                                )
                            )
                        }
                    }
                    Row {
                        Box {
                            TextButton(onClick = { addonMenu = true }) { Text("Addon: $addonFilter ▾", color = LumaGold) }
                            DropdownMenu(addonMenu, { addonMenu = false }) {
                                addons.forEach { TextButton(onClick = { addonFilter = it; addonMenu = false }) { Text(it) } }
                            }
                        }
                        Box {
                            TextButton(onClick = { resolutionMenu = true }) { Text("Calidad: $resolutionFilter ▾", color = LumaGold) }
                            DropdownMenu(resolutionMenu, { resolutionMenu = false }) {
                                listOf("Todas", "4K", "1080p", "720p", "480p").forEach { TextButton(onClick = { resolutionFilter = it; resolutionMenu = false }) { Text(it) } }
                            }
                        }
                    }
                    if (loadingStreams && batches.isEmpty()) {
                        Text("Consultando addons en paralelo...", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                        repeat(3) { StreamSkeletonRow() }
                    }
                    Text("${streams.size} fuentes · ${batches.size} addons respondieron", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(6.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(filtered) { stream ->
                            StreamRow(stream) {
                                val url = stream.url
                                if (!url.isNullOrBlank()) {
                                    onOpenPlayer(PlaybackRequest(
                                        streamUrl = url,
                                        title = streamEpisode?.title ?: meta.title,
                                        mediaType = meta.type,
                                        mediaId = meta.id,
                                        poster = meta.poster,
                                        backdrop = meta.backdrop,
                                        episodeId = streamEpisode?.id?.takeIf { it != meta.id },
                                        season = streamEpisode?.season,
                                        episode = streamEpisode?.episode,
                                        requestHeaders = streamRequestHeaders(stream.behaviorHints),
                                        nextEpisodeId = nextEpisode?.id,
                                        nextEpisodeTitle = nextEpisode?.title,
                                        nextEpisodes = streamEpisode?.let { current ->
                                            val index = orderedEpisodes.indexOfFirst { it.id == current.id }
                                            if (index >= 0) orderedEpisodes.drop(index + 1).map {
                                                NextEpisodePlayback(it.id, it.title, it.season, it.episode)
                                            } else emptyList()
                                        }.orEmpty()
                                    ))
                                    streamEpisode = null
                                }
                            }
                        }
                        batches.filter { it.error != null }.forEach { batch -> item { Text("${batch.addonName}: ${batch.error}", color = Color(0xFFFFB4A9), fontSize = 10.sp) } }
                        if (!loadingStreams && filtered.isEmpty()) item { Text("No hay fuentes disponibles con estos filtros.", color = Color.Gray, modifier = Modifier.padding(10.dp)) }
                    }
                    if (loadingStreams) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = LumaGold)
                }
            },
            confirmButton = { TextButton(onClick = { streamEpisode = null }) { Text("Cerrar", color = LumaGold) } }
        )
    }
}


@Composable
private fun StreamSkeletonRow() {
    val transition = rememberInfiniteTransition(label = "luma-stream-shimmer")
    val shift by transition.animateFloat(
        initialValue = -220f, targetValue = 420f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Restart),
        label = "stream-shimmer-shift"
    )
    val brush = Brush.linearGradient(
        listOf(Color(0xFF141519), Color(0xFF24252B), Color(0xFF141519)),
        start = androidx.compose.ui.geometry.Offset(shift, 0f),
        end = androidx.compose.ui.geometry.Offset(shift + 220f, 80f)
    )
    Column(Modifier.fillMaxWidth().background(Color(0xFF141519), RoundedCornerShape(9.dp)).padding(12.dp)) {
        Box(Modifier.fillMaxWidth(.58f).height(13.dp).background(brush, RoundedCornerShape(4.dp)))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(.32f).height(9.dp).background(brush, RoundedCornerShape(4.dp)))
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { Box(Modifier.width(48.dp).height(16.dp).background(brush, RoundedCornerShape(4.dp))) }
        }
    }
}

@Composable
private fun StreamRow(stream: StreamOption, onClick: () -> Unit) {
    val text = listOfNotNull(stream.name, stream.title, stream.description).joinToString(" ").uppercase(Locale.ROOT)
    val resolution = streamResolution(stream)
    val badges = buildList {
        if (resolution != null) add(resolution)
        listOf("DOLBY VISION", "HDR10+", "HDR", "DV", "LATINO", "ESPAÑOL", "CASTELLANO", "DUAL", "SUB", "HEVC", "H265", "X265", "X264", "ATMOS").forEach { if (text.contains(it)) add(it) }
        Regex("""\b\d+(?:[.,]\d+)?\s?(?:GB|GIB|MB|MIB)\b""").find(text)?.value?.let(::add)
    }.distinct()
    Row(Modifier.fillMaxWidth().background(Color(0xFF141519), RoundedCornerShape(9.dp)).clickable(enabled = !stream.url.isNullOrBlank(), onClick = onClick).lumaTvFocusable().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stream.displayName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(stream.addonName, color = Color.Gray, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                badges.forEach { Surface(color = LumaGold.copy(alpha = .16f), shape = RoundedCornerShape(4.dp)) { Text(it, color = LumaGold, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)) } }
            }
            if (stream.url.isNullOrBlank()) Text("Requiere un resolvedor adicional (infoHash).", color = Color(0xFFFFC07A), fontSize = 9.sp)
        }
        Text(if (stream.url.isNullOrBlank()) "—" else "▶", color = LumaGold)
    }
}

private fun streamLanguage(stream: StreamOption): String {
    val text = listOfNotNull(stream.name, stream.title, stream.description).joinToString(" ").uppercase(Locale.ROOT)
    return when {
        Regex("""\b(LATINO|LAT|ESP LAT)\b""").containsMatchIn(text) -> "Latino"
        Regex("""\b(ESPAÑOL|CASTELLANO|SPANISH|ESP)\b""").containsMatchIn(text) -> "Español"
        else -> "Otros"
    }
}

private fun streamResolution(stream: StreamOption): String? {
    val text = listOfNotNull(stream.name, stream.title, stream.description).joinToString(" ").uppercase(Locale.ROOT)
    return when {
        Regex("""\b(2160P|4K|UHD)\b""").containsMatchIn(text) -> "4K"
        Regex("""\b1080P\b""").containsMatchIn(text) -> "1080p"
        Regex("""\b720P\b""").containsMatchIn(text) -> "720p"
        Regex("""\b480P\b""").containsMatchIn(text) -> "480p"
        else -> null
    }
}


private fun streamRequestHeaders(hints: org.json.JSONObject): Map<String, String> {
    val result = linkedMapOf<String, String>()
    fun collect(source: org.json.JSONObject?) {
        if (source == null) return
        val keys = source.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = source.opt(key)
            if (value is String && value.isNotBlank() &&
                (key.equals("User-Agent", true) || key.equals("Referer", true) || key.equals("Origin", true) || key.equals("Cookie", true))) {
                result[key] = value
            }
        }
    }
    collect(hints.optJSONObject("proxyHeaders"))
    val proxy = hints.optJSONObject("proxyHeaders")
    collect(proxy?.optJSONObject("request"))
    collect(proxy?.optJSONObject("headers"))
    return result
}
