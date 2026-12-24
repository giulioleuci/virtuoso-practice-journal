# Virtuoso Practice Journal

Virtuoso é um diário de prática local para músicos. Ajuda a planejar o trabalho diário, registrar o que aconteceu em cada sessão e manter as notas das aulas perto do material em estudo.

## Leia em outros idiomas

- [English](README.md)
- [Italiano](README.it.md)
- [Español](README.es.md)
- [Deutsch](README.de.md)
- [简体中文](README.zh.md)

## Capturas de tela

Tela de celular com dados de exemplo em inglês.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/en/today.png" alt="Diário de hoje" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/library.png" alt="Biblioteca" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/routine.png" alt="Editor de rotinas" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/practice.png" alt="Modo de prática" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/metronome.png" alt="Metrônomo independente" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Diário de hoje</sub></td>
    <td align="center"><sub>Biblioteca</sub></td>
    <td align="center"><sub>Editor de rotinas</sub></td>
    <td align="center"><sub>Modo de prática</sub></td>
    <td align="center"><sub>Metrônomo independente</sub></td>
  </tr>
</table>

Métodos de estudo e união de subtarefas.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/en/methods-hint.png" alt="Diário de hoje oferecendo como padrão os métodos da última vez" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/methods-practice.png" alt="Modo de prática com métodos de estudo e a escolha com/sem" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/recent-sessions.png" alt="Últimas três sessões de uma seção" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/merge-hint.png" alt="Oferta de praticar juntas as seções alcançadas" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/merge-done.png" alt="Seções praticadas como uma subtarefa" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Métodos da última vez</sub></td>
    <td align="center"><sub>Métodos na prática</sub></td>
    <td align="center"><sub>Últimas sessões de uma seção</sub></td>
    <td align="center"><sub>Oferta de união</sub></td>
    <td align="center"><sub>Seções unidas</sub></td>
  </tr>
</table>

Biblioteca, perguntas ao professor, repertório e eventos.

<table>
  <tr>
    <td align="center"><img src="docs/readme-screenshots/en/library-editor.png" alt="Editor de item da biblioteca com suas seções" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/teacher-questions.png" alt="Painel de perguntas ao professor sobre uma peça" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/teacher-answers.png" alt="Respostas do professor registradas para uma peça" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/repertoire.png" alt="Lista do repertório" width="160"></td>
    <td align="center"><img src="docs/readme-screenshots/en/events.png" alt="Lista de apresentações" width="160"></td>
  </tr>
  <tr>
    <td align="center"><sub>Editor de item da biblioteca</sub></td>
    <td align="center"><sub>Perguntas ao professor</sub></td>
    <td align="center"><sub>Respostas do professor</sub></td>
    <td align="center"><sub>Repertório</sub></td>
    <td align="center"><sub>Eventos</sub></td>
  </tr>
</table>

## O que o app faz

- **Diário e tarefas do dia.** Planeje tarefas de prática para um dia específico, agrupe-as por matéria, mude a ordem, leve adiante o que não foi concluído e marque o que foi feito. As tarefas podem ser texto livre ou estar ligadas a materiais da biblioteca e a seções específicas.
- **Modo de prática.** Faça uma sessão cronometrada com metrônomo integrado e registre BPM, figura, avaliações, notas e resultados por seção. Também é possível registrar sessões sem uma tarefa.
- **Métodos de estudo.** Marque os recursos que você usa (mãos separadas, variações rítmicas, acentos…) enquanto pratica, planeje-os em tarefas, rotinas e repetições, e registre se cada resultado foi tocado com ou sem eles. A preparação conta apenas os resultados sem métodos. Os métodos adicionados na hora são oferecidos como padrão na vez seguinte, e o botão do último andamento abre as três últimas sessões daquela seção.
- **Biblioteca.** Guarde peças, estudos, técnica, exercícios e teoria em um só lugar. Cada item pode ter seções, andamento-alvo, etiquetas, técnicas, favoritos e situação no repertório.
- **Coleções e repertório.** Organize o material em coleções e marque os itens que podem ser apresentados como parte do repertório.
- **Aulas.** Agende aulas recorrentes, registre notas, use a tela de aula ao vivo, prepare o resumo para o professor e transforme as lições em tarefas de prática.
- **Ferramentas.** Inclui afinador, uma página própria para o metrônomo, histórico de sessões, análises e um resumo semanal para imprimir.
- **Backup e portabilidade.** Exporte e importe backups JSON. O app também exporta CSV e oferece os fluxos de arquivos locais usados pelo projeto.
- **Local por padrão.** Os dados ficam no dispositivo (SQLite). Neste repositório não há contas nem banco de dados em servidor.
- **Android.** Um app nativo para celulares e tablets.

