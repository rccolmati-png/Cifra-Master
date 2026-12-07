package com.cifra.master.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.data.ChordNotation
import com.cifra.master.music.HarmonicFieldCalculator
import com.cifra.master.music.NoteName
import com.cifra.master.music.ScaleType
import com.cifra.master.music.Tuning
import com.cifra.master.music.VoicingGenerator
import com.cifra.master.music.audio.PitchMath
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.SectionTitle
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.Palette
import com.cifra.master.ui.theme.SheetMono
import com.cifra.master.ui.theme.ThemeMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToolScaffold(title: String, nav: NavHostController, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f)),
        )
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) { content(); Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
fun ToolsScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
            Spacer(Modifier.height(12.dp))
            Text("Ferramentas", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            ToolRow(Icons.Outlined.Mic, "Afinador cromático", "Afine violão e guitarra pelo microfone, em várias afinações.") { nav.navigate(Routes.TUNER) }
            ToolRow(Icons.Outlined.Timer, "Metrônomo", "BPM, compassos, subdivisões e tap tempo.") { nav.navigate(Routes.METRONOME) }
            ToolRow(Icons.AutoMirrored.Outlined.MenuBook, "Teoria musical", "Acordes, intervalos, escalas, campos, progressões e ciclo das quintas.") { nav.navigate(Routes.THEORY) }
            ToolRow(Icons.Outlined.Settings, "Configurações", "Afinação, modo canhoto, notação, tema e som.") { nav.navigate(Routes.SETTINGS) }
        }
    }
}

@Composable
private fun ToolRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    PaperCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = CifraTheme.brand.gold, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/* ------------------------------ Afinador ------------------------------ */

