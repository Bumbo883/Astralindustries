# Astral Industries

Mod de progressão industrial e exploração espacial para Minecraft 26.1.2 com NeoForge.

Versão atual: [Alpha 38 - Celestial Phenomena](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.38). Eclipses solares e lunares, chuva de meteoros no Overworld, pousos resilientes em Eventide e preservação da carga das estações A.R.I.S. Veja o [changelog](CHANGELOG.md) e as [notas de lançamento](docs/release/alpha.38/RELEASE_NOTES.md).

Current version: [Alpha 38 - Celestial Phenomena](https://github.com/Bumbo883/Astralindustries/releases/tag/v0.9.0-alpha.38). Experience three astronomical phenomena in the Overworld and maintenance improvements to Eventide landings and A.R.I.S. station charge. See [release notes](docs/release/alpha.38/RELEASE_NOTES.md).

Para compilar e rodar os GameTests no Windows, use Java 25 e execute `.\scripts\validate.ps1` na raiz.

## Referência histórica da Alpha 1
Protótipo de fundação, não compilado. Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25, ModDevGradle 2.0.148.

## Windows
1. Instale JDK 25: https://adoptium.net/temurin/releases/?version=25 . Configure JAVA_HOME e PATH. Confirme `java -version` no PowerShell.
2. Baixe o ZIP do MDK oficial: https://github.com/NeoForgeMDKs/MDK-26.1.2-ModDevGradle/archive/refs/heads/main.zip . Extraia. Copie SOMENTE `gradlew`, `gradlew.bat` e a pasta `gradle` para a raiz deste projeto. Não substitua build.gradle, settings.gradle ou src. Alternativamente instale Gradle 9.2.1 e use `gradle build`.
3. Abra PowerShell na raiz e execute ` .\gradlew.bat build --stacktrace ` (sem os espaços externos). O primeiro build precisa de internet.
4. Se sucesso, o JAR estará em `build/libs/astral_industries-0.1.0-alpha.1.jar`. Use uma instância de teste Minecraft 26.1.2 com NeoForge 26.1.2.130 ou compatível. Não use o mundo principal.
5. Para ambiente de desenvolvimento: `.\gradlew.bat runClient` ou `.\gradlew.bat runServer` (aceite EULA se solicitado). Para servidor real, instale o mesmo JAR em servidor e cliente.

## Testes
- Abra menu Mods e confirme nome/versão; crie mundo criativo; procure aba Astral Industries e os 10 itens.
- `/give @s astral_industries:navigation_core` e `/recipe give @s astral_industries:aerospace_steel`.
- Faça aço com padrão ICI/CIC (I=ferro, C=carvão), depois duas placas com dois aços lado a lado.
- Confira texturas, idiomas en_us e pt_br, reinício do mundo e carregamento dedicado. Envie latest.log e crash report se houver erro.
- Célula energética e demais componentes são itens simples, sem comportamento de máquina nesta versão.

## Referências e limites
MDK oficial acima; https://docs.neoforged.net/primer/docs/26.1/ . Texturas pixel art provisórias originais. Receitas provisórias de bancada, serão revisadas quando existirem máquinas. Licença provisória All Rights Reserved, pendente de decisão antes da publicação. Nenhum JAR ou wrapper binário incluso. Não houve teste de Java/Gradle ou Minecraft neste ambiente.


