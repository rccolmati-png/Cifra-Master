package com.cifra.master.music

import com.cifra.master.music.layout.LayoutReconstructor
import com.cifra.master.music.layout.LayoutWord
import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutReconstructorTest {

    /** Simula uma fonte proporcional: cada caractere tem largura variável. */
    private fun width(s: String) = s.sumOf { if (it in "il.,'") 4.0 else if (it in "mwMW") 14.0 else 9.0 }.toFloat()

    private fun lineWords(text: String, y: Float, x0: Float = 40f, page: Int = 0): List<LayoutWord> {
        val words = mutableListOf<LayoutWord>()
        var x = x0
        for (part in text.split(" ")) {
            if (part.isEmpty()) { x += 9f; continue }
            val w = width(part)
            words += LayoutWord(part, x, y, x + w, y + 20f, page)
            x += w + 9f
        }
        return words
    }

    @Test fun `reconstroi cifra com acordes alinhados sobre a letra`() {
        val lyric = "Hoje eu quero cantar"
        val lyricWords = lineWords(lyric, 130f)
        // acordes posicionados sobre "Hoje" (G), "quero" (D) e "cantar" (Em)
        val g = LayoutWord("G", lyricWords[0].left, 100f, lyricWords[0].left + 10f, 120f)
        val d = LayoutWord("D", lyricWords[2].left, 100f, lyricWords[2].left + 10f, 120f)
        val em = LayoutWord("Em", lyricWords[3].left + 1f, 100f, lyricWords[3].left + 25f, 120f)
        val result = LayoutReconstructor.reconstruct(listOf(g, d, em) + lyricWords)
        val lines = result.text.lines()
        assertEquals("G       D     Em", lines[0])
        assertEquals(lyric, lines[1])
        assertEquals(3, result.chordBoxes.size)
        assertEquals(listOf(0, 8, 14), result.chordBoxes.map { it.column })
        // e a transposição funciona sobre o texto reconstruído
        assertEquals("A       E     F#m\n$lyric", Transposer.transposeSheet(result.text, 2, Key.parse("A")))
    }

    @Test fun `separa estrofes por espaco vertical`() {
        val w = lineWords("Primeira linha", 100f) + lineWords("Segunda linha", 125f) + lineWords("Nova estrofe", 220f)
        assertEquals("Primeira linha\nSegunda linha\n\nNova estrofe", LayoutReconstructor.reconstruct(w).text)
    }
}
