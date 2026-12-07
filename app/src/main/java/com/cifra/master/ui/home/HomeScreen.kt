package com.cifra.master.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.ui.components.CifraMasterLogo
import com.cifra.master.ui.components.OrnamentDivider
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.SectionTitle
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.Palette
import com.cifra.master.ui.theme.SheetMono
import com.cifra.master.ui.tools.TheoryTips
import java.util.Calendar

@Composable
fun HomeScreen(nav: NavHostController) {
    val c = appContainer()
    val history by c.chords.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val favorites by c.chords.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
    val recent by c.songs.recent(4).collectAsStateWithLifecycle(initialValue = emptyList())
    val tip = remember { TheoryTips.ofTheDay() }
    val b = CifraTheme.brand

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { Header(nav) }
        item {
            // Busca rápida: acorde em poucos segundos
            Row(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, b.gold.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                    .clickable { nav.navigate(Routes.chords()) }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, null, tint = b.gold)
                Spacer(Modifier.width(12.dp))
                Text("Pesquisar acorde… (ex.: G7, Bm, F#m7)", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Column(Modifier.widthIn(max = 720.dp).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FeatureCard(
                    title = "Dicionário de Acordes",
                    subtitle = "Todas as posições, do mais fácil ao avançado, com som e digitação.",
                    accent = Palette.Moss,
                    art = { ChordArt(it) },
                    onClick = { nav.navigate(Routes.chords()) },
                )
                FeatureCard(
                    title = "Transpositor de Músicas",
                    subtitle = "Importe PDF ou foto, mude o tom e simplifique com capotraste.",
                    accent = Palette.Petrol,
                    art = { TransposeArt(it) },
                    onClick = { nav.navigate(Routes.SONGS) },
                )
                FeatureCard(
                    title = "Comparador de Campos Harmônicos",
                    subtitle = "Acordes em comum, graus, funções e distância entre tons.",
                    accent = Palette.Copper,
                    art = { FieldsArt(it) },
                    onClick = { nav.navigate(Routes.FIELDS) },
                )
            }
        }
        item {
            Row(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTool("Afinador", Icons.Outlined.Mic, Modifier.weight(1f)) { nav.navigate(Routes.TUNER) }
                QuickTool("Metrônomo", Icons.Outlined.Timer, Modifier.weight(1f)) { nav.navigate(Routes.METRONOME) }
                QuickTool("Teoria", Icons.AutoMirrored.Outlined.MenuBook, Modifier.weight(1f)) { nav.navigate(Routes.THEORY) }
            }
        }
        if (recent.isNotEmpty()) {
            item { Box(Modifier.widthIn(max = 720.dp).padding(horizontal = 20.dp, vertical = 8.dp)) { SectionTitle("Últimas músicas") } }
            items(recent, key = { "song${it.id}" }) { s ->
                Row(
                    Modifier.widthIn(max = 720.dp).fillMaxWidth().clickable { nav.navigate(Routes.song(s.id)) }.padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.MusicNote, null, tint = b.gold, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (s.artist.isNotBlank()) Text(s.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    s.originalKey?.let { Text("Tom $it", style = MaterialTheme.typography.labelMedium, color = b.chord) }
                }
            }
        }
        if (history.isNotEmpty() || favorites.isNotEmpty()) {
            item { Box(Modifier.widthIn(max = 720.dp).padding(horizontal = 20.dp, vertical = 8.dp)) { SectionTitle(if (favorites.isNotEmpty()) "Acordes favoritos e recentes" else "Acordes pesquisados") } }
            item {
                val symbols = (favorites.map { it.symbol to true } + history.map { it.symbol to false }).distinctBy { it.first }.take(20)
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(symbols) { (sym, fav) ->
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, if (fav) b.gold else b.gold.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .clickable { nav.navigate(Routes.chord(sym)) }.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (fav) { Icon(Icons.Outlined.Star, null, tint = b.gold, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                            Text(sym, fontFamily = SheetMono, style = MaterialTheme.typography.titleSmall, color = b.chord)
                        }
                    }
                }
            }
        }
        item {
            Box(Modifier.widthIn(max = 720.dp).padding(horizontal = 20.dp, vertical = 16.dp)) {
                PaperCard(Modifier.fillMaxWidth(), onClick = { nav.navigate(Routes.theory(tip.topicId)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lightbulb, null, tint = b.gold)
                        Spacer(Modifier.width(8.dp))
                        Text("DICA DO DIA", style = com.cifra.master.ui.theme.SmallCaps, color = b.section)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(tip.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(tip.text, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { OrnamentDivider(Modifier.padding(top = 4.dp)) }
    }
}

@Composable
private fun Header(nav: NavHostController) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Palette.MossDark, Palette.Moss)))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(Modifier.widthIn(max = 720.dp).align(Alignment.Center).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CifraMasterLogo(size = 46.dp, color = Palette.GoldBright)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Cifra Master", style = MaterialTheme.typography.headlineMedium, color = Palette.Ivory)
                    Text("Caderno do músico", style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = Palette.GoldBright)
                }
                IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) { Icon(Icons.Outlined.Settings, "Configurações", tint = Palette.Ivory) }
            }
            Spacer(Modifier.height(14.dp))
            Text("$greeting! O que vamos tocar hoje?", style = MaterialTheme.typography.titleMedium, color = Palette.Ivory.copy(alpha = 0.92f))
        }
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun FeatureCard(title: String, subtitle: String, accent: Color, art: @Composable (Color) -> Unit, onClick: () -> Unit) {
    // No tema escuro, clareia a cor de destaque para manter o contraste com o fundo.
    @Suppress("NAME_SHADOWING")
    val accent = if (CifraTheme.brand.isDark) androidx.compose.ui.graphics.lerp(accent, Color.White, 0.55f) else accent
    PaperCard(Modifier.fillMaxWidth(), onClick = onClick, contentPadding = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(width = 96.dp, height = 104.dp).background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) { art(accent) }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = accent)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun QuickTool(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val b = CifraTheme.brand
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
            .border(0.8.dp, b.gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/* ---------- Ilustrações desenhadas (sem imagens estáticas) ---------- */

@Composable
private fun ChordArt(color: Color) {
    Canvas(Modifier.size(64.dp)) {
        val l = size.width * 0.15f; val r = size.width * 0.85f; val t = size.height * 0.12f; val btm = size.height * 0.9f
        drawRect(color, Offset(l, t - 4f), Size(r - l, 5f))
        for (i in 0 until 6) { val x = l + (r - l) * i / 5; drawLine(color.copy(alpha = 0.8f), Offset(x, t), Offset(x, btm), 2f) }
        for (j in 1..4) { val y = t + (btm - t) * j / 4; drawLine(color.copy(alpha = 0.5f), Offset(l, y), Offset(r, y), 1.5f) }
        val fr = (btm - t) / 4
        listOf(1 to 1, 2 to 2, 4 to 0).forEach { (s, f) -> drawCircle(color, 6.5f, Offset(l + (r - l) * s / 5, t + fr * (f + 0.5f))) }
    }
}

@Composable
private fun TransposeArt(color: Color) {
    Canvas(Modifier.size(64.dp)) {
        for (i in 0 until 5) { val y = size.height * (0.25f + i * 0.12f); drawLine(color.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), 1.5f) }
        drawOval(color, Offset(size.width * 0.12f, size.height * 0.55f), Size(16f, 12f))
        drawOval(color, Offset(size.width * 0.62f, size.height * 0.31f), Size(16f, 12f))
        drawLine(color, Offset(size.width * 0.35f, size.height * 0.62f), Offset(size.width * 0.58f, size.height * 0.40f), 3f)
        drawLine(color, Offset(size.width * 0.58f, size.height * 0.40f), Offset(size.width * 0.50f, size.height * 0.41f), 3f)
        drawLine(color, Offset(size.width * 0.58f, size.height * 0.40f), Offset(size.width * 0.57f, size.height * 0.48f), 3f)
    }
}

@Composable
private fun FieldsArt(color: Color) {
    Canvas(Modifier.size(64.dp)) {
        val r = size.minDimension * 0.3f
        drawCircle(color.copy(alpha = 0.18f), r, Offset(size.width * 0.38f, size.height / 2))
        drawCircle(color.copy(alpha = 0.18f), r, Offset(size.width * 0.62f, size.height / 2))
        drawCircle(color, r, Offset(size.width * 0.38f, size.height / 2), style = Stroke(2.5f))
        drawCircle(color, r, Offset(size.width * 0.62f, size.height / 2), style = Stroke(2.5f))
    }
}
