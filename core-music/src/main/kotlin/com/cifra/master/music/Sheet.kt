package com.cifra.master.music

enum class LineKind { CHORDS, LYRICS, SECTION, TAB, BLANK }

/** Trecho de uma linha com coluna inicial. [chord] é null para rótulos e marcações (|, 2x, etc.). */
data class Segment(val start: Int, val text: String, val chord: Chord? = null, val prefix: String = "", val trailing: String = "") {
    val end: Int get() = start + text.length
}

data class SheetLine(
    val raw: String,
    val kind: LineKind,
    val segments: List<Segment> = emptyList(),
    /** Tokens que pareciam cifra mas não foram reconhecidos (possível erro de OCR). */
    val suspicious: List<Segment> = emptyList(),
) {
    val chords: List<Chord> get() = segments.mapNotNull { it.chord }
}

/**
 * Leitura de cifras em texto (formato "acordes sobre a letra"), sem confundir acordes com palavras:
 * uma linha só é de acordes se todos os seus termos forem cifras válidas ou marcações musicais.
 */
object SheetParser {

    private val TOKEN = Regex("\\S+")
    private val DECORATION = Regex(
        "^(\\|+|:?\\|\\|?:?|/+|-+|–|%|\\.{2,}|[xX]\\d+|\\d+[xX]|\\(\\d+[xX]\\)|\\([xX]\\d+\\)|bis|BIS|Bis|\\(bis\\)|N\\.?C\\.?|\\*+|→|->|>|\\(|\\)|\\[|\\])$",
    )
    private val SECTION_WORDS = Regex(
        "^(intro|introdução|introducao|refrão|refrao|pré-refrão|pre-refrão|pré-refrao|pre-refrao|ponte|verso|estrofe|parte|primeira parte|segunda parte|terceira parte|solo|final|fim|interlúdio|interludio|coda|bridge|chorus|verse|pre-chorus|outro|riff|base|dedilhado|instrumental|repete|repetir|coro|tag|vamp)(\\s*\\d+)?(\\s*\\(.*\\))?\\s*:?$",
        RegexOption.IGNORE_CASE,
    )
    private val TAB_LINE = Regex("^\\s*[eEBGDAa]?\\s*[|:]?[-0-9hpbrx/\\\\|~() ]{6,}$")
    private const val OPEN_DECOR = "([{|"
    private const val CLOSE_DECOR = ")]}|,;*."

    fun parse(text: String, lenient: Boolean = false): List<SheetLine> =
        text.replace("\r\n", "\n").replace('\t', ' ').split('\n').map { parseLine(it, lenient) }

    fun parseLine(raw: String, lenient: Boolean = false): SheetLine {
        val line = raw.trimEnd()
        if (line.isBlank()) return SheetLine(raw, LineKind.BLANK)
        val trimmed = line.trim()

        // [Refrão] / Refrão: / REFRÃO
        val bracket = Regex("^\\[(.+)]$").matchEntire(trimmed)
        if (bracket != null && ChordParser.parse(bracket.groupValues[1].trim()) == null) {
            return SheetLine(raw, LineKind.SECTION, listOf(Segment(line.indexOf('['), trimmed)))
        }
        if (SECTION_WORDS.matches(trimmed)) return SheetLine(raw, LineKind.SECTION, listOf(Segment(line.indexOf(trimmed[0]), trimmed)))
        if (TAB_LINE.matches(line) && line.count { it == '-' } >= 4) return SheetLine(raw, LineKind.TAB)

        val tokens = TOKEN.findAll(line).toList()
        val segments = mutableListOf<Segment>()
        val suspicious = mutableListOf<Segment>()
        var chordCount = 0
        var otherCount = 0
        tokens.forEachIndexed { index, m ->
            val tok = m.value
            if (DECORATION.matches(tok)) {
                segments += Segment(m.range.first, tok)
                return@forEachIndexed
            }
            // Rótulo no início: "Intro:", "Refrão:", "Tom:" seguido de acordes
            val bracketLabel = tok.length > 2 && tok.startsWith("[") && tok.endsWith("]") && ChordParser.parse(tok.substring(1, tok.length - 1)) == null
            if (index == 0 && (bracketLabel || (tok.endsWith(":") && tok.length > 1 && ChordParser.parse(tok.dropLast(1)) == null))) {
                segments += Segment(m.range.first, tok)
                return@forEachIndexed
            }
            var core = tok
            var prefix = ""
            var trailing = ""
            while (core.isNotEmpty() && core[0] in OPEN_DECOR) { prefix += core[0]; core = core.substring(1) }
            while (core.isNotEmpty() && core.last() in CLOSE_DECOR && ChordParser.parse(core) == null) {
                trailing = core.last() + trailing; core = core.dropLast(1)
            }
            // "G-D" ou "G/D-Em" (sequências com hífen)
            val chord = ChordParser.parse(core) ?: if (lenient) ChordParser.parseLenient(core) else null
            if (chord != null) {
                chordCount++
                segments += Segment(m.range.first, tok, chord, prefix, trailing)
            } else {
                otherCount++
                val seg = Segment(m.range.first, tok)
                segments += seg
                if (looksLikeChordAttempt(core)) suspicious += seg
            }
        }
        val isChordLine = chordCount > 0 && (
            otherCount == 0 ||
                (lenient && chordCount >= 2 && otherCount <= maxOf(1, (chordCount + otherCount) / 4) && suspicious.size == otherCount)
            )
        return if (isChordLine) SheetLine(raw, LineKind.CHORDS, segments, suspicious)
        else SheetLine(raw, LineKind.LYRICS)
    }

