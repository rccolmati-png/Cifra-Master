# Cifra Master

Aplicativo Android (Kotlin + Jetpack Compose + Room) para músicos: dicionário de acordes, transpositor com importação de PDF/imagem e simplificação com capotraste, comparador de campos harmônicos, afinador, metrônomo, biblioteca, modo palco e conteúdo de teoria. Funciona 100% offline.

## Estrutura

| Módulo | Conteúdo |
|---|---|
| `core-music/` | Kotlin puro (sem Android). Toda a teoria musical: notas e grafia enarmônica, parser de acordes, tonalidades e detecção de tom, campos harmônicos e comparação, transposição, gerador de posições (voicings) com dificuldade, conselheiro de capotraste, parser de cifras, reconstrução de layout a partir do OCR, detecção de afinação (YIN) e síntese de cordas (Karplus-Strong). 43 testes automatizados. |
| `app/` | Interface Compose, banco Room, importação (PdfRenderer + PDFBox + ML Kit OCR embarcado), exportação PDF/PNG/JPG, motores de áudio (acordes, metrônomo, afinador). |

## Como compilar

Requisitos: JDK 17+ e Android SDK (platform 35, build-tools 35) com acesso ao Google Maven.

```bash
./gradlew :core-music:test          # testes de teoria musical
./gradlew :app:testDebugUnitTest    # testes do app (Robolectric)
./gradlew :app:assembleDebug        # APK de depuração
./gradlew :app:assembleRelease      # APK de release (ver assinatura abaixo)
```

Só os testes de teoria, sem o SDK Android: `gradle -PcoreOnly=true :core-music:test`.

### Assinatura de release
Crie `keystore.properties` na raiz (fica fora do git):
```
storeFile=/caminho/cifra-master.jks
storePassword=...
keyAlias=cifra
keyPassword=...
```
Gerar a chave: `keytool -genkeypair -v -keystore cifra-master.jks -alias cifra -keyalg RSA -keysize 4096 -validity 10000`.
Sem esse arquivo, o build de release é assinado com a chave de depuração.

## Como instalar o APK no celular
1. Copie o `.apk` para o celular (cabo, Google Drive, e-mail ou WhatsApp para você mesmo).
2. Toque no arquivo. Se o Android pedir, permita "Instalar apps desconhecidos" para o app que abriu o arquivo (Arquivos, Chrome, Drive...).
3. Confirme em "Instalar". Requer Android 8.0 ou superior.
Pelo computador: `adb install -r CifraMaster.apk`.

## Funcionalidades
- **Dicionário de acordes:** busca inteligente com sugestões ao vivo (aceita Dó/Ré/Mi, "sustenido", "bemol", "menor"), notações equivalentes (7M = maj7, m7 = -7, C# = Db), 12 tônicas × 31 tipos, inversões e baixos alternativos. Diagramas grandes no estilo de método, com dedos, pestana, X/O, notas e casa inicial. Posições geradas por algoritmo e validadas pelas notas do acorde, ordenadas da mais fácil à mais difícil (Muito fácil a Avançado), com navegação por gesto. Som do acorde, das cordas individuais e arpejo; afinações alternativas; modo canhoto; favoritos; histórico; compartilhamento como imagem.
- **Transpositor:** importação de PDF (texto nativo pelo PDFBox; PDF escaneado e imagens pelo OCR offline), câmera ou texto colado. Reconstrução de linhas de cifra e letra pela posição, editor para corrigir, detecção de tom como sugestão, 12 tons com grafia correta (sustenidos e bemóis conforme o tom, baixos, extensões, diminutos). Botão **SIMPLIFICAR COM CAPO** com a melhor opção e alternativas, separando tom real, casa do capo e formas tocadas. Exportação em PDF/PNG/JPG no estilo original (substitui só os acordes sobre a imagem importada) ou no layout Cifra Master, com prévia e compartilhamento.
- **Campos harmônicos:** dois campos (maior, menor natural, harmônica, melódica e modos), tríades ou tétrades, graus coloridos, acordes comuns, exclusivos e graus equivalentes, distância em semitons nos dois sentidos e a menor, círculo das quintas, detalhes ao tocar no acorde (notas, grau, função, relacionados, som).
- **Ferramentas:** afinador (microfone, várias afinações, A4 ajustável, notas de referência), metrônomo (BPM, tap tempo, compassos, subdivisões), biblioteca de músicas com favoritas e busca, modo palco (texto grande, tela sempre ligada, rolagem automática com velocidade, ±semitom rápido), teoria (intervalos, campo harmônico, funções, capotraste, progressões).

## Limitações conhecidas
- **OCR:** o reconhecimento é offline (ML Kit embarcado). Funciona bem com cifras impressas e fotos nítidas. Manuscritos, fontes muito estilizadas, páginas em duas colunas e fotos tortas ou escuras podem exigir correção no editor. A tela de revisão marca as linhas duvidosas.
- **PDF:** até 12 páginas por importação.
- **Exportação no estilo original:** só existe para músicas importadas de PDF ou imagem. Ela redesenha os acordes sobre a página original; se o novo acorde for bem maior que o antigo, pode encostar na letra. Músicas editadas depois da importação usam o layout Cifra Master.
- **Convenção de cifra:** "9" = 7(9) e "11" = 7(11), como nos songbooks brasileiros. "C(9)" ou "Cadd9" é a tríade com nona.
- **Modos no comparador:** disponíveis, mas as funções harmônicas são descritas pela perspectiva tonal.
- **Afinador:** precisa de permissão de microfone. Em ambientes muito barulhentos a leitura oscila.
