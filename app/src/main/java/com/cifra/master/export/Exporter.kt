package com.cifra.master.export

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.cifra.master.music.SheetLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

enum class ExportFormat(val label: String, val extension: String, val mime: String) {
    PDF("PDF", "pdf", "application/pdf"),
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg"),
}

enum class ExportStyle(val label: String) { CIFRA_MASTER("Layout Cifra Master"), ORIGINAL("Estilo do arquivo original") }

/** O que será exportado: as páginas já prontas (estilo original) ou o layout Cifra Master. */
sealed interface ExportContent {
    data class Layout(val lines: List<SheetLine>, val info: SheetInfo) : ExportContent
    data class Images(val pages: List<Bitmap>) : ExportContent
}

class Exporter(private val context: Context) {
    private val layout = CifraMasterLayoutRenderer(context)

    /** Páginas para a pré-visualização. */
    suspend fun preview(content: ExportContent): List<Bitmap> = withContext(Dispatchers.Default) {
        when (content) {
            is ExportContent.Images -> content.pages
            is ExportContent.Layout -> (0 until layout.pageCount(content.lines)).map { layout.renderBitmap(it, content.lines, content.info, 1.6f) }
        }
    }

    /** Gera os arquivos no cache (para compartilhar). Imagens com várias páginas geram um arquivo por página. */
    suspend fun export(content: ExportContent, format: ExportFormat, baseName: String): List<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val safe = baseName.replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().ifBlank { "cifra" }.take(60)
        when (format) {
            ExportFormat.PDF -> {
                val f = File(dir, "$safe.pdf")
                FileOutputStream(f).use { writePdf(content, it) }
                listOf(f)
            }
            else -> {
                val pages = bitmaps(content)
                pages.mapIndexed { i, bmp ->
                    val f = File(dir, if (pages.size == 1) "$safe.${format.extension}" else "$safe-${i + 1}.${format.extension}")
                    FileOutputStream(f).use { writeImage(bmp, format, it) }
                    f
                }
            }
        }
    }

    /** Salva no local escolhido pelo usuário (Storage Access Framework). Para imagens multipágina, junta tudo em uma imagem longa. */
    suspend fun saveTo(resolver: ContentResolver, uri: Uri, content: ExportContent, format: ExportFormat) = withContext(Dispatchers.IO) {
        resolver.openOutputStream(uri)?.use { out ->
            when (format) {
                ExportFormat.PDF -> writePdf(content, out)
                else -> writeImage(stitch(bitmaps(content)), format, out)
            }
        } ?: error("Não foi possível gravar o arquivo.")
    }

    fun shareIntent(files: List<File>, format: ExportFormat): Intent {
        val authority = context.packageName + ".files"
        val uris = ArrayList(files.map { FileProvider.getUriForFile(context, authority, it) })
        val intent = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        intent.type = format.mime
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(intent, "Compartilhar cifra")
    }

    private fun bitmaps(content: ExportContent): List<Bitmap> = when (content) {
        is ExportContent.Images -> content.pages
        is ExportContent.Layout -> (0 until layout.pageCount(content.lines)).map { layout.renderBitmap(it, content.lines, content.info, 2.5f) }
    }

    private fun writePdf(content: ExportContent, out: OutputStream) {
        val doc = PdfDocument()
        try {
            when (content) {
                is ExportContent.Layout -> {
                    val n = layout.pageCount(content.lines)
                    for (i in 0 until n) {
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(layout.pageWidth.toInt(), layout.pageHeight.toInt(), i + 1).create())
                        layout.drawPage(page.canvas, i, content.lines, content.info, 1f)
                        doc.finishPage(page)
                    }
                }
                is ExportContent.Images -> content.pages.forEachIndexed { i, bmp ->
                    val w = 595
                    val h = (bmp.height * 595f / bmp.width).toInt()
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, i + 1).create())
                    page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null)
                    doc.finishPage(page)
                }
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    private fun writeImage(bmp: Bitmap, format: ExportFormat, out: OutputStream) {
        val f = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        bmp.compress(f, 94, out)
    }

    private fun stitch(pages: List<Bitmap>): Bitmap {
        if (pages.size == 1) return pages.first()
        val w = pages.maxOf { it.width }
        val h = pages.sumOf { it.height * w / it.width }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        var y = 0f
        pages.forEach { p ->
            val ph = p.height * w / p.width.toFloat()
            c.drawBitmap(p, null, RectF(0f, y, w.toFloat(), y + ph), null)
            y += ph
        }
        return out
    }
}
