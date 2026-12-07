package com.cifra.master.ui.fields

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.cifra.master.music.Chord
import com.cifra.master.music.CircleOfFifths
import com.cifra.master.music.FieldChord
import com.cifra.master.music.FieldComparator
import com.cifra.master.music.FieldComparison
import com.cifra.master.music.HarmonicFieldCalculator
import com.cifra.master.music.HarmonicFieldResult
import com.cifra.master.music.IntervalNames
import com.cifra.master.music.KeyMode
import com.cifra.master.music.NoteName
import com.cifra.master.music.RelatedChords
import com.cifra.master.music.ScaleType
import com.cifra.master.music.VoicingGenerator
import com.cifra.master.ui.components.PaperCard
import com.cifra.master.ui.components.SectionTitle
import com.cifra.master.ui.components.appContainer
import com.cifra.master.ui.components.display
import com.cifra.master.ui.nav.Routes
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.DegreeColors
import com.cifra.master.ui.theme.Lora
import com.cifra.master.ui.theme.Playfair
import com.cifra.master.ui.theme.SheetMono
import com.cifra.master.ui.theme.SmallCaps
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MAJOR_TONICS = listOf("C", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
private val MINOR_TONICS = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "Bb", "B")

private data class FieldChoice(val pc: Int, val scale: ScaleType) {
    val tonic: NoteName get() = NoteName.parse((if (scale.keyMode == KeyMode.MAJOR) MAJOR_TONICS else MINOR_TONICS)[pc])!!
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HarmonicFieldScreen(nav: NavHostController) {
    val c = appContainer()
    val settings by c.settings.state.collectAsStateWithLifecycle()
    var pc1 by rememberSaveable { mutableStateOf(7) }
    var scale1 by rememberSaveable { mutableStateOf(ScaleType.MAJOR) }
    var pc2 by rememberSaveable { mutableStateOf(2) }
    var scale2 by rememberSaveable { mutableStateOf(ScaleType.MAJOR) }
    var tetrads by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Pair<FieldChord, HarmonicFieldResult>?>(null) }
    val b = CifraTheme.brand

    val f1 = remember(pc1, scale1, tetrads) { FieldChoice(pc1, scale1).let { HarmonicFieldCalculator.build(it.tonic, it.scale, tetrads) } }
    val f2 = remember(pc2, scale2, tetrads) { FieldChoice(pc2, scale2).let { HarmonicFieldCalculator.build(it.tonic, it.scale, tetrads) } }
    val cmp = remember(f1, f2) { FieldComparator.compare(f1, f2) }
    val commonKeys = cmp.common.map { it.chord.soundKey }.toSet()

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 900.dp).fillMaxWidth().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))
            Text("Campos Harmônicos", style = MaterialTheme.typography.headlineMedium)
            Text("Compare dois tons: acordes em comum, graus, funções e distância.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(false to "Tríades", true to "Tétrades (com 7ª)").forEachIndexed { i, (v, l) ->
                    SegmentedButton(selected = tetrads == v, onClick = { tetrads = v }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldCard("Campo harmônico 1", b.onlyFirst, pc1, scale1, f1, commonKeys, { pc1 = it }, { scale1 = it }) { selected = it to f1 }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                IconButton(onClick = { val p = pc1; val s = scale1; pc1 = pc2; scale1 = scale2; pc2 = p; scale2 = s }) {
                    Icon(Icons.Outlined.SwapVert, "Inverter campos", tint = b.gold)
                }
            }
            DistanceCard(cmp)
            Spacer(Modifier.height(12.dp))
            FieldCard("Campo harmônico 2", b.onlySecond, pc2, scale2, f2, commonKeys, { pc2 = it }, { scale2 = it }) { selected = it to f2 }
            Spacer(Modifier.height(12.dp))
            ComparisonTable(cmp, settings.notation) { fc, field -> selected = fc to field }
            Spacer(Modifier.height(12.dp))
            Summary(cmp, settings.notation) { fc, field -> selected = fc to field }
            Spacer(Modifier.height(32.dp))
        }
    }

    selected?.let { (fc, field) ->
        val other = if (field === f1) f2 else f1
        ChordInfoSheet(fc, field, other, onDismiss = { selected = null }, onPlay = { ch ->
            VoicingGenerator.easiest(ch, settings.tuning)?.let { c.player.strum(it) }
        }, onOpen = { ch -> selected = null; nav.navigate(Routes.chord(ch.canonicalSymbol)) })
    }
}

