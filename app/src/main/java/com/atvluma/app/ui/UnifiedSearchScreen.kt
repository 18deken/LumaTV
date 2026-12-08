package com.atvluma.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.atvluma.app.data.addons.AddonCatalogRepository
import com.atvluma.app.data.addons.AddonSearchHit
import com.atvluma.app.ui.theme.LumaGold
import kotlinx.coroutines.delay

@Composable
fun UnifiedSearchScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { AddonCatalogRepository(context) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AddonSearchHit>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        val term = query.trim()
        results = emptyList()
        error = null
        searched = false
        if (term.length < 2) {
            loading = false
        } else {
            delay(400)
            loading = true
            try {
                results = repository.searchAll(term)
                searched = true
            } catch (exception: Exception) {
                error = exception.message ?: "No fue posible completar la búsqueda."
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFF090A0D)).padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Text("Buscar", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Busca películas y series en todos tus addons compatibles.", color = Color.LightGray, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            label = { Text("¿Qué quieres ver?") },
            placeholder = { Text("Escribe al menos 2 caracteres") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { query = "" }) { Text("Limpiar", color = LumaGold) }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LumaGold,
                unfocusedBorderColor = Color.DarkGray,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedLabelColor = LumaGold,
                cursorColor = LumaGold
            )
        )
        Spacer(Modifier.height(14.dp))
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = LumaGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Consultando addons en paralelo...", color = Color.LightGray, fontSize = 13.sp)
            }
            error != null -> Text(error.orEmpty(), color = Color(0xFFFFB4A9), fontSize = 13.sp)
            searched && results.isEmpty() -> Text(
                "No se encontraron resultados. Comprueba que tus addons declaren el extra de búsqueda «search».",
                color = Color.Gray,
                fontSize = 13.sp
            )
            query.trim().length < 2 -> Text("Los resultados aparecerán aquí.", color = Color.Gray, fontSize = 13.sp)
            searched -> Text("${results.size} resultados", color = LumaGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(results, key = { it.item.type + "|" + it.item.id }) { hit ->
                SearchResultRow(hit)
            }
        }
    }
}

@Composable
private fun SearchResultRow(hit: AddonSearchHit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF17191E)).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(72.dp).height(102.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF252932))
        ) {
            if (!hit.item.poster.isNullOrBlank()) {
                AsyncImage(model = hit.item.poster, contentDescription = hit.item.name, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    hit.item.name,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center).padding(5.dp),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(hit.item.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(hit.item.type.replaceFirstChar { it.uppercase() }, hit.item.releaseInfo.orEmpty())
                    .filter { it.isNotBlank() }.joinToString(" · "),
                color = LumaGold,
                fontSize = 11.sp
            )
            if (!hit.item.description.isNullOrBlank()) {
                Text(hit.item.description, color = Color.LightGray, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text("Fuente: ${hit.addonName}", color = Color.Gray, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
