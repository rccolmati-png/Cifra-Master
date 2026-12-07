package com.cifra.master.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.cifra.master.R
import com.cifra.master.music.LineKind
import com.cifra.master.music.SheetLine
import com.cifra.master.music.layout.ChordBox

/** Dados de cabeçalho/rodapé da folha exportada. */
data class SheetInfo(
    val title: String,
    val artist: String,
    val originalKeyLabel: String?,
    val currentKeyLabel: String?,
    val capoLabel: String?,
)

private object Ink {
    const val PAPER = 0xFFFBF7EC.toInt()
    const val TEXT = 0xFF2B2620.toInt()
    const val SOFT = 0xFF5E5547.toInt()
    const val CHORD = 0xFF2F4A3A.toInt()
    const val SECTION = 0xFFA8693A.toInt()
    const val GOLD = 0xFFB08D57.toInt()
    const val BOX = 0xFFF1E4C8.toInt()
}

/**
 * Layout próprio Cifra Master: folha A4 elegante, monoespaçada (alinhamento perfeito),
 * com título, tons, capotraste, seções destacadas e rodapé. Desenha em qualquer Canvas
 * (PDF vetorial ou bitmap PNG/JPG), em pontos tipográficos multiplicados por [scale].
 */
class CifraMasterLayoutRenderer(context: Context) {
    private val mono: Typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono_400) ?: Typeface.MONOSPACE
    private val monoBold: Typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono_700) ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    private val serifTitle: Typeface = ResourcesCompat.getFont(context, R.font.playfair_display_700) ?: Typeface.SERIF
    private val serif: Typeface = ResourcesCompat.getFont(context, R.font.lora_400) ?: Typeface.SERIF
    private val serifItalic: Typeface = ResourcesCompat.getFont(context, R.font.lora_400_italic) ?: Typeface.SERIF
    private val serifBold: Typeface = ResourcesCompat.getFont(context, R.font.lora_700) ?: Typeface.SERIF

    val pageWidth = 595f
    val pageHeight = 842f
    private val margin = 46f

    private data class Row(val text: String, val kind: LineKind, val keepWithNext: Boolean)

    /** Paginação: retorna as linhas de cada página (mantém acordes junto da letra). */
    private fun paginate(lines: List<SheetLine>, fontSize: Float, firstPageTop: Float): List<List<Row>> {
        val rows = lines.mapIndexed { i, l ->
            Row(l.raw.trimEnd(), l.kind, l.kind == LineKind.CHORDS && lines.getOrNull(i + 1)?.kind == LineKind.LYRICS || l.kind == LineKind.SECTION)
        }
        val pages = mutableListOf<MutableList<Row>>(mutableListOf())
        var y = firstPageTop
        val bottom = pageHeight - margin - 18f
        var i = 0
        while (i < rows.size) {
            val group = if (rows[i].keepWithNext && i + 1 < rows.size) listOf(rows[i], rows[i + 1]) else listOf(rows[i])
            val h = group.sumOf { rowHeight(it, fontSize).toDouble() }.toFloat()
            if (y + h > bottom && pages.last().isNotEmpty()) {
                pages += mutableListOf<Row>()
                y = margin + 10f
            }
            if (!(pages.last().isEmpty() && group.all { it.kind == LineKind.BLANK })) {
                pages.last().addAll(group)
                y += h
            }
            i += group.size
        }
        return pages
    }

    private fun rowHeight(r: Row, fs: Float) = when (r.kind) {
        LineKind.BLANK -> fs * 0.8f
        LineKind.SECTION -> fs * 2.0f
        LineKind.CHORDS -> fs * 1.3f
        else -> fs * 1.45f
    }

    fun fontSizeFor(lines: List<SheetLine>): Float {
        val longest = lines.maxOfOrNull { it.raw.trimEnd().length } ?: 40
        val avail = pageWidth - 2 * margin
        val p = Paint().apply { typeface = mono; textSize = 10f }
        val charW = p.measureText("M") / 10f
        return (avail / (longest.coerceAtLeast(30) * charW)).coerceIn(7f, 11.5f)
    }

    fun pageCount(lines: List<SheetLine>): Int = paginate(lines, fontSizeFor(lines), headerHeight()).size

    private fun headerHeight() = margin + 112f

    fun drawPage(canvas: Canvas, pageIndex: Int, lines: List<SheetLine>, info: SheetInfo, scale: Float) {
        canvas.save()
        canvas.scale(scale, scale)
        canvas.drawColor(Ink.PAPER)
        val fs = fontSizeFor(lines)
        val pages = paginate(lines, fs, headerHeight())
        val total = pages.size
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)

        // moldura fina dourada
        p.style = Paint.Style.STROKE; p.color = Ink.GOLD; p.strokeWidth = 0.8f
        canvas.drawRect(RectF(margin - 18f, margin - 22f, pageWidth - margin + 18f, pageHeight - margin + 22f), p)
        p.strokeWidth = 0.3f
        canvas.drawRect(RectF(margin - 15f, margin - 19f, pageWidth - margin + 15f, pageHeight - margin + 19f), p)
        p.style = Paint.Style.FILL

        var y: Float
        if (pageIndex == 0) {
            p.typeface = serifTitle; p.textSize = 24f; p.color = Ink.TEXT
            canvas.drawText(ellipsize(info.title, p, pageWidth - 2 * margin), margin, margin + 16f, p)
            y = margin + 16f
            if (info.artist.isNotBlank()) {
                p.typeface = serifItalic; p.textSize = 12f; p.color = Ink.SOFT
                canvas.drawText(info.artist, margin, y + 18f, p)
                y += 18f
            }
            // filete ornamental
            p.color = Ink.GOLD; p.strokeWidth = 1f
            canvas.drawLine(margin, y + 12f, pageWidth - margin, y + 12f, p)
            canvas.drawCircle(pageWidth / 2, y + 12f, 2.2f, p)
            y += 22f
            // caixa de informações
            val infoItems = listOfNotNull(
                info.originalKeyLabel?.let { "Tom original" to it },
                info.currentKeyLabel?.let { "Tom" to it },
                info.capoLabel?.let { "Capotraste" to it },
            )
            if (infoItems.isNotEmpty()) {
                p.color = Ink.BOX
                canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 34f), 6f, 6f, p)
                var x = margin + 10f
                infoItems.forEach { (label, value) ->
                    p.typeface = serifBold; p.textSize = 7f; p.color = Ink.SECTION; p.letterSpacing = 0.15f
                    canvas.drawText(label.uppercase(), x, y + 13f, p)
                    p.letterSpacing = 0f
                    p.typeface = serif; p.textSize = 10.5f; p.color = Ink.TEXT
                    val v = ellipsize(value, p, (pageWidth - 2 * margin) / infoItems.size - 14f)
                    canvas.drawText(v, x, y + 27f, p)
                    x += (pageWidth - 2 * margin) / infoItems.size
                }
                y += 34f
            }
            y = maxOf(y + 20f, headerHeight())
        } else {
            p.typeface = serifItalic; p.textSize = 9f; p.color = Ink.SOFT
            canvas.drawText(info.title, margin, margin, p)
            y = margin + 20f
        }

        for (row in pages.getOrElse(pageIndex) { emptyList() }) {
            val h = rowHeight(row, fs)
            when (row.kind) {
                LineKind.BLANK -> Unit
                LineKind.SECTION -> {
                    p.typeface = serifBold; p.textSize = fs * 0.95f; p.color = Ink.SECTION; p.letterSpacing = 0.12f
                    val label = row.text.trim().trim('[', ']').uppercase()
                    canvas.drawText(label, margin, y + fs * 1.4f, p)
                    p.letterSpacing = 0f
                    val w = p.measureText(label)
                    p.color = Ink.GOLD; p.strokeWidth = 0.5f
                    canvas.drawLine(margin + w + 8f, y + fs * 1.1f, minOf(margin + w + 120f, pageWidth - margin), y + fs * 1.1f, p)
                }
                LineKind.CHORDS -> {
                    p.typeface = monoBold; p.textSize = fs; p.color = Ink.CHORD
                    canvas.drawText(row.text, margin, y + fs, p)
                }
                LineKind.TAB -> {
                    p.typeface = mono; p.textSize = fs * 0.9f; p.color = Ink.SOFT
                    canvas.drawText(row.text, margin, y + fs, p)
                }
                LineKind.LYRICS -> {
                    p.typeface = mono; p.textSize = fs; p.color = Ink.TEXT
                    canvas.drawText(row.text, margin, y + fs, p)
                }
            }
            y += h
        }
        // rodapé
        p.typeface = serifItalic; p.textSize = 8f; p.color = Ink.GOLD
        val footer = "Cifra Master  ·  página ${pageIndex + 1} de $total"
        canvas.drawText(footer, pageWidth / 2 - p.measureText(footer) / 2, pageHeight - margin + 8f, p)
        canvas.restore()
    }

    fun renderBitmap(pageIndex: Int, lines: List<SheetLine>, info: SheetInfo, scale: Float = 2f): Bitmap {
        val bmp = Bitmap.createBitmap((pageWidth * scale).toInt(), (pageHeight * scale).toInt(), Bitmap.Config.ARGB_8888)
        drawPage(Canvas(bmp), pageIndex, lines, info, scale)
        return bmp
    }

    private fun ellipsize(s: String, p: Paint, max: Float): String {
        if (p.measureText(s) <= max) return s
        var t = s
        while (t.isNotEmpty() && p.measureText("$t…") > max) t = t.dropLast(1)
        return "$t…"
    }
}

