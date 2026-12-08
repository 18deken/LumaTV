package com.atvluma.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private val destinations = listOf("Inicio", "Buscar", "Mi lista", "Addons", "Fuentes", "Ajustes")
private val icons = listOf("⌂", "⌕", "♡", "◇", "▤", "⚙")

@Composable
fun LumaApp() {
    val formFactor = rememberLumaFormFactor()
    var selected by remember { mutableIntStateOf(0) }
    when (formFactor) {
        LumaFormFactor.PHONE -> Scaffold(
            containerColor = LumaBackground,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF101115), contentColor = Color.White) {
                    destinations.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = { Text(icons[index], fontSize = 21.sp) },
                            label = { Text(label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LumaGold,
                                selectedTextColor = LumaGold,
                                indicatorColor = LumaGold.copy(alpha = 0.12f),
                                unselectedIconColor = Color.LightGray,
                                unselectedTextColor = Color.LightGray
                            )
                        )
                    }
                }
            }
        ) { padding ->
            PhoneContent(Modifier.fillMaxSize().padding(padding), selected)
        }
        LumaFormFactor.TABLET -> Row(Modifier.fillMaxSize().background(LumaBackground)) {
            NavigationRail(containerColor = Color(0xFF101115)) {
                Spacer(Modifier.height(22.dp))
                Text("L", color = LumaGold, fontSize = 27.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(16.dp))
                Spacer(Modifier.height(20.dp))
                destinations.forEachIndexed { index, label ->
                    NavigationRailItem(selected = selected == index, onClick = { selected = index },
                        icon = { Text(icons[index], fontSize = 22.sp) }, label = { Text(label) },
                        colors = NavigationRailItemDefaults.colors(selectedIconColor = LumaGold, selectedTextColor = LumaGold))
                }
            }
            PhoneContent(Modifier.weight(1f).fillMaxHeight(), selected, wide = true)
        }
        LumaFormFactor.TV -> TvContent(selected) { selected = it }
    }
}

