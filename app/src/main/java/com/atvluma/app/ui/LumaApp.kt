package com.atvluma.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atvluma.app.data.addons.CatalogFeed
import com.atvluma.app.data.addons.AddonMetaPreview
import com.atvluma.app.ui.theme.*

private data class LumaTitle(val name: String, val genre: String, val colors: List<Color>, val tag: String)
private val titles = listOf(
    LumaTitle("Horizonte Cero", "Ciencia ficción · 2026", listOf(Color(0xFF183B45), Color(0xFF11151C)), "NUEVO"),
    LumaTitle("La última frontera", "Aventura · 2025", listOf(Color(0xFF70452D), Color(0xFF1C1715)), "POPULAR"),
    LumaTitle("Ecos de medianoche", "Suspenso · 2024", listOf(Color(0xFF34334F), Color(0xFF11121A)), "RECOMENDADO"),
    LumaTitle("Código Némesis", "Acción · 2026", listOf(Color(0xFF692D2D), Color(0xFF171316)), "ESTRENO"),
    LumaTitle("Planeta Azul", "Documental · 2025", listOf(Color(0xFF24556A), Color(0xFF111A20)), ""),
    LumaTitle("Después del silencio", "Drama · 2024", listOf(Color(0xFF67523B), Color(0xFF1B1714)), "")
)
private val destinations = listOf("Inicio", "Buscar", "Biblioteca", "Addons", "Fuentes", "Ajustes")
private val icons = listOf("⌂", "⌕", "♡", "◇", "▤", "⚙")

@Composable
fun LumaApp() {
    val formFactor = rememberLumaFormFactor()
    var selected by remember { mutableIntStateOf(0) }
    var activeFeed by remember { mutableStateOf<CatalogFeed?>(null) }
    var activeDetail by remember { mutableStateOf<AddonMetaPreview?>(null) }
    var playbackRequest by remember { mutableStateOf<PlaybackRequest?>(null) }
    when (formFactor) {
        LumaFormFactor.PHONE -> Scaffold(
            containerColor = LumaBackground,
            bottomBar = {
                NavigationBar(modifier = Modifier.border(1.dp, LumaBorder), containerColor = Color(0xFF111216), contentColor = Color.White) {
                    destinations.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index; activeFeed = null; activeDetail = null; playbackRequest = null },
                            icon = { Text(icons[index], fontSize = 21.sp) },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LumaGold,
                                selectedTextColor = LumaGold,
                                indicatorColor = LumaGold.copy(alpha = 0.12f),
                                unselectedIconColor = Color(0xFF7A7A85),
                                unselectedTextColor = Color(0xFF7A7A85)
                            )
                        )
                    }
                }
            }
        ) { padding ->
            PhoneContent(Modifier.fillMaxSize().padding(padding), selected, activeFeed = activeFeed, onOpenFeed = { activeFeed = it }, onBackFromFeed = { activeFeed = null }, activeDetail = activeDetail, onOpenDetail = { activeDetail = it }, playbackRequest = playbackRequest, onOpenPlayer = { playbackRequest = it }, onClosePlayer = { playbackRequest = null }, onCloseDetail = { activeDetail = null }, onResume = { playbackRequest = it }, onNavigate = { selected = it })
        }
        LumaFormFactor.TABLET -> Row(Modifier.fillMaxSize().background(LumaBackground)) {
            NavigationRail(containerColor = Color(0xFF111216)) {
                Spacer(Modifier.height(22.dp))
                Text("L", color = LumaGold, fontSize = 27.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(16.dp))
                Spacer(Modifier.height(20.dp))
                destinations.forEachIndexed { index, label ->
                    NavigationRailItem(selected = selected == index, onClick = { selected = index; activeFeed = null; activeDetail = null; playbackRequest = null },
                        icon = { Text(icons[index], fontSize = 22.sp) }, label = { Text(label) },
                        colors = NavigationRailItemDefaults.colors(selectedIconColor = LumaGold, selectedTextColor = LumaGold))
                }
            }
            PhoneContent(Modifier.weight(1f).fillMaxHeight(), selected, wide = true, activeFeed = activeFeed, onOpenFeed = { activeFeed = it }, onBackFromFeed = { activeFeed = null }, activeDetail = activeDetail, onOpenDetail = { activeDetail = it }, playbackRequest = playbackRequest, onOpenPlayer = { playbackRequest = it }, onClosePlayer = { playbackRequest = null }, onCloseDetail = { activeDetail = null }, onResume = { playbackRequest = it }, onNavigate = { selected = it })
        }
        LumaFormFactor.TV -> TvContent(selected, { selected = it; activeFeed = null }, activeFeed, { activeFeed = it }, { activeFeed = null }, activeDetail, { activeDetail = it }, playbackRequest, { playbackRequest = it }, { playbackRequest = null }, { activeDetail = null }, { playbackRequest = it })
    }
}