/**
 * Exportação no estilo do arquivo original: usa a própria página importada (foto ou PDF) e
 * substitui somente as cifras, apagando cada uma com a cor do papel ao redor e desenhando a nova
 * cifra com a mesma altura, posição e cor de tinta detectadas. Letra, fontes, cores e diagramação
 * originais permanecem intactas.
 */
class OriginalStyleRenderer {

    fun render(pagePaths: List<String>, boxes: List<ChordBox>, replacement: (ChordBox) -> String?, badge: String?): List<Bitmap> =
        pagePaths.mapIndexedNotNull { pageIndex, path ->
            val src = BitmapFactory.decodeFile(path) ?: return@mapIndexedNotNull null
            val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val pageBoxes = boxes.filter { it.page == pageIndex }
            val medianHeight = pageBoxes.map { it.bottom - it.top }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] }
            for (box in pageBoxes) {
                val newText = replacement(box) ?: continue
                if (newText == box.text) continue
                val rect = Rect(
                    (box.left - 2).toInt().coerceAtLeast(0), (box.top - 2).toInt().coerceAtLeast(0),
                    (box.right + 2).toInt().coerceAtMost(bmp.width - 1), (box.bottom + 2).toInt().coerceAtMost(bmp.height - 1),
                )
                if (rect.width() <= 2 || rect.height() <= 2) continue
                val bg = sampleBackground(src, rect)
                val ink = sampleInk(src, rect, bg)
                paint.style = Paint.Style.FILL
                paint.color = bg
                canvas.drawRect(rect, paint)
                // altura da cifra: usa a mediana da página para não exagerar em caixas com acidentes/expoentes
                val targetH = minOf(box.bottom - box.top, medianHeight * 1.15f).coerceAtLeast(6f)
                paint.color = ink
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                paint.textSize = targetH * 1.05f
                val bounds = Rect()
                paint.getTextBounds("G", 0, 1, bounds)
                if (bounds.height() > 0) paint.textSize *= targetH * 0.82f / bounds.height()
                paint.textScaleX = 1f
                val available = (nextBoxLeft(pageBoxes, box) ?: bmp.width.toFloat()) - box.left - 4f
                val w = paint.measureText(newText)
                if (w > available && available > 0) paint.textScaleX = (available / w).coerceAtLeast(0.72f)
                canvas.drawText(newText, box.left, box.top + targetH * 0.92f, paint)
            }
            if (pageIndex == 0 && badge != null) drawBadge(canvas, bmp.width, badge)
            bmp
        }

    private fun nextBoxLeft(boxes: List<ChordBox>, box: ChordBox): Float? =
        boxes.filter { it.lineIndex == box.lineIndex && it.left > box.left }.minOfOrNull { it.left }

    private fun drawBadge(canvas: Canvas, width: Int, text: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.textSize = width / 42f
        p.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val tw = p.measureText(text)
        val pad = p.textSize * 0.6f
        val rect = RectF(width - tw - pad * 3, pad, width - pad, pad + p.textSize + pad * 1.4f)
        p.color = Color.argb(235, 241, 228, 200)
        canvas.drawRoundRect(rect, pad, pad, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = Ink.GOLD
        canvas.drawRoundRect(rect, pad, pad, p)
        p.style = Paint.Style.FILL; p.color = Ink.CHORD
        canvas.drawText(text, rect.left + pad, rect.bottom - pad * 1.0f, p)
    }

    /** Mediana das cores na borda ao redor da caixa = cor do papel. */
    private fun sampleBackground(src: Bitmap, r: Rect): Int {
        val samples = mutableListOf<Int>()
        val pad = 3
        val x0 = (r.left - pad).coerceAtLeast(0); val x1 = (r.right + pad).coerceAtMost(src.width - 1)
        val y0 = (r.top - pad).coerceAtLeast(0); val y1 = (r.bottom + pad).coerceAtMost(src.height - 1)
        for (x in x0..x1 step 2) { samples += src.getPixel(x, y0); samples += src.getPixel(x, y1) }
        for (y in y0..y1 step 2) { samples += src.getPixel(x0, y); samples += src.getPixel(x1, y) }
        if (samples.isEmpty()) return Color.WHITE
        val sorted = samples.sortedBy { luminance(it) }
        // usa os mais claros (papel), evitando pegar traços de letras vizinhas
        val top = sorted.subList(sorted.size / 3, sorted.size)
        return Color.rgb(top.map { Color.red(it) }.average().toInt(), top.map { Color.green(it) }.average().toInt(), top.map { Color.blue(it) }.average().toInt())
    }

    /** Cor da tinta: média dos pixels mais distantes do papel dentro da caixa. */
    private fun sampleInk(src: Bitmap, r: Rect, bg: Int): Int {
        val px = mutableListOf<Int>()
        for (x in r.left until r.right step 1) for (y in r.top until r.bottom step 1) px += src.getPixel(x, y)
        if (px.isEmpty()) return Color.BLACK
        val far = px.sortedByDescending { colorDistance(it, bg) }.take(maxOf(1, px.size / 12))
        return Color.rgb(far.map { Color.red(it) }.average().toInt(), far.map { Color.green(it) }.average().toInt(), far.map { Color.blue(it) }.average().toInt())
    }

    private fun luminance(c: Int) = 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
    private fun colorDistance(a: Int, b: Int): Int {
        val dr = Color.red(a) - Color.red(b); val dg = Color.green(a) - Color.green(b); val db = Color.blue(a) - Color.blue(b)
        return dr * dr + dg * dg + db * db
    }
}
