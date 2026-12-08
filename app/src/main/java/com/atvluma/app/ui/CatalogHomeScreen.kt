package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.atvluma.app.data.addons.AddonHttpClient
import com.atvluma.app.data.addons.AddonManifest
import com.atvluma.app.data.addons.AddonMetaPreview
import com.atvluma.app.data.addons.AddonRegistry
import com.atvluma.app.ui.theme.LumaGold
import kotlinx.coroutines.launch

@Composable
fun CatalogHomeScreen(modifier: Modifier = Modifier) {
    val client = remember { AddonHttpClient() }
    var manifest by remember { mutableStateOf<AddonManifest?>(null) }
    var movies by remember { mutableStateOf<List<AddonMetaPreview>>(emptyList()) }
    var series by remember { mutableStateOf<List<AddonMetaPreview>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        try {
            val addon = client.fetchManifest(AddonRegistry.DEFAULT_CINEMETA)
            manifest = addon
            val movieCatalog = addon.catalogs.firstOrNull { it.type == "movie" && it.id == "top" }
            val seriesCatalog = addon.catalogs.firstOrNull { it.type == "series" && it.id == "top" }
            if (movieCatalog != null) movies = client.catalog(addon, movieCatalog.type, movieCatalog.id)
            if (seriesCatalog != null) series = client.catalog(addon, seriesCatalog.type, seriesCatalog.id)
            if (movies.isEmpty() && series.isEmpty()) error = "Cinemeta respondió sin títulos para los catálogos principales."
        } catch (exception: Exception) {
            error = exception.message ?: "No fue posible conectar con el catálogo base."
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = modifier.background(Color(0xFF090A0D)),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("◉", color = LumaGold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(9.dp))
                Text("LUMA", color = LumaGold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                Spacer(Modifier.weight(1f))
                Text(manifest?.name ?: "CINEMETA", color = Color.Gray, fontSize = 10.sp)
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF202329))
            ) {
                Column(Modifier.align(Alignment.CenterStart).padding(22.dp)) {
                    Text("DESCUBRE", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Películas y series\npara cada momento.", color = Color.White, fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Catálogo conectado a Cinemeta", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
        if (loading) {
            item {
                Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = LumaGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Cargando catálogos...", color = Color.LightGray)
                }
            }
        }
        error?.let { text ->
            item {
                Text(text, color = Color(0xFFFFC07A), modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
        }
        if (movies.isNotEmpty()) {
            item { CatalogSection("Películas populares", movies) }
        }
        if (series.isNotEmpty()) {
            item { CatalogSection("Series populares", series) }
        }
        if (!loading && movies.isEmpty() && series.isEmpty()) {
            item { Text("El catálogo no está disponible. Revisa tu conexión e inténtalo de nuevo.", color = Color.Gray, modifier = Modifier.padding(20.dp)) }
        }
    }
}

@Composable
private fun CatalogSection(title: String, items: List<AddonMetaPreview>) {
    Column {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 25.dp, bottom = 13.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items.forEach { item ->
                Column(Modifier.width(116.dp)) {
                    Box(Modifier.fillMaxWidth().height(166.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C2028))) {
                        if (!item.poster.isNullOrBlank()) {
                            AsyncImage(model = item.poster, contentDescription = item.name, modifier = Modifier.fillMaxSize())
                        } else {
                            Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center).padding(8.dp))
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(item.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(item.releaseInfo.orEmpty(), color = Color.Gray, fontSize = 9.sp, maxLines = 1)
                }
            }
        }
    }
}
