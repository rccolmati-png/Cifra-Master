# Notas para o build (thread de compilação)
- O app ainda NÃO foi compilado: a sessão em que foi escrito não acessava o Google Maven. Espere erros de compilação simples (APIs Compose/Material3, ícones, pdfbox TextPosition, rememberGraphicsLayer/toImageBitmap, KSP do Room).
- Instale o SDK real: cmdline-tools → `sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"`; crie `local.properties` com `sdk.dir=`.
- Versões: AGP 8.10.1, Kotlin 2.1.21, KSP 2.1.21-2.0.1, Gradle 8.14.3 (wrapper incluído), Compose BOM 2025.05.01.
- Ordem: `./gradlew :core-music:test` (43 testes devem passar) → `:app:assembleDebug` → corrigir erros → testes Robolectric/Roborazzi de telas em vários tamanhos → `:app:assembleRelease`.
- Entregar o APK em /mnt/project-files/cifra-master/dist/CifraMaster-<versão>.apk.