@Composable
fun TunerScreen(nav: NavHostController) {
    val c = appContainer()
    val context = LocalContext.current
    val settings by c.settings.state.collectAsStateWithLifecycle()
    val reading by c.tuner.reading.collectAsStateWithLifecycle()
    val running by c.tuner.running.collectAsStateWithLifecycle()
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) c.tuner.start(settings.tuning, settings.a4.toDouble())
    }
    DisposableEffect(granted, settings.tuningId, settings.a4) {
        if (granted) c.tuner.start(settings.tuning, settings.a4.toDouble())
        onDispose { c.tuner.stop() }
    }
    val b = CifraTheme.brand
    ToolScaffold("Afinador", nav) {
        if (!granted) {
            PaperCard(Modifier.fillMaxWidth()) {
                Text("O afinador usa o microfone para ouvir a corda. Nada é gravado ou enviado.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Button(onClick = { permission.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Permitir microfone") }
            }
            Spacer(Modifier.height(12.dp))
        }
        val cents = (reading?.centsToTarget ?: reading?.cents ?: 0.0).coerceIn(-50.0, 50.0)
        val inTune = reading != null && abs(cents) < 5
        val needle by animateFloatAsState(cents.toFloat(), spring(dampingRatio = 0.6f, stiffness = 120f), label = "needle")
        val ring by animateColorAsState(if (inTune) Palette.MossLight else b.gold, label = "ring")
        PaperCard(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.6f)) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height * 0.92f)
                    val r = size.height * 0.8f
                    for (i in -50..50 step 5) {
                        val ang = (-90 + i * 1.5) * PI / 180
                        val len = if (i % 25 == 0) 0.14f else if (i % 10 == 0) 0.09f else 0.05f
                        val col = if (abs(i) <= 5) Palette.MossLight else b.ink.copy(alpha = 0.5f)
                        drawLine(col, Offset(center.x + (r * cos(ang)).toFloat(), center.y + (r * sin(ang)).toFloat()),
                            Offset(center.x + (r * (1 - len) * cos(ang)).toFloat(), center.y + (r * (1 - len) * sin(ang)).toFloat()), strokeWidth = if (i % 25 == 0) 4f else 2f)
                    }
                    drawArc(ring, 180f + 15f, 150f, false, topLeft = Offset(center.x - r * 1.04f, center.y - r * 1.04f),
                        size = androidx.compose.ui.geometry.Size(r * 2.08f, r * 2.08f), style = Stroke(3f))
                    val ang = (-90 + needle * 1.5) * PI / 180
                    drawLine(if (inTune) Palette.MossLight else b.copper, center, Offset(center.x + (r * 0.92f * cos(ang)).toFloat(), center.y + (r * 0.92f * sin(ang)).toFloat()), strokeWidth = 6f, cap = StrokeCap.Round)
                    drawCircle(b.ink, 10f, center)
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val r = reading
                Text(r?.noteLabel ?: "—", style = MaterialTheme.typography.displayLarge, color = if (inTune) Palette.MossLight else b.chord)
                Text(
                    if (r == null) (if (running) "Toque uma corda…" else "Aguardando microfone")
                    else "%.1f Hz · %+.0f cents".format(r.freq, r.centsToTarget ?: r.cents),
                    style = MaterialTheme.typography.titleMedium,
                )
                r?.targetLabel?.let { t ->
                    val dir = when {
                        inTune -> "Afinada!"
                        (r.centsToTarget ?: 0.0) < 0 -> "Aperte um pouco (está baixa)"
                        else -> "Afrouxe um pouco (está alta)"
                    }
                    Text("Corda alvo: $t · $dir", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle("Cordas · ${settings.tuning.ptName}")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            settings.tuning.openMidi.forEachIndexed { i, m ->
                val active = reading?.targetString == i
                Column(
                    Modifier.clip(RoundedCornerShape(50)).background(if (active) b.gold.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface)
                        .border(1.dp, if (active) b.gold else b.gold.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .clickable { c.player.referenceTone(m) }.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(PitchMath.noteLabel(m), style = MaterialTheme.typography.titleSmall)
                    Text("${6 - i}ª", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("Toque numa corda acima para ouvir a nota de referência.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(8.dp))
        TuningSelector(settings.tuning) { t -> c.settings.update { it.copy(tuningId = t.id) } }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Lá de referência: ${settings.a4} Hz", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { c.settings.update { it.copy(a4 = (it.a4 - 1).coerceAtLeast(430)) } }) { Text("−", style = MaterialTheme.typography.titleLarge) }
            IconButton(onClick = { c.settings.update { it.copy(a4 = (it.a4 + 1).coerceAtMost(450)) } }) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TuningSelector(current: Tuning, onSelect: (Tuning) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tuning.ALL.forEach { t -> FilterChip(selected = t.id == current.id, onClick = { onSelect(t) }, label = { Text(t.ptName) }) }
    }
}

/* ------------------------------ Metrônomo ------------------------------ */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetronomeScreen(nav: NavHostController) {
    val c = appContainer()
    val st by c.metronome.state.collectAsStateWithLifecycle()
    val taps = remember { mutableStateListOf<Long>() }
    var lastTap by remember { mutableLongStateOf(0L) }
    val b = CifraTheme.brand
    DisposableEffect(Unit) { onDispose { c.metronome.stop() } }
    ToolScaffold("Metrônomo", nav) {
        PaperCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${st.bpm}", style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp), color = b.chord)
                Text("BPM · ${tempoName(st.bpm)}", style = MaterialTheme.typography.titleMedium, color = b.section)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    (0 until st.beatsPerBar).forEach { i ->
                        val active = st.running && st.currentBeat == i
                        Box(
                            Modifier.size(if (i == 0) 30.dp else 24.dp).clip(RoundedCornerShape(50))
                                .background(if (active) (if (i == 0 && st.accentFirst) b.copper else b.gold) else b.gold.copy(alpha = 0.18f)),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Slider(value = st.bpm.toFloat(), onValueChange = { c.metronome.configure(bpm = it.toInt()) }, valueRange = 30f..260f)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { c.metronome.configure(bpm = st.bpm - 5) }) { Text("−5") }
                    OutlinedButton(onClick = { c.metronome.configure(bpm = st.bpm - 1) }) { Text("−1") }
                    FilledIconButton(onClick = { c.metronome.toggle() }, modifier = Modifier.size(64.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                        Icon(if (st.running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (st.running) "Parar" else "Iniciar", Modifier.size(36.dp))
                    }
                    OutlinedButton(onClick = { c.metronome.configure(bpm = st.bpm + 1) }) { Text("+1") }
                    OutlinedButton(onClick = { c.metronome.configure(bpm = st.bpm + 5) }) { Text("+5") }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = {
                    val now = System.currentTimeMillis()
                    if (now - lastTap > 2000) taps.clear()
                    taps.add(now); lastTap = now
                    if (taps.size > 6) taps.removeAt(0)
                    if (taps.size >= 2) {
                        val avg = taps.zipWithNext { a, x -> x - a }.average()
                        c.metronome.configure(bpm = (60000 / avg).toInt())
                    }
                }) { Icon(Icons.Outlined.TouchApp, null); Spacer(Modifier.width(6.dp)); Text("Tap tempo") }
            }
        }
        SectionTitle("Compasso")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2 to "2/4", 3 to "3/4", 4 to "4/4", 5 to "5/4", 6 to "6/8", 7 to "7/8").forEach { (n, l) ->
                FilterChip(selected = st.beatsPerBar == n, onClick = { c.metronome.configure(beats = n) }, label = { Text(l) })
            }
        }
        SectionTitle("Subdivisão")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "Semínima", 2 to "Colcheias", 3 to "Tercinas", 4 to "Semicolcheias").forEach { (n, l) ->
                FilterChip(selected = st.subdivision == n, onClick = { c.metronome.configure(subdivision = n) }, label = { Text(l) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Text("Acentuar o primeiro tempo", modifier = Modifier.weight(1f))
            Switch(checked = st.accentFirst, onCheckedChange = { c.metronome.configure(accentFirst = it) })
        }
    }
}

private fun tempoName(bpm: Int) = when {
    bpm < 60 -> "Largo"
    bpm < 76 -> "Adagio"
    bpm < 108 -> "Andante"
    bpm < 120 -> "Moderato"
    bpm < 156 -> "Allegro"
    bpm < 176 -> "Vivace"
    else -> "Presto"
}

/* ------------------------------ Teoria ------------------------------ */

@Composable
fun TheoryScreen(nav: NavHostController) {
    ToolScaffold("Teoria musical", nav) {
        Text("Conteúdos curtos e práticos, com exemplos que você pode ouvir.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        TheoryContent.topics.forEach { t ->
            PaperCard(Modifier.fillMaxWidth().padding(vertical = 6.dp), onClick = { nav.navigate(Routes.theory(t.id)) }) {
                Text(t.title, style = MaterialTheme.typography.titleLarge)
                Text(t.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TheoryTopicScreen(nav: NavHostController, topicId: String) {
    val c = appContainer()
    val settings by c.settings.state.collectAsStateWithLifecycle()
    val topic = TheoryContent.topic(topicId) ?: TheoryContent.topics.first()
    val b = CifraTheme.brand
    ToolScaffold(topic.title, nav) {
        Text(topic.summary, style = MaterialTheme.typography.titleMedium, color = b.section)
        Spacer(Modifier.height(8.dp))
        topic.sections.forEach { (title, text) ->
            SectionTitle(title)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
        // Interatividade
        when (topic.id) {
            "intervalos" -> {
                SectionTitle("Ouça os intervalos (a partir de C)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..12).forEach { s ->
                        OutlinedButton(onClick = { c.player.notes(listOf(60, 60 + s)) }) { Text(com.cifra.master.music.IntervalNames.ptName(s).let { if (s == 12) "Oitava" else it }) }
                    }
                }
            }
            "progressoes", "campos" -> {
                var tonic by remember { mutableStateOf(7) }
                SectionTitle("Experimente em outro tom")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("C", "D", "E", "F", "G", "A", "Bb").forEach { n ->
                        val pc = NoteName.parse(n)!!.pc
                        FilterChip(selected = tonic == pc, onClick = { tonic = pc }, label = { Text(n) })
                    }
                }
                val field = HarmonicFieldCalculator.build(NoteName.common(tonic).let { if (tonic == 10) NoteName.parse("Bb")!! else it }, ScaleType.MAJOR, tetrads = false)
                val ch = field.chords.map { it.chord }
                listOf("I – V – VIm – IV" to listOf(0, 4, 5, 3), "IIm – V – I" to listOf(1, 4, 0), "I – VIm – IIm – V" to listOf(0, 5, 1, 4), "I – IV – V" to listOf(0, 3, 4)).forEach { (name, degs) ->
                    PaperCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(name, style = MaterialTheme.typography.labelLarge, color = b.section)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(degs.joinToString("  –  ") { ch[it].symbol }, fontFamily = SheetMono, style = MaterialTheme.typography.titleMedium, color = b.chord, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                // toca os acordes em sequência (arpejo curto de cada)
                                val notes = degs.flatMap { d -> VoicingGenerator.easiest(ch[d], settings.tuning)?.midi?.filterNotNull()?.take(4) ?: emptyList() }
                                c.player.notes(notes)
                            }) { Icon(Icons.Outlined.PlayArrow, "Ouvir") }
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------ Configurações ------------------------------ */

@Composable
fun SettingsScreen(nav: NavHostController) {
    val c = appContainer()
    val s by c.settings.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ToolScaffold("Configurações", nav) {
        SectionTitle("Instrumento")
        Text("Afinação usada no dicionário e no afinador", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TuningSelector(s.tuning) { t -> c.settings.update { it.copy(tuningId = t.id) } }
        SettingSwitch("Modo canhoto", "Espelha os diagramas de acordes", s.leftHanded) { v -> c.settings.update { it.copy(leftHanded = v) } }
        SettingSwitch("Cordas de aço", "Timbre de violão de aço/guitarra no som dos acordes (desligado = nylon)", s.steelStrings) { v ->
            c.settings.update { it.copy(steelStrings = v) }
            c.player.timbre = if (v) com.cifra.master.music.audio.StringSynth.Timbre.STEEL else com.cifra.master.music.audio.StringSynth.Timbre.NYLON
        }
        SectionTitle("Visualização")
        SettingSwitch("Mostrar notas nos diagramas", "Nome da nota abaixo de cada corda", s.showNoteNames) { v -> c.settings.update { it.copy(showNoteNames = v) } }
        Text("Notação das cifras", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        ChordNotation.entries.forEach { n ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { c.settings.update { it.copy(notation = n) } }) {
                RadioButton(selected = s.notation == n, onClick = { c.settings.update { it.copy(notation = n) } })
                Text(n.label)
            }
        }
        Text("Tema", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        listOf(ThemeMode.SYSTEM to "Seguir o sistema", ThemeMode.LIGHT to "Claro (papel marfim)", ThemeMode.DARK to "Escuro (noite / palco)").forEach { (m, l) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { c.settings.update { it.copy(themeMode = m) } }) {
                RadioButton(selected = s.themeMode == m, onClick = { c.settings.update { it.copy(themeMode = m) } })
                Text(l)
            }
        }
        SectionTitle("Dados")
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        OutlinedButton(onClick = { scope.launch { c.chords.clearHistory() } }) { Text("Limpar histórico de acordes") }
        SectionTitle("Sobre")
        val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
        Text("Cifra Master $version", style = MaterialTheme.typography.titleMedium)
        Text("Funciona offline: dicionário, transposição, campos harmônicos, OCR e exportação acontecem no aparelho.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Fontes: Playfair Display, Lora e JetBrains Mono (SIL Open Font License).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Start)
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
