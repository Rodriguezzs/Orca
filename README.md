<p align="center"><img src="docs/orca.svg" width="112" alt="Orca"></p>

# Orca

Um aplicativo Android de código aberto para organizar sua descoberta de áudio e vídeo, baseado no [Seal](https://github.com/JunkFood02/Seal).

**Em desenvolvimento.** Baixe as versões experimentais na página [Releases](https://github.com/Rodriguezzs/Orca/releases).

## Recursos

- Interface própria com tema azul-petróleo, ícones adaptativos e tema escuro.
- Busca integrada experimental de metadados do YouTube, sem chave da API oficial ou servidor do Orca. Resultados podem ser abertos no YouTube ou copiados pelo link oficial.
- Buscadores HTTPS personalizáveis e atalhos opcionais para Spotify e Amazon Music.
- Openverse opcional: descoberta e download de arquivos de áudio disponibilizados diretamente pela fonte como CC0 ou domínio público, após conferência da licença.
- Ferramentas gerais herdadas do Seal para mídias que o usuário está autorizado a utilizar.

Use apenas conteúdo que você possui ou tem permissão para baixar. O Orca não adiciona extração de mídia aos resultados de busca do YouTube.

## Compilação

Requisitos: JDK 21 e Android SDK 35.

    ./gradlew -PnoSplits :app:assembleGenericDebug

APK de desenvolvimento: app/build/outputs/apk/generic/debug/

Pacote: dev.orca.audio (release); dev.orca.audio.debug (debug). A versão de release tem assinatura própria; pode ser instalada separadamente da versão de teste.
Para os testes unitários:

    ./gradlew -PnoSplits :app:testGenericDebugUnitTest

A pesquisa experimental utiliza NewPipeExtractor apenas para metadados, com transporte restrito a consultas e sem resolução de streams. Não exige chave nem backend do Orca. Não é uma integração oficial do YouTube: os [termos do serviço](https://www.youtube.com/t/terms) restringem acesso automatizado sem autorização. Use a pesquisa somente quando permitido; se indisponível, abra a pesquisa oficial. Não há chave pessoal incluída no repositório.

## Créditos e licença

- Fork de [Seal](https://github.com/JunkFood02/Seal), desenvolvido por JunkFood02 e colaboradores. Histórico original preservado.
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) (GPL-3.0-or-later), usado somente na busca experimental.
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) e [youtubedl-android](https://github.com/yausername/youtubedl-android), além das demais dependências creditadas na interface.
- Orca: personalização e desenvolvimento por Rodriguezzs, com colaboração de Mira.

Código sob a [GNU General Public License v3.0](LICENSE). Respeite as licenças dos componentes de terceiros.