    private fun looksLikeChordAttempt(s: String): Boolean =
        s.isNotEmpty() && s[0] in "ABCDEFG" && s.length <= 8 && s.drop(1).none { it.isLowerCase() && it !in "mbdijsuag" }

    /** Todos os acordes da música, na ordem em que aparecem. */
    fun chordsOf(text: String): List<Chord> = parse(text).flatMap { it.chords }

    /**
     * Converte cifras no formato ChordPro ("[G]Hoje eu [D]quero") para o formato de duas linhas,
     * preservando o alinhamento das cifras sobre as sílabas.
     */
    fun convertInlineChords(text: String): String {
        val inline = Regex("\\[([^\\]]{1,12})]")
        return text.lines().joinToString("\n") { line ->
            val matches = inline.findAll(line).filter { ChordParser.parse(it.groupValues[1]) != null }.toList()
            if (matches.isEmpty()) return@joinToString line
            val lyric = StringBuilder()
            val chords = StringBuilder()
            var last = 0
            for (m in matches) {
                lyric.append(line, last, m.range.first)
                val col = maxOf(lyric.length, if (chords.isEmpty()) 0 else chords.length + 1)
                while (chords.length < col) chords.append(' ')
                while (lyric.length < col) lyric.append(' ')
                chords.append(m.groupValues[1])
                last = m.range.last + 1
            }
            lyric.append(line.substring(last))
            if (lyric.isBlank()) chords.toString() else chords.toString().trimEnd() + "\n" + lyric.toString().trimEnd()
        }
    }

    /** Reconstrói uma linha de acordes trocando cada cifra, mantendo as colunas sobre a letra. */
    fun rebuildChordLine(line: SheetLine, transform: (Chord) -> String): String {
        val sb = StringBuilder()
        for (seg in line.segments) {
            val text = if (seg.chord != null) seg.prefix + transform(seg.chord) + seg.trailing else seg.text
            val target = if (sb.isEmpty()) seg.start else maxOf(seg.start, sb.length + 1)
            while (sb.length < target) sb.append(' ')
            sb.append(text)
        }
        return sb.toString()
    }

    /** Aplica [transform] a todas as cifras do texto, preservando letra, seções e alinhamento. */
    fun mapChords(text: String, lenient: Boolean = false, transform: (Chord) -> String): String =
        parse(text, lenient).joinToString("\n") { l ->
            if (l.kind == LineKind.CHORDS) rebuildChordLine(l, transform) else l.raw.trimEnd()
        }
}

/** Metadados reconhecidos no texto importado. */
data class SheetMetadata(
    val title: String?,
    val artist: String?,
    val key: Key?,
    val capo: Int?,
    val body: String,
)

object SheetMetadataExtractor {
    private val KEY_LINE = Regex("^\\s*(tom|tonalidade|key)\\s*[:=-]\\s*([A-G][#b]?m?)\\b.*$", RegexOption.IGNORE_CASE)
    private val CAPO_LINE = Regex("^\\s*(capo|capotraste)[^0-9]{0,20}(\\d{1,2}).*$", RegexOption.IGNORE_CASE)

    fun extract(text: String): SheetMetadata {
        val lines = text.replace("\r\n", "\n").split('\n').toMutableList()
        var key: Key? = null
        var capo: Int? = null
        val iterator = lines.listIterator()
        while (iterator.hasNext()) {
            val l = iterator.next()
            KEY_LINE.matchEntire(l)?.let { m ->
                key = Key.parse(m.groupValues[2]); iterator.remove(); return@let
            } ?: CAPO_LINE.matchEntire(l)?.let { m ->
                capo = m.groupValues[2].toIntOrNull(); iterator.remove()
            }
        }
        while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
        var title: String? = null
        var artist: String? = null
        // Título: primeira linha de texto curta que não seja acorde nem seção
        if (lines.isNotEmpty()) {
            val first = SheetParser.parseLine(lines[0])
            if (first.kind == LineKind.LYRICS && lines[0].trim().length in 2..60) {
                val next = lines.getOrNull(1)
                val nextIsChords = next != null && SheetParser.parseLine(next).kind == LineKind.CHORDS
                if (!nextIsChords) {
                    title = lines.removeAt(0).trim()
                    val maybeArtist = lines.firstOrNull()
                    if (maybeArtist != null && maybeArtist.isNotBlank() && maybeArtist.trim().length <= 40 &&
                        SheetParser.parseLine(maybeArtist).kind == LineKind.LYRICS &&
                        lines.getOrNull(1)?.let { SheetParser.parseLine(it).kind != LineKind.CHORDS } != false &&
                        lines.getOrNull(1)?.isBlank() == true
                    ) {
                        artist = lines.removeAt(0).trim()
                    }
                }
            }
        }
        while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
        return SheetMetadata(title, artist, key, capo, lines.joinToString("\n").trimEnd())
    }
}
