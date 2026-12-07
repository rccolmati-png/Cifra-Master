package com.cifra.master.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.cifra.master.music.Key
import com.cifra.master.music.SheetMetadataExtractor
import com.cifra.master.music.SheetParser
import com.cifra.master.music.layout.ChordBox
import com.cifra.master.music.layout.LayoutReconstructor
import com.cifra.master.music.layout.LayoutWord
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Resultado da importação, pronto para a tela de revisão. */
data class ImportResult(
    val title: String,
    val artist: String,
    val text: String,
    val key: Key?,
    val capo: Int?,
    val sourceType: String,
    val pagePaths: List<String>,
    val overlayJson: String?,
    val method: String,
    val warnings: List<String>,
)

class ImportException(message: String) : Exception(message)

enum class ImportStage(val label: String) {
    READING("Lendo o arquivo…"),
    RENDERING("Preparando as páginas…"),
    RECOGNIZING("Reconhecendo texto e cifras…"),
    ORGANIZING("Organizando letra, cifras e seções…"),
}

/**
 * Importa cifras de PDF, JPG/JPEG, PNG ou texto. Tudo é processado no aparelho:
 * PDFs digitais têm o texto extraído com posição (PDFBox); fotos, capturas e PDFs escaneados
 * passam pelo OCR offline do ML Kit (modelo latino embutido, com acentos do português).
 */
class SongImporter(private val context: Context) {

    private val maxPages = 12

