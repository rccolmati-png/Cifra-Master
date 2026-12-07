# Notas de build
- O código vive em https://github.com/rccolmati-png/Cifra-Master (branch main). Esta pasta é uma cópia.
- O ambiente de nuvem do Claude não acessa o Google Maven (dl.google.com), então o APK é compilado pelo GitHub Actions (.github/workflows/android.yml): testes do core-music → assembleDebug → testes de tela Robolectric/Roborazzi (4 tamanhos + escuro) → assembleRelease.
- Cada build publica APKs e capturas no branch `builds` (force-push). Para buscar: `git fetch --depth 1 <repo> builds`.
- Assinatura: se os segredos KEYSTORE_BASE64, KEYSTORE_PASSWORD e KEY_ALIAS existirem no repositório, o release usa essa chave (keystore/ nesta pasta). Sem eles, usa a chave debug do runner, que muda a cada build.