## Idiomas disponíveis

A interface está disponível em inglês (Estados Unidos e Reino Unido), italiano, espanhol (Espanha e América Latina), português (Brasil e Portugal), alemão e chinês.

## Tecnologias

- Kotlin e Jetpack Compose
- SQLite (`androidx.sqlite`) para os dados, com telas que se atualizam quando eles mudam
- Navigation 3 e kotlinx.serialization
- JUnit, Robolectric e testes de interface do Compose
- Material Symbols do Google para os ícones

## Para quem vem da versão React ou React Native

As versões anteriores, web/Capacitor (React) e React Native, estão obsoletas. O diário delas é trazido para cá com um backup:

1. No app anterior, abra os ajustes e escolha exportar o backup dos dados (**Export data backup** em inglês). Faça isso antes de instalar este: o app React Native tem o mesmo id e é substituído, enquanto o app React continua instalado ao lado.
2. Instale este app e, na primeira abertura, toque em **Importar backup** na tela que pergunta seu nome. Depois disso, o mesmo botão fica em Configurações, onde substitui o diário já existente.

Nome, matérias, biblioteca, tarefas e sessões vêm por inteiro. As gravações de áudio não fazem parte do backup.

## Desenvolvimento local

Requisitos: JDK 21 ou mais recente e o Android SDK (Android 8.0 ou mais recente no dispositivo), com um emulador ou celular conectado.

```bash
# Compilar e instalar o app de depuração, ao lado do publicado
./gradlew installDebug

# Lint e testes
./gradlew lintRelease testDebugUnitTest

# Testes no dispositivo conectado
./gradlew connectedDebugAndroidTest

# APK de depuração, copiado para ./virtuoso-debug.apk
./build-apk.sh

# APK de versão (app/build/outputs/apk/release)
./gradlew assembleRelease
```

## Versões e atualizações no Android

- A versão é `versionName` em `gradle.properties`. Uma tag `v*` faz o GitHub Actions testar e compilar o APK Android e publicá-lo como GitHub Release (`virtuoso.apk`).
- O app verifica a última versão ao abrir e mostra um aviso de atualização com um link para baixar. A instalação é manual.
- **Limitação da assinatura:** os APKs de versão são assinados com a chave de depuração, para que se instalem sobre o app já presente sem desinstalar (desinstalar apaga os dados locais). O repositório precisa do secret `DEBUG_KEYSTORE_B64` com esse mesmo `~/.android/debug.keystore`. A chave de depuração tem uma senha conhecida por todos e é compartilhada por todas as compilações de depuração da máquina: serve para uso pessoal, não para uma distribuição mais ampla nem para a Play Store. Exporte um backup antes de mudar para uma chave própria, o que exige reinstalar uma vez.

**Publicar uma nova versão** (todo o resto é automático):

1. Faça commit e push do trabalho para `main`.
2. Defina `versionName` em `gradle.properties`, faça commit e crie a tag: `git tag -a v1.2.3 -m v1.2.3`.
3. `git push --follow-tags`: o GitHub Actions compila o APK e publica a versão.
4. Os celulares com o app instalado mostram o aviso de atualização na próxima abertura; toque nele e instale o APK sobre o app existente.

## Notas do projeto

- Os dados de prática ficam no dispositivo, a menos que você os exporte.

## Licença

Copyright (C) 2026 Giulio Leuci

Este projeto é licenciado sob a GNU General Public License v3.0. Veja [LICENSE](LICENSE) para o texto completo.
