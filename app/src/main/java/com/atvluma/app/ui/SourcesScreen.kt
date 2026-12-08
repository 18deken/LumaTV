package com.atvluma.app.ui

import android.content.Context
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.atvluma.app.ui.theme.LumaGold
import org.json.JSONArray
import org.json.JSONObject

private data class SavedSource(
    val id: String,
    val name: String,
    val type: String,
    val address: String,
    val username: String = ""
)

private fun readSources(context: Context): List<SavedSource> {
    val raw = context.getSharedPreferences("luma_sources", Context.MODE_PRIVATE).getString("items", "[]") ?: "[]"
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            SavedSource(
                id = item.optString("id"),
                name = item.optString("name"),
                type = item.optString("type"),
                address = item.optString("address"),
                username = item.optString("username")
            )
        }
    }.getOrDefault(emptyList())
}

private fun writeSources(context: Context, sources: List<SavedSource>) {
    val array = JSONArray()
    sources.forEach { source ->
        array.put(JSONObject().put("id", source.id).put("name", source.name)
            .put("type", source.type).put("address", source.address).put("username", source.username))
    }
    context.getSharedPreferences("luma_sources", Context.MODE_PRIVATE)
        .edit().putString("items", array.toString()).apply()
}

@Composable
fun SourcesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var sources by remember { mutableStateOf(readSources(context)) }
    var selectedType by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.background(Color(0xFF0B0C0F)),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Fuentes", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Conecta tus catálogos y servicios de televisión.", color = Color.LightGray)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1D22)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Agregar fuente", color = LumaGold, fontWeight = FontWeight.Bold)
                    TabRow(selectedTabIndex = selectedType, containerColor = Color.Transparent, contentColor = LumaGold) {
                        Tab(selected = selectedType == 0, onClick = { selectedType = 0 }, text = { Text("Lista M3U") })
                        Tab(selected = selectedType == 1, onClick = { selectedType = 1 }, text = { Text("Xtream") })
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (selectedType == 0) {
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("URL de lista M3U / M3U8") }, placeholder = { Text("https://servidor/lista.m3u") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Puedes registrar una lista remota HTTPS. La importación y lectura del archivo se habilitarán en el siguiente paso.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    } else {
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Servidor (URL base)") }, placeholder = { Text("https://servidor:puerto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        Text("Por seguridad, la contraseña no se guarda todavía. Se necesita integrar un almacén cifrado antes de habilitar la conexión.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            val cleanAddress = address.trim()
                            val validUrl = cleanAddress.startsWith("https://", ignoreCase = true)
                            if (name.isBlank() || !validUrl || (selectedType == 1 && (username.isBlank() || password.isBlank()))) {
                                message = "Completa los campos. Por ahora se requiere una URL HTTPS."
                            } else {
                                val source = SavedSource(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = name.trim(),
                                    type = if (selectedType == 0) "M3U" else "XTREAM",
                                    address = cleanAddress,
                                    username = if (selectedType == 1) username.trim() else ""
                                )
                                sources = sources + source
                                writeSources(context, sources)
                                name = ""; address = ""; username = ""; password = ""
                                message = if (selectedType == 0) "Lista registrada. La descarga y el análisis se incorporarán en la siguiente iteración."
                                    else "Cuenta registrada sin contraseña. La conexión quedará pendiente del almacén cifrado."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black)
                    ) { Text("Guardar fuente", fontWeight = FontWeight.Bold) }
                    message?.let { Text(it, color = LumaGold, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        item {
            Text("Mis fuentes  ·  ${sources.size}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        }
        if (sources.isEmpty()) {
            item { Text("Aún no has agregado fuentes.", color = Color.Gray) }
        } else {
            items(sources, key = { it.id }) { source ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1D22)), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(source.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(source.type + if (source.username.isNotBlank()) " · ${source.username}" else "", color = LumaGold, style = MaterialTheme.typography.labelSmall)
                            Text(source.address, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            sources = sources.filterNot { it.id == source.id }
                            writeSources(context, sources)
                            message = "Fuente eliminada."
                        }) { Text("Eliminar", color = Color(0xFFFF8A80)) }
                    }
                }
            }
        }
    }
}
