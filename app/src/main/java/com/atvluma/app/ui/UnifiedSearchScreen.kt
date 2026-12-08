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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atvluma.app.data.addons.AddonCatalogRepository
import com.atvluma.app.data.addons.AddonSearchGroup
import com.atvluma.app.ui.theme.LumaGold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun UnifiedSearchScreen(modifier: Modifier = Modifier, onOpenItem: (com.atvluma.app.data.addons.AddonMetaPreview) -> Unit = {}) {
    val context = LocalContext.current
    val repository = remember(context) { AddonCatalogRepository(context) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AddonSearchGroup>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, retryKey) {
        val term = query.trim()
        results = emptyList()
        error = null
        searched = false
        if (term.length < 2) {
            loading = false
        } else {
            delay(450)
            loading = true
            try {
                results = repository.searchAll(term)
                searched = true
            } catch (exception: CancellationException) {
                throw exception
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
        Text("Busca en paralelo en todos los addons que ofrecen búsqueda.", color = Color.LightGray, fontSize = 13.sp)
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
                if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Limpiar", color = LumaGold) }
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
            error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(error.orEmpty(), color = Color(0xFFFFB4A9), fontSize = 12.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { retryKey++ }) { Text("Reintentar", color = LumaGold) }
            }
            searched && results.isEmpty() -> Text(
                "No se encontraron resultados. Los addons deben declarar el extra «search» en sus catálogos.",
                color = Color.Gray,
                fontSize = 13.sp
            )
            query.trim().length < 2 -> Text("Escribe al menos dos caracteres para buscar.", color = Color.Gray, fontSize = 13.sp)
            searched -> Text(
                results.sumOf { it.items.size }.toString() + " resultados · " + results.size + " grupos",
                color = LumaGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            results.groupBy { it.type }.forEach { (type, groups) ->
                item(key = "type-" + type) {
                    Text(
                        if (type.equals("movie", true)) "PELÍCULAS" else if (type.equals("series", true)) "SERIES" else type.uppercase(),
                        color = LumaGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                    )
                }
                groups.forEach { group ->
                    item(key = "addon-" + group.addonUrl + "-" + type) {
                        Text(group.addonName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    items(group.items, key = { group.addonUrl + "|" + it.type + "|" + it.id }) { item ->
                        SearchCatalogRow(item, onOpenItem)
                    }
                }
            }
        }
    }
}
