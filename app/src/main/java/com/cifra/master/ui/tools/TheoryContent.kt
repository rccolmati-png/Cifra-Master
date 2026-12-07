package com.cifra.master.ui.tools

import java.util.Calendar

data class TheoryTopic(val id: String, val title: String, val summary: String, val sections: List<Pair<String, String>>)

data class Tip(val title: String, val text: String, val topicId: String)

/** Conteúdo didático (offline). Textos curtos e práticos, pensados para quem não domina teoria. */
object TheoryContent {
    val topics = listOf(
        TheoryTopic(
            "acordes", "Formação de acordes", "Como três ou mais notas formam um acorde e o que significam as cifras.",
            listOf(
                "Tríade" to "Um acorde básico tem três notas empilhadas em terças: fundamental (1), terça (3) e quinta (5). Em C (Dó maior): C – E – G.",
                "Maior × menor" to "O que muda é a terça. Terça maior (4 semitons) soa alegre e aberta: C = C E G. Terça menor (3 semitons) soa mais introspectiva: Cm = C Eb G.",
                "Sétimas" to "Somando a sétima nota ganhamos tétrades. 7 = sétima menor (C7 = C E G Bb), típica da dominante. 7M = sétima maior (C7M = C E G B), som suave e sofisticado.",
                "Extensões" to "9, 11 e 13 são notas acima da oitava (a 9ª é a 2ª uma oitava acima). Em C7(9) temos C E G Bb D. No violão, a quinta costuma ser omitida para caber nos dedos.",
                "Suspensos" to "Em sus4 a terça é trocada pela quarta (Dsus4 = D G A); em sus2, pela segunda (Dsus2 = D E A). Sem terça, o acorde não é nem maior nem menor.",
                "Diminutos e aumentados" to "Diminuto: terça menor + quinta diminuta (Bdim = B D F). Com sétima diminuta (B°7) todas as notas ficam a 3 semitons de distância. Aumentado: terça maior + quinta aumentada (Caug = C E G#).",
                "Baixo invertido" to "A barra indica a nota mais grave: D/F# é Ré maior com F# no baixo. Inversões deixam as linhas de baixo mais suaves.",
            ),
        ),
        TheoryTopic(
            "intervalos", "Intervalos", "A distância entre duas notas, medida em semitons.",
            listOf(
                "Semitom e tom" to "No violão, cada casa equivale a um semitom. Duas casas = um tom. De E para F há um semitom; de F para G, um tom.",
                "Nomes" to "0 uníssono · 1 segunda menor · 2 segunda maior · 3 terça menor · 4 terça maior · 5 quarta justa · 6 trítono · 7 quinta justa · 8 sexta menor · 9 sexta maior · 10 sétima menor · 11 sétima maior · 12 oitava.",
                "Para que serve" to "Saber intervalos ajuda a montar acordes em qualquer região do braço e a entender transposições: subir 7 semitons é subir uma quinta justa.",
            ),
        ),
        TheoryTopic(
            "escalas", "Escalas", "Sequências de notas que dão a cor de uma música.",
            listOf(
                "Escala maior" to "Fórmula: T T S T T T S (tom, tom, semitom...). Em C: C D E F G A B. É a base dos campos harmônicos maiores.",
                "Escala menor natural" to "Fórmula: T S T T S T T. Em Am: A B C D E F G — as mesmas notas de C maior, por isso Am é o relativo menor de C.",
                "Menor harmônica" to "A menor natural com a 7ª elevada (G# em Lá menor). Cria a dominante maior (E7) que resolve com força em Am.",
                "Modos gregos" to "Começando a escala maior de outras notas obtemos os modos: dórico, frígio, lídio, mixolídio, eólio e lócrio. O comparador de campos já traz todos eles.",
            ),
        ),
        TheoryTopic(
            "campos", "Campo harmônico", "Os acordes que nascem de uma escala.",
            listOf(
                "Como se forma" to "Empilhando terças sobre cada nota da escala surgem 7 acordes. No maior: I, IIm, IIIm, IV, V, VIm e VII°. Em G: G Am Bm C D Em F#dim.",
                "Funções" to "Tônica (I, IIIm, VIm) traz repouso; Subdominante (IV, IIm) afasta e prepara; Dominante (V, VII°) cria tensão que pede a volta à tônica.",
                "Campo menor" to "Em menor natural: Im, II°, bIII, IVm, Vm, bVI, bVII. Na prática se usa muito o V maior (E7 em Am), emprestado da menor harmônica.",
                "Comparar campos" to "Tons vizinhos (uma nota diferente, como G e D) compartilham 4 acordes: ótimos para modular. Use o Comparador para ver os acordes-pivô.",
            ),
        ),
        TheoryTopic(
            "progressoes", "Progressões harmônicas", "Sequências de acordes que funcionam em qualquer tom.",
            listOf(
                "I – V – VIm – IV" to "A progressão mais usada no pop. Em G: G – D – Em – C. Em C: C – G – Am – F.",
                "IIm – V – I" to "O 'dois-cinco-um', coração do jazz e da bossa nova. Em C: Dm7 – G7 – C7M.",
                "I – VIm – IIm – V" to "Clássica das baladas e do samba-canção. Em D: D – Bm – Em – A7.",
                "I – IV – V" to "Base do blues, do rock e do forró. Em A: A – D – E.",
                "Dominante secundária" to "Qualquer acorde pode ser 'preparado' pelo seu V7. Em C, A7 leva a Dm (A7 é o V7 do IIm). É o famoso 'acorde de passagem'.",
            ),
        ),
        TheoryTopic(
            "ciclo", "Ciclo das quintas", "O mapa das tonalidades.",
            listOf(
                "O que é" to "Subindo de quinta em quinta (C, G, D, A, E, B, F#…) passamos pelos 12 tons e voltamos ao início. Cada passo no sentido horário acrescenta um sustenido.",
                "Bemóis" to "No sentido anti-horário (C, F, Bb, Eb, Ab…) cada passo acrescenta um bemol.",
                "Tons vizinhos" to "Tons lado a lado no ciclo diferem em uma só nota: as modulações entre eles soam naturais.",
                "Relativos" to "No círculo interno estão os relativos menores: mesmas notas, outro centro (C e Am, G e Em).",
            ),
        ),
        TheoryTopic(
            "capotraste", "Capotraste e transposição", "Mudar o tom sem mudar as formas dos acordes.",
            listOf(
                "Como funciona" to "O capo funciona como uma pestana fixa: com capo na 2ª casa, a forma de A soa como B. Cada casa sobe um semitom.",
                "Tom real × formas" to "Tom real é o que o público ouve. As formas são os acordes que você desenha com a mão. Com capo 2 e formas de A, o tom real é B.",
                "Quando usar" to "Quando a música está num tom cheio de pestanas (B, F#, Eb...), o capo permite usar formas abertas. O botão SIMPLIFICAR COM CAPO calcula a melhor casa.",
                "Grafia correta" to "Ao transpor, o Cifra Master escreve as notas conforme o tom de destino: em F usamos Bb (não A#); em E usamos G#m (não Abm).",
            ),
        ),
    )

