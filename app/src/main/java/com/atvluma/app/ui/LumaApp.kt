package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.atvluma.app.ui.theme.*

private val destinations = listOf("Inicio", "Buscar", "Mi lista", "Ajustes")

@Composable
fun LumaApp() {
    val formFactor = rememberLumaFormFactor()
    var selected by remember { mutableIntStateOf(0) }
    when (formFactor) {
        LumaFormFactor.PHONE -> Scaffold(
            containerColor = LumaBackground,
            bottomBar = {
                NavigationBar(containerColor = LumaSurface) {
                    destinations.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = { Text(listOf("⌂", "⌕", "▣", "⚙")[index]) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            HomePlaceholder(Modifier.fillMaxSize().padding(padding), formFactor, selected)
        }
        LumaFormFactor.TABLET -> Row(Modifier.fillMaxSize().background(LumaBackground)) {
            NavigationRail(containerColor = LumaSurface) {
                Spacer(Modifier.height(16.dp))
                destinations.forEachIndexed { index, label ->
                    NavigationRailItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Text(listOf("⌂", "⌕", "▣", "⚙")[index]) },
                        label = { Text(label) }
                    )
                }
            }
            HomePlaceholder(Modifier.weight(1f).fillMaxSize(), formFactor, selected)
        }
        LumaFormFactor.TV -> Row(Modifier.fillMaxSize().background(LumaBackground)) {
            Column(
                modifier = Modifier.width(220.dp).background(LumaSurface).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Text("ATV LUMA", color = LumaGold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                destinations.forEachIndexed { index, label ->
                    Text(
                        text = label,
                        color = if (selected == index) LumaGold else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (selected == index) LumaGold.copy(alpha = 0.12f) else LumaSurface)
                            .padding(14.dp)
                    )
                }
            }
            HomePlaceholder(Modifier.weight(1f).fillMaxSize(), formFactor, selected)
        }
    }
}

@Composable
private fun HomePlaceholder(modifier: Modifier, formFactor: LumaFormFactor, selected: Int) {
    Column(modifier = modifier.background(LumaBackground).padding(if (formFactor == LumaFormFactor.TV) 36.dp else 22.dp)) {
        if (formFactor != LumaFormFactor.TV) {
            Text("ATV LUMA", color = LumaGold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(28.dp))
        }
        Text(
            text = when (selected) {
                0 -> "Tu entretenimiento,\na tu manera."
                1 -> "Buscar"
                2 -> "Mi lista"
                else -> "Ajustes"
            },
            style = if (formFactor == LumaFormFactor.PHONE) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Text("Una experiencia diseñada para cada pantalla.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(if (formFactor == LumaFormFactor.PHONE) 190.dp else 300.dp)
                .clip(RoundedCornerShape(24.dp)).background(LumaGold.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text("ATV Luma · Primera versión", color = LumaGold, fontWeight = FontWeight.SemiBold)
        }
    }
}
