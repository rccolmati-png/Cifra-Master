package com.cifra.master.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SheetParserTest {

    private fun kind(s: String, lenient: Boolean = false) = SheetParser.parseLine(s, lenient).kind

    @Test fun `classifica linhas em portugues sem confundir palavras`() {
        assertEquals(LineKind.CHORDS, kind("G         D       Em"))
        assertEquals(LineKind.LYRICS, kind("Hoje eu quero cantar"))
        assertEquals(LineKind.LYRICS, kind("E agora, José?"))
        assertEquals(LineKind.LYRICS, kind("Em cada canto"))
        assertEquals(LineKind.LYRICS, kind("A vida é bela"))
        assertEquals(LineKind.CHORDS, kind("Em  C  G  D"))
        assertEquals(LineKind.CHORDS, kind("E"))
        assertEquals(LineKind.CHORDS, kind("| G  D/F# | Em7  C7M(9) |"))
        assertEquals(LineKind.CHORDS, kind("Intro: G D Em C (2x)"))
        assertEquals(LineKind.SECTION, kind("[Refrão]"))
        assertEquals(LineKind.SECTION, kind("Refrão:"))
        assertEquals(LineKind.SECTION, kind("PONTE"))
        assertEquals(LineKind.SECTION, kind("Estrofe 2"))
        assertEquals(LineKind.TAB, kind("e|-----0---2---3---|"))
        assertEquals(LineKind.BLANK, kind("   "))
    }

    @Test fun `modo tolerante aceita ruido de OCR em linha de acordes`() {
        assertEquals(LineKind.LYRICS, kind("G  D  Ern  C"))
        assertEquals(LineKind.CHORDS, kind("G  D  Ern  C", lenient = true))
        assertEquals(LineKind.CHORDS, kind("G  D  C#rn  C", lenient = true))
    }

    @Test fun `posicoes das cifras`() {
        val l = SheetParser.parseLine("G   D  Em")
        assertEquals(listOf(0, 4, 7), l.segments.map { it.start })
        assertEquals(listOf("G", "D", "Em"), l.chords.map { it.symbol })
    }

    @Test fun `converte formato chordpro`() {
        assertEquals("G       D\nHoje eu quero", SheetParser.convertInlineChords("[G]Hoje eu [D]quero"))
    }

    @Test fun `extrai metadados`() {
        val md = SheetMetadataExtractor.extract("Asa Branca\nLuiz Gonzaga\n\nTom: G\n\nG   C\nQuando olhei a terra ardendo")
        assertEquals("Asa Branca", md.title)
        assertEquals("Luiz Gonzaga", md.artist)
        assertEquals("G", md.key!!.symbol)
        assertEquals("G   C\nQuando olhei a terra ardendo", md.body)
        val md2 = SheetMetadataExtractor.extract("G D Em\nHoje eu quero cantar")
        assertNull(md2.title)
    }

    @Test fun `extrai capotraste`() {
        val md = SheetMetadataExtractor.extract("Música\nCapotraste na 3ª casa\n\nC G\nla la")
        assertEquals(3, md.capo)
    }
}
