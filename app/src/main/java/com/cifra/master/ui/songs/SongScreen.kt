package com.cifra.master.ui.songs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.music.CapoOption
import com.cifra.master.music.Chord
import com.cifra.master.music.Key
import com.cifra.master.music.KeyMode
import com.cifra.master.music.Voicing
import com.cifra.master.music.VoicingGenerator
import com.cifra.master.ui.components.ChordDiagram
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.Tag
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.components.appViewModel
import com.cifra.master.ui.components.difficultyColor
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.SheetMono
import com.cifra.master.ui.theme.SmallCaps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongScreen(nav: NavHostController, songId: Long) {
    val vm = appViewModel(key = "song$songId") { SongViewModel(it, songId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val missing by vm.missing.collectAsStateWithLifecycle()
    val b = CifraTheme.brand
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var fontSize by rememberSaveable { mutableIntStateOf(16) }
    var tappedChord by remember { mutableStateOf<Chord?>(null) }
    var showCapo by remember { mutableStateOf(false) }
    var showKeyPicker by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }

    if (missing && ui == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    val u = ui ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(u.song.title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    if (u.song.artist.isNotBlank()) Text(u.song.artist, style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            actions = {
                IconButton(onClick = { vm.toggleFavorite() }) {
                    if (u.song.favorite) Icon(Icons.Filled.Favorite, "Desfavoritar", tint = b.copper) else Icon(Icons.Outlined.FavoriteBorder, "Favoritar")
                }
                IconButton(onClick = { nav.navigate(Routes.stage(songId)) }) { Icon(Icons.Outlined.Fullscreen, "Modo palco") }
                IconButton(onClick = { nav.navigate(Routes.export(songId)) }) { Icon(Icons.Outlined.FileDownload, "Exportar") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Mais opções") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Renomear") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }, onClick = { menu = false; showRename = true })
                        DropdownMenuItem(text = { Text("Excluir música") }, leadingIcon = { Icon(Icons.Outlined.Delete, null) }, onClick = { menu = false; confirmDelete = true })
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f)),
        )

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
            Column(Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally).padding(horizontal = 16.dp)) {
                KeyPanel(
                    u = u,
                    onPickOriginal = { showKeyPicker = true },
                    onConfirmDetected = { vm.confirmDetectedKey() },
                    onTarget = { vm.setTargetKey(it) },
                    onShift = { vm.shift(it) },
                    onReset = { vm.resetKey() },
                    onCapo = { vm.computeCapoOptions(); showCapo = true },
                    onCapoEnabled = { vm.setCapoEnabled(it) },
                )
                Spacer(Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Cifra", "Editar").forEachIndexed { i, label ->
                        SegmentedButton(selected = tab == i, onClick = { tab = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (u.suspiciousCount > 0) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(b.copper.copy(alpha = 0.12f)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Info, null, tint = b.copper)
                        Spacer(Modifier.width(8.dp))
                        Text("${u.suspiciousCount} cifra(s) não reconhecida(s) estão sublinhadas. Corrija-as na aba Editar.", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (tab == 0) {
                Row(Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally).fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Toque num acorde para ver o diagrama", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = { fontSize = (fontSize - 1).coerceAtLeast(10) }) { Icon(Icons.Outlined.TextDecrease, "Diminuir fonte") }
                    IconButton(onClick = { fontSize = (fontSize + 1).coerceAtMost(30) }) { Icon(Icons.Outlined.TextIncrease, "Aumentar fonte") }
                }
                PaperCard(Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally).fillMaxWidth().padding(horizontal = 12.dp)) {
                    Box(Modifier.horizontalScroll(rememberScrollState())) {
                        SheetView(
                            lines = u.lines,
                            colors = SheetColors(MaterialTheme.colorScheme.onSurface, b.chord, b.section, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.error),
                            fontSize = fontSize.sp,
                            onChordTap = { tappedChord = it },
                        )
                    }
                }
            } else {
                Editor(u.song.content, onChange = { vm.updateContent(it) }, modifier = Modifier.widthIn(max = 900.dp).align(Alignment.CenterHorizontally))
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    tappedChord?.let { chord ->
        ChordPeekSheet(chord, onDismiss = { tappedChord = null }, onOpen = { tappedChord = null; nav.navigate(Routes.chord(chord.canonicalSymbol)) })
    }
    if (showCapo) CapoSheet(vm, u, onDismiss = { showCapo = false })
    if (showKeyPicker) KeyPickerDialog(u.originalKey, onDismiss = { showKeyPicker = false }, onPick = { vm.setOriginalKey(it); showKeyPicker = false })
    if (showRename) RenameDialog(u.song.title, u.song.artist, onDismiss = { showRename = false }) { t, a -> vm.rename(t, a); showRename = false }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Excluir música?") },
        text = { Text("\"${u.song.title}\" será removida da biblioteca. Esta ação não pode ser desfeita.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete { nav.popBackStack() } }) { Text("Excluir", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyPanel(
    u: SongUi,
    onPickOriginal: () -> Unit,
    onConfirmDetected: () -> Unit,
    onTarget: (Int) -> Unit,
    onShift: (Int) -> Unit,
    onReset: () -> Unit,
    onCapo: () -> Unit,
    onCapoEnabled: (Boolean) -> Unit,
) {
    val b = CifraTheme.brand
    PaperCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TOM ORIGINAL", style = SmallCaps, color = b.section)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(u.originalKey.symbol, style = MaterialTheme.typography.headlineMedium, color = b.chord, modifier = Modifier.clickable(onClick = onPickOriginal))
                    Spacer(Modifier.width(8.dp))
                    Text("(${u.originalKey.ptName})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!u.song.keyConfirmed) {
                    val conf = ((u.keyDetected?.confidence ?: 0.0) * 100).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sugestão automática${if (conf > 0) " · $conf%" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onConfirmDetected) { Text("Confirmar") }
                        TextButton(onClick = onPickOriginal) { Text("Corrigir") }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("TOM ATUAL", style = SmallCaps, color = b.section)
                Text(u.soundingKey.symbol, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
                val semis = u.plan.semitones.let { if (it > 6) it - 12 else it }
                Text(if (semis == 0) "sem transposição" else "${if (semis > 0) "+" else ""}$semis semitom(ns)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onShift(-1) }) { Icon(Icons.Outlined.Remove, "Meio tom abaixo") }
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SongViewModel.keyOptions(u.originalKey.mode)) { k ->
                    val sel = k.tonic.pc == u.soundingKey.tonic.pc
                    val isOrig = k.tonic.pc == u.originalKey.tonic.pc
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                            .border(if (isOrig) 1.6.dp else 0.8.dp, if (isOrig) b.gold else b.gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { onTarget(k.tonic.pc) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(SongViewModel.keyLabel(k), style = MaterialTheme.typography.titleMedium, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                        Text(k.tonic.letter.ptName + when (k.tonic.accidental) { 1 -> "#"; -1 -> "b"; else -> "" }, style = MaterialTheme.typography.labelSmall,
                            color = if (sel) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = { onShift(1) }) { Icon(Icons.Outlined.Add, "Meio tom acima") }
        }
        if (u.plan.semitones != 0) TextButton(onClick = onReset) { Text("Voltar ao tom original") }
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onCapo,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = b.gold, contentColor = MaterialTheme.colorScheme.onTertiary),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, null)
            Spacer(Modifier.width(8.dp))
            Text("SIMPLIFICAR COM CAPO", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp))
        }
        if (u.song.capo > 0) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(b.gold.copy(alpha = 0.12f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Capotraste na ${u.song.capo}ª casa", style = MaterialTheme.typography.titleSmall)
                    if (u.capoActive) {
                        Text("Tom real: ${u.soundingKey.symbol}  ·  Formas tocadas: ${u.shapeKey.symbol}", style = MaterialTheme.typography.bodySmall)
                        Text("As cifras abaixo são as formas que você executa; o resultado sonoro continua em ${u.soundingKey.symbol}.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Simplificação desativada: mostrando as cifras reais", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(checked = u.capoActive, onCheckedChange = onCapoEnabled)
            }
        }
    }
}

@Composable
private fun Editor(content: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val b = CifraTheme.brand
    var value by remember { mutableStateOf(TextFieldValue(content)) }
    val transformation = remember(b) { ChordHighlightTransformation(b.chord, b.section, androidx.compose.ui.graphics.Color(0xFFB3261E)) }
    var insert by remember { mutableStateOf(false) }
    Column(modifier.padding(horizontal = 12.dp)) {
        Text(
            "Edite a cifra no tom original. Os acordes ficam na linha de cima, alinhados com espaços sobre a sílaba. A transposição e o capotraste são aplicados automaticamente.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { insert = true }) { Text("Inserir acorde") }
            OutlinedButton(onClick = {
                val sel = value.selection.start
                val newText = value.text.substring(0, sel) + "[Refrão]\n" + value.text.substring(sel)
                value = TextFieldValue(newText, TextRange(sel + 9)); onChange(newText)
            }) { Text("Inserir seção") }
        }
        Spacer(Modifier.height(8.dp))
        PaperCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
            Box(Modifier.horizontalScroll(rememberScrollState())) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it; onChange(it.text) },
                    textStyle = TextStyle(fontFamily = SheetMono, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface),
                    visualTransformation = transformation,
                    cursorBrush = SolidColor(b.gold),
                    modifier = Modifier.widthIn(min = 320.dp).heightIn(min = 400.dp),
                )
            }
        }
    }
    if (insert) {
        var chordText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { insert = false },
            title = { Text("Inserir acorde") },
            text = {
                Column {
                    Text("O acorde será posicionado na linha de cifras acima do cursor, na mesma coluna.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(chordText, { chordText = it }, singleLine = true, label = { Text("Cifra (ex.: Em7)") }, textStyle = TextStyle(fontFamily = SheetMono))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newText = insertChordAboveCursor(value.text, value.selection.start, chordText.trim())
                    value = TextFieldValue(newText, value.selection); onChange(newText); insert = false
                }, enabled = com.cifra.master.music.ChordParser.parse(chordText.trim()) != null) { Text("Inserir") }
            },
            dismissButton = { TextButton(onClick = { insert = false }) { Text("Cancelar") } },
        )
    }
}

/** Insere a cifra na linha de acordes acima da linha do cursor (criando-a se não existir), na coluna do cursor. */
internal fun insertChordAboveCursor(text: String, cursor: Int, chord: String): String {
    val lines = text.split('\n').toMutableList()
    var pos = 0
    var lineIdx = 0
    for ((i, l) in lines.withIndex()) {
        if (cursor <= pos + l.length) { lineIdx = i; break }
        pos += l.length + 1
        lineIdx = i
    }
    val col = (cursor - pos).coerceAtLeast(0)
    val above = lines.getOrNull(lineIdx - 1)
    val aboveIsChords = above != null && com.cifra.master.music.SheetParser.parseLine(above).kind == com.cifra.master.music.LineKind.CHORDS
    val target = if (aboveIsChords) StringBuilder(above!!) else StringBuilder()
    while (target.length < col) target.append(' ')
    val end = (col + chord.length).coerceAtMost(target.length)
    // sobrescreve espaços; se houver outro acorde, insere após ele
    if (target.substring(col, end).isBlank()) target.replace(col, end, chord) else target.append(" ").append(chord)
    if (aboveIsChords) lines[lineIdx - 1] = target.toString().trimEnd() else lines.add(lineIdx, target.toString().trimEnd())
    return lines.joinToString("\n")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordPeekSheet(chord: Chord, onDismiss: () -> Unit, onOpen: () -> Unit) {
    val c = appContainer()
    val settings by c.settings.state.collectAsStateWithLifecycle()
    val v by produceState<Voicing?>(null, chord.soundKey) { value = withContext(Dispatchers.Default) { VoicingGenerator.easiest(chord, settings.tuning) } }
    val b = CifraTheme.brand
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(chord.symbol, fontFamily = SheetMono, style = MaterialTheme.typography.displaySmall, color = b.chord)
            Text(chord.ptName.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text(chord.notes.joinToString("  ") { it.symbol }, style = MaterialTheme.typography.titleSmall, color = b.section)
            Box(Modifier.width(220.dp).padding(vertical = 8.dp)) {
                v?.let { ChordDiagram(it, settings.tuning, leftHanded = settings.leftHanded, onStringTap = { s -> it.midi[s]?.let { m -> c.player.note(m) } }) }
            }
            v?.let { Tag(it.difficulty.ptName, difficultyColor(it.difficulty.level)) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { v?.let { c.player.strum(it) } }) { Text("Ouvir") }
                OutlinedButton(onClick = onOpen) { Text("Ver todas as posições") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CapoSheet(vm: SongViewModel, u: SongUi, onDismiss: () -> Unit) {
    val options by vm.capoOptions.collectAsStateWithLifecycle()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
            Text("Simplificar com capotraste", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Analisei todas as casas comparando dificuldade de cada acorde, pestanas, acordes abertos e quantas vezes cada um aparece. O tom real da música (${u.soundingKey.symbol}) não muda.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            val list = options
            if (list == null) {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                val base = list.first { it.capo == 0 }
                val best = list.first()
                if (best.capo == 0 || best.improvement < 0.12) {
                    Text("A música já está em formas simples sem capotraste. Ainda assim, veja as alternativas:", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
                }
                list.take(6).forEachIndexed { i, opt ->
                    CapoOptionCard(opt, recommended = i == 0 && opt.capo > 0 && opt.improvement >= 0.12, current = u.song.capo == opt.capo && u.capoActive, base = base) {
                        vm.applyCapo(opt.capo); onDismiss()
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (u.song.capo > 0) TextButton(onClick = { vm.applyCapo(0); onDismiss() }) { Text("Remover capotraste") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CapoOptionCard(opt: CapoOption, recommended: Boolean, current: Boolean, base: CapoOption, onClick: () -> Unit) {
    val b = CifraTheme.brand
    PaperCard(Modifier.fillMaxWidth(), onClick = onClick, highlight = recommended || current) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(opt.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (recommended) Tag("Recomendado", b.gold)
            if (current) Tag("Em uso", b.chord)
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column { Text("Tom real", style = MaterialTheme.typography.labelSmall, color = b.section); Text(opt.soundingKey.symbol, style = MaterialTheme.typography.titleMedium) }
            Column { Text("Capotraste", style = MaterialTheme.typography.labelSmall, color = b.section); Text(if (opt.capo == 0) "—" else "Casa ${opt.capo}", style = MaterialTheme.typography.titleMedium) }
            Column { Text("Tom das formas", style = MaterialTheme.typography.labelSmall, color = b.section); Text(opt.shapeKey.symbol, style = MaterialTheme.typography.titleMedium) }
        }
        Spacer(Modifier.height(6.dp))
        Text("Formas utilizadas:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            opt.shapes.forEach { s -> Text(s.symbol, fontFamily = SheetMono, color = b.chord, style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(b.gold.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 2.dp)) }
        }
        Spacer(Modifier.height(6.dp))
        val pct = (opt.improvement * 100).toInt()
        Text(
            "${opt.openChords} de ${opt.distinctChords} acordes abertos · ${opt.barreChords} com pestana" +
                if (opt.capo > 0 && pct > 0) " · $pct% mais fácil que sem capo" else if (opt.capo > 0 && opt.cost > base.cost) " · mais difícil que sem capo" else "",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyPickerDialog(current: Key, onDismiss: () -> Unit, onPick: (Key) -> Unit) {
    var mode by remember { mutableStateOf(current.mode) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tom original da música") },
        text = {
            Column {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(KeyMode.MAJOR to "Maior", KeyMode.MINOR to "Menor").forEachIndexed { i, (m, l) ->
                        SegmentedButton(selected = mode == m, onClick = { mode = m }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SongViewModel.keyOptions(mode).forEach { k ->
                        val sel = k.tonic.pc == current.tonic.pc && k.mode == current.mode
                        Box(
                            Modifier.size(56.dp, 44.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onPick(k) },
                            contentAlignment = Alignment.Center,
                        ) { Text(k.symbol, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

@Composable
private fun RenameDialog(title: String, artist: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var t by remember { mutableStateOf(title) }
    var a by remember { mutableStateOf(artist) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dados da música") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(t, { t = it }, label = { Text("Título") }, singleLine = true)
                OutlinedTextField(a, { a = it }, label = { Text("Artista") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(t, a) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