@Composable
private fun PhoneContent(modifier: Modifier, selected: Int, wide: Boolean = false) {
    if (selected == 0) { CatalogHomeScreen(modifier); return }
    if (selected == 3) { AddonsScreen(modifier); return }
    if (selected == 4) { SourcesScreen(modifier); return }
    LazyColumn(modifier.background(LumaBackground), contentPadding = PaddingValues(bottom = 26.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("◉", color = LumaGold, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(9.dp))
                Text("LUMA", color = LumaGold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                Spacer(Modifier.weight(1f))
                Text("⌕", color = Color.White, fontSize = 25.sp, modifier = Modifier.clickable { })
                Spacer(Modifier.width(18.dp))
                Text("●", color = LumaGold, fontSize = 15.sp)
            }
        }
        when (selected) {
            0 -> {
                item { HeroCard(wide) }
                item { SectionHeader("Tendencias", "VER TODO") }
                item { PosterRow(titles.take(4)) }
                item { SectionHeader("Porque te puede gustar", "VER TODO") }
                item { PosterRow(titles.drop(2)) }
                item { SectionHeader("Recién agregados", "VER TODO") }
                item { PosterRow(titles.reversed()) }
            }
            1 -> item {
                Column(Modifier.padding(22.dp)) {
                    Text("Explora Luma", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(18.dp))
                    var query by remember { mutableStateOf("") }
                    OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Películas, series, géneros...") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LumaGold, unfocusedBorderColor = Color.DarkGray, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    Spacer(Modifier.height(22.dp))
                    Text("GÉNEROS", color = LumaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))
                    listOf("Acción", "Drama", "Comedia", "Suspenso", "Ciencia ficción", "Documental").chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                            row.forEach { GenreChip(it, Modifier.weight(1f)) }
                        }
                    }
                }
            }
            2 -> item {
                Column(Modifier.padding(22.dp)) {
                    Text("Mi lista", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Tus títulos guardados aparecerán aquí.", color = Color.LightGray)
                    Spacer(Modifier.height(24.dp))
                    PosterRow(titles.take(3))
                }
            }
            else -> item {
                Column(Modifier.padding(22.dp)) {
                    Text("Ajustes", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(24.dp))
                    listOf("Cuenta", "Preferencias de reproducción", "Idioma", "Subtítulos", "Acerca de Luma", "Versión 0.1.0").forEach {
                        Text(it, color = Color.White, modifier = Modifier.fillMaxWidth().padding(vertical = 17.dp))
                        HorizontalDivider(color = Color(0xFF292B30))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(wide: Boolean) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(if (wide) 340.dp else 310.dp)
        .clip(RoundedCornerShape(22.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF34464A), Color(0xFF20242A), Color(0xFF101115))))) {
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.78f).padding(22.dp)) {
            Text("LUMA ORIGINAL", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(12.dp))
            Text("Más historias.\nMás emoción.", color = Color.White, fontSize = if (wide) 35.sp else 29.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(10.dp))
            Text("Descubre un universo de películas y series.", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black), shape = RoundedCornerShape(9.dp)) {
                    Text("▶  Explorar", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                OutlinedButton(onClick = {}, border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)), shape = RoundedCornerShape(9.dp)) {
                    Text("+ Mi lista", color = Color.White)
                }
            }
        }
        Text("DESTACADO", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, letterSpacing = 2.sp,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp))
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
            Column(Modifier.width(112.dp)) {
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
private fun TvContent(selected: Int, onSelect: (Int) -> Unit) {
    if (selected == 0) { CatalogHomeScreen(Modifier.fillMaxSize()); return }
    if (selected == 3) { AddonsScreen(Modifier.fillMaxSize()); return }
    if (selected == 4) { SourcesScreen(Modifier.fillMaxSize()); return }
    Row(Modifier.fillMaxSize().background(LumaBackground)) {
        Column(Modifier.width(190.dp).fillMaxHeight().background(Color(0xFF101115)).padding(horizontal = 20.dp, vertical = 30.dp)) {
            Text("◉  LUMA", color = LumaGold, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Spacer(Modifier.height(48.dp))
            destinations.forEachIndexed { index, label ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (selected == index) LumaGold.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onSelect(index) }.padding(horizontal = 14.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(icons[index], color = if (selected == index) LumaGold else Color.LightGray, fontSize = 20.sp)
                    Spacer(Modifier.width(14.dp))
                    Text(label, color = if (selected == index) LumaGold else Color.LightGray, fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(start = 34.dp, end = 34.dp, top = 28.dp, bottom = 30.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Películas", color = Color.White, fontSize = 14.sp)
                    Spacer(Modifier.width(24.dp))
                    Text("Series", color = Color.LightGray, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    Text("⌕     ◉", color = LumaGold, fontSize = 20.sp)
                }
                Spacer(Modifier.height(24.dp))
            }
            if (selected == 0) {
                item { TvHero() }
                item { SectionHeader("Populares ahora", "VER TODO") }
                item { TvPosterRow(titles.take(5)) }
                item { SectionHeader("Recomendado para ti", "VER TODO") }
                item { TvPosterRow(titles.drop(1)) }
            } else {
                item { Text(destinations[selected], color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold) }
                item { Spacer(Modifier.height(20.dp)); TvPosterRow(titles) }
            }
        }
    }
}

@Composable
private fun TvHero() {
    Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(20.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF465A5D), Color(0xFF202329), Color(0xFF111216))))) {
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.6f).padding(30.dp)) {
            Text("LUMA EXCLUSIVE", color = LumaGold, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text("El siguiente capítulo\ncomienza aquí.", color = Color.White, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            Text("Películas y series para descubrir algo nuevo.", color = Color.LightGray, fontSize = 14.sp)
            Spacer(Modifier.height(18.dp))
            Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black)) { Text("▶  Explorar catálogo") }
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