    suspend fun import(uri: Uri, onStage: (ImportStage) -> Unit = {}): ImportResult = withContext(Dispatchers.IO) {
        onStage(ImportStage.READING)
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: ""
        val name = displayName(uri)
        val ext = name.substringAfterLast('.', "").lowercase()
        when {
            mime == "application/pdf" || ext == "pdf" -> importPdf(uri, name, onStage)
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "heic") -> importImage(uri, name, onStage)
            mime.startsWith("text/") || ext in setOf("txt", "cho", "chordpro", "crd") -> importText(uri, name)
            else -> throw ImportException("Formato não suportado ($name). Use PDF, JPG, JPEG, PNG ou TXT.")
        }
    }

    /** Importa texto colado pelo usuário. */
    fun importPlainText(raw: String, fallbackTitle: String = ""): ImportResult {
        val normalized = SheetParser.convertInlineChords(raw)
        val md = SheetMetadataExtractor.extract(normalized)
        if (md.body.isBlank()) throw ImportException("O texto está vazio.")
        return ImportResult(md.title ?: fallbackTitle, md.artist ?: "", md.body, md.key, md.capo, "text", emptyList(), null, "Texto", emptyList())
    }

    private fun importText(uri: Uri, name: String): ImportResult {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw ImportException("Não foi possível abrir o arquivo.")
        return importPlainText(text, name.substringBeforeLast('.'))
    }

    private suspend fun importImage(uri: Uri, name: String, onStage: (ImportStage) -> Unit): ImportResult {
        onStage(ImportStage.RENDERING)
        val bitmap = decodeImage(uri) ?: throw ImportException("Não foi possível ler a imagem. O arquivo pode estar corrompido.")
        val dir = newSongDir()
        val page = File(dir, "page0.jpg")
        FileOutputStream(page).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        onStage(ImportStage.RECOGNIZING)
        val words = ocr(bitmap, 0)
        if (words.isEmpty()) throw ImportException("Nenhum texto foi encontrado na imagem. Tente uma foto mais nítida, bem iluminada e sem inclinação.")
        onStage(ImportStage.ORGANIZING)
        return finish(words, listOf(page.absolutePath), listOf(bitmap.width to bitmap.height), "image", "OCR offline (ML Kit)", name)
    }

    private suspend fun importPdf(uri: Uri, name: String, onStage: (ImportStage) -> Unit): ImportResult {
        val dir = newSongDir()
        val pdfFile = File(dir, "source.pdf")
        context.contentResolver.openInputStream(uri)?.use { input -> FileOutputStream(pdfFile).use { input.copyTo(it) } }
            ?: throw ImportException("Não foi possível abrir o PDF.")

        onStage(ImportStage.RENDERING)
        val pagePaths = mutableListOf<String>()
        val pageSizes = mutableListOf<Pair<Int, Int>>()
        val pagePoints = mutableListOf<Pair<Float, Float>>()
        val bitmaps = mutableListOf<Bitmap>()
        try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount == 0) throw ImportException("O PDF não tem páginas.")
                    for (i in 0 until minOf(renderer.pageCount, maxPages)) {
                        renderer.openPage(i).use { p ->
                            val scale = (1700f / p.width).coerceIn(1.5f, 3f)
                            val bmp = Bitmap.createBitmap((p.width * scale).toInt(), (p.height * scale).toInt(), Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val f = File(dir, "page$i.jpg")
                            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                            pagePaths += f.absolutePath
                            pageSizes += bmp.width to bmp.height
                            pagePoints += p.width.toFloat() to p.height.toFloat()
                            bitmaps += bmp
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            throw ImportException("Este PDF está protegido por senha e não pode ser aberto.")
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException("Não foi possível ler o PDF (${e.message ?: "arquivo inválido"}).")
        }

        onStage(ImportStage.RECOGNIZING)
        // 1) PDF digital: texto com posição exata
        val textWords = runCatching { extractPdfWords(pdfFile, pageSizes, pagePoints) }.getOrDefault(emptyList())
        val hasText = textWords.sumOf { it.text.length } >= 15
        val words: List<LayoutWord>
        val method: String
        if (hasText) {
            words = textWords; method = "Texto do PDF"
        } else {
            // 2) PDF escaneado: OCR em cada página
            words = bitmaps.flatMapIndexed { i, b -> ocr(b, i) }
            method = "OCR offline (ML Kit)"
        }
        if (words.isEmpty()) throw ImportException("Não foi possível reconhecer texto neste PDF.")
        onStage(ImportStage.ORGANIZING)
        return finish(words, pagePaths, pageSizes, "pdf", method, name)
    }

    private fun finish(words: List<LayoutWord>, pages: List<String>, sizes: List<Pair<Int, Int>>, type: String, method: String, fileName: String): ImportResult {
        val rec = LayoutReconstructor.reconstruct(words)
        val md = SheetMetadataExtractor.extract(rec.text)
        // linhas removidas no topo (título, artista, tom) deslocam os índices das caixas
        val removedTop = countRemovedTopLines(rec.text, md.body)
        val boxes = rec.chordBoxes.map { it.copy(lineIndex = it.lineIndex - removedTop) }.filter { it.lineIndex >= 0 }
        val warnings = mutableListOf<String>()
        val parsed = SheetParser.parse(md.body, lenient = true)
        val suspicious = parsed.sumOf { it.suspicious.size }
        if (suspicious > 0) warnings += "$suspicious cifra(s) podem ter sido lidas incorretamente e estão destacadas para revisão."
        if (parsed.none { it.chords.isNotEmpty() }) warnings += "Nenhuma cifra foi identificada. Confira se o arquivo contém acordes acima da letra."
        val body = normalizeOcrChords(md.body)
        return ImportResult(
            title = md.title ?: fileName.substringBeforeLast('.'),
            artist = md.artist ?: "",
            text = body,
            key = md.key,
            capo = md.capo,
            sourceType = type,
            pagePaths = pages,
            overlayJson = overlayToJson(boxes, sizes),
            method = method,
            warnings = warnings,
        )
    }

    /** Corrige erros típicos de OCR somente em linhas de acordes (ex.: "Ern" → "Em"). */
    private fun normalizeOcrChords(text: String): String = SheetParser.mapChords(text, lenient = true) { it.symbol }

    private fun countRemovedTopLines(full: String, body: String): Int {
        val fullLines = full.lines()
        val firstBody = body.lines().firstOrNull { it.isNotBlank() } ?: return 0
        val idx = fullLines.indexOfFirst { it.trimEnd() == firstBody.trimEnd() }
        return if (idx < 0) 0 else idx - body.lines().indexOfFirst { it.isNotBlank() }
    }

    private suspend fun ocr(bitmap: Bitmap, page: Int): List<LayoutWord> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
            result.textBlocks.flatMap { b -> b.lines.flatMap { l -> l.elements } }.mapNotNull { e ->
                val r = e.boundingBox ?: return@mapNotNull null
                LayoutWord(e.text, r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat(), page)
            }
        } catch (e: Exception) {
            throw ImportException("Falha no reconhecimento de texto: ${e.message ?: "erro desconhecido"}")
        } finally {
            recognizer.close()
        }
    }

    private fun extractPdfWords(file: File, pixelSizes: List<Pair<Int, Int>>, pointSizes: List<Pair<Float, Float>>): List<LayoutWord> {
        PDFBoxResourceLoader.init(context)
        PDDocument.load(file).use { doc ->
            val words = mutableListOf<LayoutWord>()
            for (pageIndex in 0 until minOf(doc.numberOfPages, pixelSizes.size)) {
                val scale = pixelSizes[pageIndex].first / pointSizes[pageIndex].first
                val stripper = object : PDFTextStripper() {
                    override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                        val tps = textPositions ?: return
                        var current = StringBuilder()
                        var l = 0f; var t = 0f; var r = 0f; var b = 0f
                        fun flush() {
                            if (current.isNotBlank()) words += LayoutWord(current.toString(), l * scale, t * scale, r * scale, b * scale, pageIndex)
                            current = StringBuilder()
                        }
                        var prevRight = -1f
                        for (tp in tps) {
                            val ch = tp.unicode ?: continue
                            val x = tp.xDirAdj
                            val w = tp.widthDirAdj
                            val h = maxOf(tp.heightDir, tp.fontSizeInPt * 0.7f)
                            val y = tp.yDirAdj
                            val gap = if (prevRight >= 0) x - prevRight else 0f
                            if (ch.isBlank() || gap > tp.widthOfSpace * 0.8f) {
                                flush()
                                if (ch.isBlank()) { prevRight = x + w; continue }
                            }
                            if (current.isEmpty()) { l = x; t = y - h; r = x + w; b = y } else { r = x + w; t = minOf(t, y - h); b = maxOf(b, y) }
                            current.append(ch)
                            prevRight = x + w
                        }
                        flush()
                    }
                }
                stripper.sortByPosition = true
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                stripper.getText(doc)
            }
            return words
        }
    }

    private fun decodeImage(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3000) sample *= 2
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        return if (degrees == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees) }, true)
    }

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "arquivo"

    private fun newSongDir(): File = File(context.filesDir, "songs/${UUID.randomUUID()}").apply { mkdirs() }

    companion object {
        fun overlayToJson(boxes: List<ChordBox>, sizes: List<Pair<Int, Int>>): String = JSONObject().apply {
            put("pages", JSONArray().apply { sizes.forEach { (w, h) -> put(JSONObject().put("w", w).put("h", h)) } })
            put("boxes", JSONArray().apply {
                boxes.forEach { b ->
                    put(JSONObject().put("line", b.lineIndex).put("col", b.column).put("text", b.text).put("page", b.page)
                        .put("l", b.left.toDouble()).put("t", b.top.toDouble()).put("r", b.right.toDouble()).put("b", b.bottom.toDouble()))
                }
            })
        }.toString()

        fun overlayFromJson(json: String?): Pair<List<ChordBox>, List<Pair<Int, Int>>> {
            if (json.isNullOrBlank()) return emptyList<ChordBox>() to emptyList()
            return runCatching {
                val o = JSONObject(json)
                val pages = o.getJSONArray("pages").let { a -> (0 until a.length()).map { a.getJSONObject(it).let { p -> p.getInt("w") to p.getInt("h") } } }
                val boxes = o.getJSONArray("boxes").let { a ->
                    (0 until a.length()).map { i ->
                        val b = a.getJSONObject(i)
                        ChordBox(b.getInt("line"), b.getInt("col"), b.getString("text"), b.getInt("page"),
                            b.getDouble("l").toFloat(), b.getDouble("t").toFloat(), b.getDouble("r").toFloat(), b.getDouble("b").toFloat())
                    }
                }
                boxes to pages
            }.getOrDefault(emptyList<ChordBox>() to emptyList())
        }
    }
}
