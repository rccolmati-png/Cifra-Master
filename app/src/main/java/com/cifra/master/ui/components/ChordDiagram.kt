package com.cifra.master.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.cifra.master.music.Tuning
import com.cifra.master.music.Voicing
import com.cifra.master.ui.theme.CifraTheme
import com.cifra.master.ui.theme.Lora
import com.cifra.master.ui.theme.Playfair

/**
 * Diagrama de acorde desenhado vetorialmente, no padrão dos métodos tradicionais de violão:
 * cordas verticais (6ª à esquerda), pestana/capotraste no topo, casa inicial indicada,
 * bolinhas com o número do dedo, pestana, X para cordas abafadas e O para soltas,
 * e as notas de cada corda abaixo do braço.
 *
 * @param onStringTap chamado com o índice da corda tocada (0 = 6ª corda) para reproduzir o som.
 */
@Composable
fun ChordDiagram(
    voicing: Voicing,
    tuning: Tuning,
    modifier: Modifier = Modifier,
    leftHanded: Boolean = false,
    showNoteNames: Boolean = true,
    compact: Boolean = false,
    highlightString: Int? = null,
    onStringTap: ((Int) -> Unit)? = null,
) {
    val b = CifraTheme.brand
    val measurer = rememberTextMeasurer()
    val strings = tuning.stringCount
    val notes = voicing.notes(tuning)
    val base = voicing.baseFret
    val rows = maxOf(4, voicing.maxFret - base + 1).coerceAtMost(5).let { if (compact) maxOf(4, it) else maxOf(5, it) }

    Canvas(
        modifier
            .aspectRatio(if (compact) 0.82f else 0.78f)
            .pointerInput(voicing, leftHanded) {
                if (onStringTap != null) detectTapGestures { pos ->
                    val geo = geometry(size.width.toFloat(), size.height.toFloat(), strings, rows, compact)
                    val idx = ((pos.x - geo.left) / geo.stringGap + 0.5f).toInt().coerceIn(0, strings - 1)
                    onStringTap(if (leftHanded) strings - 1 - idx else idx)
                }
            },
    ) {
        val g = geometry(size.width, size.height, strings, rows, compact)
        fun xOf(s: Int) = g.left + g.stringGap * (if (leftHanded) strings - 1 - s else s)
        fun yOfFretCenter(f: Int) = g.top + g.fretGap * (f - base + 0.5f)

        // Madeira/papel do braço
        drawRoundRect(
            Brush.verticalGradient(listOf(b.diagramWood, b.paperEdge.copy(alpha = 0.35f))),
            topLeft = Offset(g.left - g.stringGap * 0.35f, g.top), size = Size(g.width + g.stringGap * 0.7f, g.fretGap * rows),
            cornerRadius = CornerRadius(4f),
        )
        // Trastes
        for (r in 0..rows) {
            val y = g.top + r * g.fretGap
            drawLine(b.diagramLine.copy(alpha = 0.75f), Offset(g.left, y), Offset(g.left + g.width, y), strokeWidth = g.unit * 0.18f)
        }
        // Pestana do instrumento (nut) ou indicação da casa
        if (base == 1) {
            drawRoundRect(b.diagramLine, Offset(g.left - g.unit * 0.1f, g.top - g.unit * 0.55f), Size(g.width + g.unit * 0.2f, g.unit * 0.6f), CornerRadius(2f))
        } else {
            val label = "${base}ª"
            val st = TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = (g.unit * 0.9f).toSp(), color = b.section)
            val m = measurer.measure(label, st)
            val x = if (leftHanded) g.left + g.width + g.unit * 0.55f else g.left - m.size.width - g.unit * 0.55f
            drawText(m, topLeft = Offset(x, yOfFretCenter(base) - m.size.height / 2))
        }
        // Cordas (as graves mais grossas)
        for (s in 0 until strings) {
            val thickness = g.unit * (0.32f - s * 0.035f).coerceAtLeast(0.12f)
            val color = if (highlightString == s) b.gold else b.diagramLine
            drawLine(color, Offset(xOf(s), g.top), Offset(xOf(s), g.top + g.fretGap * rows), strokeWidth = thickness, cap = StrokeCap.Round)
        }
        // Marcadores acima: X (abafada) e O (solta)
        val markerY = g.top - g.unit * 1.35f
        for (s in 0 until strings) {
            val f = voicing.frets[s]
            val x = xOf(s)
            val r = g.unit * 0.42f
            if (f < 0) {
                drawLine(b.inkSoft, Offset(x - r, markerY - r), Offset(x + r, markerY + r), strokeWidth = g.unit * 0.16f, cap = StrokeCap.Round)
                drawLine(b.inkSoft, Offset(x - r, markerY + r), Offset(x + r, markerY - r), strokeWidth = g.unit * 0.16f, cap = StrokeCap.Round)
            } else if (f == 0) {
                drawCircle(b.diagramLine, r, Offset(x, markerY), style = Stroke(g.unit * 0.14f))
            }
        }
        // Pestana (barra)
        voicing.barre?.let { br ->
            val x1 = xOf(br.fromString)
            val x2 = xOf(br.toString)
            val y = yOfFretCenter(br.fret)
            val h = g.unit * 1.05f
            drawRoundRect(b.diagramDot, Offset(minOf(x1, x2) - h / 2, y - h / 2), Size(kotlin.math.abs(x2 - x1) + h, h), CornerRadius(h / 2))
        }
        // Dedos
        for (s in 0 until strings) {
            val f = voicing.frets[s]
            if (f <= 0) continue
            val center = Offset(xOf(s), yOfFretCenter(f))
            val onBarre = voicing.barre?.let { it.fret == f && s in it.fromString..it.toString } == true
            if (!onBarre) drawCircle(b.diagramDot, g.unit * 0.62f, center)
            val finger = voicing.fingers[s]
            if (finger > 0 && (!onBarre || s == (voicing.barre?.let { if (leftHanded) it.toString else it.fromString } ?: s))) {
                drawCentered(measurer, finger.toString(), center, TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = (g.unit * 0.78f).toSp(), color = b.diagramDotText))
            }
        }
        // Notas abaixo de cada corda
        if (showNoteNames && !compact) {
            val y = g.top + g.fretGap * rows + g.unit * 1.0f
            for (s in 0 until strings) {
                val n = notes[s] ?: continue
                drawCentered(measurer, n.symbol, Offset(xOf(s), y), TextStyle(fontFamily = Playfair, fontWeight = FontWeight.SemiBold, fontSize = (g.unit * 0.78f).toSp(), color = b.chord))
            }
        }
    }
}