@Composable
private fun FieldCard(
    title: String, accent: Color, pc: Int, scale: ScaleType, field: HarmonicFieldResult, commonKeys: Set<String>,
    onPc: (Int) -> Unit, onScale: (ScaleType) -> Unit, onChord: (FieldChord) -> Unit,
) {
    val b = CifraTheme.brand
    var menu by remember { mutableStateOf(false) }
    PaperCard(Modifier.fillMaxWidth(), highlight = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(accent))
            Spacer(Modifier.width(8.dp))
            Text(title.uppercase(), style = SmallCaps, color = accent, modifier = Modifier.weight(1f))
            Box {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).border(0.8.dp, b.gold.copy(alpha = 0.6f), RoundedCornerShape(50)).clickable { menu = true }.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(scale.shortName, style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Outlined.ArrowDropDown, null)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    ScaleType.entries.forEach { s -> DropdownMenuItem(text = { Text(s.ptName) }, onClick = { onScale(s); menu = false }) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val tonics = if (scale.keyMode == KeyMode.MAJOR) MAJOR_TONICS else MINOR_TONICS
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(12) { i ->
                val sel = i == pc
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(50))
                        .background(if (sel) accent else MaterialTheme.colorScheme.surface)
                        .border(1.dp, if (sel) accent else b.gold.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .clickable { onPc(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(tonics[i] + if (scale.keyMode == KeyMode.MINOR) "m" else "", style = MaterialTheme.typography.labelLarge, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("${field.tonic.ptName} — ${scale.ptName.lowercase()}", style = MaterialTheme.typography.titleMedium)
        Text("Notas: " + field.notes.joinToString("  ") { it.symbol }, style = MaterialTheme.typography.bodyMedium, color = b.section)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            field.chords.forEach { fc ->
                val common = fc.chord.soundKey in commonKeys
                DegreeCell(fc, common, Modifier.weight(1f)) { onChord(fc) }
            }
        }
    }
}

@Composable
private fun DegreeCell(fc: FieldChord, common: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val b = CifraTheme.brand
    val color = DegreeColors[fc.degreeIndex]
    val bg by animateColorAsState(if (common) b.common.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface, tween(300), label = "bg")
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(bg)
            .border(if (common) 1.6.dp else 0.8.dp, if (common) b.common else color.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(fc.roman, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        // Cifras longas (ex.: F#m7(b5)) encolhem para caber na célula em telas estreitas.
        androidx.compose.foundation.text.BasicText(
            fc.chord.symbol,
            Modifier.padding(horizontal = 2.dp),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = SheetMono, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.titleSmall.fontSize),
        )
    }
}

@Composable
private fun DistanceCard(cmp: FieldComparison) {
    val b = CifraTheme.brand
    val d = cmp.distance
    val a = cmp.first
    val c = cmp.second
    PaperCard(Modifier.fillMaxWidth()) {
        SectionTitle("Distância entre os tons")
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleOfFifthsView(a, c, Modifier.weight(1f).aspectRatio(1f))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${a.tonic.symbol} → ${c.tonic.symbol}", style = MaterialTheme.typography.headlineSmall)
                Text("Subindo: ${d.ascending} semitons (${IntervalNames.ptName(d.ascending).lowercase()})", style = MaterialTheme.typography.bodyMedium)
                Text("Descendo: ${d.descending} semitons (${IntervalNames.ptName(d.descending).lowercase()})", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Menor distância: ${d.shortest} semitons ${if (d.shortest == 0) "" else if (d.shortestIsUp) "subindo" else "descendo"}",
                    style = MaterialTheme.typography.titleSmall, color = b.chord,
                )
                val steps = d.fifthsSteps
                Text(
                    when {
                        steps == 0 -> "Mesma posição no ciclo das quintas"
                        steps > 0 -> "Ciclo das quintas: $steps passo(s) no sentido horário (rumo aos sustenidos)"
                        else -> "Ciclo das quintas: ${-steps} passo(s) no sentido anti-horário (rumo aos bemóis)"
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(cmp.relationship, style = MaterialTheme.typography.bodyMedium, color = b.section)
        if (cmp.onlyFirstNotes.isNotEmpty() && cmp.onlyFirstNotes.size <= 3) {
            Text(
                "Notas que mudam: " + cmp.onlyFirstNotes.zip(cmp.onlySecondNotes).joinToString(", ") { (x, y) -> "${x.symbol} → ${y.symbol}" },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text("Notas em comum: ${cmp.commonNotes.size} de 7 (${cmp.commonNotes.joinToString(" ") { it.symbol }})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Ciclo das quintas desenhado, com os dois tons destacados e o caminho mais curto entre eles. */
@Composable
private fun CircleOfFifthsView(a: HarmonicFieldResult, c: HarmonicFieldResult, modifier: Modifier) {
    val b = CifraTheme.brand
    val measurer = rememberTextMeasurer()
    val posA = CircleOfFifths.position(if (a.scale.keyMode == KeyMode.MINOR) a.tonic.pc + 3 else a.tonic.pc)
    val posC = CircleOfFifths.position(if (c.scale.keyMode == KeyMode.MINOR) c.tonic.pc + 3 else c.tonic.pc)
    val animA by animateFloatAsState(posA.toFloat(), tween(450), label = "a")
    val animC by animateFloatAsState(posC.toFloat(), tween(450), label = "c")
    val colA = b.onlyFirst
    val colC = b.onlySecond
    val ink = b.ink
    val gold = b.gold
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val rOuter = size.minDimension / 2 * 0.92f
        val rInner = rOuter * 0.62f
        drawCircle(gold.copy(alpha = 0.5f), rOuter * 1.04f, center, style = Stroke(1.2f))
        drawCircle(gold.copy(alpha = 0.3f), rInner * 0.72f, center, style = Stroke(1f))
        fun angle(pos: Float) = (pos / 12f) * 2 * PI.toFloat() - PI.toFloat() / 2
        fun point(pos: Float, r: Float) = Offset(center.x + r * cos(angle(pos)), center.y + r * sin(angle(pos)))
        // caminho mais curto pelo ciclo
        val diff = (((animC - animA) % 12f) + 12f) % 12f
        val sweep = if (diff > 6f) diff - 12f else diff
        val arcR = rOuter * 0.8f
        drawArc(
            gold, startAngle = Math.toDegrees(angle(animA).toDouble()).toFloat(), sweepAngle = sweep / 12f * 360f, useCenter = false,
            topLeft = Offset(center.x - arcR, center.y - arcR), size = Size(arcR * 2, arcR * 2), style = Stroke(5f, cap = StrokeCap.Round),
        )
        // seta no fim do arco
        val end = point(animC, arcR)
        val tangent = angle(animC) + (if (sweep >= 0) PI.toFloat() / 2 else -PI.toFloat() / 2)
        val arrow = Path().apply {
            moveTo(end.x + 10f * cos(tangent), end.y + 10f * sin(tangent))
            lineTo(end.x + 7f * cos(tangent + 2.4f), end.y + 7f * sin(tangent + 2.4f))
            lineTo(end.x + 7f * cos(tangent - 2.4f), end.y + 7f * sin(tangent - 2.4f))
            close()
        }
        if (kotlin.math.abs(sweep) > 0.01f) drawPath(arrow, gold)
        val aMinor = a.scale.keyMode == KeyMode.MINOR
        val cMinor = c.scale.keyMode == KeyMode.MINOR
        // destaques dos dois tons (anel externo = maiores, interno = menores relativos)
        drawCircle(colA, rOuter * 0.12f, point(posA.toFloat(), if (aMinor) rInner else rOuter * 0.95f))
        drawCircle(if (posA == posC && aMinor == cMinor) gold else colC, rOuter * 0.12f, point(posC.toFloat(), if (cMinor) rInner else rOuter * 0.95f))
        for (i in 0 until 12) {
            val pMaj = point(i.toFloat(), rOuter * 0.95f)
            val pMin = point(i.toFloat(), rInner)
            val majHi = (i == posA && !aMinor) || (i == posC && !cMinor)
            val minHi = (i == posA && aMinor) || (i == posC && cMinor)
            val majStyle = TextStyle(fontFamily = Playfair, fontWeight = FontWeight.Bold, fontSize = (rOuter * 0.13f).toSp(), color = if (majHi) Color.White else ink)
            val minStyle = TextStyle(fontFamily = Lora, fontSize = (rOuter * 0.09f).toSp(), color = if (minHi) Color.White else ink.copy(alpha = 0.7f))
            val mm = measurer.measure(CircleOfFifths.ORDER_MAJOR[i], majStyle)
            drawText(mm, topLeft = Offset(pMaj.x - mm.size.width / 2, pMaj.y - mm.size.height / 2))
            val mn = measurer.measure(CircleOfFifths.ORDER_MINOR[i], minStyle)
            drawText(mn, topLeft = Offset(pMin.x - mn.size.width / 2, pMin.y - mn.size.height / 2))
        }
    }
}

@Composable
private fun ComparisonTable(cmp: FieldComparison, notation: com.cifra.master.data.ChordNotation, onChord: (FieldChord, HarmonicFieldResult) -> Unit) {
    val b = CifraTheme.brand
    val commonKeys = cmp.common.map { it.chord.soundKey }.toSet()
    PaperCard(Modifier.fillMaxWidth()) {
        SectionTitle("Graus equivalentes")
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text("Grau", Modifier.width(56.dp), style = MaterialTheme.typography.labelMedium, color = b.section)
            Text(cmp.first.shortName, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = b.onlyFirst, textAlign = TextAlign.Center)
            Text(cmp.second.shortName, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = b.onlySecond, textAlign = TextAlign.Center)
            Text("Função", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = b.section, textAlign = TextAlign.End)
        }
        cmp.pairs.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(listOf("I", "II", "III", "IV", "V", "VI", "VII")[p.degreeIndex], Modifier.width(56.dp), style = MaterialTheme.typography.titleMedium, color = DegreeColors[p.degreeIndex])
                ChordPill(p.first, p.first.chord.soundKey in commonKeys, b.onlyFirst, notation, Modifier.weight(1f)) { onChord(p.first, cmp.first) }
                Spacer(Modifier.width(6.dp))
                ChordPill(p.second, p.second.chord.soundKey in commonKeys, b.onlySecond, notation, Modifier.weight(1f)) { onChord(p.second, cmp.second) }
                Text(p.first.function.ptName, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Legend(b.common, "Em comum"); Legend(b.onlyFirst, "Só no 1"); Legend(b.onlySecond, "Só no 2")
        }
    }
}

@Composable
private fun ChordPill(fc: FieldChord, common: Boolean, exclusive: Color, notation: com.cifra.master.data.ChordNotation, modifier: Modifier, onClick: () -> Unit) {
    val b = CifraTheme.brand
    val col = if (common) b.common else exclusive
    Box(
        modifier.clip(RoundedCornerShape(50)).background(col.copy(alpha = if (common) 0.28f else 0.12f))
            .border(1.dp, col, RoundedCornerShape(50)).clickable(onClick = onClick).padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(fc.chord.display(notation), fontFamily = SheetMono, style = MaterialTheme.typography.titleSmall, color = if (common) MaterialTheme.colorScheme.onSurface else col) }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Summary(cmp: FieldComparison, notation: com.cifra.master.data.ChordNotation, onChord: (FieldChord, HarmonicFieldResult) -> Unit) {
    val b = CifraTheme.brand
    PaperCard(Modifier.fillMaxWidth()) {
        SectionTitle("Acordes em comum (${cmp.common.size})")
        if (cmp.common.isEmpty()) Text("Nenhum acorde em comum.", style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cmp.common.forEach { cc ->
                Column(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(b.common.copy(alpha = 0.18f)).border(1.dp, b.common, RoundedCornerShape(10.dp))
                        .clickable { onChord(cc.inFirst, cmp.first) }.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(cc.chord.display(notation), fontFamily = SheetMono, style = MaterialTheme.typography.titleMedium)
                    Text("${cc.inFirst.roman} em ${cmp.first.shortName} · ${cc.inSecond.roman} em ${cmp.second.shortName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        SectionTitle("Exclusivos de ${cmp.first.shortName}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { cmp.onlyFirst.forEach { fc -> SmallChip(fc, b.onlyFirst, notation) { onChord(fc, cmp.first) } } }
        SectionTitle("Exclusivos de ${cmp.second.shortName}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { cmp.onlySecond.forEach { fc -> SmallChip(fc, b.onlySecond, notation) { onChord(fc, cmp.second) } } }
    }
}

@Composable
private fun SmallChip(fc: FieldChord, color: Color, notation: com.cifra.master.data.ChordNotation, onClick: () -> Unit) {
    Text(
        "${fc.chord.display(notation)}  (${fc.roman})",
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.12f)).border(1.dp, color, RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 5.dp),
        fontFamily = SheetMono, color = color, style = MaterialTheme.typography.labelLarge,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ChordInfoSheet(
    fc: FieldChord, field: HarmonicFieldResult, other: HarmonicFieldResult,
    onDismiss: () -> Unit, onPlay: (Chord) -> Unit, onOpen: (Chord) -> Unit,
) {
    val b = CifraTheme.brand
    val inOther = other.chords.firstOrNull { it.chord.soundKey == fc.chord.soundKey }
    val related = remember(fc, field) { RelatedChords.forFieldChord(fc, field) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fc.chord.symbol, fontFamily = SheetMono, style = MaterialTheme.typography.displaySmall, color = b.chord)
                Spacer(Modifier.width(12.dp))
                Text(fc.roman, style = MaterialTheme.typography.headlineSmall, color = DegreeColors[fc.degreeIndex])
            }
            Text(fc.chord.ptName.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text("Notas", style = SmallCaps, color = b.section)
            Text(fc.chord.notesWithDegrees.joinToString("   ") { (n, t) -> "${n.symbol} (${t.label})" }, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Grau e função em ${field.shortName}", style = SmallCaps, color = b.section)
            Text("${fc.roman} · ${fc.function.ptName} (${fc.function.short})", style = MaterialTheme.typography.titleMedium)
            Text(fc.functionDetail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text("No outro campo (${other.shortName})", style = SmallCaps, color = b.section)
            Text(
                inOther?.let { "Também existe, como ${it.roman} (${it.function.ptName.lowercase()}). É um acorde pivô para modular entre os dois tons." }
                    ?: "Não pertence a ${other.shortName}.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text("Acordes relacionados", style = SmallCaps, color = b.section)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                related.forEach { (label, ch) ->
                    Column(
                        Modifier.clip(RoundedCornerShape(10.dp)).border(0.8.dp, b.gold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable { onOpen(ch) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(ch.symbol, fontFamily = SheetMono, style = MaterialTheme.typography.titleSmall, color = b.chord)
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onPlay(fc.chord) }) { Icon(Icons.Outlined.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Ouvir") }
                OutlinedButton(onClick = { onOpen(fc.chord) }) { Text("Ver no dicionário") }
            }
        }
    }
}

