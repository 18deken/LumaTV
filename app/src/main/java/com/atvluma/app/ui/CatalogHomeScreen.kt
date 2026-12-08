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
import androidx.compose.ui.platform.LocalContext
import com.atvluma.app.data.addons.AddonCatalogRepository
import com.atvluma.app.data.addons.HomeCatalogSection
import com.atvluma.app.ui.theme.LumaGold

@Composable
fun CatalogHomeScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { AddonCatalogRepository(context) }
    var sections by remember { mutableStateOf<List<HomeCatalogSection>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(repository) {
        loading = true
        error = null
        try {
            sections = repository.loadHomeSections()
            if (sections.isEmpty()) error = "Los addons instalados no devolvieron catálogos disponibles."
        } catch (exception: Exception) {
            error = exception.message ?: "No fue posible cargar los catálogos."
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = modifier.background(Color(0xFF090A0D)),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("◉", color = LumaGold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(9.dp))
                Text("LUMA", color = LumaGold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                Spacer(Modifier.weight(1f))
                Text("TU UNIVERSO", color = Color.Gray, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF202329))
            ) {
                Column(Modifier.align(Alignment.CenterStart).padding(22.dp)) {
                    Text("ATV LUMA", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Historias para\ndescubrir.", color = Color.White, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Catálogos de todos tus addons instalados", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
        if (loading) {
            item {
                Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = LumaGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Conectando con tus addons...", color = Color.LightGray)
                }
            }
        }
        error?.let { message ->
            item {
                Text(message, color = Color(0xFFFFC07A), modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
            }
        }
        items(sections.size) { index ->
            val section = sections[index]
            CatalogSection(section.title, section.items)
        }
    }
}

@Composable
private fun CatalogSection(title: String, items: List<com.atvluma.app.data.addons.AddonMetaPreview>) {
    Column {
        Text(
            title,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 13.dp)
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items.forEach { item ->
                Column(Modifier.width(116.dp)) {
                    Box(
                        Modifier.fillMaxWidth().height(166.dp).clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1C2028))
                    ) {
                        if (!item.poster.isNullOrBlank()) {
                            AsyncImage(
                                model = item.poster,
                                contentDescription = item.name,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                item.name,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center).padding(8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        item.name,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(item.releaseInfo.orEmpty(), color = Color.Gray, fontSize = 9.sp, maxLines = 1)
                }
            }
        }
    }
}