private data class DiagramGeometry(val left: Float, val top: Float, val width: Float, val stringGap: Float, val fretGap: Float, val unit: Float)

private fun geometry(w: Float, h: Float, strings: Int, rows: Int, compact: Boolean): DiagramGeometry {
    val unit = w / 14f
    val left = unit * 2.4f
    val width = w - unit * 4.8f
    val top = unit * (if (compact) 2.2f else 2.6f)
    val bottomSpace = if (compact) unit * 0.6f else unit * 2.0f
    val fretGap = (h - top - bottomSpace) / rows
    return DiagramGeometry(left, top, width, width / (strings - 1), fretGap, unit)
}

private fun DrawScope.drawCentered(measurer: androidx.compose.ui.text.TextMeasurer, text: String, center: Offset, style: TextStyle) {
    val m = measurer.measure(text, style)
    drawText(m, topLeft = Offset(center.x - m.size.width / 2f, center.y - m.size.height / 2f))
}

/** Cor por nível de dificuldade. */
fun difficultyColor(level: Int): Color = when (level) {
    1 -> Color(0xFF4F7A55)
    2 -> Color(0xFF6B7F3A)
    3 -> Color(0xFFB08D57)
    4 -> Color(0xFFA8693A)
    else -> Color(0xFF8A3B3B)
}
