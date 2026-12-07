package com.cifra.master.ui.songs

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cifra.master.music.Chord
import com.cifra.master.music.LineKind
import com.cifra.master.music.SheetLine
import com.cifra.master.music.SheetParser
import com.cifra.master.ui.theme.Lora
import com.cifra.master.ui.theme.SheetMono

data class SheetColors(val text: Color, val chord: Color, val section: Color, val tab: Color, val warning: Color)

/**
 * Exibe a cifra mantendo o alinhamento (fonte monoespaçada). Cada acorde é tocável:
 * [onChordTap] recebe o acorde para mostrar o diagrama.
 */
@Composable
fun SheetView(
    lines: List<SheetLine>,
    colors: SheetColors,
    fontSize: TextUnit = 16.sp,
    modifier: Modifier = Modifier,
    onChordTap: ((Chord) -> Unit)? = null,
) {
    Column(modifier) {
        lines.forEach { line ->
            when (line.kind) {
                LineKind.BLANK -> Text(" ", fontSize = fontSize * 0.6f)
                LineKind.SECTION -> Text(
                    line.raw.trim().trim('[', ']').uppercase(),
                    style = TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = fontSize * 0.82f, letterSpacing = 2.sp, color = colors.section),
                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                )
                LineKind.CHORDS -> ChordLineText(line, colors, fontSize, onChordTap)
                LineKind.TAB -> Text(line.raw, fontFamily = SheetMono, fontSize = fontSize * 0.9f, color = colors.tab, softWrap = false)
                LineKind.LYRICS -> Text(line.raw, fontFamily = SheetMono, fontSize = fontSize, color = colors.text, softWrap = false)
            }
        }
    }
}

@Composable
private fun ChordLineText(line: SheetLine, colors: SheetColors, fontSize: TextUnit, onChordTap: ((Chord) -> Unit)?) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val text = remember(line) {
        buildAnnotatedString {
            append(line.raw)
            line.segments.forEach { seg ->
                val end = (seg.start + seg.text.length).coerceAtMost(line.raw.length)
                if (seg.chord != null) addStyle(SpanStyle(color = colors.chord, fontWeight = FontWeight.Bold), seg.start, end)
                else if (line.suspicious.any { it.start == seg.start }) addStyle(SpanStyle(color = colors.warning, textDecoration = TextDecoration.Underline), seg.start, end)
                else addStyle(SpanStyle(color = colors.section), seg.start, end)
            }
        }
    }
    Text(
        text,
        fontFamily = SheetMono,
        fontSize = fontSize,
        softWrap = false,
        onTextLayout = { layout = it },
        modifier = if (onChordTap == null) Modifier else Modifier.pointerInput(line) {
            detectTapGestures { pos ->
                val l = layout ?: return@detectTapGestures
                val offset = l.getOffsetForPosition(pos)
                line.segments.firstOrNull { it.chord != null && offset in it.start..(it.start + it.text.length) }?.chord?.let(onChordTap)
            }
        },
    )
}

/** Realce das linhas de acordes no editor de texto. */
class ChordHighlightTransformation(private val chordColor: Color, private val sectionColor: Color, private val warningColor: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val out = buildAnnotatedString {
            append(raw)
            var offset = 0
            raw.split('\n').forEach { lineText ->
                val parsed = SheetParser.parseLine(lineText, lenient = true)
                when (parsed.kind) {
                    LineKind.CHORDS -> parsed.segments.forEach { seg ->
                        val st = when {
                            seg.chord != null -> SpanStyle(color = chordColor, fontWeight = FontWeight.Bold)
                            parsed.suspicious.any { it.start == seg.start } -> SpanStyle(color = warningColor, textDecoration = TextDecoration.Underline)
                            else -> SpanStyle(color = sectionColor)
                        }
                        val s = offset + seg.start
                        val e = (s + seg.text.length).coerceAtMost(offset + lineText.length)
                        if (s < e) addStyle(st, s, e)
                    }
                    LineKind.SECTION -> if (lineText.isNotEmpty()) addStyle(SpanStyle(color = sectionColor, fontWeight = FontWeight.Bold), offset, offset + lineText.length)
                    else -> Unit
                }
                offset += lineText.length + 1
            }
        }
        return TransformedText(out, OffsetMapping.Identity)
    }
}

