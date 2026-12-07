package com.cifra.master.music.layout

import com.cifra.master.music.LineKind
import com.cifra.master.music.SheetParser
import kotlin.math.abs
import kotlin.math.roundToInt

/** Palavra reconhecida (OCR ou texto de PDF) com sua caixa na página, em pixels/pontos. */
data class LayoutWord(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val page: Int = 0,
) {
    val height: Float get() = bottom - top
    val centerY: Float get() = (top + bottom) / 2f
}

/** Cifra encontrada na imagem original, associada à linha/coluna do texto reconstruído. */
data class ChordBox(
    val lineIndex: Int,
    val column: Int,
    val text: String,
    val page: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

data class ReconstructedSheet(val text: String, val chordBoxes: List<ChordBox>, val pages: Int)

/**
 * Reconstrói o texto de uma cifra a partir das palavras posicionadas na página.
 *
 * O ponto-chave é o alinhamento: a coluna de cada acorde é calculada projetando sua posição
 * horizontal sobre os caracteres da linha de letra logo abaixo, o que funciona mesmo com
 * fontes proporcionais (fotos de cifras impressas, PDFs, capturas de tela).
 */
object LayoutReconstructor {

    private data class Line(val words: MutableList<LayoutWord>) {
        val top get() = words.minOf { it.top }
        val bottom get() = words.maxOf { it.bottom }
        val centerY get() = (top + bottom) / 2f
        val height get() = words.map { it.height }.sorted()[words.size / 2]
        val left get() = words.minOf { it.left }
    }

    fun reconstruct(words: List<LayoutWord>): ReconstructedSheet {
        val clean = words.filter { it.text.isNotBlank() && it.right > it.left && it.bottom > it.top }
        if (clean.isEmpty()) return ReconstructedSheet("", emptyList(), 0)
        val pages = clean.maxOf { it.page } + 1
        val out = mutableListOf<String>()
        val boxes = mutableListOf<ChordBox>()
        for (page in 0 until pages) {
            val pw = clean.filter { it.page == page }
            if (pw.isEmpty()) continue
            if (out.isNotEmpty()) out += ""
            reconstructPage(pw, page, out, boxes)
        }
        // remove linhas em branco duplicadas
        val compact = mutableListOf<String>()
        val remap = HashMap<Int, Int>()
        out.forEachIndexed { i, l ->
            if (l.isBlank() && compact.lastOrNull()?.isBlank() == true) return@forEachIndexed
            remap[i] = compact.size
            compact += l.trimEnd()
        }
        val fixedBoxes = boxes.mapNotNull { b -> remap[b.lineIndex]?.let { b.copy(lineIndex = it) } }
        return ReconstructedSheet(compact.joinToString("\n").trim('\n'), fixedBoxes, pages)
    }

    private fun groupLines(words: List<LayoutWord>): List<Line> {
        val sorted = words.sortedBy { it.centerY }
        val lines = mutableListOf<Line>()
        for (w in sorted) {
            val target = lines.lastOrNull()?.takeIf { l ->
                val overlap = minOf(l.bottom, w.bottom) - maxOf(l.top, w.top)
                overlap >= 0.45f * minOf(l.height, w.height) && abs(l.centerY - w.centerY) < 0.6f * maxOf(l.height, w.height)
            }
            if (target != null) target.words += w else lines += Line(mutableListOf(w))
        }
        lines.forEach { it.words.sortBy { w -> w.left } }
        return lines
    }

    private fun reconstructPage(words: List<LayoutWord>, page: Int, out: MutableList<String>, boxes: MutableList<ChordBox>) {
        val lines = groupLines(words)
        val pageLeft = lines.minOf { it.left }
        val charW = estimateCharWidth(words)
        val medianGap = lines.zipWithNext { a, b -> b.top - a.bottom }.filter { it > 0 }.sorted().let { if (it.isEmpty()) 0f else it[(it.size - 1) * 4 / 10] }
        val medianHeight = lines.map { it.height }.sorted()[lines.size / 2]

        // Texto provisório de cada linha (palavras unidas) para classificar
        val plain = lines.map { l -> l.words.joinToString(" ") { it.text } }
        val kinds = plain.map { SheetParser.parseLine(it, lenient = true).kind }

        // Layout das linhas de letra: colunas por caractere com posição x de cada caractere
        data class CharPos(val col: Int, val x: Float)
        val lyricLayouts = HashMap<Int, Pair<String, List<CharPos>>>()
        lines.forEachIndexed { i, l ->
            if (kinds[i] == LineKind.CHORDS) return@forEachIndexed
            val indent = ((l.left - pageLeft) / charW).roundToInt().coerceIn(0, 40).let { if (it < 3) 0 else it }
            val sb = StringBuilder(" ".repeat(indent))
            val pos = mutableListOf<CharPos>()
            l.words.forEachIndexed { wi, w ->
                if (wi > 0) {
                    val gapChars = ((w.left - l.words[wi - 1].right) / charW).roundToInt().coerceIn(1, 8)
                    // em letras, espaços largos costumam ser só espaçamento: mantém 1, ou mais se for grande
                    repeat(if (gapChars >= 3) gapChars else 1) { sb.append(' ') }
                }
                val start = sb.length
                val cw = (w.right - w.left) / w.text.length
                w.text.forEachIndexed { ci, _ -> pos += CharPos(start + ci, w.left + cw * ci) }
                sb.append(w.text)
            }
            lyricLayouts[i] = sb.toString() to pos
        }

        lines.forEachIndexed { i, l ->
            if (i > 0) {
                val gap = l.top - lines[i - 1].bottom
                val threshold = maxOf(medianGap * 2.2f, medianHeight * 0.9f)
                if (gap > threshold && out.lastOrNull()?.isNotBlank() == true) out += ""
            }
            if (kinds[i] != LineKind.CHORDS) {
                out += lyricLayouts[i]!!.first
                return@forEachIndexed
            }
            // Linha de acordes: projeta sobre a linha de letra seguinte (se próxima), senão usa largura média
            val next = (i + 1).takeIf { it < lines.size && kinds[it] == LineKind.LYRICS && lines[it].top - l.bottom < medianHeight * 1.6f }
            val ref = next?.let { lyricLayouts[it]?.second }
            val sb = StringBuilder()
            val lineIndex = out.size
            for (w in l.words) {
                val col = if (ref != null && ref.isNotEmpty()) {
                    val nearest = ref.minBy { abs(it.x - w.left) }
                    if (w.left > ref.last().x + charW) ref.last().col + ((w.left - ref.last().x) / charW).roundToInt()
                    else nearest.col
                } else ((w.left - pageLeft) / charW).roundToInt().coerceAtLeast(0)
                val target = if (sb.isEmpty()) col else maxOf(col, sb.length + 1)
                while (sb.length < target) sb.append(' ')
                if (SheetParser.parseLine(w.text, lenient = true).kind == LineKind.CHORDS) {
                    boxes += ChordBox(lineIndex, sb.length, w.text, page, w.left, w.top, w.right, w.bottom)
                }
                sb.append(w.text)
            }
            out += sb.toString()
        }
    }

    private fun estimateCharWidth(words: List<LayoutWord>): Float {
        val samples = words.filter { it.text.length >= 3 }.map { (it.right - it.left) / it.text.length }.sorted()
        if (samples.isNotEmpty()) return samples[samples.size / 2].coerceAtLeast(1f)
        val all = words.map { (it.right - it.left) / it.text.length }.sorted()
        return all[all.size / 2].coerceAtLeast(1f)
    }
}
