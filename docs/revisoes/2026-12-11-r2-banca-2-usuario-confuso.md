# Banca 2 - Usuario confuso (720af1f..812535c)

Lido: DashboardView.java (buildMemoryCleanupSection, onCleanRamClicked, showCleanRamResult), MemoryCleaner.java, docs/roteiro-testes-elevados.md, run-as-admin.bat, scripts/, README.md. Nada foi executado.

## Queixas anteriores: resolvidas?
- Botoes em ingles ("EMPTY ...") -> agora "ESVAZIAR ..." (DashboardView:151-163). Resolvido.
- Mensagem de erro sem Administrador sem dizer o que fazer -> RUN_AS_ADMIN_HINT (MemoryCleaner:60-61) e ntStatusHint (MemoryCleaner:192-199). Resolvido em parte (ver ALTO-1).
- Verde enganoso quando a RAM livre nao sobe -> estilo neutro (DashboardView:248-254). Resolvido em parte (ver MEDIO-1).
- Acentos nas mensagens do MemoryCleaner e dos botoes -> corrigidos. Sobrou o dialogo de confirmacao (MEDIO-3).

## Novos problemas

**ALTO-1. A dica manda abrir um .bat que quem usa o .exe empacotado nao tem.**
MemoryCleaner:60-61 diz "pelo run-as-admin.bat, ou clique direito no atalho/NitroBoost.exe". O run-as-admin.bat fica na raiz do repo (nao em scripts/) e aponta para `target\dist\NitroBoost\NitroBoost.exe` (run-as-admin.bat:`set EXE=%~dp0target\dist\...`). O jpackage-build.bat so gera a pasta `target\dist\NitroBoost` (jpackage-build.bat:65) e diz para copiar so ela; o .bat nao vai junto. Quem recebeu so a pasta le uma instrucao impossivel. Tambem nao existe "atalho" criado por nada no projeto (so o nome generico). Sugestao: dizer so "clique direito em NitroBoost.exe > Executar como administrador" na mensagem; deixar o .bat para o README/roteiro.

**MEDIO-1. Mensagem neutra se contradiz quando o botao clicado ja e o Esvaziar Standby / Modo Pre-Jogo.**
DashboardView:249-254: qualquer botao cuja RAM livre subiu menos de 1 MB mostra "A RAM livre nao subiu: a memoria foi para o cache (Standby). Para liberar de vez, use o Modo Pre-Jogo ou Esvaziar Standby." Se o usuario acabou de clicar em Modo Pre-Jogo ou Esvaziar Standby (cache ja vazio, ou outro programa consumiu a RAM no meio), a tela manda ele fazer o que acabou de fazer, e a explicacao "foi para o cache" e falsa. O roteiro (linhas da tabela do item 1) so preve a mensagem neutra para Working Sets, Modified e Prioridade 0, entao esse caso nao esta documentado. O limite `< 1` tambem pega queda grande (ex: -300 MB) e mostra o mesmo texto. Sugestao: texto neutro especifico por botao (ou so para Working Sets/Modified).

**MEDIO-2. Mensagens de erro longas e com jargao no mesmo rotulo.**
Falha sem privilegio vira: "Falha: Nao foi possivel habilitar um privilegio necessario para limpar a RAM (<erro tecnico do Windows>). Feche o NITRO BOOST e abra de novo como Administrador: pelo run-as-admin.bat, ou clique direito no atalho/NitroBoost.exe > "Executar como administrador"." (DashboardView:241-243 + MemoryCleaner:168-169). Com NTSTATUS: "O Windows recusou o comando 'MemoryPurgeStandbyList' (codigo NTSTATUS 0x...). Falta privilegio (o app nao esta elevado de verdade). Feche..." repete a mesma ideia 2 vezes e cita o nome interno em ingles junto de botao em portugues. Default (MemoryCleaner:198) manda "anotar o codigo no relatorio de testes", frase de desenvolvedor para um usuario leigo. Sugestao: 1 frase do que aconteceu + 1 do que fazer; codigo tecnico so em parenteses no fim.

**MEDIO-3. Dialogo de confirmacao ainda sem acento e com nome em ingles.**
DashboardView:206-207: "E seguro, mas o ganho e temporario ... enquanto o Windows rele do disco" (sem "É", "é", "relê"). Cabecalho e titulo (DashboardView:203-204) usam o nome em ingles ("Empty Standby List") com o botao em portugues (comentario DashboardView:149 explica o motivo, mas o leigo clica em "ESVAZIAR STANDBY" e ve outro nome). Mistura de idioma/acento que a rodada deveria ter fechado.

**MEDIO-4. Jargao sem explicacao nos proprios botoes.**
"Working Sets", "Modified", "Standby", "Modified Page List" (DashboardView:143, 154-161) so sao explicados no roteiro (docs/roteiro-testes-elevados.md, glossario do item 1), nao na tela; tooltip nao existe (grep Tooltip = 0). O texto novo "vai para o cache (Standby), nao para a RAM livre" usa um termo que o painel nunca define. O texto do rotulo "Comandos individuais (opcionais: ...)" (DashboardView:178-179) e longo para uma legenda.

**BAIXO-1. Roteiro: pequenas inconsistencias.**
- Item 1 diz mensagem "verde, (+Z MB)" mas o codigo mostra "(+Z MB)" dentro de "RAM livre: A MB -> B MB (+Z MB). Comando '...' executado com sucesso." (nao e so isso). OK, mas o nome interno do comando aparece nessa frase.
- Roteiro "Mensagem vermelha que diz como abrir como Administrador (run-as-admin.bat ou clique direito)" bate com o codigo, mas herda o ALTO-1: o passo 6 pede `run-as-admin.bat` (corretamente, no repo), mas a mensagem do app e para quem NAO tem o repo.
- "Abrir o app sem elevar (`.\mvnw.cmd javafx:run`)" e a mensagem diz "Feche e abra pelo run-as-admin.bat", mas o .bat abre o .exe empacotado, nao o javafx:run: quem testa pelo Maven precisa gerar o pacote antes (run-as-admin.bat da erro "Rode primeiro: scripts\jpackage-build.bat"). Falta esse aviso no passo "Mensagem de erro sem Administrador".
- Pre-requisito do contador: "105/105 ... 1 pulado" e verificavel? NAO CONFIRMADO (nao rodei os testes).

**BAIXO-2. Contraste do estado neutro.** `.text-secondary` (#7A7A7A, 12px, nitroboost-carbon.css:132-135) e a cor de rotulo "neutro" com texto longo sobre fundo carbono. Legibilidade ruim para a mensagem mais explicativa. NAO CONFIRMADO visualmente (app nao rodado).

## Nao confirmado
- Aparencia real (quebra de linha, largura dos 4 botoes em linha unica com nomes mais longos como "ESVAZIAR STANDBY (PRIORIDADE 0)"): app nao rodado.
- Existencia de atalho "NitroBoost" criado por instalador: nenhum encontrado no repo.