@Composable
private fun PhoneContent(
    modifier: Modifier,
    selected: Int,
    wide: Boolean = false,
    activeFeed: CatalogFeed? = null,
    onOpenFeed: (CatalogFeed) -> Unit = {},
    onBackFromFeed: () -> Unit = {},
    activeDetail: AddonMetaPreview? = null,
    onOpenDetail: (AddonMetaPreview) -> Unit = {},
    playbackRequest: PlaybackRequest? = null,
    onOpenPlayer: (PlaybackRequest) -> Unit = {},
    onClosePlayer: () -> Unit = {},
    onCloseDetail: () -> Unit = {},
    onResume: (PlaybackRequest) -> Unit = {},
    onNavigate: (Int) -> Unit = {}
) {
    if (playbackRequest != null) { PlayerRouteScreen(playbackRequest, onClosePlayer); return }
    if (activeDetail != null) { DetailScreen(activeDetail, modifier, onBack = onCloseDetail, onOpenPlayer = onOpenPlayer); return }
    if (selected == 0) {
        if (activeFeed != null) CatalogBrowseScreen(activeFeed, modifier, onBackFromFeed, onOpenDetail)
        else CatalogHomeScreen(modifier, onOpenFeed, onOpenDetail, onResume, onNavigate)
        return
    }
    if (selected == 1) { UnifiedSearchScreen(modifier, onOpenDetail); return }
    if (selected == 2) { LibraryScreen(modifier, onResume) { entry -> onOpenDetail(AddonMetaPreview(entry.mediaId, entry.mediaType, entry.title, entry.poster, entry.backdrop, null, null, null)) }; return }
    if (selected == 3) { AddonsScreen(modifier); return }
    if (selected == 4) { SourcesScreen(modifier); return }
    LazyColumn(modifier.background(LumaBackground), contentPadding = PaddingValues(bottom = 26.dp)) {
        item {
            Column(Modifier.padding(22.dp)) {
                Text("Ajustes", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(24.dp))
                listOf("Cuenta", "Preferencias de reproducción", "Idioma", "Subtítulos", "Acerca de Luma", "Versión 0.1.0").forEach {
                    Text(it, color = Color.White, modifier = Modifier.fillMaxWidth().padding(vertical = 17.dp))
                    HorizontalDivider(color = Color(0xFF2A2823))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(action, color = LumaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun PosterRow(items: List<LumaTitle>) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEach { item ->
            Column(Modifier.width(112.dp).lumaTvFocusable()) {
                Box(Modifier.fillMaxWidth().height(158.dp).clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(item.colors)), contentAlignment = Alignment.Center) {
                    Text(item.name.split(" ").take(2).joinToString("\n"), color = Color.White.copy(alpha = 0.92f),
                        fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold)
                    if (item.tag.isNotBlank()) Text(item.tag, color = Color.Black, fontSize = 7.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.align(Alignment.TopStart).padding(7.dp).clip(RoundedCornerShape(3.dp)).background(LumaGold).padding(horizontal = 5.dp, vertical = 3.dp))
                }
                Spacer(Modifier.height(7.dp))
                Text(item.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.genre, color = Color.Gray, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun GenreChip(label: String, modifier: Modifier = Modifier) {
    Box(modifier.height(54.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1A1C21)).clickable { },
        contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TvContent(
    selected: Int,
    onSelect: (Int) -> Unit,
    activeFeed: CatalogFeed?,
    onOpenFeed: (CatalogFeed) -> Unit,
    onBackFromFeed: () -> Unit,
    activeDetail: AddonMetaPreview? = null,
    onOpenDetail: (AddonMetaPreview) -> Unit = {},
    playbackRequest: PlaybackRequest? = null,
    onOpenPlayer: (PlaybackRequest) -> Unit = {},
    onClosePlayer: () -> Unit = {},
    onCloseDetail: () -> Unit = {},
    onResume: (PlaybackRequest) -> Unit = {}
) {
    var railExpanded by remember { mutableStateOf(false) }
    val railWidth by animateDpAsState(if (railExpanded) 210.dp else 78.dp, label = "luma-tv-rail")
    val tvEntries = listOf(1 to "Buscar", 0 to "Inicio", 2 to "Biblioteca", 3 to "Addons")
    Row(Modifier.fillMaxSize().background(LumaBackground)) {
        Column(
            Modifier.width(railWidth).fillMaxHeight().background(Color(0xFF111216))
                .focusGroup().onFocusChanged { railExpanded = it.hasFocus }
                .padding(horizontal = if (railExpanded) 14.dp else 10.dp, vertical = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                Image(painterResource(com.atvluma.app.R.drawable.luma_logo), contentDescription = "LUMA", modifier = Modifier.size(42.dp))
                if (railExpanded) {
                    Spacer(Modifier.width(9.dp))
                    Text("LUMA", color = Color(0xFFE8C073), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                }
            }
            Spacer(Modifier.height(42.dp))
            tvEntries.forEach { (index, label) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(if (selected == index) LumaGold.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelect(index) }.lumaTvFocusable()
                        .padding(horizontal = if (railExpanded) 14.dp else 12.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (railExpanded) Arrangement.Start else Arrangement.Center
                ) {
                    Text(icons[index], color = if (selected == index) LumaGold else Color(0xFF7A7A85), fontSize = 20.sp)
                    if (railExpanded) {
                        Spacer(Modifier.width(14.dp))
                        Text(label, color = if (selected == index) LumaGold else Color(0xFF7A7A85),
                            fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                Spacer(Modifier.height(7.dp))
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when {
                playbackRequest != null -> PlayerRouteScreen(playbackRequest, onClosePlayer)
                activeDetail != null -> DetailScreen(activeDetail, Modifier.fillMaxSize(), onBack = onCloseDetail, onOpenPlayer = onOpenPlayer)
                else -> when (selected) {
                0 -> {
                    if (activeFeed != null) CatalogBrowseScreen(activeFeed, Modifier.fillMaxSize(), onBackFromFeed, onOpenDetail)
                    else CatalogHomeScreen(Modifier.fillMaxSize(), onOpenFeed, onOpenDetail, onResume, onSelect)
                }
                1 -> UnifiedSearchScreen(Modifier.fillMaxSize(), onOpenDetail)
                3 -> AddonsScreen(Modifier.fillMaxSize())
                4 -> SourcesScreen(Modifier.fillMaxSize())
                2 -> LibraryScreen(Modifier.fillMaxSize(), onResume) { entry ->
                    onOpenDetail(AddonMetaPreview(entry.mediaId, entry.mediaType, entry.title, entry.poster, entry.backdrop, null, null, null))
                }
                else -> Column(Modifier.fillMaxSize().padding(32.dp)) {
                    Text("Ajustes", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(20.dp))
                    listOf("Cuenta", "Preferencias de reproducción", "Idioma", "Subtítulos", "Acerca de Luma", "Versión 0.1.0").forEach {
                        Text(it, color = Color.White, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                        HorizontalDivider(color = Color(0xFF2A2823))
                    }
                }
            }
            }
        }
    }
}
@Composable
private fun TvPosterRow(items: List<LumaTitle>) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items.forEach { item ->
            Column(Modifier.width(150.dp)) {
                Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(item.colors)), contentAlignment = Alignment.Center) {
                    Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(item.genre, color = Color.Gray, fontSize = 10.sp)
            }
        }
    }
}


@Composable
private fun PlayerRouteScreen(request: PlaybackRequest, onBack: () -> Unit) {
    AdvancedPlayerScreen(request, onBack)
}
