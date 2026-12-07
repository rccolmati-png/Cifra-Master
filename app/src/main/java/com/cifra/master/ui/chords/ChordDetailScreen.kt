package com.cifra.master.ui.chords

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.music.Chord
import com.cifra.master.music.ChordParser
import com.cifra.master.music.ChordSearch
import com.cifra.master.music.Tuning
import com.cifra.master.music.Voicing
import com.cifra.master.music.VoicingGenerator
import com.cifra.master.ui.components.ChordDiagram
import com.cifra.master.ui.components.SectionTitle
import com.cifra.master.ui.components.Tag
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.components.difficultyColor
import com.cifra.master.ui.components.display
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.SheetMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ChordDetailScreen(nav: NavHostController, symbol: String) {
    val c = appContainer()
    val context = LocalContext.current
    val settings by c.settings.state.collectAsStateWithLifecycle()
    val chord = remember(symbol) { ChordParser.parse(symbol) }
    val scope = rememberCoroutineScope()
    val b = CifraTheme.brand

    if (chord == null) {
        Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Acorde não reconhecido: $symbol", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { nav.popBackStack() }) { Text("Voltar") }
        }
        return
    }
    val tuning = settings.tuning
    val voicings by produceState<List<Voicing>?>(null, chord.soundKey, tuning.id) {
        value = withContext(Dispatchers.Default) { VoicingGenerator.generate(chord, tuning, limit = 16) }
    }
    val isFav by c.chords.isFavorite(chord.canonicalSymbol).collectAsStateWithLifecycle(initialValue = false)
    LaunchedEffect(chord.canonicalSymbol) { c.chords.recordView(chord) }

    val title = chord.display(settings.notation)
    val diagramLayer = rememberGraphicsLayer()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title, fontFamily = SheetMono, color = b.chord) },
            navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            actions = {
                IconButton(onClick = { scope.launch { c.chords.toggleFavorite(chord.canonicalSymbol, isFav) } }) {
                    if (isFav) Icon(Icons.Filled.Star, "Remover dos favoritos", tint = b.gold) else Icon(Icons.Outlined.StarBorder, "Favoritar")
                }
                IconButton(onClick = {
                    scope.launch {
                        val bmp = diagramLayer.toImageBitmap().asAndroidBitmap()
                        val f = File(context.cacheDir, "exports").apply { mkdirs() }.let { File(it, "acorde-${chord.canonicalSymbol.replace("/", "_").replace("#", "s")}.png") }
                        withContext(Dispatchers.IO) { FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
                        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                            .putExtra(Intent.EXTRA_TEXT, "${chord.symbol} — ${chord.ptName} (Cifra Master)").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(send, "Compartilhar diagrama"))
                    }
                }) { Icon(Icons.Outlined.Share, "Compartilhar diagrama") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f)),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(chord.ptName.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                val eq = remember(chord) { ChordSearch.equivalentNames(chord) }
                if (eq.isNotEmpty()) Text("Também escrito: " + eq.take(4).joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                // Notas da formação
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chord.notesWithDegrees.forEach { (n, tone) ->
                        Column(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                                .border(0.8.dp, b.gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable { c.player.note(48 + n.pc + if (n.pc < 4) 12 else 0) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(n.symbol, style = MaterialTheme.typography.titleLarge, color = b.chord)
                            Text(tone.label, style = MaterialTheme.typography.labelSmall, color = b.section)
                        }
                    }
                    chord.bass?.let { bass ->
                        if (bass.pc !in chord.pitchClasses) Column(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                                .border(0.8.dp, b.copper, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(bass.symbol, style = MaterialTheme.typography.titleLarge, color = b.copper)
                            Text("baixo", style = MaterialTheme.typography.labelSmall, color = b.section)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            TuningChip(tuning) { t -> c.settings.update { it.copy(tuningId = t.id) } }

            val list = voicings
            if (list == null) {
                Box(Modifier.height(380.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (list.isEmpty()) {
                Text(
                    "Não há posição tocável deste acorde nesta afinação dentro de uma extensão de mão de 4 casas. Experimente outra afinação ou uma inversão.",
                    Modifier.padding(24.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                val pager = rememberPagerState(pageCount = { list.size })
                Row(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }, enabled = pager.currentPage > 0) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Posição anterior", Modifier.size(36.dp))
                    }
                    HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { page ->
                        var scale by remember { mutableFloatStateOf(1f) }
                        val tState = rememberTransformableState { zoom, _, _ -> scale = (scale * zoom).coerceIn(1f, 2.5f) }
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                                .then(
                                    if (page == pager.currentPage) Modifier.drawWithContent {
                                        diagramLayer.record { this@drawWithContent.drawContent() }
                                        drawLayer(diagramLayer)
                                    } else Modifier,
                                )
                                .transformable(tState)
                                .graphicsLayer { scaleX = scale; scaleY = scale },
                        ) {
                            ChordDiagram(
                                voicing = list[page], tuning = tuning, leftHanded = settings.leftHanded,
                                showNoteNames = settings.showNoteNames,
                                modifier = Modifier.fillMaxWidth(),
                                onStringTap = { s -> list[page].midi[s]?.let { c.player.note(it) } },
                            )
                        }
                    }
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(list.size - 1)) } }, enabled = pager.currentPage < list.size - 1) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próxima posição", Modifier.size(36.dp))
                    }
                }
                val v = list[pager.currentPage]
                AnimatedContent(targetState = pager.currentPage, label = "pos") { idx ->
                    val cur = list[idx]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Posição ${idx + 1} de ${list.size}${if (idx == 0) " · mais fácil" else ""}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tag(cur.difficulty.ptName, difficultyColor(cur.difficulty.level))
                            Tag(cur.regionLabel, b.chord)
                            if (cur.barre != null) Tag("Pestana", b.copper)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                // indicador de páginas
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    list.indices.forEach { i ->
                        Box(Modifier.size(if (i == pager.currentPage) 9.dp else 6.dp).clip(RoundedCornerShape(50)).background(if (i == pager.currentPage) b.gold else b.gold.copy(alpha = 0.3f)))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { c.player.strum(v) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                        Icon(Icons.Outlined.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Tocar")
                    }
                    OutlinedButton(onClick = { c.player.arpeggio(v) }) {
                        Icon(Icons.Outlined.GraphicEq, null); Spacer(Modifier.width(6.dp)); Text("Arpejo")
                    }
                }
                Text("Toque numa corda do diagrama para ouvi-la. Deslize para os lados para ver outras posições; use dois dedos para ampliar.",
                    Modifier.widthIn(max = 520.dp).padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
                    SectionTitle("Digitação sugerida")
                    InfoLine("Casas", v.frets.joinToString("  ") { if (it < 0) "x" else it.toString() })
                    InfoLine("Dedos", v.fingeringString.replace(" ", "  ") + "   (1 indicador · 2 médio · 3 anelar · 4 mínimo)")
                    InfoLine("Notas tocadas", v.notes(tuning).mapNotNull { it?.symbol }.joinToString("  "))
                    InfoLine("Cordas", "${v.playedStrings} tocadas, ${6 - v.playedStrings} abafadas, ${v.frets.count { it == 0 }} soltas")
                }
            }

            val inv = remember(chord) { if (chord.bass == null) ChordSearch.inversions(chord) else emptyList() }
            if (inv.isNotEmpty()) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
                    SectionTitle("Inversões (baixo invertido)")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf(Chord(chord.root, chord.quality)) + inv).forEach { ic ->
                            val sel = ic.canonicalSymbol == chord.canonicalSymbol
                            Text(
                                ic.display(settings.notation),
                                Modifier.clip(RoundedCornerShape(50)).background(if (sel) b.gold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                                    .border(0.8.dp, b.gold.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .clickable(enabled = !sel) { nav.navigate(Routes.chord(ic.canonicalSymbol)) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                fontFamily = SheetMono, color = b.chord,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, Modifier.width(110.dp), style = MaterialTheme.typography.labelLarge, color = CifraTheme.brand.section)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = SheetMono)
    }
}

@Composable
fun TuningChip(tuning: Tuning, onSelect: (Tuning) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(50)).clickable { open = true }.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Tune, null, tint = CifraTheme.brand.gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Afinação: ${tuning.ptName}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Tuning.ALL.forEach { t ->
                DropdownMenuItem(text = { Text(t.ptName) }, onClick = { onSelect(t); open = false })
            }
        }
    }
}
