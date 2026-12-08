package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.atvluma.app.data.addons.AddonManifest
import com.atvluma.app.data.addons.AddonRegistry
import com.atvluma.app.ui.theme.LumaGold
import kotlinx.coroutines.launch

@Composable
fun AddonsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val registry = remember(context) { AddonRegistry(context) }
    val scope = rememberCoroutineScope()
    var addons by remember { mutableStateOf<List<AddonManifest>>(emptyList()) }
    var url by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            try {
                addons = registry.installed()
                message = if (addons.isEmpty()) "No se encontraron addons disponibles." else null
            } catch (error: Exception) {
                message = error.message ?: "No fue posible cargar los addons."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    LazyColumn(
        modifier = modifier.background(Color(0xFF0B0C0F)),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Addons", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Instala proveedores compatibles con el protocolo Stremio.", color = Color.LightGray)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1D22)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Instalar addon", color = LumaGold, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("URL del manifest.json") },
                        placeholder = { Text("https://servidor/manifest.json") }
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                message = null
                                try {
                                    val manifest = registry.install(url)
                                    url = ""
                                    addons = registry.installed()
                                    message = "Addon instalado: " + manifest.name
                                } catch (error: Exception) {
                                    message = error.message ?: "No se pudo instalar el addon."
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        enabled = !loading && url.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black)
                    ) { Text(if (loading) "Conectando..." else "Validar e instalar", fontWeight = FontWeight.Bold) }
                    Text("Se consulta el manifest antes de guardar el proveedor. La URL puede incluir o no /manifest.json.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Addons instalados", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { refresh() }, enabled = !loading) { Text("Actualizar", color = LumaGold) }
            }
        }
        if (loading && addons.isEmpty()) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = LumaGold) }
        }
        if (addons.isEmpty() && !loading) {
            item { Text("No hay addons cargados. Comprueba tu conexión o instala un proveedor.", color = Color.Gray) }
        }
        items(addons, key = { it.url }) { addon ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1D22)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(addon.name, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                            Text("v" + addon.version + " · " + addon.id, color = LumaGold, style = MaterialTheme.typography.labelSmall)
                        }
                        if (addon.url != AddonRegistry.DEFAULT_CINEMETA) {
                            TextButton(onClick = {
                                registry.uninstall(addon.url)
                                addons = addons.filterNot { it.url == addon.url }
                                message = "Addon desinstalado."
                            }) { Text("Quitar", color = Color(0xFFFF8A80)) }
                        } else {
                            Text("BASE", color = LumaGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (addon.description.isNotBlank()) Text(addon.description, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    Text("Recursos: " + addon.resources.joinToString { it.name }, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                    if (addon.catalogs.isNotEmpty()) {
                        Text("Catálogos: " + addon.catalogs.joinToString { it.name }, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        message?.let { status -> item { Text(status, color = LumaGold, style = MaterialTheme.typography.bodySmall) } }
    }
}