    fun topic(id: String) = topics.firstOrNull { it.id == id }
}

object TheoryTips {
    private val tips = listOf(
        Tip("Terça define o acorde", "A diferença entre C e Cm é uma única nota: a terça. Experimente tocar os dois e ouvir.", "acordes"),
        Tip("O VIm é o melhor amigo do I", "O relativo menor substitui a tônica: troque C por Am num refrão e sinta a nova cor.", "campos"),
        Tip("Dominante pede resolução", "O acorde V7 tem um trítono que 'quer' resolver na tônica. Em C: G7 → C.", "campos"),
        Tip("Capo não muda o tom das formas", "Com capo na 3ª casa, a forma de G soa como Bb.", "capotraste"),
        Tip("Uma casa, um semitom", "Subir um acorde uma casa inteira (pestana) é transpor meio tom.", "intervalos"),
        Tip("Tons vizinhos modulam bem", "G e D compartilham G, Bm, D e Em: use um deles como ponte.", "campos"),
        Tip("Sus4 cria expectativa", "Dsus4 → D é um movimento clássico de introduções e finais.", "acordes"),
        Tip("O dois-cinco-um", "Dm7 – G7 – C7M é a progressão mais importante do jazz e da bossa nova.", "progressoes"),
        Tip("Baixo invertido", "G – D/F# – Em: o baixo desce G, F#, E e liga os acordes suavemente.", "acordes"),
        Tip("7M e 7 são diferentes", "C7M tem sétima maior (B); C7 tem sétima menor (Bb).", "acordes"),
        Tip("Ciclo das quintas", "Cada passo no sentido horário acrescenta um sustenido à armadura.", "ciclo"),
        Tip("Pestana sem dor", "Apoie a lateral do indicador e use o peso do braço, não só a força do polegar.", "acordes"),
        Tip("Menor harmônica", "Em Lá menor, troque Em por E7: a sensível G# dá força à cadência.", "escalas"),
        Tip("Quinta é opcional", "Em acordes com 9ª, 11ª e 13ª, a quinta pode ser omitida sem perder o caráter.", "acordes"),
    )

    fun ofTheDay(): Tip = tips[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % tips.size]
}
