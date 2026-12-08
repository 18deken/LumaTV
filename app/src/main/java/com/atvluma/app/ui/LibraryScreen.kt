package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.atvluma.app.data.library.LibraryDatabase
import com.atvluma.app.data.library.LibraryEntry
import com.atvluma.app.ui.theme.LumaGold

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    onResume: (PlaybackRequest) -> Unit,
    onOpenTitle: (LibraryEntry) -> Unit = {}
) {
    val context = LocalContext.current
    val database = remember(context) { LibraryDatabase(context) }
    var progress by remember { mutableStateOf<List<LibraryEntry>>(emptyList()) }
    var watchlist by remember { mutableStateOf<List<LibraryEntry>>(emptyList()) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) {
        progress = database.continueWatching()
        watchlist = database.watchlist()
    }
    LazyColumn(modifier.fillMaxSize().background(Color(0xFF090A0D)), contentPadding = PaddingValues(bottom = 36.dp)) {
        item {
            Column(Modifier.padding(horizontal = 22.dp, vertical = 24.dp)) {
                Text("Biblioteca", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Tu contenido guardado y lo que estás viendo", color = Color.Gray, fontSize = 12.sp)
            }
        }
        item { LibrarySectionTitle("SEGUIR VIENDO", progress.size) }
        if (progress.isEmpty()) item { EmptyLibraryMessage("Aquí aparecerán tus películas y episodios en curso.") }
        items(progress, key = { "p:${it.mediaType}:${it.mediaId}:${it.episodeId}" }) { entry ->
            LibraryRow(entry, "Continuar · ${(entry.progress * 100).toInt()}%", onClick = {
                entry.playbackRequest()?.let(onResume)
            }, onRemove = {
                LaunchedEffectKey.run { database.deleteProgress(entry.mediaType, entry.mediaId, entry.episodeId); refresh++ }
            })
        }
        item { LibrarySectionTitle("MI LISTA", watchlist.size) }
        if (watchlist.isEmpty()) item { EmptyLibraryMessage("Agrega títulos desde su pantalla de detalle para guardarlos aquí.") }
        items(watchlist, key = { "w:${it.mediaType}:${it.mediaId}" }) { entry ->
            LibraryRow(entry, entry.mediaType.uppercase(), onClick = { onOpenTitle(entry) }, onRemove = {
                LaunchedEffectKey.run { database.removeFromWatchlist(entry.mediaType, entry.mediaId); refresh++ }
            })
        }
    }
}

@Composable
private fun LibrarySectionTitle(title: String, count: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = LumaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.width(8.dp)); Text(count.toString(), color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
private fun EmptyLibraryMessage(message: String) {
    Text(message, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
}

@Composable
private fun LibraryRow(entry: LibraryEntry, subtitle: String, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(12.dp)).background(Color(0xFF17191E))
        .clickable(onClick = onClick).focusable().padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(76.dp, 108.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF292D35))) {
            if (!entry.poster.isNullOrBlank()) AsyncImage(entry.poster, entry.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(entry.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = LumaGold, fontSize = 10.sp)
            if (entry.durationMs > 0) {
                LinearProgressIndicator(progress = { entry.progress }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                    color = LumaGold, trackColor = Color(0xFF3B3D43))
                Text("${entry.positionMs / 60000} min de ${entry.durationMs / 60000} min", color = Color.Gray, fontSize = 9.sp)
            }
        }
        IconButton(onClick = onRemove) { Text("×", color = Color.LightGray, fontSize = 22.sp) }
    }
}

private object LaunchedEffectKey {
    var run: (suspend () -> Unit) -> Unit = { }
}
