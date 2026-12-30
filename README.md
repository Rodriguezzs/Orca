<p align="center"><img src="docs/orca.svg" width="112" alt="Orca"></p>

# Orca

Um aplicativo Android de código aberto para organizar sua descoberta de áudio e vídeo, baseado no [Seal](https://github.com/JunkFood02/Seal).

**Em desenvolvimento.** Este repositório contém o código-fonte da versão pública de teste. Não há APK de release publicado ainda.

## Recursos

- Interface própria com tema azul-petróleo, ícones adaptativos e tema escuro.
- Busca do YouTube: abre a pesquisa oficial; resultados na interface via YouTube Data API v3, com uma chave própria. Resultados podem ser abertos no YouTube ou compartilhados pelo link.
- Buscadores HTTPS personalizáveis e atalhos opcionais para Spotify e Amazon Music.
- Openverse opcional: descoberta e download de arquivos de áudio disponibilizados diretamente pela fonte como CC0 ou domínio público, após conferência da licença.
- Ferramentas gerais herdadas do Seal para mídias que o usuário está autorizado a utilizar.

Use apenas conteúdo que você possui ou tem permissão para baixar. O Orca não adiciona extração de mídia aos resultados de busca do YouTube.

## Compilação

Requisitos: JDK 21 e Android SDK 35.

    ./gradlew -PnoSplits :app:assembleGenericDebug

APK de desenvolvimento: app/build/outputs/apk/generic/debug/

Pacote: dev.orca.audio (release); dev.orca.audio.debug (debug).
Para os testes unitários:

    ./gradlew -PnoSplits :app:testGenericDebugUnitTest

A chave opcional do YouTube fica armazenada localmente e criptografada pelo Android Keystore. Consultas são enviadas aos serviços selecionados; nenhuma chave pessoal está incluída no repositório. Consulte os [termos do YouTube](https://www.youtube.com/t/terms) e a [política da API](https://developers.google.com/youtube/terms/developer-policies).

## Créditos e licença

- Fork de [Seal](https://github.com/JunkFood02/Seal), desenvolvido por JunkFood02 e colaboradores. Histórico original preservado.
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) e [youtubedl-android](https://github.com/yausername/youtubedl-android), além das demais dependências creditadas na interface.
- Orca: personalização e desenvolvimento por Rodriguezzs, com colaboração de Mira.

Código sob a [GNU General Public License v3.0](LICENSE). Respeite as licenças dos componentes de terceiros.
