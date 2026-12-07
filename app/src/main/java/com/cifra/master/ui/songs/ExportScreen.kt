package com.cifra.master.ui.songs

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.export.ExportContent
import com.cifra.master.export.ExportFormat
import com.cifra.master.export.ExportStyle
import com.cifra.master.export.OriginalStyleRenderer
import com.cifra.master.export.SheetInfo
import com.cifra.master.importer.SongImporter
import com.cifra.master.music.ChordParser
import com.cifra.master.music.LineKind
import com.cifra.master.music.SheetParser
import com.cifra.master.music.layout.ChordBox
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.components.appViewModel
import com.cifra.master.ui.theme.CifraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(nav: NavHostController, songId: Long) {
    val c = appContainer()
    val vm = appViewModel(key = "song$songId") { SongViewModel(it, songId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val b = CifraTheme.brand

    val u = ui ?: run { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    val hasOriginal = !u.song.sourcePages.isNullOrBlank() && !u.song.overlayJson.isNullOrBlank() &&
        u.song.sourcePages!!.lines().all { File(it).exists() }
    var style by remember { mutableStateOf(if (hasOriginal) ExportStyle.ORIGINAL else ExportStyle.CIFRA_MASTER) }
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var preview by remember { mutableStateOf<List<Bitmap>?>(null) }
    var content by remember { mutableStateOf<ExportContent?>(null) }
    var busy by remember { mutableStateOf(false) }

    val structureChanged = u.song.importedContent != null && u.song.importedContent!!.lines().size != u.song.content.lines().size

    val info = SheetInfo(
        title = u.song.title,
        artist = u.song.artist,
        originalKeyLabel = "${u.originalKey.symbol} (${u.originalKey.ptName})",
        currentKeyLabel = "${u.soundingKey.symbol} (${u.soundingKey.ptName})",
        capoLabel = if (u.capoActive) "Casa ${u.plan.capo} · formas de ${u.shapeKey.symbol} · soa em ${u.soundingKey.symbol}" else null,
    )

    LaunchedEffect(style, u.displayText) {
        preview = null
        val ct = withContext(Dispatchers.Default) {
            if (style == ExportStyle.ORIGINAL && hasOriginal) {
                val (boxes, _) = SongImporter.overlayFromJson(u.song.overlayJson)
                val current = SheetParser.parse(u.song.content, lenient = true)
                val pages = OriginalStyleRenderer().render(
                    u.song.sourcePages!!.lines(), boxes,
                    replacement = { box -> replacementFor(box, current, u) },
                    badge = buildString {
                        append("Tom: ${u.soundingKey.symbol}")
                        if (u.capoActive) append("  ·  Capo ${u.plan.capo} (formas de ${u.shapeKey.symbol})")
                    },
                )
                ExportContent.Images(pages)
            } else {
                ExportContent.Layout(SheetParser.parse(u.displayText, lenient = true), info)
            }
        }
        content = ct
        preview = c.exporter.preview(ct)
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(format.mime)) { uri ->
        val ct = content
        if (uri != null && ct != null) scope.launch {
            busy = true
            runCatching { c.exporter.saveTo(context.contentResolver, uri, ct, format) }
                .onSuccess { snackbar.showSnackbar("Arquivo salvo.") }
                .onFailure { snackbar.showSnackbar("Não foi possível salvar: ${it.message}") }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Exportar") },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f)),
            )
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    PaperCard(Modifier.fillMaxWidth()) {
                        Text("Estilo", style = MaterialTheme.typography.titleMedium)
                        StyleOption(ExportStyle.ORIGINAL, style, hasOriginal,
                            if (hasOriginal) "Mantém a página importada (fonte, cores e diagramação) e troca apenas as cifras." else "Disponível para músicas importadas de PDF ou imagem.") { style = it }
                        StyleOption(ExportStyle.CIFRA_MASTER, style, true, "Folha limpa e profissional, com tons, capotraste e seções destacadas.") { style = it }
                        if (style == ExportStyle.ORIGINAL && structureChanged) {
                            Text("Você alterou linhas da música depois da importação. Cifras novas ou movidas podem não aparecer no estilo original; nesse caso, prefira o layout Cifra Master.",
                                style = MaterialTheme.typography.bodySmall, color = b.copper, modifier = Modifier.padding(top = 6.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Formato", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportFormat.entries.forEach { f -> FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) }) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Pré-visualização", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    val pages = preview
                    if (pages == null) {
                        Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        val pager = rememberPagerState(pageCount = { pages.size })
                        HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = 12.dp) { i ->
                            val bmp = pages[i]
                            Image(
                                bmp.asImageBitmap(), "Página ${i + 1}",
                                Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height).border(0.8.dp, b.gold.copy(alpha = 0.5f)),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        Text("Página ${pager.currentPage + 1} de ${pages.size}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterHorizontally).padding(6.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                val ct = content ?: return@Button
                                scope.launch {
                                    busy = true
                                    runCatching { c.exporter.export(ct, format, u.song.title + " - " + u.soundingKey.symbol) }
                                        .onSuccess { files -> context.startActivity(c.exporter.shareIntent(files, format)) }
                                        .onFailure { snackbar.showSnackbar("Erro ao gerar arquivo: ${it.message}") }
                                    busy = false
                                }
                            },
                            enabled = content != null && !busy, modifier = Modifier.weight(1f).height(50.dp),
                        ) { Icon(Icons.Outlined.Share, null); Spacer(Modifier.width(6.dp)); Text("Compartilhar") }
                        OutlinedButton(
                            onClick = { saveLauncher.launch("${u.song.title} - ${u.soundingKey.symbol}.${format.extension}") },
                            enabled = content != null && !busy, modifier = Modifier.weight(1f).height(50.dp),
                        ) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text("Salvar") }
                    }
                    if (format != ExportFormat.PDF && (preview?.size ?: 0) > 1) {
                        Text("Imagens com várias páginas: ao compartilhar, cada página vira um arquivo; ao salvar, as páginas são unidas em uma imagem longa.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    }
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
        if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center))
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun StyleOption(value: ExportStyle, selected: ExportStyle, enabled: Boolean, description: String, onSelect: (ExportStyle) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        RadioButton(selected = value == selected, onClick = { onSelect(value) }, enabled = enabled)
        Column {
            Text(value.label, style = MaterialTheme.typography.bodyLarge, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Nova cifra para uma caixa da imagem original: usa a correção do usuário se a linha ainda existir. */
private fun replacementFor(box: ChordBox, current: List<com.cifra.master.music.SheetLine>, u: SongUi): String? {
    val line = current.getOrNull(box.lineIndex)
    val chord = if (line != null && line.kind == LineKind.CHORDS) {
        line.segments.filter { it.chord != null }.minByOrNull { kotlin.math.abs(it.start - box.column) }
            ?.takeIf { kotlin.math.abs(it.start - box.column) <= 2 }?.chord
    } else null
    val base = chord ?: ChordParser.parseLenient(box.text) ?: return null
    return u.plan.applyChord(base).symbol
}
