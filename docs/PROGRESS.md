# 📈 PROGRESS — NITRO BOOST

Histórico de progresso do projeto, atualizado ao final de cada fase concluída.

---

## 2026-07-23 — Fase 0 concluída (Setup e Fundamentos)

Setup inicial completo do projeto. Resumo do que foi feito:

- **Git:** repositório local já existia (`git init` prévio); foi criado o repositório remoto
  privado no GitHub (`gh repo create nitroboost --private --source=. --remote=origin`) e o branch
  `master` foi enviado para `origin`.
- **Maven:** `mvn` não estava instalado globalmente no ambiente — o **Maven Wrapper** (`mvnw` /
  `mvnw.cmd`) foi baixado/configurado manualmente (aponta para Maven 3.9.9 e maven-wrapper 3.3.2,
  ambos resolvidos do Maven Central). Ver `BLOCKERS.md` item 1.
- **`pom.xml`:** projeto Maven criado com Java 21 (`maven.compiler.release=21`) e dependências:
  `javafx-controls`/`javafx-fxml` 21.0.12 (via `org.openjfx:javafx-maven-plugin` 0.0.8, que resolve
  os jars nativos pelo classifier do SO automaticamente), `oshi-core` 7.4.1, `jna`/`jna-platform`
  5.19.1, `org.xerial:sqlite-jdbc` 3.53.2.1, `jackson-databind` 2.22.1. Também configurado
  `exec-maven-plugin` (para rodar classes de teste isoladas sem abrir a UI) e
  `maven-compiler-plugin`.
- **Estrutura de pastas:** criada exatamente conforme a seção 3 da documentação —
  `src/main/java/com/nitroboost/{core,actions,knowledge,ui,db}` e `Main.java`, além de
  `src/main/resources/{knowledge-base.json, theme/, tutorials/}`. As pastas `actions/`,
  `knowledge/` e `ui/` ficam vazias por ora — populadas a partir da Fase 1 em diante.
- **`Main.java`:** aplicação JavaFX mínima — inicializa o banco (schema), imprime specs de
  hardware via OSHI no console, e abre uma janela vazia com o título "NITRO BOOST"
  (`StackPane` com um `Label`).
- **Teste OSHI:** `com.nitroboost.core.HardwareInfoPrinter` — lê e imprime CPU (nome, núcleos,
  % de uso) e RAM (usada/total) via `oshi.SystemInfo`. Testado isoladamente via
  `./mvnw exec:java -Dexec.mainClass=com.nitroboost.core.HardwareInfoPrinter` — funcionou,
  imprimiu specs reais da máquina de desenvolvimento.
- **Teste JNA:** `com.nitroboost.core.JnaNativeTest` — chama `Kernel32Util.getComputerName()`
  (API de alto nível do `jna-platform`) e um binding manual direto a `GetTickCount64` da
  `kernel32.dll` (demonstrando mapeamento manual de DLL nativa). Testado isoladamente — funcionou,
  retornou o nome do computador e o uptime do Windows.
- **`DatabaseManager.java` + `db/schema.sql`:** schema com as 4 tabelas pedidas (`items`,
  `actions_history`, `backups`, `locks`, com índices e foreign keys entre elas). O banco SQLite
  fica em `%USERPROFILE%\.nitroboost\nitroboost.db` (caminho dinâmico via `user.home`, nunca
  hardcoded). `initializeSchema()` lê `schema.sql` do classpath (empacotado via configuração extra
  de `<resources>` no `pom.xml`, já que o arquivo fica em `src/main/java/.../db/` e não em
  `src/main/resources/`) e executa cada `CREATE TABLE IF NOT EXISTS` / `CREATE INDEX`. Testado
  isoladamente via `./mvnw exec:java -Dexec.mainClass=com.nitroboost.db.DatabaseManager` — as 4
  tabelas foram criadas e confirmadas com uma consulta a `sqlite_master`. Um bug no parser
  simplificado do schema (semicolon dentro de um comentário quebrando o split) foi encontrado e
  corrigido nesse processo — ver `BLOCKERS.md` item 3.
- **Build:** `./mvnw -q compile` e `./mvnw -q package -DskipTests` rodam sem erros;
  `target/nitroboost.jar` gerado com sucesso.
- **`README.md`, `PROGRESS.md`, `BLOCKERS.md`:** criados.
- **`.gitignore`:** criado (ignora `target/`, `*.class`, IDEs, arquivos `.db*` soltos no projeto,
  `desktop.ini`).

### Não validado neste ambiente (ação pendente do usuário)

A abertura visual da janela JavaFX (`javafx:run`) **não foi validada de forma síncrona** neste
ambiente automatizado, pois trava o processo aguardando a janela ser fechada (sem sessão gráfica
interativa aqui). O build compila e empacota sem erros até o ponto de `primaryStage.show()`, mas a
confirmação visual final (janela abre, título correto, sem exceção) deve ser feita pelo usuário
rodando `.\mvnw.cmd clean javafx:run` na máquina real. Ver `BLOCKERS.md` item 2.

### Critério de conclusão da Fase 0 (conforme documentação)

- [x] App compila e a lógica de inicialização roda sem exceção (banco + OSHI) antes de abrir a
      janela — validado via build/testes isolados.
- [ ] Confirmação visual de que a janela JavaFX realmente abre — pendente, deve ser feita pelo
      usuário na máquina real (ver comando acima).
- [x] Specs de hardware impressas no console via OSHI — validado.
- [x] Banco SQLite existe localmente com as 4 tabelas criadas — validado.

Próximo passo (não iniciado): **Fase 1 — MVP Core (Processos, Serviços, Startup)**.

---

## 2026-07-23 — Fase 1 concluída (MVP Core: Processos, Serviços, Startup)

Fluxo completo escanear → classificar → agir → backup → reverter, validado via console
(`Phase1ConsoleDemo`). Resumo do que foi feito:

- **`ProcessScanner`** (`core/`): lista processos via OSHI (`OperatingSystem.getProcesses()`) com
  nome, PID, RAM e % CPU; busca por PID.
- **`ServiceScanner`** (`core/`): lista serviços do Windows via PowerShell `Get-Service`/`Get-CimInstance`,
  extraindo nome, estado (Running/Stopped) e tipo de inicialização.
- **`StartupScanner`** (`core/`): lê `HKCU\...\Run`, `HKLM\...\Run` via `reg query` e as pastas de
  Startup (usuário e "All Users"), sempre resolvendo os caminhos dinamicamente (`%APPDATA%`,
  `%PROGRAMDATA%` etc. — nunca hardcoded).
- **`ActionExecutor`** (`actions/`): `killProcess`, `restoreProcess`, `stopService`,
  `disableService`, `disableStartupItem`/`restoreStartupItem` — todos com try/catch, backup prévio
  obrigatório e registro no histórico (`actions_history`), mesmo quando a ação falha.
- **`BackupManager`** (`actions/`, versão básica): `snapshotBeforeAction` grava snapshot em JSON
  na tabela `backups` antes de qualquer ação; `restore`/métodos específicos revertem a partir do
  snapshot salvo.
- **Base de conhecimento:** `knowledge-base.json` expandido para **30 itens** (processos, serviços
  e entradas de startup comuns do Windows 11 — OneDrive, Xbox Game Bar, Widgets, telemetria etc.),
  com descrições em português claro. `KnowledgeBase.java` (`knowledge/`) carrega via Jackson e
  permite consulta por nome.
- **Persistência:** `ItemRepository` e `ActionHistoryRepository` (`db/`) para gravar itens
  escaneados e histórico de ações no SQLite.
- **Integração/teste (`Phase1ConsoleDemo`):** escaneia processos/serviços/startup, classifica cada
  item pela base de conhecimento, e roda dois round-trips reais de ação + backup + reversão:
  1. Mata e restaura um processo de teste (`ping.exe`, escolhido por ser um executável clássico
     que mantém o mesmo PID durante toda a execução — ver bug corrigido abaixo).
  2. Desativa e restaura uma entrada de registro de teste própria (`NitroBoostTestEntry` em
     `HKCU\...\Run`), nunca uma entrada real do usuário.
  Nenhuma ação foi feita em processo, serviço ou entrada de startup essencial da máquina real.

### Bug encontrado e corrigido durante o teste

O teste de kill/restore de processo usava inicialmente `notepad.exe` como processo de teste e
falhava de forma **intermitente**. Causa raiz: no Windows 11, `notepad.exe` (System32) é um stub de
app empacotada (MSIX) que repassa a execução para um processo host com outro PID e encerra sozinho
quase imediatamente — o PID capturado pelo `ProcessBuilder` às vezes já tinha morrido antes do
`killProcess` rodar. Corrigido trocando o processo de teste para `ping.exe -n 60 127.0.0.1`, um
executável clássico que mantém PID estável durante 60s. Reexecutado o teste várias vezes após a
correção — 100% de sucesso, sem processos órfãos deixados na máquina.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase1ConsoleDemo` — roda até o fim,
  imprime top 10 processos por RAM, até 15 serviços em execução (132 no total), itens de startup
  reais da máquina, e os dois round-trips de ação/backup/reversão com sucesso.

Todos os itens do checklist da Fase 1 estão marcados `[x]` em
`NITRO-BOOST-documentacao-completa.md`.

Próximo passo (não iniciado): **Fase 2 — Segurança e Controle (Backup completo + Lock + Histórico)**.

---

## 2026-07-23 — Fase 2 concluída (Segurança e Controle: Backup completo + Lock + Histórico)

Nenhuma ação passa mais batido: todo item pode ser protegido contra alterações, e toda ação
(inclusive as recusadas) fica registrada no histórico com rastro completo até o backup que a
originou. Resumo do que foi feito:

- **`LockManager`** (`actions/`, novo): `lockItem(name, type, reason)` marca um item como
  protegido na tabela `locks` (usa `INSERT ... ON CONFLICT(item_id) DO UPDATE` para ser
  idempotente) e atualiza o flag de conveniência `items.is_locked`; `unlockItem(name, type)`
  remove a proteção; `isLocked(name, type)` é a consulta usada pelo `ActionExecutor` antes de
  agir. Cria o item no catálogo automaticamente se ainda não existir (nunca falha por FK). Toda
  chamada de `lockItem`/`unlockItem` grava uma entrada `lock`/`unlock` em `actions_history`.
- **`ActionExecutor` — verificação de bloqueio:** `killProcess`, `stopService`/`disableService`
  (via `runServiceAction`, exceto a variante `enable` usada em restores) e `disableStartupItem`
  agora chamam `LockManager.isLocked` **antes** de criar qualquer backup ou tocar no sistema
  operacional. Se o item estiver bloqueado, a ação é recusada sem exceção — devolve um
  `ActionResult(success=false, ...)` com mensagem clara e grava a recusa em `actions_history`
  (com `previous_state` preenchido e `new_state = null`), sem criar backup nenhum.
- **Rastreabilidade backup ↔ histórico:** `BackupManager` ganhou `linkToHistory(backupId,
  historyId)` e `findByActionHistoryId(historyId)`. Como o backup é criado *antes* da ação (e
  portanto antes de existir uma entrada de histórico para referenciar), o vínculo é feito logo
  depois: `ActionHistoryRepository.record(...)` agora retorna o id gerado, e o helper interno
  `recordHistory` do `ActionExecutor` usa esse id para popular `backups.action_history_id`
  (coluna que já existia no schema mas não era usada).
- **Histórico completo:** `ActionHistoryRepository` ganhou `HistoryEntry` (record tipado),
  `findById(id)` e `findRecent(limit)` (mais recente primeiro); `printRecentHistory` foi
  reescrito para reusar `findRecent` em vez de duplicar a consulta.
- **Reversão por entrada de histórico:** `ActionExecutor.restoreFromHistory(historyId)` busca a
  entrada de histórico, localiza o backup vinculado a ela (com fallback para o backup mais
  recente não restaurado do mesmo item, caso o vínculo direto não exista), e despacha para
  `restoreProcess`/`restoreService`/`restoreStartupItem` conforme o tipo do item.
- **Integração/teste (`Phase2ConsoleDemo`):** dois cenários completos via console, cada um contra
  um item de teste próprio (processo `ping.exe` de teste; entrada de registro de teste
  `NitroBoostTestEntryFase2` em `HKCU\...\Run`, nunca uma entrada real):
  1. Bloqueia o item → tenta agir (kill / disable) → confirma que a ação foi **recusada** (sem
     backup criado, item intacto) → desbloqueia → age novamente → confirma sucesso → localiza a
     entrada de histórico recém-criada e reverte via `restoreFromHistory(historyId)` (não
     `restoreProcess`/`restoreStartupItem` diretamente, para validar o caminho novo de ponta a
     ponta) → confirma que o item voltou ao estado original.
  Nenhuma ação foi feita em processo, serviço ou entrada de startup essencial da máquina real; ao
  final da execução não sobrou nenhum processo `ping` órfão nem entrada de registro de teste.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase2ConsoleDemo` — roda até o fim. Trecho
  relevante confirmando a recusa por bloqueio:
  ```
  lockItem() -> sucesso=true | Item 'PING' (process) bloqueado com sucesso.
  Tentando matar o processo bloqueado...
  killProcess() [item bloqueado] -> sucesso=false | Acao 'kill' recusada: o item 'PING' esta
  bloqueado (protegido). Desbloqueie o item manualmente antes de tentar novamente.
  [OK] Acao recusada corretamente: nenhum backup criado, processo continua vivo.
  Processo ainda vivo apos tentativa recusada: true
  ```
  e, após desbloquear, o round-trip completo com reversão por histórico:
  ```
  killProcess() [item desbloqueado] -> sucesso=true | Processo 'PING' (PID 31564) finalizado
  com sucesso.
  Entrada de historico #16 localizada para a acao 'kill'.
  restoreFromHistory(#16) -> sucesso=true | Processo 'PING' relancado com sucesso (novo PID 7492).
  ```
  O mesmo padrão (bloqueio recusa → desbloqueio permite → reversão por histórico) foi repetido e
  validado com sucesso para o item de startup de teste.
- Verificado após a execução: nenhum processo `ping.exe` órfão (`Get-Process ping` vazio) e
  nenhuma entrada `NitroBoostTestEntryFase2` remanescente no registro.

Todos os itens do checklist da Fase 2 estão marcados `[x]` em
`NITRO-BOOST-documentacao-completa.md`.

Próximo passo (não iniciado): **Fase 3 — Expansão de Varredura**.

---

## 2026-07-23 — Fase 3 concluída (Expansão de Varredura)

As 7 áreas de varredura definidas no plano original agora estão cobertas: processos, serviços,
startup (Fase 1) + tarefas agendadas, plano de energia, telemetria e bloatware (Fase 3). Todos os
4 novos scanners e as respectivas ações seguem exatamente o mesmo padrão (lock → backup → ação →
histórico) já validado nas Fases 1 e 2. Resumo do que foi feito:

- **`TaskSchedulerScanner`** (`core/`): lista tarefas agendadas via `schtasks /query /fo CSV`
  (formato CSV simples, só com as 3 colunas necessárias - nome, próxima execução, status - mais
  fácil de parsear que o modo verboso `/v`). O parser descarta linhas de cabeçalho de forma
  robusta verificando se a primeira coluna começa com `\` (todo nome de tarefa real começa com
  `\`), em vez de assumir que só a primeira linha é cabeçalho - necessário porque o `schtasks`
  repete o cabeçalho a cada "página" interna quando há muitas tarefas (274 tarefas nesta máquina).
- **`PowerPlanScanner`** (`core/`): lista planos de energia via `powercfg /list` e identifica o
  ativo. O regex de parsing busca apenas o padrão do GUID (`xxxxxxxx-xxxx-...`) em vez do texto
  fixo `"Power Scheme GUID:"`, porque esse texto é traduzido pelo Windows conforme o idioma do
  sistema (nesta máquina, em português, a linha real é `"GUID do Esquema de Energia:"`) - bug
  encontrado e corrigido durante o teste (ver seção de bugs abaixo).
- **`TelemetryScanner`** (`core/`): mapeia 7 chaves de registro conhecidas relacionadas a
  telemetria/relatórios/personalização do Windows 11 (nível de telemetria via política e via
  configuração normal, ID de publicidade, experiências personalizadas, frequência de pedidos de
  feedback, relatório de erros do Windows, rastreamento de apps mais usados), com descrição em
  português para cada uma. `readValue()` lê o valor atual via `reg query` de forma defensiva
  (chave/valor ausente = estado válido "não definido", não é erro).
- **`BloatwareScanner`** (`core/`): lista apps UWP do usuário atual via PowerShell
  `Get-AppxPackage` (mesmo padrão de arquivo temporário + UTF-8 do `ServiceScanner`, pelo mesmo
  motivo de evitar corrupção de acentuação). Classifica por substring (case-insensitive, já que
  nomes de pacote mudam de versão para versão do Windows) nas categorias pedidas - Widgets,
  Copilot, Game Bar, Xbox (apps auxiliares e app principal), OneDrive - mais uma categoria extra
  `OTHER_KNOWN_BLOAT` para bloatware comum adicional (Cortana, Solitaire, Bing News/Weather, Zune
  Music/Video, Office Hub, Feedback Hub, People, Mail and Calendar, To Do). Na máquina de
  desenvolvimento: 134 apps UWP instalados, 16 reconhecidos como bloatware conhecido.
- **`ActionExecutor`** (`actions/`, expandido): 4 pares de métodos novos, todos seguindo o mesmo
  contrato das Fases 1/2 (checar `LockManager.isLocked` antes de agir, `BackupManager
  .snapshotBeforeAction` antes de qualquer alteração real, `recordHistory` sempre, inclusive em
  recusas por bloqueio):
  - `disableScheduledTask`/`enableScheduledTask`/`restoreScheduledTask` - via
    `schtasks /change /tn <nome> /disable|/enable`.
  - `switchPowerPlan`/`restorePowerPlan` - via `powercfg /setactive <guid>`; o backup guarda o
    GUID+nome do plano que estava ativo antes da troca. Item de catálogo usa um nome fixo
    (`ActivePowerPlan`), já que só existe "o plano ativo" como conceito, não um item por plano.
  - `setTelemetryValue`/`restoreTelemetryValue` - via `reg add .../t REG_DWORD` para alterar, e
    `reg add` (com o valor original) ou `reg delete` (se a chave não existia antes) para reverter,
    conforme o que o backup capturou.
  - `uninstallBloatwareApp`/`restoreBloatwareApp` - via PowerShell `Remove-AppxPackage -Package
    <PackageFullName>` (aceita um parâmetro `whatIf` que adiciona `-WhatIf` ao comando - ver
    decisão de segurança abaixo). O restore é "melhor esforço": tenta re-registrar o pacote a
    partir do `AppxManifest.xml` na pasta de instalação capturada no backup
    (`Add-AppxPackage -Register`) - só funciona se os arquivos ainda existirem em disco, uma
    limitação inerente da plataforma Appx (não há como "desfazer" uma desinstalação de forma
    totalmente confiável sem reinstalar pela Microsoft Store). Isso está documentado no próprio
    Javadoc do método.
  - `restoreFromHistory` (já existente desde a Fase 2) foi estendido para despachar também os
    tipos `task`, `powerplan`, `telemetry` e `bloatware`.
- **Base de conhecimento:** `knowledge-base.json` expandido de 27 para **66 itens** - 6 tarefas
  agendadas comuns do Windows (CEIP/Compatibility Appraiser/Error Reporting), 8 planos de energia
  (versões em inglês e português dos 4 planos padrão/ocultos do Windows, já que o nome retornado
  por `powercfg /list` depende do idioma do sistema), 7 chaves de telemetria (uma entrada por
  chave mapeada no `TelemetryScanner`) e 14 itens de bloatware (Widgets, Copilot, Game Bar, os dois
  grupos de apps do Xbox, OneDrive como UWP, mais bloatware comum adicional).
- **`Phase3ConsoleDemo`:** demonstração de integração via console cobrindo as 4 sub-fases, testada
  de ponta a ponta na máquina de desenvolvimento.

### Decisões de segurança tomadas para os testes (regra explícita da Fase 3)

- **Tarefas agendadas:** a listagem roda contra as 274 tarefas reais da máquina (somente leitura,
  sem risco). O teste de bloqueio/desativação/reversão roda **apenas** contra uma tarefa de TESTE
  própria (`NitroBoostTestTaskFase3`, agendada para `01/01/2099` - nunca executa de fato),
  criada e removida pelo próprio `Phase3ConsoleDemo`. Nenhuma tarefa real do sistema/usuário foi
  desativada.
- **Plano de energia:** a listagem roda contra os planos reais da máquina (leitura). Esta máquina
  de desenvolvimento expõe **apenas 1 plano visível** via `powercfg /list` (Equilibrado/Balanced -
  provavelmente por política/OEM, já que `powercfg -duplicatescheme` consegue criar planos novos
  que continuam não aparecendo em `/list`, sugerindo alguma restrição de visibilidade no sistema).
  Como a regra pede para gravar o plano original e restaurá-lo ao final "sem exceção", mas não
  havia um segundo plano real pré-existente para testar a troca sem depender do único plano real,
  o teste criou um **plano de TESTE próprio** (`powercfg -duplicatescheme <guid original>`,
  renomeado para "NitroBoostTestPlan"), trocou para ele via `ActionExecutor.switchPowerPlan`
  (o mesmo caminho de código usado em produção), confirmou a troca, **reverteu para o plano
  original via `ActionExecutor.restorePowerPlan`** e removeu o plano de teste
  (`powercfg -delete`) - com uma rede de segurança adicional no `finally` que força
  `powercfg /setactive <guid original>` novamente caso a reversão não tenha sido confirmada.
  Verificado ao final (both durante o teste automatizado e manualmente via `powercfg /list`
  depois): o plano ativo da máquina é `Equilibrado` (o mesmo de antes do teste, mesmo GUID), e o
  plano de teste foi removido sem deixar rastro.
- **Telemetria:** a leitura das 7 chaves conhecidas roda contra o registro real (somente leitura,
  sem risco - nenhum valor real foi alterado). O teste de "alterar com backup" roda **apenas**
  contra uma chave de TESTE própria e fabricada (`HKCU\Software\NitroBoostTest\TelemetryTestFlag`,
  que não corresponde a nenhuma das 7 chaves reais mapeadas), removida ao final (`reg delete`)
  independentemente do resultado do teste.
- **Bloatware:** a listagem roda contra os 134 apps UWP reais instalados (leitura via
  `Get-AppxPackage`, sem risco). **Nenhum app UWP foi desinstalado de verdade neste teste
  automatizado.** O método `uninstallBloatwareApp()` foi exercitado com o parâmetro `whatIf=true`,
  que adiciona `-WhatIf` ao comando PowerShell `Remove-AppxPackage` - o comando roda de verdade
  (validando que o nome do pacote e a sintaxe estão corretos), mas o próprio PowerShell garante que
  nada é alterado no sistema quando `-WhatIf` está presente. Confirmado após o teste: o app usado
  na validação (`Microsoft.Windows.PeopleExperienceHost`) continua instalado.

### Bug encontrado e corrigido durante o teste

O `PowerPlanScanner` inicialmente buscava o texto fixo `"Power Scheme GUID:"` na saída do
`powercfg /list`, que só existe no Windows em inglês - nesta máquina (Windows em português), a
saída real é `"GUID do Esquema de Energia:"`, então o parser retornava 0 planos. Corrigido trocando
o regex para buscar apenas o padrão do GUID em si (`xxxxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`),
ignorando o texto ao redor - funciona em qualquer idioma do Windows. O `TaskSchedulerScanner`
teve um ajuste semelhante: em vez de assumir que só a primeira linha da saída do `schtasks` é
cabeçalho, o parser agora descarta qualquer linha cuja primeira coluna não comece com `\` (todo
nome de tarefa real começa com `\`) - necessário porque o `schtasks` repete a linha de cabeçalho
a cada "página" interna quando há muitas tarefas agendadas (essa máquina tem 274).

### Build e testes

- `./mvnw -q compile` - OK, sem erros.
- `./mvnw exec:java -Dexec.mainClass=com.nitroboost.core.TaskSchedulerScanner` /
  `...PowerPlanScanner` / `...TelemetryScanner` / `...BloatwareScanner` - os 4 scanners testados
  isoladamente contra a máquina real antes da integração, confirmando parsing correto.
- `./mvnw exec:java -Dexec.mainClass=com.nitroboost.Phase3ConsoleDemo` - roda até o fim, cobrindo
  as 4 sub-fases com sucesso: bloqueio recusa a ação em tarefa de teste → desbloqueio permite →
  desativar/reverter tarefa de teste; trocar/reverter plano de energia de teste (com o plano
  original confirmado restaurado); alterar/reverter chave de telemetria de teste; validar comando
  de desinstalação de bloatware em modo `-WhatIf` sem alterar nada. Histórico completo (30 entradas
  mais recentes) impresso ao final, mostrando todas as ações (inclusive a recusa por bloqueio) com
  seus ids de backup vinculados.
- Verificado manualmente após a execução (`powercfg /list`, `schtasks /query`, `reg query`,
  `Get-AppxPackage`): nenhum resíduo de teste ficou na máquina - plano de energia original ativo,
  tarefa de teste removida, chave de registro de teste removida, app de bloatware usado na
  validação continua instalado.

Todos os itens do checklist da Fase 3 estão marcados `[x]` em
`NITRO-BOOST-documentacao-completa.md`.

Próximo passo (não iniciado): **Fase 4 — Interface Gráfica (JavaFX) — Tema Booster Gamer**.

---

## 2026-07-23 — Fase 4 concluída (Interface Gráfica JavaFX — Tema Booster Gamer)

Toda a interface grafica descrita na Fase 4 foi implementada em Java puro (sem FXML, conforme
recomendado no guia de skills tecnicas para telas dinamicas), conectada ao backend real (nenhuma
logica de negocio foi reimplementada na UI - ela so chama `ActionExecutor`/`LockManager`/
`ActionHistoryRepository` ja validados nas Fases 1 a 3). Resumo do que foi feito:

### 4.1 Tema visual "Carbono & Verde Turbo"

- **`src/main/resources/theme/nitroboost-carbon.css`** (novo): implementa a paleta oficial exata
  (fundo `#0A0A0A`, paineis `#161616`, verde neon `#39FF14`, verde tecnico `#00C853`, vermelho
  `#FF3B30`, ambar `#FFB300`, texto `#E8E8E8`/`#7A7A7A`, bordas `#2A2A2A`).
- **Textura "fibra de carbono"**: simulada 100% via CSS puro, sem PNG externo - usa
  `linear-gradient(from Npx Npx to Mpx Mpx, repeat, ...)` (o modificador `repeat` do JavaFX CSS
  permite tilear um gradiente pequeno indefinidamente) para criar um padrao diagonal tileado.
  Classe `.carbon-bg-subtle` (baixa opacidade, paineis principais) e `.carbon-bg-strong`
  (mais evidente, cabecalho/sidebar).
- **Efeitos "tech/gamer"**: glow verde via `-fx-effect: dropshadow` em `.btn-turbo` e no titulo do
  app; barra de progresso `.progress-rpm` com gradiente verde-tecnico -> verde-neon, alternando
  para vermelho (`.progress-critical`) acima de 90% (tanto CPU quanto RAM no dashboard); icones de
  status como `Circle` (JavaFX Shape) coloridos por classificacao (verde/vermelho/ambar) na tabela
  de resultados e como "badge" no modal de detalhes.
- **Tipografia (decisao pragmatica documentada)**: sem acesso de rede garantido neste ambiente para
  baixar Google Fonts (Orbitron/Rajdhani/Chakra Petch pedidas no documento), usamos fontes ja
  presentes no Windows como fallback equivalente ao estilo pedido: `"Consolas"` (monoespacada,
  visual HUD/tecnico) para titulos e numeros de destaque, `"Segoe UI"` para texto corrido legivel
  (descricoes, tutoriais). Documentado tambem no cabecalho do proprio CSS.
- **Componentes reutilizaveis**: `.btn-turbo` (botao primario, borda verde neon + glow),
  `.btn-secondary` (acoes secundarias), `.btn-danger` (acao primaria em itens classificados como
  `essencial` - reforco visual extra de cuidado), `.progress-rpm` (barra RPM).

### 4.2 DashboardView (`ui/DashboardView.java`, novo)

- Grafico `LineChart<Number, Number>` com series de CPU e RAM (%) atualizado a cada 2 segundos.
- Leitura de hardware via OSHI (mesma API usada em `HardwareInfoPrinter`) rodando em um
  `ScheduledExecutorService` de thread unica **daemon** dedicada (nunca na JavaFX Application
  Thread) - cada leitura e protegida por try/catch (uma falha pontual nunca interrompe as proximas
  execucoes agendadas, um detalhe importante de `ScheduledExecutorService` que para de reagendar
  silenciosamente se uma excecao escapar do `Runnable`). Resultado publicado de volta com
  `Platform.runLater`.
- Velocimetro: `Arc` customizado (JavaFX Shape) cujo `length` e `stroke` sao atualizados a cada
  leitura (media CPU+RAM), virando vermelho acima do limite critico de 90%.
- Botao principal "⚡ ESCANEAR SISTEMA" (`.btn-turbo`) navega para `ScanResultsView` e dispara a
  varredura.
- `shutdown()` publico para parar o `ScheduledExecutorService` ao fechar a janela (chamado por
  `Main` no `setOnCloseRequest`).

### 4.3 ScanResultsView (`ui/ScanResultsView.java`, novo)

- `TableView<ScannedItem>` unificando os 7 scanners do backend via `SystemScanTask`
  (`ui/SystemScanTask.java`, novo - um `javafx.concurrent.Task` que roda em thread separada,
  chamando `ProcessScanner`, `ServiceScanner`, `StartupScanner`, `TaskSchedulerScanner`,
  `PowerPlanScanner`, `TelemetryScanner` e `BloatwareScanner`, cada um isolado em seu proprio
  try/catch - uma falha em um scanner nunca impede os demais). Cada item e cruzado com a
  `KnowledgeBase` para obter classificacao/descricao/impactos (`ui/ScannedItem.java`, novo record
  que unifica o resultado de qualquer scanner).
- Filtro por categoria via `ComboBox` + `FilteredList` (Processos, Servicos, Inicializacao, Tarefas
  Agendadas, Planos de Energia, Telemetria, Bloatware).
- Coluna de status com `Circle` colorido pela classificacao; coluna de acoes com 3 botoes por
  linha: "Detalhes" (abre `ItemDetailView`), acao primaria (Finalizar/Desativar/Ativar/Desinstalar,
  dependendo do tipo - ver `ui/ItemActionDispatcher.java` abaixo) e Bloquear/Desbloquear (via
  `LockManager`). Toda acao roda em uma thread de fundo separada (nao trava a UI - comandos como
  PowerShell podem levar ate 20s) e o resultado volta via `Platform.runLater`.
- **`ui/ItemActionDispatcher.java`** (novo, utilitario compartilhado com `ItemDetailView` para nao
  duplicar a logica de despacho): traduz o tipo generico do `ScannedItem` (process/service/startup/
  task/powerplan/telemetry/bloatware) para a chamada especifica correta do `ActionExecutor` (ex:
  `killProcess(pid)` para processos, `switchPowerPlan(guid, nome)` para planos de energia -
  "ativar" em vez de "desativar", ja que o conceito nao se aplica a esse tipo).

### 4.4 ItemDetailView (`ui/ItemDetailView.java`, novo)

- Modal implementado como `Stage` (`Modality.WINDOW_MODAL`) em Java puro, nao um `Dialog<>` padrao,
  para ter controle total do layout/tema (aplica a mesma folha de estilos `nitroboost-carbon.css`).
- Exibe nome, badge de classificacao colorido, categoria/estado atual, descricao, impacto de
  desativar e impacto de manter - tudo vindo do `ScannedItem` (que ja carrega os dados da
  `KnowledgeBase`).
- Botoes Desativar (rotulo adaptado via `ItemActionDispatcher`) / Bloquear-Desbloquear / Ver
  Tutorial (fecha o modal e navega ate a `TutorialView` via callback).

### 4.5 HistoryView (`ui/HistoryView.java`, novo)

- `TableView` com as ultimas 100 entradas de `actions_history` via
  `ActionHistoryRepository.findRecent` (leitura local rapida, roda direto na FX thread, protegida
  por try/catch - nao ha necessidade de thread separada para uma unica consulta SQLite indexada).
- Botao "Reverter" por linha chama `ActionExecutor.restoreFromHistory(id)` em thread de fundo
  (comandos do sistema podem demorar) e recarrega a lista ao concluir. Desabilitado para acoes que
  ja falharam ou que ja sao, elas mesmas, uma reversao (`actionType == "restore"`).

### 4.6 TutorialView (`ui/TutorialView.java`, novo)

- Estrutura funcional da tela (ja conectada a navegacao principal), com uma `ListView` de exemplo
  e um card "EM BREVE" explicando que o conteudo real (deteccao de XMP, passo a passo por
  fabricante, links oficiais) e escopo da Fase 5 - propositalmente **nao antecipado** aqui, conforme
  instrucao explicita de nao inventar conteudo elaborado demais nesta fase.

### 4.7 Integração final da UI

- **`Main.java`** (reescrito): `BorderPane` principal com cabecalho HUD (`.carbon-bg-strong`),
  menu lateral (`sidebar`) com 4 botoes de navegacao (Dashboard/Resultados do Scan/Historico/
  Tutoriais) que trocam o conteudo central - a opcao mais simples e direta pedida na fase, em vez
  de `TabPane`. As 4 views sao instanciadas uma unica vez (mantem estado - ex: itens ja
  escaneados, historico ja carregado) e apenas trocadas de lugar. `AppContext.java` (novo, record)
  agrupa as instancias unicas do backend (`DatabaseManager`, `ActionExecutor`, `LockManager`,
  `KnowledgeBase`, `ActionHistoryRepository`) e e injetado nas views que precisam dele.
- `primaryStage.setOnCloseRequest` chama `DashboardView.shutdown()` para parar a thread de
  monitoramento de hardware ao fechar a janela.
- Checklist completo da Fase 4 marcado `[x]` em `NITRO-BOOST-documentacao-completa.md`.

### Validado neste ambiente (compilacao + revisao de codigo)

- `./mvnw -q compile` - **OK, sem erros** (unicos avisos sao de IDE: deprecation de
  `TableView.CONSTRAINED_RESIZE_POLICY` desde o JavaFX 20 e "unchecked varargs" em
  `getStyleClass().addAll(...)`/`getColumns().addAll(...)` - ambos inofensivos e comuns em codigo
  JavaFX, nao impedem a compilacao nem o funcionamento).
- `./mvnw -q package -DskipTests` - **OK**, `target/nitroboost.jar` gerado com o CSS do tema
  corretamente empacotado em `theme/nitroboost-carbon.css` dentro do jar (confirmado via `jar tf`).
- Revisao manual cuidadosa de cada view: bind de dados (colunas de `TableView` via
  `ReadOnlyObjectWrapper` explicito, ja que os modelos sao `record`s e nao expoem getters no padrao
  `getXxx()` esperado por `PropertyValueFactory`), threads de fundo para toda chamada ao backend que
  possa demorar (scan completo, qualquer acao do `ActionExecutor`, reversao de historico), e
  `Platform.runLater` em todo retorno de thread de fundo para a UI.

### Não validado neste ambiente (ação pendente do usuário) — mesma limitação já documentada na Fase 0

Assim como na Fase 0, **não foi possível rodar `javafx:run` de forma síncrona** neste ambiente
automatizado (trava aguardando a janela ser fechada, sem sessão gráfica interativa aqui). A
confirmação visual final de que:

- a janela abre com o tema aplicado corretamente (cores, textura de fibra de carbono, glow dos
  botões, gráfico de linha atualizando, velocímetro se movendo);
- o fluxo completo funciona na tela de verdade (escanear → ver resultados → filtrar por categoria →
  abrir detalhe de um item → desativar/bloquear → ver a entrada nova no histórico → reverter);

fica pendente de o usuário rodar, na própria máquina Windows:

```
.\mvnw.cmd clean javafx:run
```

Qualquer ajuste fino de layout/cor que só apareça na renderização real (ex: um gradiente CSS que
não tile exatamente como esperado) deve ser reportado para correção pontual — a estrutura de código
e a lógica de integração com o backend já estão implementadas e revisadas.

Nenhum bloqueio técnico novo foi encontrado durante esta fase (ver `BLOCKERS.md` - sem itens novos
da Fase 4).

Todos os itens do checklist da Fase 4 estão marcados `[x]` em
`NITRO-BOOST-documentacao-completa.md`.

Próximo passo (não iniciado, aguardando validação visual do usuário antes de prosseguir):
**Fase 5 — Tutoriais e Educação (XMP/BIOS e afins)**.

---

## 2026-07-23 — Fase 5 concluída (Tutoriais e Educação: XMP/BIOS e afins)

O NITRO BOOST agora consegue alertar sobre possível XMP/EXPO desativado e guiar o usuário até a
solução, mesmo sem poder aplicá-la sozinho (configuração de BIOS não é algo que dê para automatizar
por software). Resumo do que foi feito:

- **`MemorySpeedScanner`** (`core/`, novo): lê, via PowerShell (`Get-CimInstance
  Win32_PhysicalMemory`), a velocidade nominal/rotulada (`Speed`) e a velocidade configurada/ativa no
  momento (`ConfiguredClockSpeed`) de cada módulo de RAM instalado — mesmo padrão de temp-file +
  UTF-8 já usado em `ServiceScanner`/`BloatwareScanner`. Retorna lista vazia (nunca lança exceção)
  se o comando falhar.
- **`XmpAdvisor`** (`knowledge/`, novo): interpreta os dados do `MemorySpeedScanner` — se a
  velocidade configurada estiver abaixo de 90% da nominal, é considerado um indício (não uma
  certeza absoluta — documentado no Javadoc a limitação de que o campo SMBIOS "Speed" nem sempre
  reflete o perfil XMP mais alto do módulo) de que o XMP/EXPO está desativado na BIOS. Gera uma
  mensagem pronta em português claro para exibir na interface.
- **`src/main/resources/tutorials/xmp-bios.md`** (novo): tutorial interno "Como Habilitar o XMP (ou
  EXPO) na BIOS" — o que é, passo a passo genérico (varia por fabricante), o que fazer se algo der
  errado (Clear CMOS), e uma seção de links oficiais por fabricante (ASUS, Gigabyte, MSI, ASRock),
  tudo em português claro, sem jargão técnico excessivo (regra de ouro #10).
- **`TutorialProvider`** (`knowledge/`, novo — já previsto na estrutura de pastas da Fase 0):
  carrega os arquivos `.md` de `src/main/resources/tutorials/` a partir de um mapa simples
  chave → caminho de recurso (`Map.of("xmp-bios", "/tutorials/xmp-bios.md")`), extrai o título do
  próprio arquivo (primeira linha `# Título`) e disponibiliza por chave (`find`) ou lista completa
  (`all`) — genérico o suficiente para novos tutoriais no futuro (basta adicionar uma entrada no
  mapa), sem abstração além do necessário (YAGNI).
- **`TutorialView`** (`ui/`, reescrita): deixou de ser o placeholder "EM BREVE" da Fase 4 e passou a
  exibir o conteúdo real — lista de tutoriais (`ListView`) à esquerda, conteúdo renderizado à
  direita (renderização leve de Markdown feita à mão — títulos, subtítulos, listas e texto corrido —
  sem depender de nenhuma biblioteca externa de Markdown, desnecessária para o volume de conteúdo
  atual). Ao abrir a tela, a verificação de XMP roda em uma thread de fundo (comando PowerShell pode
  levar alguns segundos, nunca trava a UI) e, se houver indício de XMP desativado, mostra um card de
  alerta âmbar no topo com a mensagem e um botão "Ver Tutorial de XMP" que seleciona o tutorial
  correspondente na lista. Reaproveita o mesmo tema `nitroboost-carbon.css` — duas classes CSS novas
  e mínimas foram adicionadas (`.alert-card`, `.text-warning`, mais um ajuste de fundo transparente
  para `ScrollPane`, componente novo nesta fase).

### Teste da detecção de XMP via console (máquina real de desenvolvimento)

```
./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.core.MemorySpeedScanner
===== NITRO BOOST - Velocidade dos Modulos de RAM =====
Modulos detectados: 1
Fabricante=01980000802C Capacidade=16GB RatedSpeed=3200MHz ConfiguredClockSpeed=3200MHz

./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.knowledge.XmpAdvisor
===== NITRO BOOST - Indicio de XMP/EXPO Desativado =====
Dados disponiveis: true
Velocidade nominal (rated): 3200 MHz
Velocidade configurada (atual): 3200 MHz
XMP provavelmente desativado: false
Mensagem: Sua memoria RAM esta rodando a 3200 MHz, proximo da velocidade nominal do modulo
(3200 MHz). Nenhum indicio de XMP/EXPO desativado foi encontrado.
```

Nesta máquina de desenvolvimento, a velocidade configurada já é igual à nominal (3200MHz = 3200MHz)
— ou seja, nenhum indício de XMP desativado, e o card de alerta corretamente não aparece na tela de
Tutoriais. A lógica de comparação foi revisada manualmente para o caso oposto (configurada bem
abaixo da nominal, ex: 2133MHz configurado vs 3200MHz nominal), que dispararia `likelyXmpDisabled =
true` e o alerta na UI — não há como forçar esse cenário na máquina real de desenvolvimento sem
mexer fisicamente na BIOS.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.core.MemorySpeedScanner` — OK, testado
  isoladamente antes de conectar à UI (regra de ouro #9).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.knowledge.XmpAdvisor` — OK, testado
  isoladamente antes de conectar à UI.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.knowledge.TutorialProvider` — OK, carregou o
  tutorial `xmp-bios` (3078 caracteres) e extraiu o título corretamente.
- **Validação visual**: `.\mvnw.cmd clean javafx:run` rodado como processo destacado (mesma técnica
  da Fase 4 — `Start-Process` com saída redirecionada para arquivo de log, sem bloquear o terminal).
  O build recompilou os 34 arquivos-fonte sem erro, empacotou os 5 recursos (incluindo o novo
  `tutorials/xmp-bios.md`), o banco SQLite inicializou normalmente e a aplicação ficou rodando sem
  nenhuma exceção nos logs de saída/erro pelo tempo observado. O processo Java (e os processos
  filhos do Maven Wrapper) foram encerrados ao final do teste via `Stop-Process -Force` — confirmado
  via `tasklist`/`Get-CimInstance Win32_Process` que nenhum processo relacionado ao NITRO BOOST
  ficou órfão na máquina (os dois `java.exe` remanescentes são processos do VS Code — extensões de
  linguagem Java/XML —, não relacionados a este projeto).

Nenhum bloqueio técnico foi encontrado durante esta fase (ver `BLOCKERS.md` — sem itens novos da
Fase 5).

Todos os itens do checklist da Fase 5 estão marcados `[x]` em `NITRO-BOOST-documentacao-completa.md`.

Próximo passo (não iniciado): **Fase 6 — Refinamento, Generalização e Empacotamento**.

---

## 2026-07-23 — Fase 6 concluída (Refinamento, Generalização e Empacotamento)

Última fase "core" do projeto. O NITRO BOOST agora pode ser gerado como um executável standalone
(`NitroBoost.exe`, JVM embutida) via `jpackage` e rodado como Administrador com um duplo-clique.
Resumo do que foi feito:

### 6.1 Varredura de hardcode (caminhos/valores específicos da máquina de desenvolvimento)

Revisão completa do código-fonte (`grep` por padrões de caminho absoluto tipo `C:\Users\<nome>`,
nome de usuário/máquina, GUIDs fixos usados em lógica real, nomes de processo/serviço fixados fora
de contexto de teste) — **nenhum item hardcoded específico desta máquina foi encontrado**:

- Todos os caminhos de sistema (`%APPDATA%`, `%ProgramData%`, pasta do usuário para o banco SQLite)
  já eram resolvidos dinamicamente via `System.getenv()`/`System.getProperty("user.home")` desde as
  fases anteriores — confirmado revisando `DatabaseManager` e `StartupScanner`.
- A única ocorrência de `"C:\\ProgramData"` (`StartupScanner`) é um **fallback** defensivo para o
  caso raro da variável de ambiente `ProgramData` não existir — é o caminho padrão do próprio
  Windows (não específico de usuário/máquina), já comentado no código como tal.
- O único GUID de plano de energia no código (`PowerPlanScanner`) aparece apenas dentro de um
  **comentário de exemplo** explicando o formato da linha de saída do `powercfg /list` — o regex de
  parsing usado de fato (`PLAN_LINE_PATTERN`) busca o padrão genérico de GUID, nunca um valor fixo.
- Nomes de processo/entrada de teste (`ping.exe`, `NitroBoostTestEntry*`, `NitroBoostTestTask*`)
  existem apenas dentro das classes `Phase*ConsoleDemo.java` (ferramentas de teste manual, não
  fazem parte do fluxo de produção da UI) — confirmado que nenhuma classe fora desses demos
  referencia esses nomes.

Conclusão: as fases anteriores já seguiram a regra de ouro "nada de hardcode" de forma rigorosa;
esta varredura não encontrou nada a corrigir.

### 6.2 Teste em segunda máquina/VM — não realizável neste ambiente

Registrado em `BLOCKERS.md` (item 4, Fase 6): este ambiente automatizado só tem acesso à própria
máquina de desenvolvimento Windows, sem uma segunda máquina real nem um hypervisor/VM disponível
para provisionar uma instância limpa. Como mitigação parcial, a varredura de hardcode (6.1) reduz o
risco de o app depender de algo específico desta máquina, mas a confirmação real (rodar o pacote
gerado em outra máquina Windows 11 e ver funcionar sem ajustes) fica pendente do usuário.

### 6.3 Responsividade da UI para diferentes resoluções

Revisão de todas as views (`ui/*.java`) em busca de tamanhos rígidos que impediriam a UI de se
adaptar a resoluções/escalas de tela diferentes:

- **Confirmado que a estrutura principal já era responsiva** desde a Fase 4: `Main.java` usa
  `BorderPane` com `setMinWidth(1024)`/`setMinHeight(700)` (não um tamanho fixo travado), sidebar e
  header crescem/encolhem com a janela; `ScanResultsView` e `HistoryView` já usavam
  `TableView.CONSTRAINED_RESIZE_POLICY` (colunas proporcionais) e `VBox.setVgrow(tabela,
  Priority.ALWAYS)`; `DashboardView` usa `Priority.ALWAYS` no gráfico de linha. Os poucos
  `setPrefWidth`/`setMaxWidth` restantes (ex: `TutorialView` limitando a largura do texto a 720-760px
  para legibilidade, barras de progresso do dashboard com largura preferencial de 320px) são
  escolhas de legibilidade/HUD, não travas que impedem redimensionar a janela — revisados e mantidos
  como estão.
- **Ponto genuinamente rígido corrigido:** `ItemDetailView` (modal de detalhes do item) usava uma
  `Scene` de tamanho fixo exato (480x460, `stage.setResizable` nunca chamado, que por padrão do
  JavaFX deixaria a janela travada nesse tamanho) sem `ScrollPane` — em telas com escala de DPI
  maior (comum em notebooks 125%/150%) ou uma descrição de item mais longa, o conteúdo poderia ser
  cortado sem chance de rolar ou redimensionar. Corrigido: o conteúdo do modal agora fica dentro de
  um `ScrollPane` (`setFitToWidth(true)`, reaproveitando o estilo `.scroll-pane` transparente já
  existente no tema desde a Fase 5), e a `Stage` passou a ser explicitamente redimensionável
  (`setResizable(true)`) com um tamanho mínimo (`420x360`) em vez de um tamanho fixo rígido.

### 6.4 Empacotamento via `jpackage`

- **`pom.xml`:** adicionado `maven-dependency-plugin` (execução `copy-dependencies` bound à fase
  `package`) para copiar todas as dependências de runtime — incluindo os jars nativos do JavaFX com
  classifier `win` (resolvidos automaticamente pelo próprio POM do OpenJFX via profile de SO, sem
  precisar do `os-maven-plugin`) — para `target/jpackage-input`. Adicionado também
  `maven-jar-plugin` configurado para gravar o `Main-Class` correto no manifesto do jar.
- **Bug real encontrado e corrigido durante o empacotamento:** a primeira tentativa de rodar
  `jpackage`/`java -jar` com `Main` (que estende `javafx.application.Application`) diretamente como
  classe principal falhava com **"os componentes de runtime do JavaFX não foram encontrados"**,
  mesmo com todos os jars do JavaFX presentes no classpath — um comportamento conhecido do launcher
  do Java (desde o JDK 11): quando a classe principal indicada no manifesto/`--main-class` estende
  `Application` diretamente, o launcher exige o módulo `javafx.graphics` no **module-path**
  especificamente, e recusa reconhecê-lo apenas no classpath. Isso nunca apareceu antes porque
  `javafx:run` (usado em todas as fases anteriores) monta o module-path corretamente sozinho.
  Corrigido criando **`com.nitroboost.Launcher`** (novo, `src/main/java/com/nitroboost/`) — uma
  classe simples que **não** estende `Application`, cujo único `main()` chama `Main.main(args)` —
  e usando essa classe como `Main-Class` do jar (`maven-jar-plugin`) e como `--main-class` do
  `jpackage`. Solução padrão documentada pela própria comunidade OpenJFX para este problema exato.
- **`scripts/jpackage-build.bat`** (novo): script que roda `mvnw package`, copia o
  `nitroboost.jar` principal para `target/jpackage-input` e chama `jpackage --type app-image`,
  gerando `target/dist/NitroBoost/NitroBoost.exe` — pasta standalone completa (~183 MB, JVM
  embutida) pronta para copiar para outra máquina.
- **`--type app-image` escolhido como padrão** (em vez de `--type msi`) por não depender de
  ferramentas externas. Curiosamente, ao testar `jpackage --type msi` nesta máquina especificamente
  como validação extra, o comando **funcionou e gerou um `.msi` de ~87 MB sem erro** — indício de
  que o WiX Toolset já está instalado neste ambiente (não foi instalado por esta fase). Isso não
  mudou a decisão de manter `app-image` como padrão do projeto (continua funcionando em qualquer
  máquina com JDK 21, com ou sem WiX), mas o comando exato para gerar o `.msi` ficou documentado no
  `README.md` para quem quiser um instalador de verdade. Detalhes em `BLOCKERS.md` (item 5, Fase 6).
- **Validação real do executável gerado:** o `NitroBoost.exe` empacotado foi de fato lançado como
  processo destacado (mesma técnica de `Start-Process` das Fases 4/5, nunca bloqueando o terminal) —
  confirmado via `Get-CimInstance`/`Get-Process` que o processo abriu, ficou `Responding=True` e a
  janela abriu com o título **"NITRO BOOST"** corretamente (o único log de stderr foi o aviso
  inofensivo e esperado "Unsupported JavaFX configuration: classes were loaded from unnamed module",
  padrão de qualquer app JavaFX rodando via classpath em vez de module-path). O processo foi
  encerrado com `Stop-Process -Force` ao final do teste e confirmado sem nenhum processo
  `NitroBoost.exe`/`java.exe` órfão relacionado ao projeto na máquina depois.

### 6.5 Instalador simples / execução como Administrador

- **`run-as-admin.bat`** (novo, raiz do projeto): verifica se já está rodando elevado (`net
  session`); se não estiver, relança a si mesmo via UAC (`Start-Process -Verb RunAs` do
  PowerShell) e, uma vez elevado, abre `target\dist\NitroBoost\NitroBoost.exe`.

### 6.6 `README.md` finalizado

Reescrito com: aviso de projeto pessoal/privado, pré-requisitos atualizados (JDK completo, não só
JRE, por causa do `jpackage`), instruções de modo desenvolvimento (`javafx:run`, com nota sobre
rodar como Administrador para testar o fluxo completo), nova seção **"Empacotamento"** completa
(como gerar o `.exe` via `scripts\jpackage-build.bat`, explicação da classe `Launcher` e por que ela
existe, comando alternativo para gerar `.msi`) e seção "Rodar como Administrador" cobrindo o
`run-as-admin.bat`.

### Build e testes

- `./mvnw -q compile` — OK, sem erros, após todas as mudanças (Launcher, ItemDetailView,
  pom.xml).
- `./mvnw -q clean package -DskipTests` — OK, gera `target/nitroboost.jar` (com `Main-Class:
  com.nitroboost.Launcher` confirmado via `unzip -p ... META-INF/MANIFEST.MF`) e popula
  `target/jpackage-input` com as 17 dependências de runtime corretas (incluindo os 4 jars
  `-win` do JavaFX).
- `jpackage --type app-image ...` — OK, gera `target/dist/NitroBoost/NitroBoost.exe` (~183 MB).
- Execução real do `.exe` gerado validada (ver 6.4) — abriu, respondeu, título correto, encerrado
  sem deixar processo órfão.
- Teste extra de `jpackage --type msi` — gerou `.msi` de ~87 MB sem erro nesta máquina (WiX já
  instalado aqui); arquivos de teste (`target/dist-msi-test`, log) removidos após a validação, não
  fazem parte do pacote final do projeto.

Nenhum bloqueio bloqueante restou desta fase — o único item não concluído (teste em segunda
máquina/VM) é uma limitação estrutural do ambiente, documentada em `BLOCKERS.md` como pendência
explícita do usuário, não pulada silenciosamente.

Checklist da Fase 6 marcado em `NITRO-BOOST-documentacao-completa.md`: todos os itens `[x]` exceto
"testar em uma segunda máquina/VM", que permanece `[ ]` com a nota explicando o motivo.

**Esta é a conclusão do escopo "core" do projeto (Fases 0 a 6).** A Fase 7 (expansão online) é
opcional/futura e **não foi iniciada**, conforme instrução explícita de aguardar validação do
usuário antes de começá-la.

---

## 2026-07-23 — Fase 7 concluída (Expansão Online)

Com autorização explícita do usuário, a última fase do roadmap original (opcional/futura) foi
implementada. Diferente das Fases 0-6, o texto original da Fase 7 é escrito com verbos de
planejamento/avaliação, não uma checklist rígida — dois dos três itens foram implementados de
verdade (formato + verificação de atualização), o terceiro (telemetria) foi tratado como uma
avaliação por escrito, não como uma ordem para construir coleta de dados de usuários. Resumo do
que foi feito:

### 7.1/7.2 Formato de base remota + verificação de atualização

- **Schema da base remota**: reusa exatamente o mesmo schema de `knowledge-base.json` local
  (`nome`, `tipo`, `classificacao`, `descricao`, `impacto_desativar`, `impacto_manter` por item) —
  nenhum formato novo foi inventado. O topo do JSON ganhou dois campos novos, tanto no arquivo
  local (`src/main/resources/knowledge-base.json`, agora com `"version": "1.0"` e `"updatedAt":
  "2026-07-23"`) quanto no remoto, para permitir comparar se há uma versão mais nova disponível.
- **`KnowledgeBase.java`** (`knowledge/`, refatorado): a lógica de parse (antes só
  `loadFromClasspath()`) virou um método estático reutilizável `parse(InputStream)` que devolve um
  `LoadedData` (entradas + `version` + `updatedAt`) — usado tanto para carregar do classpath quanto
  para inspecionar um JSON remoto já baixado, sem duplicar o parser (YAGNI: um schema, um parser).
  Ganhou também um construtor novo `KnowledgeBase(Path cacheFilePath)` que tenta carregar
  primeiro de um arquivo de cache local; se o arquivo não existir ou falhar ao parsear (por
  qualquer motivo), cai de volta para o recurso embutido no classpath sem lançar exceção. O
  construtor sem argumentos continua exatamente como antes (usado por toda a UI e pelos demos
  anteriores — nenhum código existente foi quebrado).
- **`RemoteKnowledgeUpdater.java`** (`knowledge/`, novo): usa `java.net.http.HttpClient`
  (biblioteca padrão do Java 11+, nenhuma dependência nova adicionada) com timeout curto (5s de
  conexão + 5s de request) para baixar o JSON remoto de uma URL HTTP(S) configurável.
  `checkForUpdate(url)` baixa, faz o parse (reusando `KnowledgeBase.parse`), compara
  `version`/`updatedAt` remoto com o local e devolve um `UpdateCheckResult` (record) — nunca lança
  exceção: qualquer falha (sem internet, host fora do ar, timeout, JSON malformado, status HTTP
  != 200) é capturada e devolvida como `available=false` com uma mensagem clara em português,
  mantendo a base local intacta como fallback. `applyUpdate(result)` salva o JSON bruto em
  `%USERPROFILE%\.nitroboost\remote-knowledge-base-cache.json` — **nunca** sobrescreve o recurso
  original do classpath (`src/main/resources/knowledge-base.json`), só o arquivo de cache no
  perfil do usuário, seguindo o mesmo padrão de pasta já usado pelo `DatabaseManager` desde a
  Fase 0.
- **Configuração da URL sem precisar de UI nova**: `resolveConfiguredUrl()` lê
  `%USERPROFILE%\.nitroboost\remote-config.properties` (chave `remoteKnowledgeBaseUrl`); se o
  arquivo não existir ou a chave não estiver definida, usa `RemoteKnowledgeUpdater.DEFAULT_REMOTE_URL`
  (uma constante documentada, apontando hoje para o Gist de exemplo público usado no teste real —
  ver seção 7.3). Não há URL de produção "oficial" definida ainda; essa é uma decisão de deploy
  deliberadamente deixada para depois, conforme a tarefa pediu.

### 7.3 Teste real via console (`Phase7ConsoleDemo`)

Como o repositório GitHub do projeto é **privado**, `raw.githubusercontent.com` exigiria um token
de autenticação para servir o JSON — o que inviabilizaria um cliente simples sem exigir que todo
usuário final tivesse credenciais do GitHub do desenvolvedor. Para testar de ponta a ponta com uma
URL de verdade, publicado um **Gist público** (via `gh gist create`, já autenticado neste
ambiente) com um `remote-knowledge-base.json` de exemplo (3 itens, `version: "1.1"`, `updatedAt:
"2026-07-24"` — deliberadamente mais novo que a base local):

**URL usada no teste:**
`https://gist.githubusercontent.com/JBergaminPurpletrap/e9690bc766d352089d1ff46f95a3534c/raw/remote-knowledge-base.json`
(Gist: `https://gist.github.com/JBergaminPurpletrap/e9690bc766d352089d1ff46f95a3534c`)

`./mvnw exec:java -Dexec.mainClass=com.nitroboost.Phase7ConsoleDemo` — dois cenários, ambos com
sucesso:

1. **Caminho de sucesso** (URL pública real): baixou o JSON, comparou versão/data corretamente
   (`remoteVersion=1.1` vs local `1.0`, `remoteUpdatedAt=2026-07-24` vs local `2026-07-23` →
   `newerThanLocal=true`), aplicou (`applyUpdate` salvou o cache local) e confirmou que uma
   `KnowledgeBase` recarregada a partir do cache (`new KnowledgeBase(cacheFilePath)`) reflete o
   conteúdo remoto — inclusive um item fabricado que só existe na base remota
   (`ExemploItemNovoRemoto`), encontrado com sucesso após a atualização.
2. **Caminho de falha** (URL inválida/inacessível, `https://este-host-nao-existe.invalido
   .nitroboost-teste/base.json`): `checkForUpdate` devolveu `available=false` com mensagem clara
   (`ConnectException` capturada, sem propagar exceção), e a base local (`new KnowledgeBase()`)
   continuou intacta e idêntica (`versao=1.0`, 66 itens) após a tentativa.

O arquivo de cache de teste (`%USERPROFILE%\.nitroboost\remote-knowledge-base-cache.json`) foi
removido manualmente após a validação, para não deixar resíduo de teste na máquina.

### 7.4 Avaliação de telemetria (sem implementação de coleta)

Escrita em `docs/telemetria-avaliacao.md`: o que seria coletado, por que alguém pediria, riscos de
privacidade específicos deste tipo de app (combinações de bloatware/processos instalados já são
quase uma impressão digital da máquina), esforço de implementação (exigiria infraestrutura de
servidor nova, que o projeto não tem hoje), e três alternativas comparadas. **Recomendação:** não
implementar telemetria agora — a tabela `actions_history` já existente (SQLite local, desde a Fase
2) já cobre a maior parte do valor prático ("quais ações eu mais uso") sem nenhum dado saindo da
máquina; revisitar telemetria de verdade (opt-in, com infraestrutura própria) só se o projeto
ganhar uma base de usuários real fora do desenvolvedor. Nenhuma coleta de dados foi implementada
nesta fase.

### Build e testes

- `./mvnw -q compile` — OK, sem erros, após todas as mudanças (`KnowledgeBase` refatorado,
  `RemoteKnowledgeUpdater` novo, `Phase7ConsoleDemo` novo, `knowledge-base.json` com campos novos).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase7ConsoleDemo` — roda até o fim, os dois
  cenários (sucesso contra Gist público real + falha contra URL inválida) confirmados com sucesso
  (ver saída completa na seção 7.3).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.knowledge.KnowledgeBase` e
  `...RemoteKnowledgeUpdater` — testados isoladamente antes da integração no demo, seguindo o
  mesmo padrão das fases anteriores (regra de ouro #9).

Nenhum bloqueio técnico foi encontrado durante esta fase (ver `BLOCKERS.md` — sem itens novos da
Fase 7).

Checklist da Fase 7 marcado em `NITRO-BOOST-documentacao-completa.md`: os dois itens de
implementação (formato + verificação de atualização) `[x]`; o item de telemetria permanece `[ ]`
(não é uma tarefa de implementação, é avaliação) com uma nota apontando para este documento e para
`docs/telemetria-avaliacao.md`.

**Esta é a conclusão de todo o roadmap original do projeto (Fases 0 a 7).** Todo o escopo
planejado em `NITRO-BOOST-documentacao-completa.md` está implementado.

---

## 2026-07-23 — Fase 8 - Correção (bug do Bloatware mostrando poucos itens)

Corrigido bug diagnosticado em `NITRO-BOOST-fase8-debloat-completo.md`: a categoria "Bloatware"
na tela de resultados mostrava só ~15 apps de ~134 instalados de verdade.

- **Causa raiz:** `SystemScanTask.scanBloatware()` chamava `BloatwareScanner.knownBloatware()`,
  que descarta silenciosamente qualquer app com `Category.UNKNOWN`.
- **Correção:** trocado para `BloatwareScanner.scan()` (retorna todos os apps). A classificação
  de itens não catalogados já caía graciosamente em `ItemClassification.DEPENDE` com a descrição
  padrão "Item ainda não catalogado" (não precisou de mudança nessa parte).
- **Novo campo `ScannedItem.catalogued`**: `true` quando o item tem uma entrada real na
  `KnowledgeBase` (não a classificação/descrição de fallback). Setado em `SystemScanTask.build()`.
- **Novo `CheckBox` "Mostrar apenas itens conhecidos"** na `ScanResultsView`, ligado por padrão
  (reduz ruído visual mostrando só os catalogados), combinado com os filtros de categoria e status
  já existentes. O usuário pode desligar para ver a lista completa de todos os apps instalados,
  em qualquer categoria (não só Bloatware).

**Validado via console** (`./mvnw exec:java -Dexec.mainClass=com.nitroboost.Phase3ConsoleDemo`,
seção 3.4, que já chamava `BloatwareScanner.scan()` diretamente): confirmado **134 apps UWP
instalados** nesta máquina, dos quais **16 reconhecidos** como bloatware conhecido — bate
exatamente com o diagnóstico do documento (~15 de ~134).

`./mvnw -q compile` — OK, sem erros.

Parte 1 concluída. Aguardando validação do usuário antes de seguir para a Parte 2 (novas
categorias IA e Recursos de Consumidor), conforme instruído em
`prompt-fase8-debloat-completo.md`.

---

## 2026-07-23 — Fase 9 - Parte 1 concluída (Novos scanners de Performance e Jogos)

Duas categorias novas de varredura/ação (Performance e Energia, Otimizações para Jogos), cobrindo
os itens reais das seções 1 e 2 de `NITRO-BOOST-fase9-diagnostico-e-performance.md`, seguindo
exatamente o mesmo contrato (lock → backup → ação → histórico) já validado desde a Fase 1. A Parte 2
(módulo de Diagnóstico/`SystemAuditEngine`) **não foi iniciada**, conforme instruído.

- **`PerformanceScanner`** (`core/`, novo): mesmo padrão defensivo do `TelemetryScanner` (leitura
  via `reg query`, chave/valor ausente = "não definido", nunca lança exceção). Cobre 6 chaves de
  registro (efeitos visuais `VisualFXSetting`, transparência `EnableTransparency`, GPU
  Hardware-Accelerated Scheduling `HwSchMode`, Fast Startup `HiberbootEnabled`, Network Throttling
  Index `NetworkThrottlingIndex`, Delivery Optimization `DODownloadMode`) mais o estado do arquivo
  de hibernação, verificado por **existência do arquivo `hiberfil.sys`** (via `Files.exists`,
  unidade do sistema resolvida dinamicamente por `System.getenv("SystemDrive")`, nunca hardcoded)
  em vez de parsing da saída localizada de `powercfg /a` — mais simples e independente de idioma
  (o documento permitia qualquer um dos dois mecanismos). Cada definição de chave carrega também um
  `recommendedValue` (o valor sugerido para melhor desempenho, ex: `"0"` para transparência), usado
  pela UI como alvo padrão do botão de ação — não confundir com o campo `valor_recomendado` da
  Parte 2 (Diagnóstico), que ainda não existe no `knowledge-base.json` nesta fase.
- **`GamingScanner`** (`core/`, novo): mesmo padrão, cobrindo as 4 chaves de otimização para jogos
  (Fullscreen Optimizations `GameDVR_FSEBehaviorMode`, Game DVR `GameDVR_Enabled`, Game Mode
  `AllowAutoGameMode`, Prioridade de Processador `Win32PrioritySeparation`).
- **`ActionExecutor`** (expandido): `setPerformanceValue`/`restorePerformanceValue` e
  `setGamingValue`/`restoreGamingValue` compartilham uma mecânica privada genérica
  (`applyRegistryDwordChange`/`restoreRegistryDwordChange`) — as duas categorias são, por baixo, o
  mesmo mecanismo já validado em `setTelemetryValue` desde a Fase 3 (uma chave/valor DWORD alterada
  via `reg add`/`reg delete`, com backup prévio e histórico); extraído para não triplicar a mesma
  lógica nesta fase, **sem alterar `setTelemetryValue`/`restoreTelemetryValue`** (já testados desde
  a Fase 3, sem motivo para arriscar uma regressão neles). `setHibernationEnabled`/
  `restoreHibernationState` (mecanismo próprio, via `powercfg /hibernate on|off`, já que não é uma
  chave de registro). `restoreFromHistory` estendido para despachar também os tipos `performance`,
  `gaming` e `hibernation`.
  - **Decisão deliberada de consistência (não é uma correção de bug existente):** o item usado como
    nome do item no catálogo/lock/histórico é o **nome amigável** (`friendlyName()`) da definição,
    não um id interno curto — ao contrário de `setTelemetryValue` (Fase 3), que usa `definition.id()`
    internamente enquanto a UI exibe/bloqueia pelo `friendlyName()` (uma inconsistência pré-existente
    que faz o botão "Bloquear" da tela de Telemetria nunca bloquear de fato a ação correspondente,
    porque as duas chamadas usam nomes diferentes como chave). Não foi corrigida na Fase 9 por estar
    fora do escopo desta tarefa (risco de regressão em código já testado), mas registrada aqui e em
    `BLOCKERS.md` para não repetir o mesmo problema nas categorias novas — `Performance`/`Gaming` já
    nascem com o nome consistente entre `ScannedItem.name()`, `LockManager` e `ActionExecutor`,
    confirmado funcionando no teste de bloqueio/desbloqueio real (ver abaixo).
- **Base de conhecimento:** `knowledge-base.json` expandido de 66 para **77 itens** — as 6 chaves de
  performance + o item de hibernação (tipo `performance`/`hibernation`) e as 4 chaves de jogos (tipo
  `gaming`), todas com descrição/impacto em português claro, nenhuma classificada como `essencial`
  (conforme a seção 5 do documento — nada de segurança nesta lista). `SysMain`, `WSearch`,
  `Spooler` e `bthserv` **já existiam** na base (catalogados desde as Fases 1/3 como serviços
  genéricos comuns do Windows, com descrições já adequadas) — só a descrição do `WSearch` foi
  complementada com a nuance HDD-vs-SSD pedida explicitamente pelo documento desta fase.
- **`ui/SystemScanTask.java`:** duas novas categorias (`CATEGORY_PERFORMANCE`, `CATEGORY_GAMING`),
  `scanPerformance()`/`scanGaming()` seguindo exatamente o padrão de `scanTelemetry()` (chamados de
  `scanSafely`, um scanner por categoria isolado em try/catch). `ui/ScanResultsView.java`: as duas
  categorias novas adicionadas ao filtro `ComboBox`. `ui/ItemActionDispatcher.java`: casos novos para
  `performance` (`setPerformanceValue` com o `recommendedValue` da definição), `gaming` (idem) e
  `hibernation` (`setHibernationEnabled(false)` — ação principal sempre desativa, já que o caso de
  uso do documento é liberar espaço em disco; reativar fica disponível via reversão no Histórico).
- **`Phase9Part1ConsoleDemo`:** testado isoladamente via console antes de qualquer alteração na UI
  (regra de ouro do projeto), cobrindo: listagem real das 6+1 chaves de Performance e das 4 chaves
  de Jogos; um teste de bloqueio/desbloqueio contra um item **real** (Transparência — bloquear não
  toca no sistema, é seguro testar contra um item real); e um round-trip real (ler original → aplicar
  → confirmar → reverter → **confirmar com leitura direta pós-restore**, não só confiar no
  `success=true` da chamada) para cada uma das 6 chaves de Performance, o arquivo de hibernação e as
  4 chaves de Jogos.

### Decisões de segurança tomadas para os testes (regra explícita da Fase 9)

Diferente da Fase 3 (que usou uma chave de registro **fabricada** para testar telemetria), o teste
desta fase rodou o round-trip completo contra as **chaves reais** de Performance/Jogos desta máquina
de desenvolvimento — decisão deliberada, já que o propósito explícito desta fase é validar o
comportamento em cima dos mecanismos reais (efeitos visuais, transparência, GPU scheduling,
hibernação etc.), não de chaves fabricadas sem relação com o produto final. Para cada item alterado
de verdade, o teste seguiu sempre: (1) ler o valor **original** antes de qualquer mudança via leitura
direta do scanner, (2) aplicar a mudança de teste via `ActionExecutor` (o mesmo caminho de código
usado em produção), (3) confirmar a mudança, (4) reverter via `ActionExecutor.restore*`, (5)
confirmar com uma **leitura direta pós-restore** (não só o `success=true` da chamada) que a máquina
voltou exatamente ao estado original.

Resultado real, nesta máquina de desenvolvimento (sessão sem privilégio de Administrador):

- **5 chaves HKCU** (Efeitos Visuais, Transparência, Fullscreen Optimizations, Game DVR, Game Mode)
  foram alteradas e revertidas com sucesso — confirmado restaurado ao original em todos os casos,
  tanto pelo teste automatizado quanto por uma verificação manual independente extra via
  `reg query` após a execução (ex: `EnableTransparency` = `0x1` antes e depois; `VisualFXSetting` e
  `AllowAutoGameMode` = "não definido" antes e depois — nenhuma dessas chaves existia previamente).
- **4 chaves HKLM** (GPU Hardware-Accelerated Scheduling, Fast Startup, Network Throttling Index,
  Prioridade de Processador para Jogos) e a **Delivery Optimization** (também HKLM) falharam ao
  escrever com `ERRO: Acesso negado` — **falha esperada e documentada** (ver `BLOCKERS.md`), pois
  esta sessão de console não roda como Administrador. Confirmado, em cada caso, que **nada foi
  alterado no registro** (leitura direta pós-tentativa idêntica ao valor original).
- **Arquivo de hibernação:** `powercfg /hibernate off` também falhou por falta de elevação (erro
  `0x65b`, "A função falhou durante a execução") — mesma categoria de falha esperada. Confirmado
  via `Test-Path C:\hiberfil.sys` (comando PowerShell manual, fora do processo de teste) que o
  arquivo **continua presente** (hibernação continua ativada, estado original desta máquina
  inalterado).
- **Nenhuma chave de teste fabricada foi necessária** e nenhum resíduo ficou na máquina — todas as
  chaves realmente escritas durante o teste foram revertidas e confirmadas.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.core.PerformanceScanner` /
  `...GamingScanner` — os 2 scanners testados isoladamente contra a máquina real antes da
  integração, confirmando leitura correta (ver valores reais na seção de resultados acima).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase9Part1ConsoleDemo` — roda até o fim,
  cobrindo listagem, bloqueio/desbloqueio contra item real e os 11 round-trips reais (6 Performance +
  1 Hibernação + 4 Jogos) com sucesso, incluindo as falhas esperadas por falta de elevação. Histórico
  completo (40 entradas mais recentes) impresso ao final, mostrando todas as ações (inclusive as
  falhas e a recusa por bloqueio) com seus ids de backup vinculados.

Todos os itens do checklist da Fase 9 correspondentes à Parte 1 estão marcados `[x]` em
`NITRO-BOOST-fase9-diagnostico-e-performance.md`; os itens da Parte 2 (Diagnóstico/`SystemAuditEngine`/
`AuditView`) permanecem `[ ]`, não iniciados, conforme instruído.

Próximo passo (não iniciado, aguardando validação do usuário antes de prosseguir): **Fase 9 - Parte
2 — Módulo de Diagnóstico do Sistema (`SystemAuditEngine`, `AuditReport`, `ui/AuditView`)**.

---

## 2026-07-23 — Fase 8 - Parte 2 concluída (Debloat Real Completo, incluindo IAs do Windows 11)

Duas categorias novas de varredura/ação (IA / Inteligência Artificial, Recursos de Consumidor e
Segundo Plano), cobrindo os itens reais das seções 1, 2 e 3 de
`NITRO-BOOST-fase8-debloat-completo.md`, seguindo exatamente o mesmo contrato (lock → backup → ação
→ histórico) validado desde a Fase 1. Isso conclui toda a Fase 8 (Parte 1 + Parte 2).

- **`BloatwareScanner`** (expandido): `Category.COPILOT` renomeado para `AI_COPILOT` (nenhum outro
  código dependia do nome antigo, só o próprio `classify()`), mais três categorias novas
  (`AI_RECALL`, `AI_CLICK_TO_DO`, `AI_COCREATOR`), detectadas por substring no nome do pacote Appx
  (`recall`, `clicktodo`/`click2do`, `cocreator`/`imagecreator`) — checadas antes do padrão genérico
  `copilot` para não conflitar caso a Microsoft nomeie pacotes futuros como `...Copilot.Recall...`.
  Nenhum pacote desta máquina caiu nas 3 categorias novas (ver resultado do teste abaixo) — esperado,
  já que Recall/Click to Do/Cocreator não são normalmente pacotes Appx separados, são políticas/
  recursos inbox do Windows (por isso o mecanismo principal de controle deles é o
  `AiFeatureScanner`, não o `BloatwareScanner`).
- **`AiFeatureScanner`** (`core/`, novo): mesmo padrão defensivo do `TelemetryScanner`/
  `PerformanceScanner` (leitura via `reg query`, chave/valor ausente = "não definido", nunca lança
  exceção). Cobre **7 chaves**: Windows Copilot (`TurnOffWindowsCopilot`, em HKCU e HKLM
  separadamente), Botão do Copilot na barra de tarefas (`ShowCopilotButton`), Windows Recall
  (`DisableAIDataAnalysis`), Click to Do (`DisableClickToDo`), Copilot no Edge
  (`HubsSidebarEnabled`) e **Cocreator** — este último reaproveita deliberadamente a MESMA chave do
  Recall (`DisableAIDataAnalysis`), porque a Microsoft não expõe uma política isolada só para o
  Cocreator (documentado na seção 1 do documento da Fase 8); os dois itens aparecem separados na UI
  por transparência (o usuário vê os dois recursos e a nota explicando que agem juntos), mas
  fisicamente são a mesma chave — alterar um altera o outro de verdade no Windows. O caso especial do
  Recall sem política disponível (edições/versões sem o recurso) ganhou um tutorial dedicado, não uma
  ação automatizada: `tutorials/recall-configuracoes.md` (Configurações → Privacidade e segurança →
  Recall e instantâneos), registrado em `TutorialProvider.TUTORIALS_BY_KEY` (aparece automaticamente
  na aba Tutoriais, mesmo padrão já usado pelo `xmp-bios`).
- **`ConsumerFeatureScanner`** (`core/`, novo): mesmo padrão, cobrindo **12 chaves** das seções 2
  (anúncios/sugestões: `ContentDeliveryManager` × 5 chaves, Pesquisa do Bing × 2 variantes
  política/usuário — mesmo padrão de duas localizações já usado por `allow_telemetry_policy`/
  `allow_telemetry` desde a Fase 3 —, notificação de sincronização do OneDrive, ícone de Chat/Teams)
  e 3 (apps em segundo plano `LetAppsRunInBackground`, Storage Sense `StoragePolicy\01` — com um
  alerta reforçado na descrição sobre risco de exclusão de arquivos mal compreendida, conforme pedido
  na seção 6 do documento —, e coleta de dados de digitação `TIPC\Enabled`). O item "Diagnóstico e
  feedback" da seção 3 **não** ganhou uma entrada nova, por já ser coberto pelo `TelemetryScanner`
  desde a Fase 3, conforme o próprio documento instruía.
- **`ActionExecutor`** (expandido): `setAiFeatureValue`/`restoreAiFeatureValue` e
  `setConsumerFeatureValue`/`restoreConsumerFeatureValue` reaproveitam a mesma mecânica privada
  genérica (`applyRegistryDwordChange`/`restoreRegistryDwordChange`) já extraída na Fase 9 Parte 1
  para `performance`/`gaming` — as quatro categorias são, por baixo, o mesmo mecanismo de chave DWORD
  via `reg add`/`reg delete` com backup prévio e histórico, então a Fase 8 Parte 2 não duplicou essa
  lógica de novo, só adicionou dois pares de métodos finos por cima dela (mesma decisão de usar o
  `friendlyName()` como nome do item no catálogo/lock/histórico, consistente com `performance`/
  `gaming`, evitando repetir a inconsistência conhecida de `setTelemetryValue`, ver `BLOCKERS.md`).
  `restoreFromHistory` estendido para despachar também os tipos `ai` e `consumer`.
- **Base de conhecimento:** `knowledge-base.json` expandido de **77 para 96 itens** (+19: 7 de IA + 12
  de Recursos de Consumidor/Segundo Plano), todos com descrição/impacto em português claro. Nenhum
  item classificado como `essencial` (a seção 6 do documento confirma que nada nesta lista é
  essencial ao Windows). Classificação seguida à risca: 🟢 `seguro` para anúncios/sugestões e Copilot;
  🟡 `depende` para Recall (com o aviso de privacidade pedido, sem alarmismo), Click to Do, Cocreator,
  Apps em Segundo Plano e Storage Sense (com o alerta reforçado sobre exclusão de arquivos).
- **`ui/SystemScanTask.java`:** duas categorias novas (`CATEGORY_AI`, `CATEGORY_CONSUMER`),
  `scanAiFeatures()`/`scanConsumerFeatures()` seguindo exatamente o padrão de `scanTelemetry()`/
  `scanPerformance()` (chamados via `scanSafely`, cada scanner isolado em try/catch).
  `ui/ScanResultsView.java`: as duas categorias novas adicionadas ao filtro `ComboBox`.
  `ui/ItemActionDispatcher.java`: casos novos para `ai` e `consumer` (ambos chamam o `set*Value` do
  `ActionExecutor` com o `recommendedValue` da definição, mesmo padrão de `performance`/`gaming`).
- **`Phase8Part2ConsoleDemo`:** testado isoladamente via console antes de qualquer alteração na UI
  (regra de ouro do projeto), cobrindo: listagem real das 7 chaves de IA e das 12 de Recursos de
  Consumidor; um teste de bloqueio/desbloqueio contra um item **real** de cada categoria (Botão do
  Copilot na Barra de Tarefas; Sugestões e Anúncios no Menu Iniciar); e um round-trip real (ler
  original → aplicar → confirmar → reverter → **confirmar com leitura direta pós-restore**) para cada
  uma das 7 chaves de IA e das 12 chaves de Consumidor.

### Resultado real dos testes, nesta máquina de desenvolvimento (sessão sem privilégio de Administrador)

- **IA (7 chaves):** nenhuma das 7 chaves já existia previamente nesta máquina (todas "não definido"
  na leitura inicial) — esperado, já que Copilot/Recall/Click to Do/Cocreator são recursos recentes
  (Windows 11 24H2+) e esta máquina de desenvolvimento não teve nenhuma política de IA configurada
  antes. Das 7, **1 chave HKCU** (Botão do Copilot na Barra de Tarefas) foi alterada e revertida com
  sucesso, confirmado restaurado ao estado original (`nao definido` antes e depois) tanto pelo teste
  quanto pela leitura direta pós-restore. As **6 chaves restantes são HKLM** (Copilot para todos os
  usuários, Recall, Click to Do, Cocreator, Copilot no Edge) e falharam ao escrever com
  `ERRO: Acesso negado` — **falha esperada e documentada** (mesma categoria de bloqueio já registrada
  na Fase 9 Parte 1 em `BLOCKERS.md`), pois esta sessão de console não roda como Administrador.
  Confirmado, em cada caso, que **nada foi alterado no registro** (leitura direta pós-tentativa
  idêntica ao valor original, ou seja, ainda "não definido").
- **Consumidor (12 chaves):** 3 chaves já existiam com valor `0x1` nesta máquina (Instalação
  Silenciosa de Apps Sugeridos, Sugestões no Painel de Configurações, Tela de Bloqueio Dinâmica) e uma
  quarta (Storage Sense) também `0x1` — as demais 8 "não definido". Das 12, **10 chaves HKCU** foram
  alteradas e revertidas com sucesso, confirmado restaurado ao valor original exato em cada caso
  (`0x1` voltou a `0x1`, "não definido" voltou a "não definido"). As **2 chaves HKLM** (Pesquisa do
  Bing via Política, Apps em Segundo Plano) falharam com `ERRO: Acesso negado` — mesma falha
  esperada/documentada; confirmado que nada foi alterado no registro real nesses dois casos.
- **Nenhuma chave de teste fabricada foi necessária** e nenhum resíduo ficou na máquina — todas as
  chaves realmente escritas durante o teste (11 no total: 1 de IA + 10 de Consumidor) foram revertidas
  e confirmadas com leitura direta pós-restore, não só o `success=true` da chamada.
- **Bloatware (categorias de IA):** `BloatwareScanner.scan()` rodado nesta máquina não encontrou
  nenhum pacote Appx classificado como `AI_RECALL`/`AI_CLICK_TO_DO`/`AI_COCREATOR` — divergência
  esperada (ver nota técnica acima: esses recursos não são tipicamente pacotes Appx separados nesta
  versão do Windows desta máquina de desenvolvimento).

### Build e testes

- `./mvnw -q compile` — OK, sem erros, após todas as mudanças (`AiFeatureScanner`,
  `ConsumerFeatureScanner`, `BloatwareScanner` expandido, `ActionExecutor` expandido,
  `Phase8Part2ConsoleDemo` novo, `knowledge-base.json` com 19 itens novos, `TutorialProvider` com o
  tutorial do Recall).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase8Part2ConsoleDemo` — roda até o fim,
  cobrindo listagem, bloqueio/desbloqueio contra um item real de cada categoria, e os 19 round-trips
  reais (7 IA + 12 Consumidor) com sucesso, incluindo as 8 falhas esperadas por falta de elevação (6
  IA + 2 Consumidor). Histórico completo impresso ao final, mostrando todas as ações (inclusive as
  falhas e as recusas por bloqueio) com seus ids de backup vinculados.

Todos os itens do checklist da Fase 8 (Parte 1 e Parte 2) estão marcados `[x]` em
`NITRO-BOOST-fase8-debloat-completo.md`. Isso conclui toda a Fase 8.

---

## 2026-07-23 — Fase 9 - Parte 2 concluída (Módulo de Diagnóstico do Sistema)

Novo módulo "Diagnóstico do Sistema": em vez de o usuário precisar revisar dezenas de itens
soltos, o app agora compara o valor atual de cada chave conhecida com um valor recomendado
catalogado, e devolve um relatório priorizado com placar geral, agrupado por categoria, com ação
individual ou em lote (sempre com confirmação listando cada item e backup individual). Isso
conclui toda a Fase 9 (Parte 1 + Parte 2).

- **Campo novo `valor_recomendado` em `knowledge-base.json`** (opcional, string): adicionado às
  **36 entradas** que têm uma verificação objetiva possível — Telemetria (7), Performance e
  Energia (6, sem contar o item de Hibernação), Otimizações para Jogos (4), IA (7) e Recursos de
  Consumidor (12). O valor de cada item foi extraído da própria definição já existente no código
  (`recommendedValue` de `PerformanceKeyDefinition`/`GamingKeyDefinition`/`AiFeatureKeyDefinition`/
  `ConsumerFeatureKeyDefinition`, já fonte-da-verdade desde as Fases 8/9 Parte 1) ou, para
  Telemetria (que não tinha esse campo em código), extraído diretamente da descrição já documentada
  em `TelemetryScanner` (ex: "0 = mínimo/segurança" para os níveis de telemetria, "valor 1 aqui
  desativa" para o Relatório de Erros) — nenhum valor foi inventado. O item "Arquivo de Hibernação"
  (tipo `hibernation`) ficou **de fora**, por decisão deliberada: não tem um valor "certo" universal
  (o próprio documento da Fase 9 trata como "depende se o usuário usa a função ou não"), então
  catalogar um `valor_recomendado` ali seria uma comparação artificial.
- **`KnowledgeBase.KnowledgeEntry`** (record, expandido): novo campo `recommendedValue` (string,
  vazio quando ausente — mesmo padrão de default dos demais campos de texto da classe via
  `textOrEmpty`, sem introduzir `Optional` onde o resto da classe não usa).
- **`SystemScanTask.buildItem(...)`** (extraído como método `static` reutilizável, mesma lógica que
  já existia em `build()` privado): permite que `SystemAuditEngine`/`AuditView` reconstruam um
  `ScannedItem` clasificado pela `KnowledgeBase` a partir de um achado do diagnóstico, sem duplicar
  a lógica de classificação/fallback em um segundo lugar.
- **`audit/SystemAuditEngine.java`** (novo pacote): orquestra os **5 scanners** com valor
  comparável (`TelemetryScanner`, `PerformanceScanner`, `GamingScanner`, `AiFeatureScanner`,
  `ConsumerFeatureScanner` — reaproveitados 100%, nenhuma lógica de leitura de registro duplicada),
  compara cada valor atual lido com o `valor_recomendado` da `KnowledgeBase` e devolve um
  `AuditFinding` por item (`JA_OTIMIZADO`/`SUGESTAO`/`NAO_APLICAVEL`). As demais categorias
  (processos, serviços, startup, tarefas agendadas, planos de energia, bloatware) ficam **fora**
  do diagnóstico por decisão deliberada — nenhuma tem um "valor certo" único e objetivo comparável
  sem contexto de uso, e o próprio documento da Fase 9 permite tratá-las como "não aplicável" sem
  exigir isso; encher o relatório com centenas de entradas `NAO_APLICAVEL` só para preencher seria
  ruído, não sinal (qualidade > cobertura total).
  - **Bug de comparação encontrado e corrigido durante o próprio desenvolvimento (antes de gerar
    qualquer relatório errado):** `reg query` sempre devolve o valor em hexadecimal (ex: `0x26`),
    mas o `valor_recomendado` de alguns itens está documentado em decimal na Fase 9 (ex: `"38"` para
    a Prioridade de Processador de Jogos — `Win32PrioritySeparation`). Uma comparação de texto puro
    (`"38" != "0x26"`) marcaria erroneamente um item já otimizado como sugestão. Corrigido com
    `dwordValuesEqual`/`parseDword`: normaliza os dois valores para `long` (detectando o prefixo
    `0x`) antes de comparar numericamente — `"38"` e `"0x26"` corretamente batem (38 = 0x26). Prova
    real disso no teste em console: `ID de Publicidade` (atual `0x0`, recomendado `"0"`) e outros
    itens com "0" decimal batendo com "0x0" hexadecimal foram corretamente marcados `JA_OTIMIZADO`
    — uma comparação de string ingênua teria marcado todos eles, erradamente, como sugestão.
- **`audit/AuditFinding.java`** (record novo): `itemName`, `itemType`, `category`, `status`
  (`JA_OTIMIZADO`/`SUGESTAO`/`NAO_APLICAVEL`), `currentValue`/`recommendedValue` (brutos, `null`
  quando não aplicável) e `source` (a mesma definição do scanner que `ScannedItem.source()`
  guardaria — necessário para `AuditView` reconstruir um `ScannedItem` via `SystemScanTask.buildItem`
  e despachar a ação certa pelo `ItemActionDispatcher` já existente, sem reimplementar despacho).
- **`audit/AuditReport.java`** (record novo): lista de `AuditFinding` + `totalOptimized()`,
  `totalApplicable()` (exclui `NAO_APLICAVEL` — denominador do placar), `totalFindings()` e
  `findingsByCategory()` (agrupamento preservando a ordem de inserção via `LinkedHashMap`).
- **`ui/AuditView.java`** (tela nova): placar geral no topo ("X de Y itens já otimizados"), seções
  por categoria com ícone de status (✅ já otimizado / 🟡 sugestão / ⚪ não aplicável — este último
  não ocorre hoje, já que as 5 categorias auditadas têm 100% dos itens com `valor_recomendado`),
  botão "Aplicar" individual por sugestão e botão "Aplicar todas as sugestões seguras desta
  categoria" por seção. Reaproveita o mesmo tema `nitroboost-carbon.css` já existente (classes
  `.card`, `.title-hud`, `.subtitle-hud`, `.text-success`, `.btn-turbo`, `.btn-secondary`,
  `.scroll-pane` — nenhum estilo novo foi inventado) e o mesmo padrão de thread de fundo +
  `Platform.runLater` já usado em todas as outras telas (leitura de registro nunca trava a UI).
  - **Modal de confirmação em lote** (seção 3.3 do documento — regra de segurança explícita): segue
    o mesmo padrão de `ScanResultsView.closeAllGreen()` (thread de fundo, ações sequenciais nunca em
    paralelo, resumo de sucesso/falha ao final), mas em vez de mostrar só a contagem, o `Alert` tem
    um `TextArea` somente leitura listando **cada item** no formato
    `nome:  valor_atual  →  valor_recomendado`, uma linha por item — o usuário vê exatamente o que
    vai mudar antes de clicar OK. Cada item, um por vez, ainda passa pelo fluxo normal e completo do
    `ActionExecutor` (checagem de lock → backup individual próprio → ação → histórico) via
    `ItemActionDispatcher.performPrimaryAction` — a ação em lote não introduz nenhum caminho novo de
    "aplicar direto"; só dispara a mesma chamada de ação individual várias vezes em sequência.
- **`Main.java`** (atualizado): novo item de menu lateral "🩺 DIAGNOSTICO" (entre "Resultados do
  Scan" e "Histórico"), que já dispara `AuditView.runAudit()` automaticamente ao navegar até a tela
  (mesmo padrão de `historyView.refresh()` ao clicar em "Histórico").
- **`Phase9Part2ConsoleDemo`:** testado isoladamente via console antes de conectar a UI (regra de
  ouro do projeto), cobrindo: relatório completo do diagnóstico rodado contra os dados reais desta
  máquina (impressão de todos os 36 achados, agrupados por categoria, com status/atual/recomendado);
  e um teste de ponta a ponta do caminho **novo** desta fase
  (`AuditFinding -> ScannedItem -> ItemActionDispatcher -> ActionExecutor`) contra um item real e
  seguro (chave HKCU "Botão do Copilot na Barra de Tarefas", já confirmada gravável sem elevação
  desde a Fase 8 Parte 2) — aplicar, confirmar que o diagnóstico já reflete `JA_OTIMIZADO` numa nova
  rodada, reverter via `restoreFromHistory`, e confirmar que uma nova rodada do diagnóstico volta a
  mostrar `SUGESTAO` com o valor original (`não definido`). Este teste não repete os 36 round-trips
  individuais de registro (já validados por scanner nas Fases 8 Parte 2/9 Parte 1) — o alvo aqui é
  validar só a camada nova (comparação + despacho de ação a partir de um achado do diagnóstico).

### Placar real desta máquina de desenvolvimento (sessão sem privilégio de Administrador)

**4 de 36 itens já otimizados** na primeira rodada do diagnóstico:

- **Telemetria:** 3 de 7 já otimizados (ID de Publicidade, Experiências Personalizadas, Frequência
  de Pedidos de Feedback — todas já configuradas em `0x0` nesta máquina).
- **Performance e Energia:** 1 de 6 já otimizado (Inicialização Rápida, já `0x0`).
- **Otimizações para Jogos:** 0 de 4 já otimizados.
- **IA:** 0 de 7 já otimizados (nenhuma política de IA configurada nesta máquina ainda — mesmo
  achado da Fase 8 Parte 2).
- **Recursos de Consumidor:** 0 de 12 já otimizados.

Os demais 32 itens apareceram como `SUGESTAO` (nenhum `NAO_APLICAVEL`, já que todas as 5 categorias
auditadas têm 100% de cobertura de `valor_recomendado`). Nenhuma chave foi alterada de forma
permanente pelo teste — a única chave escrita de verdade (Botão do Copilot na Barra de Tarefas) foi
aplicada e revertida dentro do próprio teste, confirmado por uma nova rodada do diagnóstico
mostrando o item de volta a `SUGESTAO`/`não definido` (o mesmo estado original).

### Build e testes

- `./mvnw -q compile` — OK, sem erros, após todas as mudanças (`KnowledgeBase` expandido,
  `SystemScanTask.buildItem` extraído, pacote `audit/` novo, `AuditView` novo, `Main.java`
  atualizado, `Phase9Part2ConsoleDemo` novo, `knowledge-base.json` com 36 campos novos).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase9Part2ConsoleDemo` — roda até o fim,
  imprime o relatório completo (36 achados reais desta máquina, 4 já otimizados) e confirma o
  round-trip de ponta a ponta (aplicar → `JA_OTIMIZADO` → reverter → `SUGESTAO`/estado original).

Todos os itens do checklist da Fase 9 (Parte 1 e Parte 2) estão marcados `[x]` em
`NITRO-BOOST-fase9-diagnostico-e-performance.md`. **Isso conclui toda a Fase 9 e todo o escopo
planejado até aqui, exceto a Fase 10, ainda não iniciada.**

---

## 2026-07-23 — Fase 10 Parte 1 concluída (Limpeza de RAM, estilo RAMMap)

Primeiro recurso do projeto que **não é uma configuração permanente** — é um botão de ação pontual
("limpar agora"), sem estado para reverter. Resumo do que foi feito:

### ⚠️ Exceção documentada à regra de ouro do projeto

Todo outro item das Fases 1 a 9 é uma configuração ligada/desligada, sempre com backup prévio
(`BackupManager`) e verificação de bloqueio (`LockManager`) antes de qualquer alteração, permitindo
reversão via `restoreFromHistory`. **A limpeza de RAM é a única exceção deliberada a essa regra**,
pelo motivo mais simples possível: **não existe estado a salvar nem a reverter**. O efeito da ação é
apenas esvaziar caches de memória (a "standby list" do Windows) que o próprio sistema operacional
reconstrói sozinho, sob demanda, na hora em que precisar de novo — não há nenhum "antes" que faça
sentido restaurar, ao contrário de um serviço desativado ou uma chave de registro alterada. Por isso
`core/MemoryCleaner.java` grava a ação em `actions_history` (tipo `memory_cleanup`) **direto**, sem
passar por `LockManager`/`BackupManager`, e `ActionExecutor.restoreFromHistory` nunca despacha para
esse tipo — o registro no histórico existe apenas para fins informativos (quando o usuário usou o
recurso), não para permitir desfazer nada. Essa exceção está documentada no próprio Javadoc da
classe.

### O que foi feito

- **`core/MemoryCleaner.java`** (novo): mapeamento manual via JNA da função não documentada
  oficialmente `NtSetSystemInformation` da `ntdll.dll` (classe de informação
  `SystemMemoryListInformation`, valor `80`) — a mesma técnica usada internamente pelo
  RAMMap/EmptyStandbyList da Sysinternals, uso legítimo e bem conhecido de limpeza de cache de
  memória. Expõe os 4 comandos como métodos públicos: `emptyWorkingSets()`,
  `flushModifiedPageList()`, `purgeStandbyList()` (a mais parecida com "Empty List" do RAMMap,
  priorizada para o botão principal da UI) e `purgeLowPriorityStandbyList()`. Antes de cada
  chamada, habilita no processo atual os privilégios `SeProfileSingleProcessPrivilege` e
  `SeIncreaseQuotaPrivilege` via `AdjustTokenPrivileges` — API já mapeada pelo próprio
  `jna-platform` (`Advapi32`/`WinNT`/`Kernel32`, nenhuma dependência nova), só a função
  `NtSetSystemInformation` em si precisou de binding manual (mesmo padrão de `JnaNativeTest` desde
  a Fase 0). Nenhum método lança exceção para fora — qualquer falha (privilégio negado, chamada
  nativa recusada, `Throwable` inesperado) é capturada e devolvida como um record
  `MemoryCleanupResult(boolean success, String message)` com uma mensagem clara em português.
- **`ui/AppContext.java`** (atualizado): ganhou um `MemoryCleaner memoryCleaner`, criado a partir do
  mesmo `DatabaseManager` compartilhado — mesmo padrão de injeção já usado para
  `ActionExecutor`/`LockManager`/etc.
- **`ui/DashboardView.java`** (atualizado): nova seção "LIMPEZA DE RAM (ESTILO RAMMAP)" logo abaixo
  do monitoramento de CPU/RAM em tempo real já existente (lugar mais natural, sugerido pelo próprio
  documento da fase) — botão destacado "🧹 LIMPAR CACHE DE RAM AGORA" (`.btn-turbo`, mesmo estilo
  visual do botão principal "ESCANEAR SISTEMA"). Ao clicar, mostra um `Alert` de confirmação com o
  aviso exato pedido no documento ("Isso libera memória em cache que o Windows guarda por
  precaução..."); se confirmado, a limpeza roda em uma `Thread` de fundo dedicada (nunca na JavaFX
  Application Thread — mesmo padrão de `ScanResultsView`/`ItemDetailView`), lendo a RAM livre antes
  e depois via OSHI (reaproveitando o mesmo campo `GlobalMemory memory` já usado pelo monitoramento
  em tempo real do Dashboard, nenhuma leitura nova inventada) e exibindo o resultado
  ("RAM livre: X MB -> Y MB (+Z MB)") num label dedicado.
- **`Main.java`** (atualizado): `DashboardView` passou a receber o `AppContext` completo (antes só
  recebia o callback de navegação), para poder acessar o `memoryCleaner` compartilhado.
- **`Phase10Part1ConsoleDemo.java`** (novo): testado isoladamente via console antes de conectar à
  UI (regra de ouro do projeto) — lê RAM livre real via OSHI, roda `purgeStandbyList()`, lê RAM
  livre de novo, imprime a diferença, e confirma que a ação foi gravada em `actions_history` com o
  tipo `memory_cleanup`.

### 🚫 Regra de UX confirmada: NÃO aparece no Diagnóstico

Nenhum arquivo do pacote `audit/` (`SystemAuditEngine.java`, `AuditFinding.java`, `AuditReport.java`)
nem `ui/AuditView.java` foi tocado nesta fase, e `knowledge-base.json` não recebeu nenhuma entrada
relacionada a "limpeza de RAM" — confirmado por revisão manual e por `git diff --stat`, que só lista
os arquivos citados acima. A limpeza de RAM é intencionalmente uma ferramenta manual isolada, nunca
uma sugestão automática de correção.

### Teste via console (máquina real de desenvolvimento, sessão SEM privilégio de Administrador)

```
RAM livre ANTES da limpeza: 2928 MB de 16123 MB total

Rodando purgeStandbyList() (a acao priorizada - equivalente ao 'Empty List' do RAMMap)...
Resultado -> sucesso=false | Nao foi possivel habilitar um privilegio necessario para limpar a RAM
(privilegio 'SeProfileSingleProcessPrivilege' nao concedido a este processo (erro 1300) - confirme
que o NITRO BOOST esta rodando como Administrador). O NITRO BOOST precisa estar rodando como
Administrador para usar este recurso.

RAM livre DEPOIS da limpeza: 2928 MB de 16123 MB total
Diferenca: +0 MB

===== Confirmando registro no historico (tipo 'memory_cleanup') =====
Entrada encontrada -> #119 | item=MemoryPurgeStandbyList | tipo=memory | acao=memory_cleanup |
sucesso=false | quando=2026-07-23 20:25:16
```

O terminal usado para rodar `./mvnw exec:java` **não estava elevado** (Administrador) nesta sessão —
diferente da aplicação em produção, que sempre roda elevada (regra de ouro do projeto desde a Fase
0). O resultado acima é exatamente o comportamento esperado e desejado nesse cenário: o Windows
recusa `AdjustTokenPrivileges` com `ERROR_NOT_ALL_ASSIGNED` (código 1300), `MemoryCleaner` captura
isso sem lançar exceção, devolve `success=false` com uma mensagem clara, e a tentativa (mesmo
falha) é corretamente registrada no histórico com `action_type = memory_cleanup`. Uma segunda
tentativa de validar o caminho de **sucesso** rodando o mesmo comando elevado (via
`Start-Process -Verb RunAs`) foi tentada, mas o prompt de UAC do Windows exige confirmação
interativa que este ambiente automatizado não consegue fornecer (mesma limitação já documentada em
`BLOCKERS.md` para `javafx:run` — sem sessão gráfica interativa aqui); a tentativa elevada ficou
travada aguardando o clique em "Sim" e foi cancelada. A confirmação do caminho de sucesso (RAM livre
realmente diminuindo o "em uso"/aumentando o "disponível" após a limpeza, rodando como
Administrador de verdade) fica pendente de validação manual do usuário na máquina real — a lógica de
tratamento de erro, porém, já está validada de ponta a ponta (é exatamente o mesmo código que roda
no caminho de sucesso, só a chamada nativa em si retornaria `0` em vez de recusar o privilégio).

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase10Part1ConsoleDemo` — roda até o fim,
  ver saída completa acima.

Todos os itens da subseção "Limpeza de RAM" do checklist da Fase 10 estão marcados `[x]` em
`NITRO-BOOST-fase10-limpeza-ram-e-debloat-adicional.md`. **A subseção "Debloat adicional" (Parte 2)
não foi iniciada, conforme instrução explícita — aguarda validação do usuário antes de prosseguir.**

Próximo passo (não iniciado, aguardando validação do usuário): **Fase 10 — Parte 2 (Debloat
Adicional: serviços clássicos, Armazenamento Reservado, privacidade adicional, item de interface)**.

---

## 2026-07-26 — Fase 10 Parte 2 concluída (Debloat Adicional, fechamento de lacunas)

Fecha as últimas lacunas de debloat clássico que ainda faltavam desde as Fases 3/8: serviços de
telemetria/bloat, Armazenamento Reservado, privacidade adicional (Histórico de Atividades,
Localização) e a seção "Recomendado" do Menu Iniciar. **Isso conclui toda a Fase 10 (Parte 1 +
Parte 2).** Nenhum scanner novo foi criado — todo o trabalho reaproveitou os scanners/mecânicas já
existentes (`ServiceScanner`, `PerformanceScanner`, `TelemetryScanner`, `ConsumerFeatureScanner`,
`ActionExecutor`), conforme instruído.

- **Serviços (seção 2.1):** os 10 itens do documento correspondem, na prática, a **13 serviços
  reais do Windows** (a linha da tabela "XblAuthManager/XblGameSave/XboxNetApiSvc/XboxGipSvc" agrupa
  4 serviços distintos) — catalogados os 13 individualmente em `knowledge-base.json` (tipo
  `service`), decisão deliberada: como `KnowledgeBase.find()` casa pelo nome exato do serviço (o
  mesmo valor devolvido por `Get-Service`), agrupar os 4 serviços Xbox em uma única entrada os
  deixaria sem classificação/descrição na UI. Classificação seguida à risca conforme a tabela do
  documento: 🟢 `seguro` para `DiagTrack`, `dmwappushservice`, `RetailDemo` e `Fax`; 🟡 `depende`
  para `PcaSvc`, `MapsBroker`, `WerSvc`, `TabletInputService`, `WbioSrvc` e os 4 serviços Xbox.
  **Nenhum scanner novo foi criado** — todos os 13 já eram lidos pelo `ServiceScanner` existente
  desde a Fase 1 (que lê *todos* os serviços do Windows via `Get-CimInstance Win32_Service`, não uma
  lista fixa); só faltava a entrada na base de conhecimento.
- **Armazenamento Reservado (seção 2.2):** adicionado ao `PerformanceScanner.java` existente (em vez
  de criar `StorageOptimizer.java` separado, conforme a alternativa mais simples sugerida pelo
  próprio documento) — novo record `ReservedStorageStatus(state, supported, checkFailed)` e método
  `checkReservedStorageState()`, que roda `Get-WindowsReservedStorageState` via PowerShell (cmdlet
  nativo do Windows, não uma chave de registro). Tratamento defensivo em duas camadas: se a saída de
  erro contiver "not recognized"/"não é reconhecido" (cmdlet inexistente nesta versão/edição do
  Windows), o estado retorna `supported=false` — "não aplicável", nunca um erro; qualquer outra
  falha (ex: exigência de elevação) retorna `supported=true, checkFailed=true` (cmdlet existe, só a
  tentativa de leitura falhou). `ActionExecutor` ganhou um par de métodos **dedicado**
  (`setReservedStorageEnabled`/`restoreReservedStorageState`, via
  `Set-WindowsReservedStorageState -State Enabled|Disabled`), já que este item não é uma chave DWORD
  simples e não se encaixa no mecanismo genérico `applyRegistryDwordChange` reaproveitado pelos
  demais tipos — mesmo padrão de contrato de sempre (lock → backup do estado anterior → ação →
  histórico). Item de catálogo com nome fixo (`ActivePowerPlan`-style,
  `"Armazenamento Reservado (Reserved Storage)"`), sem `valor_recomendado` na base de conhecimento
  (mesma decisão já tomada para o item de Hibernação na Fase 9 — não é uma das 5 categorias cobertas
  pelo `SystemAuditEngine`, então o campo não se aplica).
- **Privacidade adicional (seção 2.3):** 3 chaves novas adicionadas a `TelemetryScanner.KNOWN_KEYS`
  (mesma estrutura já existente, nenhum código novo de leitura) — o item "Histórico de Atividades" do
  documento controla **duas** chaves DWORD distintas na mesma política
  (`HKLM\SOFTWARE\Policies\Microsoft\Windows\System`), então foi desdobrado em 2 entradas
  (`activity_history_publish`/`PublishUserActivities` e `activity_history_upload`/
  `UploadUserActivities`) — mesmo padrão já usado no projeto para conceitos com mais de uma chave
  real (`allow_telemetry_policy`/`allow_telemetry` desde a Fase 3, `bing_search_policy`/
  `bing_search_user` na Fase 8 Parte 2). O terceiro item, "Rastreamento de Localização"
  (`HKLM\SOFTWARE\Policies\Microsoft\Windows\LocationAndSensors\DisableLocation`), entrou como uma
  única chave. Classificação: `seguro` para os dois itens de Histórico de Atividades (baixo impacto
  funcional); `depende` para Localização (pode afetar mapas, clima local automático e "Encontrar meu
  dispositivo"). `ActionExecutor.setTelemetryValue`/`restoreTelemetryValue` (já existentes desde a
  Fase 3) foram reaproveitados sem nenhuma alteração de código.
- **Interface (seção 2.4):** 1 chave nova em `ConsumerFeatureScanner.KNOWN_KEYS`
  (`start_menu_recommended`/`Start_IrisRecommendations`,
  `HKCU\Software\Microsoft\Windows\CurrentVersion\Explorer\Advanced`), classificação `seguro`.
  `ActionExecutor.setConsumerFeatureValue`/`restoreConsumerFeatureValue` (já existentes desde a Fase
  8 Parte 2) reaproveitados sem alteração.
- **`ActionExecutor.restoreFromHistory`:** estendido com o caso `reservedstorage` (despacha para
  `restoreReservedStorageState`) — os tipos `telemetry`/`consumer` já despachavam corretamente desde
  as fases anteriores, nenhuma mudança necessária ali.
- **UI (`ui/SystemScanTask.java`, `ui/ItemActionDispatcher.java`):** o Armazenamento Reservado entrou
  como um item a mais dentro de `scanPerformance()` (categoria já existente `CATEGORY_PERFORMANCE`,
  mesma decisão do documento de evitar uma categoria nova só para 1 item — mesmo raciocínio já usado
  para o item de Hibernação na Fase 9), tipo `reservedstorage`. `ItemActionDispatcher` ganhou o caso
  `reservedstorage` (ação principal desativa, mesmo raciocínio de "toggle" já usado para
  `hibernation`: caso de uso do documento é liberar espaço em disco, reversão fica disponível via
  Histórico). Os itens de Telemetria/Consumidor novos aparecem automaticamente nas categorias já
  existentes (`CATEGORY_TELEMETRY`/`CATEGORY_CONSUMER`) sem nenhuma mudança de código na UI, e os 13
  serviços novos aparecem automaticamente em `CATEGORY_SERVICE` (o `ServiceScanner` já lê todos os
  serviços da máquina, a classificação nova na base de conhecimento é o que muda).
- **Base de conhecimento:** `knowledge-base.json` expandido de 96 para **113 itens** (+17: 13
  serviços + 3 chaves de telemetria/privacidade + 1 chave de consumidor), todos com
  descrição/impacto em português claro.
- **`Phase10Part2ConsoleDemo`:** testado isoladamente via console antes de qualquer alteração na UI
  (regra de ouro do projeto), cobrindo: leitura real dos 13 serviços (via `ServiceScanner.findByName`
  já existente); leitura + tentativa de round-trip do Armazenamento Reservado; round-trip completo
  (ler original → aplicar → confirmar → reverter → **confirmar com leitura direta pós-restore**) das
  3 chaves de privacidade e da chave de interface do Menu Iniciar.

### Resultado real dos testes, nesta máquina de desenvolvimento (sessão sem privilégio de Administrador)

- **Serviços:** 11 dos 13 serviços foram encontrados e lidos com sucesso nesta máquina (`DiagTrack`
  rodando/Auto, `PcaSvc` rodando/Auto, os demais parados com início Manual/Auto conforme o padrão de
  fábrica do Windows). **2 não foram encontrados** (`Fax`, `TabletInputService`) — tratado
  corretamente como "não aplicável" pelo `ServiceScanner.findByName` (retorna `Optional.empty()`,
  não erro), esperado nesta edição/configuração específica do Windows desta máquina (esses serviços
  podem não estar presentes dependendo da instalação).
- **Armazenamento Reservado:** o cmdlet `Get-WindowsReservedStorageState` **existe** nesta versão do
  Windows (`supported=true`), mas curiosamente **nem a leitura** funcionou sem elevação nesta
  máquina/sessão — falhou com `COMException: A operação solicitada requer elevação` (diferente das
  demais categorias desta fase, onde ler sempre funciona e só a escrita exige Administrador). O
  `PerformanceScanner` distingue corretamente esse caso ("cmdlet existe, `checkFailed=true`") do caso
  de cmdlet genuinamente ausente ("not recognized", `supported=false`) — confirmado no teste, que
  seguiu para tentar a escrita mesmo assim (mesma lógica das demais chaves HKLM da fase), recebendo o
  mesmo erro de elevação em `Set-WindowsReservedStorageState`, tratado como falha esperada/
  documentada, sem exceção.
- **Privacidade (3 chaves):** nenhuma das 3 chaves já existia previamente nesta máquina (todas "não
  definido" na leitura inicial). Todas as 3 são `HKLM` e falharam ao escrever com `ERRO: Acesso
  negado` — falha esperada e já documentada em `BLOCKERS.md` desde a Fase 9 Parte 1 (sessão sem
  Administrador). Confirmado, em cada caso, que **nada foi alterado no registro** (leitura direta
  pós-tentativa idêntica ao original, ainda "não definido").
- **Interface (Menu Iniciar):** a única chave `HKCU` desta fase — round-trip **completo e bem-
  sucedido**: valor original "não definido" → aplicado `0` (confirmado `0x0` via leitura direta) →
  revertido → confirmado de volta a "não definido" via leitura direta pós-restore (não só o
  `success=true` da chamada).
- **Nenhuma chave de teste fabricada foi necessária** e nenhum resíduo ficou na máquina — a única
  chave realmente escrita durante o teste (Menu Iniciar) foi revertida e confirmada.

### Build e testes

- `./mvnw -q compile` — OK, sem erros, após todas as mudanças (`PerformanceScanner`,
  `TelemetryScanner`, `ConsumerFeatureScanner` e `ActionExecutor` expandidos,
  `Phase10Part2ConsoleDemo` novo, `knowledge-base.json` com 17 itens novos, `SystemScanTask`/
  `ItemActionDispatcher` com o caso `reservedstorage`).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase10Part2ConsoleDemo` — roda até o fim,
  cobrindo a leitura dos 13 serviços, a tentativa de leitura/alteração do Armazenamento Reservado
  (com o comportamento de elevação documentado acima), os 3 round-trips de privacidade (falha
  esperada por falta de elevação) e o round-trip completo e confirmado do item de interface. Histórico
  completo impresso ao final, mostrando todas as ações (inclusive as falhas esperadas) com seus ids
  de backup vinculados.

Todos os itens do checklist da Fase 10 (Limpeza de RAM + Debloat adicional) estão marcados `[x]` em
`NITRO-BOOST-fase10-limpeza-ram-e-debloat-adicional.md`. **Isso conclui toda a Fase 10 e todo o
escopo planejado até aqui.**

---

## 2026-07-26 — Fase 11 Parte 1 concluída (BIOS/Drivers — Nível 1: Detecção Local + Link Direto)

Primeira fase do projeto que detecta hardware da placa-mãe (em vez de configurações do Windows) e
que abre URLs externas em vez de ler/escrever registro — mesmo padrão de "detecção + orientação
manual, nunca ação automática" já usado no tutorial de XMP (Fase 5). **Apenas o Nível 1 (sempre
confiável, sem requisições HTTP) foi implementado, conforme instruído — o Nível 2 (verificação
online/scraping do site do fabricante) não foi iniciado, aguardando validação do usuário.**

- **`core/HardwareIdentityScanner.java`** (novo): lê fabricante/modelo da placa-mãe e versão/data
  da BIOS via OSHI (`SystemInfo().getHardware().getComputerSystem().getBaseboard()`/`.getFirmware()`
  — API confirmada com `javap` contra o jar `oshi-core-7.4.1` já usado pelo projeto antes de
  escrever qualquer código, em vez de supor os nomes dos métodos). Valores "placeholder" comuns em
  VMs/hardware genérico (`"To Be Filled By O.E.M."`, `"Default string"`, `"System manufacturer"`
  etc.) são normalizados para vazio ("não detectado") em vez de exibidos como se fossem dado real.
  Nunca lança exceção — qualquer falha de leitura devolve todos os campos vazios. O mesmo scanner
  também lê drivers relevantes (`scanRelevantDrivers()`) via PowerShell `Get-CimInstance
  Win32_PnPSignedDriver`, filtrando `DeviceClass` para `NET`/`MEDIA`/`DISPLAY`/`SYSTEM` já dentro da
  própria consulta PowerShell (evita trazer centenas de drivers irrelevantes de impressora/HID/USB
  genérico) — mesmo padrão de temp-file + UTF-8 já usado em `ServiceScanner`/`BloatwareScanner`/
  `MemorySpeedScanner`.
- **Pacote `updates/`** (novo): `VendorLinkStrategy` (interface) com as 3 camadas de fallback da
  seção 1.2 do documento da fase (`deepLinkUrl`/`vendorSearchUrl`/`externalSearchUrl`, mais um
  `resolve(manufacturerRaw)` estático que escolhe a estratégia certa por substring case-insensitive
  — mesmo padrão já usado em `BloatwareScanner.classify()`). Implementações `AsusLinkStrategy`,
  `MsiLinkStrategy` (reconhece também "Micro-Star", texto real do SMBIOS), `GigabyteLinkStrategy`,
  `AsRockLinkStrategy` e `GenericLinkStrategy` (fallback final — camadas 1/2 retornam `null` por não
  existir fabricante conhecido, só a camada 3, busca externa sem filtro de domínio, fica
  disponível). **Nenhuma classe faz requisição HTTP** — é só montagem de URL (string), a camada 3
  nunca falha tecnicamente por construção. Documentado no Javadoc de cada estratégia que as camadas
  1/2 são heurísticas baseadas em padrões conhecidos dos sites dos fabricantes (podem não resolver
  para a página exata — comportamento esperado, mesma ressalva do próprio documento da fase).
- **`ui/HardwareUpdateView.java`** (novo): mostra fabricante/modelo/versão e data da BIOS
  detectados (card dedicado) e a tabela de drivers relevantes, mais 3 botões de ação — "Abrir
  Página de Suporte" (`.btn-turbo`, tenta a camada 1 e cai para a camada 2 se a camada 1 não
  existir), "Buscar no Site do Fabricante" e "Buscar no Google" (`.btn-secondary`, expõem as
  camadas 2/3 diretamente — decisão deliberada de dar ao usuário uma saída manual caso o link
  profundo da camada 1 esteja quebrado, em vez de deixá-lo preso a um único botão sem alternativa
  dentro do próprio app). Detecção roda em thread de fundo dedicada (comando PowerShell pode levar
  alguns segundos, nunca trava a UI — mesmo padrão de `TutorialView`/`ScanResultsView`).
  `Desktop.getDesktop().browse(URI)` (API padrão do JDK, nenhuma dependência nova) é chamado só ao
  clicar num botão, dentro de try/catch — falha (sem navegador registrado, ambiente sem suporte a
  Desktop) mostra um aviso com o link em texto para copiar manualmente, nunca trava a tela. Reusa o
  tema `nitroboost-carbon.css` existente sem nenhuma classe CSS nova. Adicionada ao menu lateral em
  `Main.java` como "🔧 BIOS / DRIVERS", entre "Diagnóstico" e "Histórico". Como este recurso é só
  leitura + link (não há nada para desativar/reverter), a view **não** usa
  `ActionExecutor`/`LockManager`/`BackupManager`, diferente das demais telas do projeto.
- **`Phase11Part1ConsoleDemo.java`** (novo): testado isoladamente via console antes de conectar à
  UI (regra de ouro do projeto) — lê a identidade real da placa-mãe e os drivers desta máquina,
  resolve a `VendorLinkStrategy` e imprime as URLs das 3 camadas. **Nunca chama
  `Desktop.browse()`** — só monta e imprime as URLs como texto, para conferência manual.

### Resultado real do teste, nesta máquina de desenvolvimento

Esta máquina de desenvolvimento é um **notebook Dell** (não uma das 4 marcas de placa-mãe
avulsa/desktop cobertas no lançamento), o que acabou sendo um teste real e útil do caminho de
fallback genérico:

```
Fabricante: Dell Inc.
Modelo: 0XR9NX
Versao da BIOS: DELL   - 2
Data de release da BIOS: 2026-03-31

Drivers relevantes (rede / audio-video / sistema): 84 encontrados (ex: "Realtek PCIe GbE Family
Controller", "Intel(R) Wi-Fi 6 AX201 160MHz", "Intel(R) Iris(R) Xe Graphics", "Realtek Audio",
mais drivers SYSTEM de chipset Intel — Serial IO, Management Engine, Thunderbolt, PCI Express
Root Ports etc.)

Fabricante reconhecido pela estrategia: Fabricante nao reconhecido (GenericLinkStrategy)
[Camada 1] (nao aplicavel - fabricante nao reconhecido)
[Camada 2] (nao aplicavel - fabricante nao reconhecido)
[Camada 3] https://www.google.com/search?q=0XR9NX+motherboard+BIOS+driver+download
```

Fabricante/modelo lidos corretamente ("Dell Inc." / "0XR9NX" — o código de placa da Dell, não um
nome comercial amigável, comportamento normal da Dell via SMBIOS), `GenericLinkStrategy` ativada
corretamente (nenhuma das 4 estratégias conhecidas reconhece "Dell Inc."), camadas 1/2 corretamente
ausentes (`null`), camada 3 gerada corretamente. Como esta máquina não valida os 4 fabricantes
cobertos, o demo também imprime as URLs das 4 estratégias (`Asus`/`Msi`/`Gigabyte`/`AsRock`) usando
o modelo real detectado ("0XR9NX") só para inspeção visual da qualidade dos links — ex:
`https://www.asus.com/supportonly/0XR9NX/HelpDesk_BIOS/`,
`https://www.msi.com/Motherboard/0XR9NX`,
`https://www.gigabyte.com/Motherboard/0XR9NX/support#support-dl-bios`,
`https://www.asrock.com/mb/index.asp?Model=0XR9NX` — confirmação de que a **validação com uma placa
real de um dos 4 fabricantes cobertos fica pendente do usuário** (registrado como observação, não
como bloqueio — a lógica de montagem de URL foi revisada manualmente e é a mesma para qualquer
fabricante/modelo).

### Build e testes

- `./mvnw -q compile` — OK, sem erros, em cada etapa (scanner, `updates/`, `ui/HardwareUpdateView`,
  `Main.java`, demo) — compilado incrementalmente para pegar erro cedo, não só no final.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase11Part1ConsoleDemo` — roda até o fim,
  ver saída completa acima.
- API do OSHI (`Baseboard.getManufacturer()`/`getModel()`, `Firmware.getVersion()`/
  `getReleaseDate()`, `ComputerSystem.getBaseboard()`/`getFirmware()`) confirmada via `javap`
  contra `oshi-core-7.4.1.jar`/`oshi-common-7.4.1.jar` do repositório Maven local **antes** de
  escrever o `HardwareIdentityScanner`, em vez de supor os nomes dos métodos.

Todos os itens da subseção "Nível 1" do checklist da Fase 11 estão marcados `[x]` em
`NITRO-BOOST-fase11-bios-drivers.md`. **A subseção "Nível 2" (verificação automática online) não
foi iniciada, conforme instrução explícita — aguarda validação do usuário antes de prosseguir**, já
que essa parte da fase envolveria requisições HTTP reais a sites de terceiros (scraping).

Próximo passo (não iniciado, aguardando validação do usuário): **Fase 11 — Parte 2 (Nível 2:
Verificação Automática Online, melhor esforço)**.

---

## 2026-07-26 — Fase 11 Nível 2 concluída (BIOS/Drivers — Verificação Automática Online, melhor esforço)

Última peça planejada do roadmap: o NITRO BOOST agora tenta, sob demanda, ler a versão mais recente
de BIOS anunciada no site do fabricante, com cache de 24h e queda graciosa para o Nível 1 sempre que
qualquer etapa falhar. **Isso conclui toda a Fase 11 (Nível 1 + Nível 2) e todo o roadmap planejado
até agora.**

### Decisão de escopo: por que ASUS, e não o fabricante da máquina de teste

O documento da fase pedia para implementar o parser de Nível 2 "primeiro só para o fabricante da
placa-mãe detectada na Parte 1". Só que a máquina de teste real deste ambiente é um **notebook Dell**
("Dell Inc." / modelo "0XR9NX", conforme já registrado na Parte 1) — que não é nenhum dos 4
fabricantes de placa-mãe avulsa cobertos pelo Nível 1 (ASUS/MSI/Gigabyte/ASRock). A Fase 11 inteira
foi desenhada pensando em placas-mãe de desktop, não em notebooks OEM: a Dell tem seu próprio
mecanismo de atualização de BIOS (Dell Support/Dell Command Update), completamente fora do escopo
deste documento (que fala em "buscar a versão mais recente de BIOS na página de suporte do
fabricante" no formato usado por fabricantes de placa avulsa).

Diante dessa discrepância, a interpretação mais fiel à intenção original (validar o **conceito** de
Nível 2 contra um fabricante real, coberto pelo Nível 1) foi implementar o parser para **ASUS**
primeiro — o mais documentado/estável dos 4, e testável contra uma página de suporte pública real
usando um modelo conhecido (`ROG STRIX B650-A GAMING WIFI`), já que a máquina de teste não tem uma
placa ASUS de verdade para servir de referência. Os outros 3 fabricantes (MSI/Gigabyte/ASRock)
continuam só com Nível 1 (link direto) por enquanto — não é uma limitação permanente, podem ganhar
parser de Nível 2 depois seguindo exatamente o mesmo padrão de `AsusPageParser`.

### O que foi feito

- **`updates/VendorPageParser.java`** (novo, interface): `Optional<String>
  extractLatestBiosVersion(String htmlContent)` — uma implementação por fabricante, isolada (mesmo
  espírito de `VendorLinkStrategy`), para que a quebra de uma nunca afete as outras.
- **`updates/AsusPageParser.java`** (novo, única implementação por enquanto): extrai a versão de
  BIOS da página de suporte real da ASUS (renderizada via Nuxt/SSR) com um regex pragmático — NÃO um
  parser HTML completo, nenhuma biblioteca nova foi adicionada (YAGNI, o caso real observado não
  precisa disso). Estratégia: localiza o título de seção cujo conteúdo é exatamente "BIOS" (evitando
  casar com a aba "BIOS &amp; FIRMWARE", que aparece antes na mesma página), e dentro de uma janela
  de caracteres logo depois procura o primeiro "Version XXXX" — o primeiro arquivo listado na seção
  BIOS é sempre o mais recente, confirmado inspecionando manualmente a página real
  (`https://www.asus.com/supportonly/rog%20strix%20b650-a%20gaming%20wifi/helpdesk_bios/`) durante o
  desenvolvimento. O regex depende só do texto visível ("BIOS"/"Version"), nunca dos sufixos de hash
  das classes CSS geradas pelo webpack da ASUS (esses mudam a cada deploy do site).
- **`updates/RobotsTxtChecker.java`** (novo): checagem pragmática e defensiva de `robots.txt` antes
  de qualquer requisição a um domínio de fabricante (item 2 do Nível 2) — busca
  `https://<domínio>/robots.txt` via `HttpClient`, verifica se o caminho pretendido bate com algum
  `Disallow` sob `User-agent: *` (comparação simples com coringa `*`, não é um parser RFC completo).
  **Fail-open documentado**: se o robots.txt não puder ser lido ou o parsing falhar por qualquer
  motivo, o resultado é "permitido, mas prossiga com cautela" — nunca trava o app por causa disso.
  Testado contra o robots.txt real da ASUS (permite o caminho usado) e contra um domínio inexistente
  (também retorna "permitido", confirmando o fail-open).
- **`updates/UpdateCheckCache.java`** (novo): cache local em SQLite reaproveitando o
  `DatabaseManager`/banco já existente — tabela nova `update_check_cache` (`vendor`, `model`,
  `checked_at`, `result_version`, `success`, `UNIQUE(vendor, model)`) adicionada a `db/schema.sql`.
  Validade de 24h (`Duration.between(checkedAt, now) < 24h`); antes de qualquer requisição HTTP nova,
  sempre checa se já existe um resultado fresco em cache para o mesmo fabricante+modelo.
- **`updates/OnlineUpdateChecker.java`** (novo, orquestrador): liga tudo — cache → robots.txt →
  requisição HTTP (`HttpClient` nativo, timeout de 15s) → `VendorPageParser` do fabricante → grava
  resultado no cache → devolve um `CheckResult` (sucesso/mensagem pronta em português/versão
  encontrada/veio do cache) pronto para a UI exibir. **Qualquer falha em qualquer etapa** (timeout,
  domínio inválido, HTML mudou de estrutura, robots.txt bloqueando, fabricante sem parser
  implementado) é capturada e devolve a mesma mensagem de fallback do documento da fase: "Não foi
  possível verificar automaticamente agora — use o link abaixo para checar manualmente." — nunca
  lança exceção para fora.
- **`ui/HardwareUpdateView.java`** (expandida): novo botão "🌐 Verificar Atualização Online" no card
  de suporte, ao lado dos 3 botões do Nível 1. **Só dispara a checagem quando clicado** — a
  detecção automática (`loadInBackground()`, já existente desde a Parte 1) continua sem nenhuma
  chamada de rede, confirmado revisando o código: `OnlineUpdateChecker` só é referenciado dentro do
  handler do novo botão. Roda em thread de fundo dedicada (`nitroboost-online-update-check`, daemon),
  nunca na JavaFX Application Thread — mesmo padrão de `loadInBackground()`. O resultado (mensagem
  pronta do `CheckResult`) é exibido num label dedicado, sem qualquer `Alert`/exceção — mesmo em
  caso de falha, a tela nunca trava. `HardwareUpdateView` passou a receber `DatabaseManager` no
  construtor (antes não tinha dependências) para poder criar seu `OnlineUpdateChecker`; `Main.java`
  atualizado para `new HardwareUpdateView(context.databaseManager())`.
- **`Phase11Nivel2ConsoleDemo.java`** (novo): roteiro completo via console — robots.txt real,
  sucesso real contra a ASUS, cache de 24h (mede o tempo da segunda chamada para evidenciar que não
  houve requisição de rede), falha proposital (domínio inválido) e um fabricante sem parser (MSI) —
  todos com o fallback gracioso confirmado.

### Bug real encontrado e corrigido durante o teste (Nível 1, não Nível 2)

Testando o Nível 2 contra a URL real da camada 1 da ASUS (`AsusLinkStrategy.deepLinkUrl`), a
requisição HTTP falhava sempre, mesmo com a página existindo e retornando 200 via `curl`. Causa
raiz: a ASUS canoniza essa URL para minúsculas — qualquer variação de maiúsculas (ex: o
`HelpDesk_BIOS` que o código gerava) recebe um redirect 301, e o cabeçalho `Location` desse redirect
vem com espaços **literais, não url-encoded** (ex:
`Location: https://www.asus.com/supportonly/rog strix b650-a gaming wifi/helpdesk_bios/`) — uma URI
tecnicamente inválida. Navegadores reais toleram isso sem problema (por isso o Nível 1, testado só
via `Desktop.browse()`, nunca acusou o problema), mas o `java.net.http.HttpClient` (estrito sobre
sintaxe de URI) recusa a seguir esse redirect e lança `IllegalArgumentException`. Corrigido em
`AsusLinkStrategy.deepLinkUrl`: a URL agora é montada diretamente em minúsculas (modelo + sufixo
`/helpdesk_bios/`), evitando o redirect por completo — também um ganho para o Nível 1 (uma requisição
a menos ao abrir o link no navegador). `Phase11Part1ConsoleDemo` reexecutado após a correção,
confirmando que a URL impressa para ASUS agora é `https://www.asus.com/supportonly/0xr9nx/helpdesk_bios/`
(minúsculas) e continua correta para os demais fabricantes (não afetados, usam query string, não path).

### Resultado real dos testes

```
===== Teste 1/4 - Checagem de robots.txt (requisicao HTTP real ao dominio da ASUS) =====
URL a verificar: https://www.asus.com/supportonly/rog%20strix%20b650-a%20gaming%20wifi/helpdesk_bios/
Permitido pelo robots.txt da ASUS: true (nenhum 'Disallow' relevante encontrado)

===== Teste 2/4 - Cenario de SUCESSO real (requisicao HTTP + parser contra a pagina real da ASUS) =====
sucesso=true | fromCache=false | versaoEncontrada=3886
Mensagem exibida ao usuario: Versao mais recente encontrada no site do fabricante: 3886. Confira
visualmente se e mais nova que a sua versao atual antes de atualizar (o formato de versao varia
entre fabricantes).

===== Teste 3/4 - Cache de 24h (mesma consulta de novo - NAO deve bater na rede outra vez) =====
sucesso=true | fromCache=true | versaoEncontrada=3886 | tempo=23ms
[OK] Segunda chamada veio do cache (fromCache=true), nenhuma requisicao HTTP nova foi feita.

===== Teste 4/4 - Cenario de FALHA proposital (dominio inexistente, para provar o fallback gracioso) =====
sucesso=false | fromCache=false | versaoEncontrada=null
Mensagem exibida ao usuario: Nao foi possivel verificar automaticamente agora - use o link abaixo
para checar manualmente.
[OK] Falha tratada de forma graciosa: nenhuma excecao propagou, mensagem clara devolvida.

===== Teste extra - vendor sem parser implementado (MSI/Gigabyte/ASRock ainda nao tem Nivel 2) =====
sucesso=false | Nao foi possivel verificar automaticamente agora - use o link abaixo para checar manualmente.
[OK] Fabricante sem parser cai direto no fallback do Nivel 1, sem tentar rede.
```

A versão extraída da página real da ASUS (3886) foi conferida manualmente contra o HTML bruto
(`curl` + inspeção do trecho `<div>Version 3886</div>` logo após o título de seção "BIOS", antes da
seção "Firmware") — bate exatamente com o primeiro arquivo listado na página real no momento do
teste. O tempo de 23ms na segunda chamada (contra uma primeira chamada que envolveu download de
~570KB de HTML pela rede) é evidência adicional de que o cache realmente evitou uma nova requisição,
além do campo `fromCache=true` já confirmar isso diretamente pelo código (o cache é checado *antes*
de qualquer construção de `HttpRequest`).

### Estado atual dos parsers de Nível 2 por fabricante (transparência)

| Fabricante | Nível 1 (link direto) | Nível 2 (verificação automática) |
|---|---|---|
| ASUS | ✅ funcional | ✅ funcional (`AsusPageParser`) |
| MSI | ✅ funcional | ❌ não implementado ainda |
| Gigabyte | ✅ funcional | ❌ não implementado ainda |
| ASRock | ✅ funcional | ❌ não implementado ainda |
| Outro/desconhecido | ✅ funcional (busca externa genérica) | ❌ não aplicável (sem site de fabricante conhecido) |

Isso é o estado **atual**, não uma garantia permanente — MSI/Gigabyte/ASRock podem ganhar parser de
Nível 2 no futuro seguindo exatamente o mesmo padrão de `AsusPageParser` (implementar
`VendorPageParser`, registrar no mapa `OnlineUpdateChecker.PARSERS`). Independentemente do estado do
parser, o Nível 1 (link direto) sempre funciona para os 4 fabricantes — é o que garante o valor real
do recurso a longo prazo, conforme a seção 4 do documento da fase já avisava.

### Build e testes

- `./mvnw -q compile` — OK, sem erros, em cada etapa (cada classe nova compilada isoladamente antes
  de integrar, mesmo padrão das fases anteriores).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.updates.AsusPageParser` — teste isolado com
  HTML de exemplo (sem rede), confirmando a extração da versão e os casos de HTML vazio/sem seção
  BIOS devolvendo vazio corretamente.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.updates.UpdateCheckCache` — teste isolado
  (grava e lê do banco local, sem rede).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.updates.RobotsTxtChecker` — teste isolado com
  requisição HTTP real (robots.txt da ASUS + domínio inexistente).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.updates.OnlineUpdateChecker` — teste isolado
  ponta a ponta contra a ASUS real.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase11Nivel2ConsoleDemo` — roda até o fim,
  ver saída completa acima; nenhuma exceção não tratada em nenhum dos 5 cenários testados.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase11Part1ConsoleDemo` — reexecutado após a
  correção do bug de encoding da URL da ASUS, para confirmar que o Nível 1 continua funcionando (URL
  agora em minúsculas, sem quebrar nada para os outros 3 fabricantes).
- Linhas de cache de teste (`MODELO-TESTE-*`) removidas do banco local ao final dos testes via
  `sqlite3`; só ficou a entrada real (`ASUS` / `ROG STRIX B650-A GAMING WIFI` / versão `3886`),
  equivalente ao que um uso real do botão na UI deixaria no cache.

Nenhum bloqueio técnico foi encontrado durante esta parte (ver `BLOCKERS.md` — sem itens novos da
Fase 11 Nível 2).

Todos os itens aplicáveis da subseção "Nível 2" do checklist da Fase 11 estão marcados `[x]` em
`NITRO-BOOST-fase11-bios-drivers.md` (o item de expandir para os outros 3 fabricantes continua `[ ]`
de propósito — o próprio documento da fase o trata como opcional/não obrigatório no lançamento).

**Isso conclui toda a Fase 11 (Nível 1 + Nível 2) e todo o roadmap planejado até agora.** Validação
visual final da UI (o botão "Verificar Atualização Online" na tela real, `.\mvnw.cmd clean
javafx:run`) fica pendente do usuário, na mesma linha da limitação já registrada desde a Fase 0/4
(este ambiente automatizado não sustenta uma sessão gráfica interativa síncrona).

---

## 2026-07-26 — Fase 8 - Ajuste: Desinstalar em itens de IA

Ajuste pontual pedido no documento revisado `prompt-fase8-debloat-completo (1).md`: a Fase 8 original
só implementou a ação "Desativar" (política de registro) para os 7 itens de IA. Para os itens que
tecnicamente suportam uma segunda ação — "Desinstalar" de verdade, e não só desativar via política —
essa segunda ação estava faltando. Este ajuste implementa as duas ações onde fazem sentido.

### Decisão item a item (tabela de `AiFeatureScanner.KNOWN_KEYS`)

| Item | Suporta "Desinstalar"? | Mecanismo |
|---|---|---|
| Windows Copilot (Usuário Atual) | ✅ Sim | Remoção do pacote Appx (`Remove-AppxPackage`), quando existir |
| Windows Copilot (Todos os Usuários) | ✅ Sim | Mesmo pacote Appx, com `-AllUsers` |
| Windows Recall (Retomar) | ✅ Sim | `DISM /Online /Disable-Feature /FeatureName:Recall` (recurso opcional) |
| Botão do Copilot na Barra de Tarefas | ❌ Não | É só um ícone/toggle de UI — nada para desinstalar |
| Click to Do | ❌ Não | Só política, sem pacote/recurso separado |
| Cocreator / Criação de Imagem por IA | ❌ Não | Embutido no Paint/Fotos, sem pacote separado |
| Copilot no Microsoft Edge | ❌ Não | Função interna do navegador, sem pacote separado |

Click to Do, Cocreator e Copilot no Edge continuam com uma única ação (Desativar), exatamente como o
documento revisado pedia — nenhuma desinstalação artificial foi inventada para eles.

### `ActionExecutor` — métodos novos

- `uninstallAiFeatureApp(definition, allUsers, whatIf)` / `restoreAiFeatureApp(backupId)` — Windows
  Copilot. Reaproveita a mesma mecânica de `uninstallBloatwareApp`/`restoreBloatwareApp` (Fase 4):
  ambos os pares foram refatorados para chamar helpers privados compartilhados
  (`performAppxUninstall`/`performAppxRestore`), para não duplicar a chamada `Remove-AppxPackage` nem
  a tentativa de restore via re-registro do manifesto — só muda o `itemType` (`"bloatware"` vs
  `"ai"`). Localiza o pacote via `BloatwareScanner.scan()` filtrando `Category.AI_COPILOT` (categoria
  que já existia desde a Fase 8 - Parte 2) — nenhuma nova consulta PowerShell foi escrita.
- `disableRecallFeature(definition)` / `restoreRecallFeature(backupId)` — Windows Recall, via
  `ProcessBuilder` chamando `dism.exe /Online /Disable-Feature|Enable-Feature /FeatureName:Recall
  /NoRestart`. **Nunca passa `/Restart`** — se o efeito completo exigir reinício (código de saída
  `3010`), a mensagem devolvida avisa o usuário claramente, sem reiniciar nada sozinho. Timeout
  próprio de 120s (`DISM_TIMEOUT_SECONDS`), maior que o timeout padrão de 20s dos outros comandos,
  porque DISM pode demorar bem mais.
- Ambos os pares seguem o contrato de sempre, sem exceção: `LockManager.isLocked()` →
  `BackupManager.snapshotBeforeAction()` → aplicar → `actions_history`.
- **Correção de um bug pego durante a implementação, antes de commitar:** a primeira versão de
  `disableRecallFeature` usava um nome de item inventado
  ("Windows Recall (Retomar) - Recurso Opcional do Windows") em vez de `definition.friendlyName()`
  ("Windows Recall (Retomar)", o mesmo nome usado por `setAiFeatureValue` e pela UI). Isso teria
  reproduzido exatamente o bug já documentado no item 7b do `BLOCKERS.md` (lock "órfão" por
  inconsistência de nome) — bloquear o item pela ação "Desativar" não bloquearia a ação
  "Desinstalar", já que o `LockManager` verifica por par (nome, tipo) exato. Corrigido antes de
  qualquer commit: `disableRecallFeature` agora recebe a `AiFeatureKeyDefinition` e usa
  `definition.friendlyName()`, confirmado funcionando no teste de bloqueio (seção 6 do console demo,
  abaixo).
- `restoreFromHistory`: o `itemType` `"ai"` agora cobre três mecanismos diferentes por baixo (mesma
  categoria na UI, para o lock valer para as duas ações de um mesmo item) — o `switch` foi ajustado
  para discriminar pelo `actionType` da entrada de histórico: `"set"` → `restoreAiFeatureValue`,
  `"uninstall"/"uninstall-simulado"` → `restoreAiFeatureApp`, `"uninstall-feature"` →
  `restoreRecallFeature`. Sem essa distinção, o botão "Reverter" da tela de Histórico chamaria sempre
  o restore de política de registro, mesmo para uma desinstalação de app ou uma feature do DISM.

### UI

- `ItemActionDispatcher.supportsUninstall(ScannedItem)` — novo método que decide, olhando o `id` da
  `AiFeatureKeyDefinition` por trás do item, se ele tem a segunda ação disponível (só os 3 ids da
  tabela acima).
- `ItemActionDispatcher.performUninstallAction(executor, item)` — despacha para o método correto do
  `ActionExecutor` (Copilot usuário/todos os usuários/Recall), com o mesmo contrato de nunca deixar
  exceção escapar para a UI que `performPrimaryAction` já seguia.
- `ItemDetailView`: quando `supportsUninstall` é verdadeiro, um segundo botão "Desinstalar" aparece
  ao lado do botão "Desativar" (`btn-danger`, o mesmo estilo vermelho/sério já usado para itens
  essenciais, em vez do `btn-turbo` verde da ação normal) — para os demais itens de IA, o botão fica
  oculto (`setVisible(false)`/`setManaged(false)`, sem ocupar espaço no layout), preservando o
  comportamento de um único botão já existente.

### `knowledge-base.json`

As descrições de "Windows Copilot (Usuário Atual)", "Windows Copilot (Todos os Usuários)" e "Windows
Recall (Retomar)" agora explicam, em português claro, que o item suporta as duas ações. As
descrições de "Click to Do", "Cocreator" e "Copilot no Microsoft Edge" agora explicam explicitamente
por que a desinstalação não é tecnicamente possível para eles (mesmo texto de justificativa técnica
usado nesta seção do PROGRESS.md).

### Teste via console (`Phase8AiUninstallConsoleDemo`)

Rodado contra o estado real desta máquina (`./mvnw -q exec:java
-Dexec.mainClass=com.nitroboost.Phase8AiUninstallConsoleDemo`):

- **Windows Copilot:** `Get-AppxPackage | Where-Object { $_.Name -like '*Copilot*' }` não retornou
  nenhum pacote (confirmado manualmente via PowerShell antes de escrever o código, e de novo pelo
  próprio `BloatwareScanner.scan()` dentro do teste) — dos 134 pacotes Appx do usuário atual nesta
  máquina, nenhum tem "Copilot" no nome. **Resultado real: não há pacote para remover nesta
  máquina** — builds recentes do Windows integraram o Copilot ao shell/Explorer sem um app UWP
  separado. `uninstallAiFeatureApp()` tratou isso corretamente como "não aplicável" (sucesso=false,
  sem criar backup, mensagem clara orientando a usar "Desativar"), para as duas variantes (usuário
  atual e todos os usuários). O teste de bloqueio confirmou que travar o item pela UI ("Desativar")
  também bloqueia corretamente a tentativa de "Desinstalar".
- **Windows Recall:** confirmado manualmente, fora do código, que tanto `dism.exe
  /Online /Get-FeatureInfo /FeatureName:Recall` quanto o cmdlet `Get-WindowsOptionalFeature -Online
  -FeatureName Recall` recusam rodar sem elevação neste ambiente (código de saída `740` / mensagem "A
  operação solicitada requer elevação") — **mesmo para CONSULTAR**, antes de qualquer tentativa de
  alteração. `disableRecallFeature()` reproduziu exatamente esse resultado (sucesso=false, código
  740, mensagem clara orientando rodar como Administrador) — tratado como falha esperada, não um bug.
  Esta máquina também **não é um Copilot+ PC** (CPU Intel Core i5-1135G7, arquitetura AMD64/x64, sem
  NPU — Dell Latitude) — o recurso quase certamente não existiria aqui mesmo com elevação, mas isso
  não pôde ser confirmado sem rodar como Administrador (registrado em `BLOCKERS.md`). O código já
  trata separadamente o caso "recurso não existe nesta edição" (mensagem sobre "desconhecido"/código
  87/11) do caso "falta elevação" (código 740) — só o segundo pôde ser exercitado neste ambiente.
  `restoreRecallFeature()` (via `/Enable-Feature`) foi testado com o mesmo resultado (falha por falta
  de elevação, backup previamente criado permanece não-restaurado, comportamento correto). O teste de
  bloqueio confirmou que travar "Windows Recall (Retomar)" pela UI também bloqueia corretamente a
  tentativa de "Desinstalar" — a correção do bug de nome (ver acima) foi validada aqui.

### Build

`./mvnw -q compile` — OK, sem erros, após cada etapa (refatoração da Fase 4, métodos novos do
Recall/Copilot, ajuste do `ItemActionDispatcher`/`ItemDetailView`, correção do bug de nome).

Nenhum bloqueio novo além do já registrado em `BLOCKERS.md` (necessidade de Administrador para DISM,
inclusive para consulta — mesma classe de limitação documentada desde a Fase 9/10).

---

## 2026-07-26 — Fase 12 Parte A concluída (Últimos Itens de Debloat)

Última leva de itens de debloat do roadmap (foco em GPU, por ser o público gamer do app), conforme
`NITRO-BOOST-fase12-debloat-final-e-testes.md` — **apenas a seção A (Debloat) foi implementada,
conforme instruído**: a Parte B (suíte de testes JUnit/checklist manual/`TESTING.md`) e a Parte C
(barras de progresso) não foram iniciadas, aguardando validação do usuário entre cada parte.

### A.1) Telemetria de fabricantes de GPU

Nenhum scanner novo — `ServiceScanner` (já existente desde a Fase 1) já lê todos os serviços do
Windows, incluindo os de terceiros (NVIDIA/AMD) quando instalados. Só faltava classificar 4 serviços
na `knowledge-base.json` (tipo `service`): `NvTelemetryContainer` (já existia desde a Fase 3 —
descrição reforçada com a nota de que roda mesmo sem o GeForce Experience aberto e que nomes de
serviço de terceiro variam entre versões de driver), `NVDisplay.ContainerLocalSystem` (novo,
classificação 🟡 **depende** — descrição deixa explícito que desativar pode afetar o overlay do
GeForce Experience e o G-SYNC), `AMD External Events Utility` (novo, 🟡 depende) e `AMD Crash
Defender Service` (novo, 🟢 seguro). As 4 descrições repetem a mesma nota de variação de nome entre
versões de driver, conforme pedido no documento.

### A.2) Apps pré-instalados adicionais (bloatware)

Nenhum scanner novo — `BloatwareScanner.scan()` (corrigido na Fase 8) já traz todos os apps UWP
instalados. **Achado importante durante a implementação**: 2 entradas de bloatware que já existiam
na base ("Solitaire Collection", "Zune Video (Filmes e TV)") tinham o campo `nome` com um texto
"bonito" (com espaços/parênteses) que **nunca batia** com o nome real do pacote Appx retornado pelo
scanner (`Microsoft.MicrosoftSolitaireCollection`, `Microsoft.ZuneVideo`) — o algoritmo de correspondência
por substring do `KnowledgeBase.find()` (usado com o nome bruto do pacote, não um nome de exibição)
não conseguia casar nenhuma das duas strings em nenhuma direção. Corrigido renomeando os dois campos
`nome` para `MicrosoftSolitaireCollection`/`ZuneVideo` (substrings que realmente aparecem dentro do
nome real do pacote) — confirmado via teste isolado com `jshell` que a busca passou a encontrar
essas entradas. Os outros 6 itens da seção A.2 foram adicionados como entradas novas, usando o mesmo
princípio (o campo `nome` funciona como CHAVE DE BUSCA fuzzy contra o nome bruto do pacote, nunca é
exibido diretamente ao usuário nos itens de bloatware — quem aparece na tela é sempre o nome bruto
do scanner): `Clipchamp` (🟢 seguro), `MicrosoftStickyNotes` (🟡 depende), `GetHelp` (🟢 seguro),
`Getstarted`/Tips (🟢 seguro), `PeopleExperienceHost` (🟡 depende), `YourPhone`/Phone Link (🟡 depende)
e `SkypeApp` (🟢 seguro). Confirmado por leitura real do `BloatwareScanner` nesta máquina (notebook
Dell): `Microsoft.Windows.PeopleExperienceHost` e `Microsoft.GetHelp` estão instalados (agora
corretamente classificados); Clipchamp, Sticky Notes, Movies & TV, Phone Link e Skype não estão
presentes nesta instalação específica (esperado — variam por edição/OEM do Windows).

### A.3) Edge — Startup Boost / Background Mode

Duas chaves novas adicionadas ao `ConsumerFeatureScanner` já existente (`edge_startup_boost` /
`edge_background_mode`, ambas em `HKLM\SOFTWARE\Policies\Microsoft\Edge`, valores
`StartupBoostEnabled`/`BackgroundModeEnabled`), reaproveitando `ActionExecutor.setConsumerFeatureValue`/
`restoreConsumerFeatureValue` (nenhum método novo necessário — mesmo mecanismo genérico de DWORD já
usado desde a Fase 8 Parte 2) + 2 entradas novas na base de conhecimento.

### A.4) OneDrive — Desinstalação Completa (o item mais delicado desta fase)

Implementado como uma ação **distinta e claramente separada** do item "OneDrive" (tipo `startup`)
que já existia desde a Fase 1 (que só desativa a inicialização automática) — novo tipo de item
`onedrive_uninstall`, para nunca confundir bloqueio/histórico dos dois:

- **`ActionExecutor.resolveOneDriveSetupPath()`** (novo, `static`, sem dependências — só verifica
  arquivos em disco): resolve dinamicamente `%SystemRoot%\SysWOW64\OneDriveSetup.exe`, com fallback
  para `%SystemRoot%\System32\OneDriveSetup.exe` (nunca hardcoded `C:\Windows`), retornando `null` se
  nenhum existir. Sendo `static`, é reaproveitado também por `SystemScanTask` (para exibir o estado
  atual na varredura) sem precisar instanciar `ActionExecutor`.
- **`ActionExecutor.uninstallOneDriveCompletely()`** (novo): segue o contrato padrão do projeto
  (lock → backup → ação → histórico) e executa `"<caminho>" /uninstall` via `ProcessBuilder` (mesmo
  padrão de `runCommand`/timeout do DISM, já que pode demorar). O backup grava o caminho do
  instalador usado, para a melhor tentativa de reversão possível.
- **`ActionExecutor.restoreOneDriveInstallation(backupId)`** (novo): reversão "melhor esforço" —
  reexecuta o MESMO instalador capturado no backup, sem `/uninstall` (comportamento padrão do
  `OneDriveSetup.exe` sem argumentos é reinstalar). **Limitação documentada explicitamente no
  Javadoc** (mesmo espírito da exceção já aceita no projeto para o restore "melhor esforço" de Appx
  desde a Fase 3/4, e para a limpeza de RAM da Fase 10): reinstalar o programa não restaura contas
  vinculadas nem a configuração de sincronização anterior — o usuário precisa fazer login novamente.
- **`ItemActionDispatcher`**: novo caso `onedrive_uninstall` → `uninstallOneDriveCompletely()`;
  `primaryActionLabel` devolve "Desinstalar" para este tipo; novo método
  `requiresExtraConfirmation(ScannedItem)` (hoje só `true` para `onedrive_uninstall`) usado pelos
  dois pontos de entrada da UI antes de despachar a ação.
- **`ui/DestructiveActionConfirmation.java`** (novo, pequeno e compartilhado): modal de confirmação
  **diferente** do `Alert` de confirmação simples já usado em ações em lote (`ScanResultsView.
  closeAllGreen`) — `Alert.AlertType.WARNING`, texto de aviso longo e explícito (risco concreto de
  arquivos que só existem na nuvem do OneDrive, orientação para copiá-los antes), e os dois
  `ButtonType` são customizados com texto que já repete o risco ("Cancelar" / "Sim, entendi os
  riscos - desinstalar o OneDrive") em vez de "OK"/"Cancelar" genéricos — não é possível prosseguir
  sem clicar em um botão cujo próprio texto já avisa. Reaproveitado por `ScanResultsView` (botão de
  ação rápida da linha) e `ItemDetailView` (botão do modal de detalhes), os dois únicos pontos de
  entrada para a ação principal de um item.
- **`SystemScanTask.scanConsumerFeatures()`**: ganhou um item fixo de catálogo (mesmo padrão já
  usado para hibernação/Armazenamento Reservado em `scanPerformance()`) mostrando se
  `OneDriveSetup.exe` foi encontrado nesta máquina, reaproveitando a categoria "Recursos de
  Consumidor" já existente (nenhuma categoria nova).
- **`knowledge-base.json`**: novo item "OneDrive - Desinstalação Completa" (tipo `onedrive_uninstall`,
  classificação 🟡 depende), com descrição explícita sobre o risco de arquivos que só existem na
  nuvem.

### A.5) Bloqueio de atualização de driver de GPU via Windows Update

Duas chaves novas adicionadas ao `PerformanceScanner` já existente (`block_driver_update_search` /
`block_driver_update_prompt`, ambas em `HKLM\SOFTWARE\Microsoft\Windows NT\CurrentVersion\DriverSearching`,
valores `DontSearchWindowsUpdate`/`DontPromptForWindowsUpdate`, valor recomendado `1` para bloquear),
reaproveitando `ActionExecutor.setPerformanceValue`/`restorePerformanceValue` (mesmo mecanismo
genérico de DWORD, nenhum método novo) + 2 entradas novas na base de conhecimento, descrevendo o
problema real que resolve (Windows Update "downgradando" o driver de vídeo por cima da versão
instalada manualmente).

### Teste via console (`Phase12PartAConsoleDemo`)

Rodado contra o estado real desta máquina (notebook Dell, sem GPU dedicada):

- **A.1 (GPU):** os 4 serviços foram procurados via `ServiceScanner.findByName` — **nenhum dos 4 foi
  encontrado nesta máquina** (0 de 4), resultado esperado e documentado (esta máquina de
  desenvolvimento não tem GPU dedicada NVIDIA/AMD — só uma Intel Iris Xe integrada). Tratado
  corretamente como "não aplicável", não como falha.
- **A.3 (Edge) e A.5 (Driver Update):** round-trip completo (ler original → aplicar → confirmar →
  reverter → confirmar leitura pós-restore) tentado para as 4 chaves novas — todas `HKLM`, todas
  falharam ao escrever com `ERRO: Acesso negado` (sessão sem Administrador, mesma limitação já
  documentada em `BLOCKERS.md` desde a Fase 9 Parte 1). Confirmado em cada caso, via leitura direta
  pós-tentativa, que **nada foi alterado no registro** (as 4 chaves continuam "não definido").
- **A.4 (OneDrive) — validado SEM executar a desinstalação de verdade:**
  1. `resolveOneDriveSetupPath()` **encontrou de verdade** `C:\Windows\System32\OneDriveSetup.exe`
     nesta máquina (confirmado também manualmente via `Test-Path` no PowerShell) — o comando que
     seria executado foi impresso como texto (`"<caminho>" /uninstall`), nunca rodado.
  2. Fluxo de bloqueio testado chamando o método **real** `uninstallOneDriveCompletely()` com o item
     travado de propósito (seguro por construção, já que o `LockManager` é checado antes de qualquer
     resolução de caminho/execução dentro do método) — confirmado que a ação foi recusada
     corretamente, sem nenhum comando de desinstalação executado.
  3. **A chamada real e desbloqueada de `uninstallOneDriveCompletely()` nunca foi feita neste
     teste** — documentado explicitamente no próprio console de saída do demo. O modal de
     confirmação extra-explícito (`DestructiveActionConfirmation`) é código só de UI (JavaFX `Alert`),
     não pôde ser exercitado via console (mesma limitação de sessão gráfica síncrona já documentada
     desde a Fase 0/4) — revisado manualmente linha a linha.

### Build e testes

- `./mvnw -q compile` — OK, sem erros, em cada etapa (scanners, `ActionExecutor`,
  `ItemActionDispatcher`, `SystemScanTask`, `ScanResultsView`, `ItemDetailView`,
  `DestructiveActionConfirmation` novo, `knowledge-base.json` com 20 itens novos + 2 renomeados,
  `Phase12PartAConsoleDemo` novo).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase12PartAConsoleDemo` — roda até o fim, ver
  saída completa acima; nenhuma exceção não tratada em nenhum dos cenários testados.
- Verificado com `jshell` (carregando `KnowledgeBase` do classpath compilado) que as 9 entradas de
  bloatware novas/corrigidas realmente casam, via `KnowledgeBase.find()`, com os nomes reais de
  pacote Appx esperados (`Clipchamp.Clipchamp`, `Microsoft.MicrosoftStickyNotes`, `Microsoft.GetHelp`,
  `Microsoft.Getstarted`, `Microsoft.ZuneVideo`, `Microsoft.MicrosoftSolitaireCollection`,
  `Microsoft.Windows.PeopleExperienceHost`, `Microsoft.YourPhone`, `Microsoft.SkypeApp`).

Nenhum bloqueio técnico novo foi encontrado durante esta parte (ver `BLOCKERS.md` — sem itens novos
da Fase 12 Parte A; as falhas de escrita em `HKLM` sem Administrador já são uma limitação conhecida e
documentada desde a Fase 9 Parte 1).

Todos os itens da subseção "Debloat" do checklist da Fase 12 estão marcados `[x]` em
`NITRO-BOOST-fase12-debloat-final-e-testes.md`. **A Parte B (suíte de testes) e a Parte C (barras de
progresso) não foram iniciadas, conforme instrução explícita — aguardam validação do usuário antes
de prosseguir.**

Próximo passo (não iniciado, aguardando validação do usuário): **Fase 12 — Parte B (Suíte de Testes
de Validação)**.

---

## 2026-07-26 — Fase 12 Parte B concluída (Suíte de Testes de Validação)

Primeira suíte JUnit do projeto (nunca havia dependência de teste no `pom.xml` antes desta fase) +
checklist de teste manual documentado em `TESTING.md` (raiz do projeto, conforme pedido explícito
do documento da Fase 12) — **apenas a seção B (Testes) foi implementada, conforme instruído**: a
Parte C (barras de progresso) não foi iniciada, aguardando validação do usuário.

### B.1) Testes automatizados (JUnit 5)

- **`pom.xml`**: adicionada a dependência `org.junit.jupiter:junit-jupiter:5.11.4` (escopo `test`,
  primeira dependência de teste do projeto) e declarado explicitamente o
  `maven-surefire-plugin:3.5.2` (compatível com JUnit 5 — antes não havia versão nenhuma declarada,
  o Maven usava o default antigo que não reconhece o motor Jupiter).
- **9 classes de teste criadas** em `src/test/java/com/nitroboost/...` (estrutura Maven padrão),
  cobrindo exatamente os 6 pontos pedidos pelo documento: `KnowledgeBase` (item existente/inexistente),
  parsers de saída de comando (`ServiceScanner`/`TaskSchedulerScanner`/`PowerPlanScanner`, com strings
  de exemplo fixas simulando `Get-CimInstance`/`schtasks`/`powercfg`, sem chamar comando real),
  `ItemClassification.fromLabel()`, `VendorLinkStrategy.resolve()` (Fase 11, os 4 fabricantes +
  fallback genérico), comparação de versão DWORD (`SystemAuditEngine.dwordValuesEqual()`, já existente
  desde a Fase 9 — hex vs decimal, formatos inesperados sem lançar exceção) e `AuditReport`
  (agregadores, com `AuditFinding` simulados). Bônus: `SystemScanTask.buildItem()` (o fallback "não
  catalogado" citado no documento vive nessa camada, não em `KnowledgeBase.find()` — confirmado lendo
  o código antes de escrever o teste).
- **Refatoração mínima para viabilizar os testes** (sem alterar nenhum contrato público, sem quebrar
  nada existente): `ServiceScanner.parseJson(String)` teve a visibilidade mudada de `private` para
  pacote; `TaskSchedulerScanner`/`PowerPlanScanner` tiveram o corpo do laço de parsing (antes solto
  dentro de `scan()`) extraído para `parseCsvOutput(String)`/`parseListOutput(String)`, também com
  visibilidade de pacote — `scan()` continua com a mesma assinatura/comportamento, só delega para o
  método extraído. Confirmado com `./mvnw -q compile` antes e depois que nada quebrou.
- **Resultado: 40 testes, 100% de sucesso** (`./mvnw test` → `Tests run: 40, Failures: 0, Errors: 0`).
- **Bug real encontrado e corrigido** (dado, não código): `knowledge-base.json` continha **7 entradas
  duplicadas** (`DiagTrack`, `PcaSvc`, `RetailDemo`, `MapsBroker`, `Fax`, `TabletInputService`,
  `XblAuthManager`) — na maioria só descrição reescrita (inofensivo), mas `MapsBroker` tinha
  **classificação conflitante** entre as duas cópias (`"seguro"` vs `"depende"`). Como
  `KnowledgeBase` usa `putIfAbsent` (primeira ocorrência vence), o comportamento real já era
  determinístico, mas o arquivo tinha uma inconsistência de dados perigosa para manutenção futura.
  Corrigidas as 7 duplicatas (mantida a primeira ocorrência de cada uma) — total de itens catalogados
  caiu de 128 para **121**, sem perda de informação real.

### B.2) Checklist de teste manual (`TESTING.md`)

Mesma limitação de ambiente já documentada desde a Fase 0 (sem sessão gráfica interativa para
`javafx:run` síncrono) e desde a Fase 9 (sessão de console sem Administrador nesta rodada) — cada
item do checklist foi verificado da forma mais próxima possível via comparação direta entre o
scanner do NITRO BOOST e o comando equivalente do Windows:

- **9 itens verificados de fato via console**: Processos (`ProcessScanner.topByRam(10)` vs
  `Get-Process` — top 10 bateram em nome/PID/RAM), Serviços (`Spooler` — `Running`/`Automatic` nos
  dois lados), Startup (7 itens idênticos nos dois lados), Bloatware (`BloatwareScanner.scan().size()`
  = **134**, exatamente igual a `(Get-AppxPackage | Measure-Object).Count`), BIOS/Drivers
  (`HardwareIdentityScanner` = "Dell Inc." / "0XR9NX", idêntico a `Win32_BaseBoard`), Diagnóstico do
  Sistema (reexecução do `Phase9Part2ConsoleDemo` já existente — placar mudou de **5 de 44** para
  **6 de 44** ao aplicar uma sugestão real e voltou para **5 de 44** ao reverter, round-trip completo
  confirmado), Backup/Reversão, Bloqueio e Histórico (novo `Phase12PartBConsoleDemo` — ver abaixo).
- **`Phase12PartBConsoleDemo`** (novo, `src/main/java/com/nitroboost/`): o serviço sugerido pelo
  documento para o teste de backup/reversão (`Fax`) **não existe nesta máquina**
  (`Get-Service Fax` → "Cannot find any service") — documentado como "não aplicável, serviço
  ausente" e substituído por `MapsBroker` (classificado "seguro", já parado/`Automatic` nesta
  máquina). Testado: `lockItem` → `disableService` recusado corretamente por bloqueio → `unlockItem`
  → `disableService` desbloqueado falha com "Acesso negado" (mesma classe de limitação já documentada
  nos itens 6/7/9/10 de `BLOCKERS.md` — exige Administrador) → `restoreService` também falha pelo
  mesmo motivo → confirmado via leitura direta que o serviço nunca mudou de estado em nenhum momento
  → confirmado no histórico (`ActionHistoryRepository.findRecent`) que as 5 ações (lock/disable
  recusado/unlock/disable falho/enable falho) aparecem com timestamp correto.
- **2 itens bloqueados por limitação de ambiente já conhecida** (referenciados, não repetidos): IA/
  Copilot (item 11 de `BLOCKERS.md`) e Limpeza de RAM (item 9 de `BLOCKERS.md`).
- **Itens novos da Fase 12** (GPU/Edge/OneDrive/Driver Update): reexecutado o `Phase12PartAConsoleDemo`
  já existente — GPU não aplicável (sem GPU dedicada nesta máquina), Edge/Driver Update falharam por
  falta de Administrador (nada alterado, confirmado por leitura direta), OneDrive com lógica validada
  (resolução do instalador + fluxo de bloqueio) sem executar a desinstalação real.
- **Nenhum item falhou de verdade** (nenhum comportamento incorreto do NITRO BOOST) — todas as
  "falhas" observadas são o Windows exigindo Administrador para escrever em HKLM/serviços, já
  documentado. Por isso **nenhuma entrada nova foi necessária em `BLOCKERS.md`** nesta parte.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q test` — OK, **40 de 40 testes passando**.
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase12PartBConsoleDemo` — roda até o fim, ver
  `TESTING.md` para a saída completa.
- Reexecutados `Phase9Part2ConsoleDemo` e `Phase12PartAConsoleDemo` (já existentes) para reconfirmar
  os itens 9 e 12a/12b/12c do checklist nesta mesma rodada.

Todos os itens da subseção "Testes" do checklist da Fase 12 estão marcados `[x]` em
`NITRO-BOOST-fase12-debloat-final-e-testes.md`, assim como o checklist completo das seções B.1/B.2/B.3
dentro do próprio documento da fase. **A Parte C (barras de progresso) não foi iniciada, conforme
instrução explícita — aguarda validação do usuário antes de prosseguir.**

Próximo passo (não iniciado, aguardando validação do usuário): **Fase 12 — Parte C (Barras de
Progresso para Escaneamento e Diagnóstico)**.

---

## 2026-07-26 — Fase 12 Parte C concluída (Barras de Progresso) — Fase 12 completa (A + B + C)

Última parte da Fase 12, transversal a todo o app: toda operação de escaneamento/diagnóstico/
verificação online/limpeza de RAM/ação em lote agora mostra progresso visual real, no tema Carbono &
Verde Turbo já estabelecido desde a Fase 4. Com esta parte concluída, **a Fase 12 inteira (A + B + C)
está fechada**, o que conclui o ciclo principal de funcionalidades planejadas do NITRO BOOST.

### C.1) Arquitetura do progresso

- **`core/ScanProgressListener.java`** (novo): interface única (`onProgress(category, current, total,
  message)`) usada por todos os scanners de `core/`, sem que nenhum deles precise depender de JavaFX.
  O Javadoc documenta explicitamente a nuance pedida: reportar progresso durante o loop de
  pós-processamento (depois que a chamada bloqueante ao PowerShell/`reg query`/`schtasks` já
  terminou) não é progresso simulado — é o trabalho real de conversão item a item, só que a parte
  mais lenta (a chamada ao SO) já tinha acabado antes desse loop começar.
- **Os 11 scanners** (`ProcessScanner`, `ServiceScanner`, `StartupScanner`, `TaskSchedulerScanner`,
  `PowerPlanScanner`, `TelemetryScanner`, `BloatwareScanner`, `AiFeatureScanner`,
  `ConsumerFeatureScanner`, `PerformanceScanner`, `GamingScanner`) ganharam a sobrecarga
  `scan(ScanProgressListener listener)` **sem alterar `scan()` em nenhum caractere** — o padrão
  usado em todos foi o mesmo: `scan(listener)` delega 100% para `scan()` (inalterado, ainda a versão
  exata usada pelos 40 testes JUnit da Parte B) e depois itera sobre a lista já pronta reportando o
  andamento. Categorias com muitos itens (`ProcessScanner`, `ServiceScanner` ~130,
  `TaskSchedulerScanner` ~274, `BloatwareScanner` ~134) reportam a cada 10 itens; categorias pequenas
  (`StartupScanner`, `PowerPlanScanner`, `TelemetryScanner`, `AiFeatureScanner`,
  `ConsumerFeatureScanner`, `PerformanceScanner`, `GamingScanner` — tipicamente até poucas dezenas de
  chaves/itens) reportam só no início (`current=0`) e no fim (`current=total`), conforme orientação
  explícita do documento da fase.
- **`ui/SystemScanTask.java`** (adaptado): `call()` percorre as 11 categorias numa lista ordenada
  (`CategoryDef` — rótulo de log + nome de categoria exibido + o passo de varredura), traduzindo o
  progresso LOCAL de cada scanner em progresso GERAL da `Task` via `updateProgress`/`updateMessage`
  nativos e thread-safe do `javafx.concurrent.Task` (sem dependência nova) — os dois níveis pedidos
  pela fase (progresso geral entre categorias + sub-progresso da categoria atual) ficam codificados
  numa única mensagem formatada (ex: `"Categoria 3 de 11: Servicos — Processando Spooler... (67/130)"`)
  e numa única fração 0.0–1.0 que soma a fração da categoria atual ao índice da categoria — a barra
  avança suavemente item a item dentro da categoria, não só quando uma categoria inteira termina.
- **`SystemScanTaskTest`** (Parte B, já existente): continua passando sem nenhuma alteração — testa
  `buildItem` (`static`), método que não foi tocado.

### C.2) Componente visual — `NitroProgressBar`

- **`ui/components/NitroProgressBar.java`** (novo): `VBox` que encapsula um `ProgressBar` comum do
  JavaFX (reaproveitando 100% o estilo `.progress-rpm` já definido em `nitroboost-carbon.css` desde a
  Fase 4 — trilho carbono escuro, gradiente verde técnico → verde neon com glow, variante vermelha
  `.progress-critical` disponível se algum dia fizer sentido aqui) mais um `Label` de mensagem
  (`.text-secondary`) e um `Label` de percentual (`.subtitle-hud`) ao lado da barra. Nenhuma cor ou
  estilo novo foi inventado — só reuso do que já existia. Expõe `setProgress(double)` (aceita também
  `ProgressBar.INDETERMINATE_PROGRESS` para o modo indeterminado), `setMessage(String)`,
  `show()`/`hide()` (esconde e libera o espaço no layout quando não está em uso).

### C.3) Onde a barra/indicador foi integrado

- **Escaneamento geral** (`ui/ScanResultsView.java`): o botão "ESCANEAR SISTEMA" do `DashboardView`
  já navegava imediatamente para `ScanResultsView` e disparava `startScan()` ali — por isso a
  `NitroProgressBar` foi ligada **em `ScanResultsView`** (não em `DashboardView`, que só contém o
  botão que dispara a navegação), diretamente às propriedades nativas `progressProperty()`/
  `messageProperty()` do `SystemScanTask` via listener, sem nenhum polling manual.
- **Diagnóstico do Sistema** (`ui/AuditView.java`): `SystemAuditEngine` (Fase 9) ganhou
  `run(ScanProgressListener listener)` (mesmo padrão dos scanners — `run()` original inalterado,
  usado só por `dwordValuesEqual` nos testes, sem risco), reportando 1 das 5 categorias auditadas por
  vez (Telemetria/Performance/Jogos/IA/Consumidor) e repassando o progresso interno de cada scanner.
  Como `runAudit()` roda numa `Thread` simples (não uma `Task`), cada callback do listener é
  repassado para a UI via `Platform.runLater`. A mesma `NitroProgressBar` também é reaproveitada na
  ação em lote "Aplicar todas as sugestões seguras desta categoria" (`confirmAndApplyAll`),
  incrementando X de Y itens aplicados a cada iteração do loop sequencial já existente (mesmo padrão
  de `ScanResultsView.closeAllGreen()` — lock → backup individual → ação → histórico por item, sem
  pular nenhuma garantia nem criar um "backup em lote").
- **BIOS/Drivers** (`ui/HardwareUpdateView.java`, Fase 11): `ProgressIndicator` indeterminado (girando,
  sem percentual) ao lado do botão "Verificar Atualização Online", visível só durante a chamada HTTP
  real (1 requisição, sem "quantidade" para medir) — texto ajustado para "Verificando no site do
  fabricante..." (removido o complemento "(pode levar alguns segundos)" do texto, redundante com o
  indicador girando).
- **Limpeza de RAM** (`ui/DashboardView.java`, Fase 10): `ProgressIndicator` indeterminado, breve, ao
  lado do botão "LIMPAR CACHE DE RAM AGORA" — evita a sensação de "o clique não fez nada" durante a
  chamada nativa (JNA → `NtSetSystemInformation`).

### Build e testes

- `./mvnw -q compile` — OK, sem erros, a cada arquivo alterado (rodado incrementalmente após cada
  scanner, depois após `SystemScanTask`, depois após cada view).
- `./mvnw -q test` — OK, **40 de 40 testes continuam passando**, confirmado repetidamente após cada
  mudança de scanner (regra explícita desta parte da fase) e novamente no final.
- **Validação visual** (item opcional do checklist C.4): **não executada nesta rodada** — diferente do
  `Start-Process .\mvnw.cmd clean javafx:run` usado em fases anteriores (que só confirma que a janela
  abre sem exceção, via log redirecionado), confirmar visualmente que a barra se move de forma suave
  exigiria captura de tela da janela desktop, ferramenta não disponível neste ambiente automatizado
  (as ferramentas de screenshot existentes aqui são só para páginas web via Playwright). Mitigado por
  revisão de código: `SystemScanTask.call()` chama `updateProgress` a cada callback do listener (a
  cada item ou lote de 10, nunca só uma vez no fim), então a barra tem múltiplos pontos intermediários
  de atualização por categoria grande — não deveria pular de 0% a 100% de uma vez. Fica pendente de
  confirmação visual do usuário na máquina real.

Nenhum bloqueio técnico novo foi encontrado durante esta parte (ver `BLOCKERS.md` — sem itens novos
desta parte da Fase 12).

Todos os itens da seção C.4 e do checklist geral da Fase 12 estão marcados `[x]` em
`NITRO-BOOST-fase12-debloat-final-e-testes.md`.

### Fase 12 completa — resumo das 3 partes

- **Parte A (Debloat final):** telemetria de GPU (NVIDIA/AMD) via `ServiceScanner` existente, 8 apps
  pré-instalados adicionais catalogados, Edge "Startup Boost" via `ConsumerFeatureScanner`,
  desinstalação completa do OneDrive via `ActionExecutor` (com modal de confirmação extra-explícito),
  bloqueio de atualização de driver de GPU pelo Windows Update via `PerformanceScanner`.
- **Parte B (Suíte de testes):** primeira suíte JUnit 5 do projeto (`pom.xml` + `maven-surefire-plugin`
  configurados pela primeira vez), 40 testes cobrindo `KnowledgeBase`, parsers de scanners,
  `ItemClassification`, `VendorLinkStrategy`, comparação de valores DWORD e `AuditReport`/
  `SystemAuditEngine`; checklist de teste manual documentado em `TESTING.md`; 7 duplicatas corrigidas
  em `knowledge-base.json` (121 itens catalogados no total).
- **Parte C (Barras de progresso, esta entrada):** `ScanProgressListener` + sobrecarga em todos os 11
  scanners, `NitroProgressBar`, progresso real integrado em varredura geral, diagnóstico do sistema,
  ação em lote, verificação online de BIOS/drivers e limpeza de RAM.

Isso fecha o ciclo principal de funcionalidades planejadas do NITRO BOOST. Próximas fases (não
iniciadas) podem focar em polish visual, perfis de otimização (gaming/produtividade), ou exportação de
configurações entre PCs, conforme a nota final do documento da Fase 12.

---

## 2026-07-26 — Fase 14 - Parte 1 (Ajustes em itens já existentes das Fases 8/9)

Conforme `docs/NITRO-BOOST-fase14-melhorias-diagnostico.md` - só a Parte 1 (reforços em dados/UI de
itens já existentes), sem código de scanner novo além do item complementar de Game DVR:

- **Game DVR (`GamingScanner`):** `valor_recomendado` já estava `0`, confirmado sem alteração.
  Adicionado item novo **"Game DVR - Politica (Todos os Usuarios)"** (`game_dvr_policy`,
  `HKLM\SOFTWARE\Policies\Microsoft\Windows\GameDVR` → `AllowGameDVR`), reforçando o efeito para
  todos os usuários do PC - mesmo padrão defensivo dos demais itens de `GamingScanner`.
- **Modo de Jogo:** já estava com `valor_recomendado="1"` (ativado) tanto no `knowledge-base.json`
  quanto em `GamingScanner.recommendedValue` - confirmado, sem necessidade de inverter nada (já
  correto de uma fase anterior). Ajustado o texto do botão de ação: `ItemActionDispatcher` agora
  tem uma checagem especial pelo `id` do item (`game_mode_auto`) que retorna **"Ativar Modo de
  Jogo"** em vez do texto genérico "Desativar" usado por padrão para o tipo `gaming` - único item
  do projeto inteiro com essa exceção. Usado tanto em `ScanResultsView` (tabela) quanto
  `ItemDetailView` (modal de detalhes).
- **Delivery Optimization (`PerformanceScanner`):** **bug real encontrado e corrigido** - o
  `valor_recomendado` estava `1` (restringir a rede local), mas o documento pede `0` (desligado por
  completo, nunca compartilha nem recebe de outros PCs). Corrigido em ambas as fontes (
  `knowledge-base.json` e `PerformanceScanner.recommendedValue`, que precisam ficar sincronizadas
  já que uma alimenta o Diagnóstico do Sistema e a outra alimenta o botão de ação rápida). Descrição
  também ajustada para refletir a nova recomendação.
- **Chat/Continuar (`TaskbarMn`):** confirmado que já está com `valor_recomendado="0"` desde a Fase
  8, sem necessidade de ajuste.

`./mvnw -q compile` e `./mvnw test` (40/40) confirmados após as mudanças.

Parte 1 concluída. Aguardando validação do usuário antes de seguir para a Parte 2 (`DisplayScanner`
- taxa de atualização da tela) e Parte 3 (ícones da barra de tarefas), conforme instruído em
`docs/prompt-fase14-melhorias-diagnostico.md`.

---

## 2026-07-26 — Fase 14 - Parte 2 concluída (Taxa de Atualização da Tela)

Conforme `docs/NITRO-BOOST-fase14-melhorias-diagnostico.md`, seção D - recurso novo (nenhum item
das Fases 8/9 precisava de ajuste aqui, diferente da Parte 1):

- **`DisplayScanner` (`core/`, novo):** `getCurrentRefreshRate()`/`getAvailableRefreshRates()`/
  `getMaxRefreshRate()`, todos via `EnumDisplaySettingsA` (`user32.dll`). **Decisão técnica:** o
  `jna-platform` 5.19.1 usado neste projeto NÃO tem binding pronto para `EnumDisplaySettings`/
  `DEVMODE` (confirmado via `javap` no jar - `User32` só expõe `EnumDisplayMonitors`), então a
  struct `DEVMODE` foi mapeada manualmente (mesmo padrão de `Native.load` direto a uma DLL do
  Windows já usado desde a Fase 0 em `JnaNativeTest` e na Fase 10 em `MemoryCleaner`), seguindo o
  layout oficial `DEVMODEA` (variante ANSI - suficiente, já que só os campos numéricos
  `dmPelsWidth`/`dmPelsHeight`/`dmDisplayFrequency` são usados; os campos de nome de
  dispositivo/formulário nunca são lidos, e a união orientação/posição de impressora foi mapeada
  pela variante de 8 campos `short`, que ocupa o mesmo tamanho - 16 bytes - da variante de tela,
  preservando o layout de memória correto). Optou-se por usar JNA/EnumDisplaySettings para AMBOS os
  dados (atual e suportadas), em vez de combinar com PowerShell/WMI para a taxa atual como o
  documento sugeria como alternativa - um único mecanismo, reaproveitando a mesma chamada nativa
  para os dois metodos, evita depender de duas fontes que poderiam divergir entre si e reduz o
  código (uma só forma de leitura, mais fácil de manter). `getAvailableRefreshRates()` itera
  `iModeNum` de 0 em diante até a API devolver `false`, coletando os valores distintos de
  `dmDisplayFrequency` só para os modos que batem com a resolução atual (`dmPelsWidth`/
  `dmPelsHeight`), com um limite defensivo de 4096 iterações contra um driver defeituoso que nunca
  parasse de devolver `true`. Nunca lança exceção (try/catch com `Throwable`, mesmo padrão do
  `MemoryCleaner`) - falha vira `Optional.empty()`/lista vazia.
- **Teste isolado via console (`Phase14Part2ConsoleDemo`):** rodado contra a máquina real de
  desenvolvimento - **taxa atual detectada: 60 Hz | taxas suportadas (mesma resolução): [25, 29,
  30, 50, 59, 60] Hz | taxa máxima detectada: 60 Hz**. Como a atual já é igual à máxima nesta
  máquina (ambiente sem monitor de alta taxa/provavelmente sessão remota), o item aparece como
  `JA_OTIMIZADO` no diagnóstico (nenhuma sugestão) - o caminho `SUGESTAO` (atual < máxima) foi
  validado via testes JUnit com valores fixos (ver abaixo), já que não há como forçar esse cenário
  de hardware nesta máquina. **Ação pendente do usuário:** confirmar que "60 Hz" bate com o valor
  mostrado em Configurações → Sistema → Tela → Exibição avançada nesta mesma máquina.
- **Base de conhecimento:** nova entrada "Taxa de Atualização da Tela" (tipo `display`,
  classificação `depende`) em `knowledge-base.json` - **deliberadamente SEM `valor_recomendado`**
  (campo omitido, mesmo padrão já usado pelo item de desinstalação do OneDrive), já que a
  "recomendação" aqui é relativa (taxa atual vs. a máxima suportada pelo monitor conectado no
  momento, que varia de máquina para máquina), não um valor fixo comparável como os demais itens.
- **`SystemAuditEngine` (comparação dinâmica):** novo método `auditDisplay` (registrado tanto em
  `run()` quanto em `run(ScanProgressListener)`, ao lado das 5 categorias já existentes) que NÃO
  usa o `evaluate()` genérico (que compara contra `valor_recomendado` do catálogo) - em vez disso,
  chama `DisplayScanner` diretamente e compara o resultado via `resolveDisplayStatus(Optional
  <Integer> atual, Optional<Integer> maxima)` (visibilidade de pacote, extraído como `static` para
  ser testável isoladamente): `NAO_APLICAVEL` se qualquer um dos dois não puder ser lido,
  `SUGESTAO` se atual < máxima, `JA_OTIMIZADO` caso contrário (inclusive no caso hipotético
  atual > máxima, para nunca sugerir "diminuir" a taxa por engano).
- **Botão "Abrir Configurações de Tela" (Nível 1):** `ActionExecutor.openDisplaySettings()` roda
  `ProcessBuilder("cmd", "/c", "start", "ms-settings:display")` - **exceção deliberada ao contrato
  padrão de `ActionExecutor`** (mesmo raciocínio já documentado em `MemoryCleaner`): não passa por
  `LockManager`/`BackupManager`/`actions_history`, já que não há nenhum item/estado do sistema
  sendo alterado, apenas abrindo a tela nativa de configurações do próprio Windows. O comando em si
  foi extraído para `ActionExecutor.displaySettingsCommand()` (agora `public static`) justamente
  para poder ser validado por teste (`ActionExecutorDisplayCommandTest`) sem executá-lo de verdade.
  `ItemActionDispatcher` ganhou o caso `"display"` tanto em `primaryActionLabel` (retorna "Abrir
  Configurações de Tela", não o genérico "Desativar") quanto em `performPrimaryAction` (chama
  `executor.openDisplaySettings()`). `AuditView.buildFindingRow` também foi ajustado - o botão da
  linha de sugestão antes usava sempre o texto genérico "Aplicar" (nem `ScanResultsView` nem
  `ItemDetailView` tinham esse problema, já que ambos já usavam `ItemActionDispatcher
  .primaryActionLabel`) - agora mostra "Abrir Configurações de Tela" especificamente para o item do
  tipo `display`, mantendo "Aplicar" para os demais.
- **Integração com a varredura geral:** nova categoria `SystemScanTask.CATEGORY_DISPLAY` ("Taxa de
  Atualização da Tela"), adicionada tanto à lista de categorias escaneadas quanto ao filtro por
  categoria da `ScanResultsView` - item fixo de catálogo (sem `source`, mesmo padrão do item de
  hibernação/armazenamento reservado), já que vem de uma leitura direta via `DisplayScanner`, não
  de uma lista de chaves de registro conhecidas.
- **Nível 2 (troca automática de taxa via `ChangeDisplaySettingsEx`) - NÃO implementado nesta
  fase**, conforme decisão explícita do documento da Fase 14 (risco de tela preta se a taxa
  aplicada não for suportada pelo monitor, exigiria uma janela de confirmação com timeout e
  reversão automática). **Fica registrado aqui como melhoria futura opcional**, a ser considerada
  apenas se o usuário pedir explicitamente - a implementação completa exigiria: (1) confirmação
  explícita antes de aplicar, (2) aplicar a mudança e mostrar um popup "Manter essa configuração?
  Revertendo em 15 segundos..." com temporizador, (3) reverter automaticamente para a taxa original
  se o usuário não confirmar dentro do prazo, seguindo a mesma lógica de segurança que o próprio
  Windows usa ao trocar resolução/taxa manualmente.

### Testes novos (Fase 12 Parte B - mesmo padrão: valores fixos, sem chamar comando/hardware real)

- `SystemAuditEngineTest`: 6 casos novos para `resolveDisplayStatus` (atual < máxima → sugestão;
  atual == máxima → já otimizado; atual > máxima hipotético → já otimizado, nunca sugestão; atual
  ausente/máxima ausente/ambos ausentes → não aplicável).
- `ActionExecutorDisplayCommandTest` (novo arquivo, `src/test/java/.../actions/`): confirma que
  `displaySettingsCommand()` monta exatamente `["cmd", "/c", "start", "ms-settings:display"]`, sem
  jamais chamar `ProcessBuilder.start()`.

### Build e testes

- `./mvnw -q compile` - OK, sem erros.
- `./mvnw test` - **47/47 testes passando** (40 anteriores + 7 novos desta parte).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.core.DisplayScanner` e
  `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase14Part2ConsoleDemo` - ambos rodados
  isoladamente contra a máquina real antes/depois da integração, confirmando os valores acima. O
  botão "Abrir Configurações de Tela" NUNCA foi executado de verdade nesses testes (só o comando
  montado foi impresso/comparado) - `ActionExecutor.openDisplaySettings()` nunca foi chamado
  durante a automação.

### Checklist

Itens do checklist da Fase 14 (seção "Taxa de Atualização da Tela") marcados `[x]`, exceto o
Nível 2 (deixado `[ ]` de propósito, conforme instruído) - ver
`docs/NITRO-BOOST-fase14-melhorias-diagnostico.md`.

Parte 2 concluída. **Parada aqui, conforme instruído** - a Parte 3 (ícones da barra de tarefas)
requer validação do usuário antes de começar.

---

## 2026-07-26/27 — Fase 14 - Parte 3 concluída (Ícones e Itens da Barra de Tarefas) — FASE 14 INTEIRA CONCLUÍDA

Conforme `docs/NITRO-BOOST-fase14-melhorias-diagnostico.md`, seção E - última parte da Fase 14.
Nenhum código de scanner totalmente novo: as 3 chaves reaproveitam 100% o mecanismo já existente do
`ConsumerFeatureScanner`/`ActionExecutor` (Fase 8), e a categorização nova no Diagnóstico é uma
camada fina por cima do `SystemAuditEngine` já existente (Fase 9/14 Parte 2):

- **`ConsumerFeatureScanner` (`core/`, 3 entradas novas em `KNOWN_KEYS`):**
  - `taskbar_search_box` — "Caixa de Pesquisa na Barra de Tarefas" (`HKCU\Software\Microsoft\Windows\CurrentVersion\Search` → `SearchboxTaskbarMode`, recomendado `0` = oculta).
  - `taskbar_task_view_button` — "Botao Visao de Tarefas na Barra de Tarefas" (`HKCU\...\Explorer\Advanced` → `ShowTaskViewButton`, recomendado `0`).
  - `taskbar_widgets_icon` — "Icone de Widgets na Barra de Tarefas" (`HKCU\...\Explorer\Advanced` → `TaskbarDa`, recomendado `0`) — descrição explícita de que isso só esconde o ícone; a desinstalação completa do app Widgets continua sendo o item separado "Widgets (App)" (tipo `bloatware`, Fases 3/8), sem sobreposição/duplicata entre os dois.
  - Todas seguem exatamente o mesmo padrão das chaves já existentes (`ConsumerFeatureKeyDefinition`, leitura via `reg query`, nunca lança exceção).
- **Base de conhecimento:** 3 entradas novas em `knowledge-base.json` (tipo `consumer`, classificação
  `seguro`, `valor_recomendado="0"` para todas). Confirmado (sem duplicar) que o item já existente
  "Icone de Chat (Teams Pessoal) na Barra de Tarefas" (`TaskbarMn`, Fase 8) já tinha
  `valor_recomendado="0"` correto.
- **`ActionExecutor`:** nenhum método novo necessário — as 3 chaves são `HKCU` e reaproveitam
  `setConsumerFeatureValue`/`restoreConsumerFeatureValue` (mesmo mecanismo genérico
  `applyRegistryDwordChange`/`restoreRegistryDwordChange` usado desde a Fase 9 por todas as chaves
  DWORD de registro do projeto).
- **`SystemAuditEngine` — categoria de EXIBIÇÃO "Limpeza da Barra de Tarefas":** `auditConsumer` foi
  ajustado para atribuir a categoria `"Limpeza da Barra de Tarefas"` (constante nova
  `CATEGORY_TASKBAR_CLEANUP`) especificamente aos 4 itens (as 3 novas + `TaskbarMn`), identificados
  por nome via um `Set<String>` (`TASKBAR_CLEANUP_ITEM_NAMES`), em vez da categoria genérica
  `SystemScanTask.CATEGORY_CONSUMER` usada pelos demais itens de `ConsumerFeatureScanner`. Essa é
  uma categorização **só de exibição no relatório de Diagnóstico** — a tabela de varredura geral
  (`ScanResultsView`, via `SystemScanTask.scanConsumerFeatures`) continua mostrando os mesmos 4 itens
  normalmente em "Recursos de Consumidor e Segundo Plano", sem nenhuma mudança nesse caminho (as duas
  categorizações são independentes por decisão deliberada, conforme orientação da tarefa). O
  `itemType` desses itens continua `"consumer"`, então `ItemActionDispatcher` despacha a ação
  corretamente sem nenhuma mudança adicional.
- **`AuditView`:** **nenhum código novo necessário** — o agrupamento por `category`
  (`AuditReport.findingsByCategory()`) e a ação em lote "Aplicar todas as sugestões seguras desta
  categoria" já eram genéricos o suficiente para qualquer valor de categoria, incluindo a nova
  "Limpeza da Barra de Tarefas" — confirmado via `Phase14Part3ConsoleDemo` que os 4 itens aparecem
  corretamente agrupados nessa categoria no relatório.

### Teste de integração via console (`Phase14Part3ConsoleDemo`) — valores reais desta máquina

```
14.3.1) Leitura real das 3 chaves novas nesta maquina
  - Caixa de Pesquisa na Barra de Tarefas         valor atual=0x0   (existe=true) recomendado=0
  - Botao Visao de Tarefas na Barra de Tarefas    valor atual=0x0   (existe=true) recomendado=0
  - Icone de Widgets na Barra de Tarefas          valor atual=0x1   (existe=true) recomendado=0

14.3.2) Item 'Chat' (Fase 8): valor_recomendado='0' (esperado '0') -> OK

14.3.3) Round-trip real (Caixa de Pesquisa na Barra de Tarefas, chave HKCU)
    Valor ORIGINAL: 0x0
    setConsumerFeatureValue(0) -> sucesso=true
    Valor apos alterar: 0x0
    restoreConsumerFeatureValue() -> sucesso=true
    Valor apos reverter (leitura direta pos-restore): 0x0
    [OK] Maquina confirmada restaurada ao estado original (round-trip HKCU funcionou sem elevacao).

14.3.4) Diagnostico do Sistema - categoria 'Limpeza da Barra de Tarefas'
  [OK] 4 itens encontrados:
    SUGESTAO      Icone de Chat (Teams Pessoal) na Barra de Tarefas   atual=(nao definido) recomendado=0
    JA_OTIMIZADO  Caixa de Pesquisa na Barra de Tarefas               atual=0x0            recomendado=0
    JA_OTIMIZADO  Botao Visao de Tarefas na Barra de Tarefas          atual=0x0            recomendado=0
    SUGESTAO      Icone de Widgets na Barra de Tarefas                atual=0x1            recomendado=0
  (categoria geral 'Recursos de Consumidor e Segundo Plano' no Diagnostico tem 14 itens - os 4 de
  barra de tarefas NAO aparecem duplicados aqui, so na categoria nova.)
```

Nesta máquina de desenvolvimento: Caixa de Pesquisa e Botão Visão de Tarefas já estavam ocultos
(`JA_OTIMIZADO`); Ícone de Widgets e Chat ainda ativos (`SUGESTAO`) — exercitando os dois caminhos de
status na mesma execução. O round-trip completo (ler original → aplicar → confirmar → reverter →
confirmar leitura pós-restore) funcionou **sem elevação**, como esperado para as 4 chaves desta fase
(todas `HKCU`, diferente de várias chaves `HKLM` de fases anteriores que exigem Administrador só
para escrever).

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw test` — **47/47 testes passando**, nenhuma regressão (nenhum teste novo foi necessário além
  dos já existentes de `SystemAuditEngineTest`/`AuditReportTest`, já que a mudança é uma
  categorização condicional simples sobre um mecanismo já coberto).
- `./mvnw -q exec:java -Dexec.mainClass=com.nitroboost.Phase14Part3ConsoleDemo` — rodado contra a
  máquina real, confirmando os valores acima.

### Checklist

Todos os itens do checklist "Ícones da Barra de Tarefas" e o checklist geral da Fase 14 marcados
`[x]` em `docs/NITRO-BOOST-fase14-melhorias-diagnostico.md` (exceto o Nível 2 de troca automática de
taxa de tela, deixado `[ ]` de propósito desde a Parte 2 — melhoria futura opcional documentada, não
um item pendente).

**FASE 14 CONCLUÍDA POR COMPLETO (Partes 1 + 2 + 3).** Próximo passo: nenhuma fase nova foi pedida
ainda — aguardando instrução do usuário para a próxima etapa do roadmap.

---

## 2026-07-29 — Fase 15 - Partes 1 e 2 concluídas (Estrutura/Navegação + Reparo de Arquivos do Sistema via SFC/DISM)

Conforme `docs/NITRO-BOOST-fase15-reparo-sistema-e-rede.md`, seções A (SFC/DISM) e o checklist
"Estrutura e Navegação" / "Parte A — SFC/DISM". **A Parte 3 (seção B, rede/DNS/Winsock/TCP-IP) NÃO
foi iniciada, conforme instruído** — o documento pede validação do usuário antes dela; a
`SystemRepairView` já tem a seção B como placeholder simples, sem nenhum conteúdo de rede inventado.

### Estrutura e Navegação

- **`Main.java`:** novo item "🛠️ Reparo do Sistema" na barra lateral, entre "BIOS / Drivers" e
  "Histórico", seguindo o mesmo padrão de `LinkedHashMap<String, Node>` + `switchTo` já usado pelas
  demais telas.
- **`ui/SystemRepairView.java`:** duas seções dentro de um único `BorderPane`, mesmo padrão visual
  (`title-hud`/`subtitle-hud`/`card`) das demais telas:
  - **Seção A (implementada nesta tarefa):** descrição, botão principal "🛠️ Verificar e Reparar
    Sistema" (`btn-turbo`, roda DISM→SFC em sequência), dois botões secundários avançados "Rodar só
    DISM" / "Rodar só SFC" (`btn-secondary`), `NitroProgressBar` reaproveitada (Fase 12 Parte C, sem
    nenhum componente de progresso novo), painel de log em tempo real estilo terminal (`TextArea`
    com a classe CSS nova `.terminal-log` — fundo preto, texto verde neon, fonte `Consolas`) e um
    label de resultado final com ícone/cor conforme os 3 estados do SFC.
  - **Seção B (placeholder, NÃO implementada):** card simples avisando que a limpeza/reset de rede
    (DNS, Winsock, TCP/IP, renovar IP, ARP) chega em uma próxima tarefa, aguardando validação do
    usuário — nenhuma lógica de rede foi criada.

### Parte A — SFC/DISM

- **`repair/SystemFileRepairTool.java` (pacote novo `repair/`):**
  - `runFullRepair(listener)` — roda `DISM /Online /Cleanup-Image /RestoreHealth` e, na sequência,
    `sfc /scannow` (ordem da seção A.1: o DISM corrige a fonte que o SFC usa como referência).
    `runDismOnly(listener)` / `runSfcOnly(listener)` para os botões avançados individuais.
  - Execução via `ProcessBuilder` com `redirectErrorStream(true)`, lendo a saída linha a linha em
    um `BufferedReader` na própria thread de fundo chamada pela UI (nunca a JavaFX Application
    Thread) — cada linha é repassada ao `ProgressListener.onLogLine`, e o percentual extraído dela
    (se houver) ao `ProgressListener.onProgress`.
  - **Extração de percentual:** um único regex (`(\d{1,3}(?:[.,]\d+)?)\s*%`) cobre tanto o formato
    do SFC (`"Verificação 45% concluída."` / `"Verification 45% complete."`) quanto o do DISM
    (`"[==========60.0%==========          ]"`), aceitando ponto ou vírgula decimal — método
    estático `extractPercent(String)`, testável isoladamente sem `ProcessBuilder`.
  - **Classificação melhor-esforço do resultado do SFC** (`classifySfcResult(String rawLog)`, 3
    estados da seção A.3): normaliza acentos via `java.text.Normalizer` (assim `"não"` casa com
    `"nao"`, `"êxito"` com `"exito"`) e reconhece palavras-chave em português E inglês para
    `NO_PROBLEMS` / `FIXED` / `UNABLE_TO_FIX`, com `UNKNOWN` como fallback — o log bruto completo é
    **sempre** exibido na UI independente da classificação funcionar.
  - **Exceção documentada à regra de ouro do projeto** (mesmo padrão do `core.MemoryCleaner`, Fase
    10): sem `LockManager`/`BackupManager` — não há item a bloquear nem estado anterior a reverter.
    Registra a execução em `actions_history` (tipo novo `system_repair`) apenas para fins
    informativos/de auditoria, via `ActionHistoryRepository` direto (`recordHistoryQuiet`), igual ao
    `MemoryCleaner`.
- **`repair/RepairLock.java`:** trava simples (`AtomicBoolean` estático) — enquanto um reparo está
  rodando, `Main.java` bloqueia a navegação da barra lateral para QUALQUER outra tela (exceto a
  própria "Reparo do Sistema"), mostrando um aviso. Como o layout principal só exibe uma tela por
  vez no centro (`BorderPane.setCenter`), travar a navegação já impede o acesso a qualquer outro
  botão de ação/scan do app — abordagem mais simples do que espalhar checagens em cada botão de cada
  tela, conforme sugerido no próprio documento da fase.
- **`ui/AppContext.java`:** novo campo `systemFileRepairTool`, instanciado em `create()` igual aos
  demais componentes de backend.
- **CSS (`nitroboost-carbon.css`):** nova classe `.terminal-log` (+ `.terminal-log .content`) —
  fundo `#000000`, texto `#39FF14` (verde neon já usado no resto do tema), fonte `Consolas`
  monoespaçada — reaproveita a paleta existente, nenhuma cor nova introduzida.

### Teste (regra crítica de segurança seguida — SFC/DISM reais NÃO foram executados)

Conforme instruído, `DISM /RestoreHealth` (10-20+ min, requer internet) e `sfc /scannow` (10-20 min)
**não foram rodados de verdade** nesta tarefa — rodar os dois sem supervisão dentro do ambiente
automatizado arriscaria travar a sessão por tempo longo. Em vez disso:

1. **`SystemFileRepairToolParsingTest`** (16 testes) — mesmo padrão de `ServiceScannerParsingTest`
   (Fase 12 Parte B): strings de exemplo FIXAS simulando a saída real do SFC/DISM em PT/EN, sem
   nenhum `ProcessBuilder`. Cobre `extractPercent` (SFC PT/EN, DISM com ponto e com vírgula decimal,
   linha sem percentual, entrada nula, clamp de valor > 100%) e `classifySfcResult` (os 3 estados em
   PT e em EN, mensagem desconhecida, log vazio/nulo) + `describeOutcome` para todos os estados.
2. **`SystemFileRepairToolStreamingTest`** (2 testes) — valida o MECANISMO de ponta a ponta (rodar
   processo externo real via `ProcessBuilder`, ler linha a linha em tempo real, repassar ao
   listener, extrair percentual) usando `cmd /c echo ...` com linhas que IMITAM o formato do SFC
   (percentuais 10%/50%/100% crescentes + mensagem final "nenhuma violação de integridade" em
   português) — comando rápido e seguro (roda em ~0.2s), não o SFC/DISM real. Confirma: processo
   inicia, `onStageStarted` chamado 1x, as 4 linhas chegam ao listener na ordem certa, as 3
   atualizações de progresso chegam com os valores certos (0.10/0.50/1.00), o log bruto acumulado
   bate com `classifySfcResult` → `NO_PROBLEMS`. Um segundo teste confirma que um comando inexistente
   retorna falha sem lançar exceção. **Isso valida o mecanismo de streaming/parsing/UI, não o
   comportamento real do SFC/DISM** — documentado explicitamente no Javadoc da classe de teste.

**Comando exato para o usuário validar o fluxo completo de verdade, na própria máquina, quando
quiser:** abrir o NITRO BOOST **como Administrador**, ir em "🛠️ Reparo do Sistema" → clicar em
"🛠️ Verificar e Reparar Sistema" → confirmar o aviso. Isso roda de verdade, nesta ordem:
`DISM /Online /Cleanup-Image /RestoreHealth` (requer internet, pode levar 10-20+ min) seguido de
`sfc /scannow` (10-20 min) — o log aparece em tempo real no painel estilo terminal e o resultado
final classificado (nenhum problema / corrigido / não foi possível corrigir tudo) aparece abaixo dele.
Equivalente rodando os mesmos comandos manualmente num `cmd` como Administrador, para comparar:
`DISM /Online /Cleanup-Image /RestoreHealth` e depois `sfc /scannow`.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q test` — **65/65 testes passando** (47 já existentes + 18 novos desta parte: 16 de
  `SystemFileRepairToolParsingTest` + 2 de `SystemFileRepairToolStreamingTest`), nenhuma regressão.

### Checklist

Itens de "Estrutura e Navegação" e "Parte A — SFC/DISM" marcados `[x]` em
`docs/NITRO-BOOST-fase15-reparo-sistema-e-rede.md`. Checklist "Parte B — Rede" deixado `[ ]` de
propósito.

**Parada aqui, conforme instruído** — a Parte 3 (seção B: limpeza/reset de componentes de rede)
requer validação do usuário antes de começar.

---

## 2026-07-29 — Fase 15 - Parte 3 concluída: Fase 15 completa (Partes 1+2+3)

Conforme `docs/NITRO-BOOST-fase15-reparo-sistema-e-rede.md`, seção B (limpeza/reset de rede) e
checklist "Parte B — Rede" + "Fechamento". **Isso conclui toda a Fase 15.**

### `repair/NetworkRepairTool.java` (mesmo pacote `repair/` da Parte A)

5 métodos, um por comando da tabela B: `flushDns()` (`ipconfig /flushdns`), `resetWinsock()`
(`netsh winsock reset`), `resetTcpIp()` (`netsh int ip reset`), `renewIp()` (`ipconfig /release`
seguido de `ipconfig /renew`, em sequência — se o `/release` falhar o `/renew` não é tentado) e
`clearArpCache()` (`arp -d *`). Mesma exceção documentada à regra de ouro do projeto (padrão de
`core.MemoryCleaner` e `repair.SystemFileRepairTool`): sem `LockManager`/`BackupManager` — ação
pontual sem "estado anterior" a reverter, registrada em `actions_history` (tipo novo
`network_repair`) só para fins informativos, via `recordHistoryQuiet`. Execução síncrona (não
streaming como o SFC/DISM) — estas ações são rápidas.

**Achado real durante o teste na Parte 3 (corrigido no código, não só documentado):** rodando
`clearArpCache()` de verdade nesta máquina sem elevação, `arp -d *` saiu com código 0 mesmo tendo
**falhado** — a única indicação do erro estava no texto da saída ("A operação solicitada requer
elevação."). Corrigido adicionando `requiresElevation(String output)` (pacote-visível, testável com
strings fixas em `NetworkRepairToolElevationTest`), que qualquer um dos 5 métodos agora consulta
antes de reportar sucesso — se a saída contiver `"eleva"` (prefixo ASCII de "elevação"/"elevation",
escolhido de propósito porque ferramentas de console do Windows imprimem na codepage OEM, que não
bate com o charset usado por `new String(bytes)`, corrompendo os caracteres acentuados tipo "ç"/"ã"
mas preservando o prefixo ASCII) ou `"access is denied"`/`"acesso negado"`, o resultado passa a
`success=false` com mensagem clara pedindo para rodar como Administrador, independente do código de
saída. Sem essa correção, o app teria informado "sucesso" para uma limpeza de ARP que na verdade não
fez nada — bug real pego só porque a regra de segurança desta fase mandou executar `clearArpCache()`
de verdade em vez de só simular.

### `ui/SystemRepairView.java` — Seção B substituída (placeholder → implementação real)

- **Botão principal "🌐 Limpar Cache de DNS"** (`btn-turbo`): sem confirmação (ação segura e rápida),
  `ProgressIndicator` pequeno indeterminado + label de resultado — mesmo padrão de
  `DashboardView#cleanRamProgress` (limpeza de RAM, Fase 10), rodando em thread de fundo.
- **Seção "Diagnóstico de Rede Avançado"**: 4 botões (`btn-secondary`) — Reset do Winsock, Reset da
  Pilha TCP/IP, Renovar IP, Limpar Cache ARP — com um aviso de texto fixo explicando que Winsock e
  TCP/IP só têm efeito após reiniciar o Windows, que Renovar IP derruba a conexão por alguns segundos
  (mas não exige reiniciar) e que Limpar Cache ARP é seguro e instantâneo.
- **Confirmação explícita (`Alert`) antes de executar** para Reset do Winsock, Reset da Pilha TCP/IP
  e Renovar IP (mesmo padrão de ações impactantes já usado no projeto, ex: desinstalação do OneDrive
  na Fase 12) — cada um com o aviso específico de reinício/derrubada de conexão no corpo do alerta.
  Limpar Cache ARP (e o botão de DNS) rodam sem esse passo extra, por serem seguros e instantâneos.
- **Trava compartilhada entre as duas seções da tela:** qualquer ação da Seção A (SFC/DISM) ou da
  Seção B (rede) agora desabilita os botões de AMBAS as seções e aciona o mesmo `RepairLock` já
  existente da Parte A — evita rodar SFC/DISM e um reset de rede ao mesmo tempo (mesmo motivo da
  seção A.4 da Fase 15), sem duplicar nenhuma trava nova.
- **`ui/AppContext.java`:** novo campo `networkRepairTool`, instanciado em `create()` igual aos
  demais componentes de backend.

### Teste (regra crítica de segurança seguida — resultado real documentado abaixo)

- **`flushDns()` e `clearArpCache()` — EXECUTADOS DE VERDADE nesta máquina**, via
  `Phase15Part3ConsoleDemo` (`./mvnw exec:java -Dexec.mainClass=com.nitroboost.Phase15Part3ConsoleDemo`):
  - `flushDns()` → **sucesso=true** — saída real: "Liberação do Cache do DNS Resolver bem-sucedida."
  - `clearArpCache()` → **sucesso=false** (corretamente, após a correção acima) — saída real: "Falha
    na exclusão da entrada ARP: A operação solicitada requer elevação." (esta sessão de
    desenvolvimento não estava rodando como Administrador; com elevação, o comando real teria sucesso
    e o método reportaria `success=true`, pela mesma lógica).
  - Ambas as execuções confirmadas no histórico (`actions_history`, tipo `network_repair`).
- **`resetWinsock()`, `resetTcpIp()` e `renewIp()` — NÃO executados de verdade em nenhum momento**
  (nem no console demo, nem em teste automatizado), conforme a regra crítica de segurança desta
  tarefa — alterariam configuração de rede de baixo nível desta máquina de desenvolvimento
  (Winsock/TCP-IP exigem reiniciar; Renovar IP derruba a conexão usada pelo próprio ambiente de
  trabalho). Validação feita em dois lugares, ambos sem `ProcessBuilder` real:
  - **`NetworkRepairToolCommandTest`** (5 testes JUnit) — confere a lista de argumentos exata que
    cada um dos 5 métodos monta (`ipconfig /flushdns`, `netsh winsock reset`, `netsh int ip reset`,
    `ipconfig /release` + `ipconfig /renew` nessa ordem, `arp -d *`), mesmo padrão de
    `ActionExecutorDisplayCommandTest` (Fase 14).
  - **`Phase15Part3ConsoleDemo`** imprime os mesmos 4 comandos (Winsock/TCP-IP/release/renew) como
    texto, rotulados "NÃO EXECUTADOS DE VERDADE", para conferência visual sem rodá-los.
- **`NetworkRepairToolElevationTest`** (5 testes JUnit) — trava com strings fixas o comportamento de
  `requiresElevation(String)` descoberto acima (reconhece a mensagem real de elevação em PT/EN e
  "acesso negado"/"access is denied", não reconhece saída de sucesso, trata `null`/vazio).

**Comando exato para o usuário validar Winsock/TCP-IP/Renovar IP de verdade, quando quiser:** abrir
o NITRO BOOST como Administrador → "🛠️ Reparo do Sistema" → seção "Diagnóstico de Rede Avançado" →
clicar no botão desejado → confirmar o aviso. Equivalente manual num `cmd` como Administrador:
`netsh winsock reset` / `netsh int ip reset` / `ipconfig /release` seguido de `ipconfig /renew`
(**atenção:** os dois primeiros só fazem efeito após reiniciar o computador; o terceiro derruba a
conexão de rede por alguns segundos).

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q test` — **75/75 testes passando** (65 já existentes + 10 novos desta parte: 5 de
  `NetworkRepairToolCommandTest` + 5 de `NetworkRepairToolElevationTest`), nenhuma regressão.

### Checklist

Todos os itens de "Parte B — Rede" e "Fechamento" marcados `[x]` em
`docs/NITRO-BOOST-fase15-reparo-sistema-e-rede.md` — **fecha a Fase 15 inteira (Partes 1+2+3).**

---

## 2026-07-29 — Fase 16: ferramenta de Autoteste implementada (validação manual em si ainda NÃO executada)

**Importante — isso NÃO é a "Fase 16" em si.** `docs/NITRO-BOOST-fase16-validacao-administrador.md`
descreve uma rodada de validação manual que precisa rodar como Administrador, numa máquina com GPU
dedicada, com um humano acompanhando visualmente — essa rodada **não foi executada nesta sessão**
(sessão de desenvolvimento sem elevação e sem GPU dedicada real, mesma limitação de sempre). O que
foi construído aqui é uma **ferramenta nova dentro do próprio app** ("🧪 Autoteste (Fase 16)") para
agilizar aquela rodada manual quando o usuário rodar o NITRO BOOST como Administrador na máquina
gamer dele: ela roda automaticamente o máximo possível do roteiro do documento e gera um relatório
em Markdown para trazer de volta a uma conversa de fechamento da validação.

### Pacote novo `validation/`

- **`ElevationChecker.java`** (`core/`, não `validation/`) — extraído de
  `Phase1ConsoleDemo.printElevationStatus()` (Fase 1), que repetia
  `new SystemInfo().getOperatingSystem().isElevated()` em vários `PhaseXConsoleDemo` sem nunca virar
  uma classe reutilizável. `Phase1ConsoleDemo` já foi migrado para usá-la (comportamento idêntico);
  os demais `PhaseXConsoleDemo` não foram tocados (não fazia parte do pedido, e mexer em demos já
  fechados/documentados sem necessidade seria risco desnecessário).
- **`ValidationStatus.java`** — enum `PASSOU` / `FALHOU` / `PULADO_DELIBERADAMENTE` /
  `REQUER_CONFIRMACAO_VISUAL`.
- **`ValidationResult.java`** — record (seção do documento 0-10, item, status, detalhes, comando de
  verificação nativo usado quando aplicável).
- **`ValidationReport.java`** — agrega uma `List<ValidationResult>` + contexto da execução (elevado
  ou não, se o SFC/DISM completo foi incluído, timestamp). `summary()` conta por status;
  `toMarkdown()` gera o relatório no mesmo estilo de tabela já usado em `TESTING.md`; `save(Path)`
  grava em arquivo com nome derivado do timestamp.
- **`Fase16ValidationRunner.java`** — orquestrador. Cada check passa por `runCheck(...)`, que isola
  o item em try/catch (uma falha real ou uma exceção inesperada em UM item nunca impede os demais) e
  notifica um `Listener` opcional (usado pela UI para atualizar a mensagem da barra de progresso).
  **Não reimplementa nenhuma lógica de negócio** — só chama `ActionExecutor`, `LockManager`,
  `MemoryCleaner`, `SystemFileRepairTool`, `NetworkRepairTool`, `ActionHistoryRepository` e os
  scanners já existentes (`ServiceScanner`, `GamingScanner`, `ConsumerFeatureScanner`,
  `AiFeatureScanner`, `BloatwareScanner`, `StartupScanner`, `DisplayScanner`), recebidos via
  `AppContext` (mesmo objeto já usado por todas as views).

### Cobertura por seção do documento da Fase 16

| Seção | Cobertura |
|---|---|
| 0 (pré-requisitos) | Automatizada por completo — `ElevationChecker.isElevated()`. Se não elevado, `FALHOU` com aviso bem explícito no topo do relatório (via `ValidationReport.toMarkdown()`), mas o autoteste continua até o fim mesmo assim. |
| 1 (visual) | Todos os 4 itens `REQUER_CONFIRMACAO_VISUAL` — decisão deliberada de **não** instanciar as views de produção fora do ciclo de vida normal da UI (risco de deixar timers/threads órfãos rodando, ex: o gráfico do Dashboard), documentada no próprio `details` de cada item. |
| 2 (ações de escrita) | Automatizada por completo — 1 item seguro/reversível por categoria: Serviço (`MapsBroker`), Registro (`start_menu_suggestions`, anúncio do Menu Iniciar), Startup (**item de teste próprio** criado e removido pelo runner, nunca um item real do usuário — mesmo padrão já usado em `Phase1ConsoleDemo`), Bloqueio (`MapsBroker` bloqueado, confirma recusa, desbloqueia). Mais um item que consulta `ActionHistoryRepository` confirmando que as 4 ações acima ficaram registradas. |
| 3 (RAM) | Automatizada por completo — `MemoryCleaner.purgeStandbyList()` rodado de verdade, RAM livre antes/depois via OSHI (`GlobalMemory.getAvailable()`), mais checagem de histórico (tipo `memory_cleanup`). Os 2 itens que exigem olhar a tela (UI não travar, comparar com o Gerenciador de Tarefas) ficam `REQUER_CONFIRMACAO_VISUAL`. |
| 4 (Copilot) | Presença de pacote Appx separado detectada (`BloatwareScanner`, categoria `AI_COPILOT`). Round-trip completo de Desativar/Reverter via `windows_copilot_user` (chave HKCU, não exige Admin). Desinstalar o pacote Appx fica `PULADO_DELIBERADAMENTE` (mesma cautela já aplicada à desinstalação do OneDrive na Fase 12 — ação difícil de reverter 100%). Ícone sumindo da barra de tarefas fica `REQUER_CONFIRMACAO_VISUAL`. |
| 5 (GPU) | Varredura dos 4 serviços conhecidos sempre roda (informativa). Os serviços de maior impacto (`NVDisplay.ContainerLocalSystem` / `AMD External Events Utility`) **nunca** são tocados — sempre `PULADO_DELIBERADAMENTE` com o motivo, mesmo que existam na máquina. Round-trip completo só no item "seguro" (`NvTelemetryContainer` ou `AMD Crash Defender Service`, o que existir); se nenhum existir (ex: sem GPU dedicada), `PULADO_DELIBERADAMENTE`. |
| 6 (SFC/DISM) | Só roda se a opção "Incluir SFC/DISM completo" estiver marcada (padrão: `PULADO_DELIBERADAMENTE`, autoteste rápido). Reaproveita `SystemFileRepairTool.runFullRepair()` integralmente, sem reimplementar nada. |
| 7 (Rede) | `flushDns()`, `clearArpCache()` e `renewIp()` automáticos (reaproveitando `NetworkRepairTool`). Winsock/TCP-IP **sempre** `PULADO_DELIBERADAMENTE` (exigem reinício) — nenhuma flag para forçá-los foi exposta (avaliado e descartado: complexidade desnecessária para um caso de uso que já tem um caminho manual claro na tela). |
| 8 (Modo de Jogo) | Automatizada por completo — o item mais crítico do documento. Um check confirma que `ItemActionDispatcher.primaryActionLabel(...)` devolve **"Ativar Modo de Jogo"** (não um texto genérico de desativar) para a chave `game_mode_auto`, sem precisar abrir UI de verdade. Outro check faz o round-trip real: aplica (deve **ATIVAR**), lê de volta confirmando que o valor ficou "ativado" (não invertido), reverte, confirma volta ao original. |
| 9 (Taxa de tela) | Taxa atual/máxima/suportadas lidas via `DisplayScanner` e incluídas automaticamente no relatório — item fica `REQUER_CONFIRMACAO_VISUAL` só para a comparação final com a tela nativa do Windows (os valores já vêm prontos para comparar). "Abrir Configurações de Tela" roda de verdade (`ActionExecutor.openDisplaySettings()`, ação já documentada como "sempre segura"). |
| 10 (empacotamento) | Fora de escopo — item único `PULADO_DELIBERADAMENTE` apontando para `scripts\jpackage-build.bat`/`run-as-admin.bat`, conforme já esperado (rodar um `.bat` externo não faz sentido de dentro do app rodando). |

### UI — `ui/SystemRepairView.java`

Nova "Seção C" (`🧪 AUTOTESTE (FASE 16)`), adicionada à mesma tela de "Reparo do Sistema" em vez de
uma tela nova na navegação lateral — decisão de projeto: é uma ferramenta de diagnóstico/validação
do mesmo espírito das Seções A (SFC/DISM) e B (Rede) já existentes ali, reaproveitando o mesmo
padrão visual (`NitroProgressBar`, `card`, `btn-turbo`) e a mesma trava (`RepairLock`) — as três
seções agora se desabilitam mutuamente enquanto qualquer uma está rodando (`setSectionCButtonsDisabled`
somado aos já existentes `setSectionAButtonsDisabled`/`setSectionBButtonsDisabled`). Botão principal
"🧪 Rodar Autoteste (Fase 16)" + `CheckBox` "Incluir SFC/DISM completo" (com diálogo de confirmação
explícito avisando sobre os até 30 minutos antes de rodar, só quando marcada). Roda em thread de
fundo (`Fase16ValidationRunner.run(...)`, nunca a FX thread). Ao final, mostra o resumo
("X passaram, Y falharam, Z puladas deliberadamente, W requerem confirmação visual") e o caminho
completo do arquivo salvo, num `TextField` não-editável para facilitar copiar.

### Onde o relatório é salvo

`ValidationReport.save(Path)` recebe `context.databaseManager().getDatabasePath().getParent()` —
reaproveita a MESMA resolução de pasta que o banco SQLite já usa (`%USERPROFILE%\.nitroboost`), sem
duplicar a lógica de "nunca hardcodar caminho de uma máquina específica". Nome do arquivo:
`fase16-autoteste-<yyyy-MM-dd_HH-mm-ss>.md`.

### Segurança seguida nesta tarefa (conforme pedido explicitamente)

**Nada foi executado de verdade nesta sessão.** O autoteste completo (`Fase16ValidationRunner.run`)
não foi rodado nem uma vez — nem sequer os checks "seguros" (leitura de RAM/taxa de tela/elevação)
foram disparados isoladamente, porque a lógica real dessas leituras está entrelaçada com ações de
escrita dentro dos mesmos métodos de seção (ex: o check de RAM já dispara `purgeStandbyList()` de
verdade). Em vez de tentar separar isso só para uma execução de smoke-test nesta sessão, a decisão
foi validar a lógica de agregação/relatório inteiramente via JUnit com resultados simulados (ver
abaixo) — a primeira execução real do autoteste fica para o usuário, na máquina gamer dele, como
Administrador.

### Teste (`src/test/java/com/nitroboost/validation/ValidationReportTest.java`, 8 testes novos)

Segue o mesmo padrão de `audit.AuditReportTest` (Fase 12 Parte B): `ValidationResult` simulados
diretamente, sem rodar `Fase16ValidationRunner` contra o Windows real. Cobre: contagem de `summary()`
por status (incluindo relatório vazio), presença/ausência do aviso de "não elevado" no Markdown
conforme o campo `elevated`, presença do comando de verificação nas linhas da tabela, texto correto
sobre SFC/DISM incluído ou não, e `save(Path)` (nome de arquivo com timestamp, conteúdo gravado,
criação do diretório se ainda não existir, via `@TempDir`).

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q test` — **83/83 testes passando** (75 já existentes, sem nenhuma regressão, + 8 novos
  de `ValidationReportTest`).

### Checklist

`docs/NITRO-BOOST-fase16-validacao-administrador.md` **não foi executado** (rodada manual continua
pendente, precisa de Administrador + GPU real + humano acompanhando visualmente) — os checkboxes do
documento continuam desmarcados de propósito. O que fica marcado aqui é que **a ferramenta de
automação para agilizar aquela rodada já existe e está pronta para uso** (botão "🧪 Autoteste
(Fase 16)" na tela "Reparo do Sistema"). Próximo passo real: o usuário roda o NITRO BOOST como
Administrador na máquina gamer, clica no botão, e traz o `.md` gerado de volta para fechar a
validação junto com o restante do checklist manual (itens visuais e de empacotamento).

## 2026-07-29 — [Confiabilidade] Verificação pós-ação por releitura (fora do roadmap numerado)

### O problema original

O usuário perguntou: "há algum sistema no projeto que garante que mudanças (sugestão e etc)
realmente fizeram alguma alteração no computador?". Investigação confirmou um ponto fraco real:
`ActionExecutor` (então com 1600 linhas) decidia sucesso/falha de quase TODAS as ações olhando **só
o código de saída do comando** (`result.exitCode() == 0`), sem nunca reler o valor real depois para
confirmar que a mudança aconteceu de verdade. Isso funciona na maioria dos casos (`reg add`,
`Set-Service`, `powercfg` retornam código != 0 quando falham por falta de elevação), mas já existe
um precedente documentado de exit code mentiroso no próprio projeto: `arp -d *`
(`NetworkRepairTool.requiresElevation`, Fase 15) sempre retorna 0 mesmo falhando por falta de
elevação — só dava para saber a verdade lendo o texto da saída. O mesmo tipo de mentira é possível
em qualquer `reg add` (ex: uma política de grupo sobrescrevendo o valor no instante seguinte, sem o
comando notar).

### O que foi implementado

**Mecanismo central**: `ActionExecutor.verifyPostAction(...)` — método `static` novo, sem estado de
instância, testável isoladamente. Recebe o resultado baseado em código de saída, uma releitura
(`Callable<String>`, reaproveitando os scanners já existentes) e um comparador. Regra:
- comando já falhou pelo código de saída → devolve a falha original, sem tentar reler;
- comando reportou sucesso E a releitura confirma o valor esperado → sucesso mantido;
- comando reportou sucesso MAS a releitura mostra outro valor → falha real reportada, com o valor
  atual e o esperado na mensagem ("...pode estar sendo controlado por uma política de grupo, ou o
  efeito pode exigir reinício do Windows...");
- a própria releitura lança exceção (comando de verificação não roda) → cai de volta, gracioso, para
  o resultado original baseado no código de saída — nunca inventa uma falha nova, mas a mensagem diz
  claramente "(não foi possível confirmar a mudança por releitura do estado real - resultado baseado
  apenas no código de saída do comando)".

**Utilitário compartilhado novo**: `core/RegistryValueUtils.java` — `dwordValuesEqual`/`parseDword`
foram MOVIDOS de `SystemAuditEngine` (Fase 9, package-private, só acessível dentro de `audit`) para
cá, público, e `parseRegQueryValue(output, valueName)` foi adicionado (mesmo regex já usado em
`TelemetryScanner.readValue`). `SystemAuditEngine.dwordValuesEqual` virou um delegate de uma linha —
nenhuma lógica de comparação foi reescrita, só movida/exposta; `SystemAuditEngineTest` (11 testes)
continua passando sem alteração.

**Ações que ganharam verificação pós-ação real (releitura + comparação)**:
1. `applyRegistryDwordChange` (mecânica genérica de Performance/Jogos/IA/Recursos de Consumidor) —
   depois de `reg add` reportar sucesso, roda `reg query` e compara com `RegistryValueUtils.dwordValuesEqual`.
2. `setTelemetryValue` — mesmo mecanismo de verificação (via o mesmo `verifyPostAction`/`queryRegistryDwordValue`
   compartilhados), mantido como método separado (ver decisão de não-unificação abaixo).
3. `runServiceAction` — releitura via `ServiceScanner.findByName`: `disable` confirma `startMode ==
   "Disabled"`, `stop` confirma `state == "Stopped"`. `enable` (só usado em restores) fica no padrão
   antigo de propósito — ver Javadoc de `verifyServiceAction`.
4. `switchPowerPlan` — releitura via `PowerPlanScanner.findActive()`, confirma o GUID ativo.
5. `disableStartupItem` (caso de registro) — releitura via `StartupScanner.scan()`, confirma que o
   item não aparece mais pelo mesmo nome/chave. O caso de arquivo (`.nitroboost-disabled`) continua
   sem releitura extra — `Files.move` já é determinístico (sucesso/exceção), não há "código de saída
   mentiroso" possível ali.
6. `disableScheduledTask` — releitura via `TaskSchedulerScanner.scan()`, confirma `status ==
   "Disabled"`.
7. `performAppxUninstall` (compartilhado por `uninstallBloatwareApp` e `uninstallAiFeatureApp`) —
   releitura via `BloatwareScanner.scan()`, confirma que o `packageFullName` não aparece mais. Pulada
   de propósito quando `whatIf=true` (simulação `-WhatIf` não muda nada de verdade).
8. `setHibernationEnabled` — releitura via `PerformanceScanner.checkHibernationFile()` (efeito
   imediato, sem exigir reinício, então a releitura é confiável na hora).
9. `setReservedStorageEnabled` — releitura via `PerformanceScanner.checkReservedStorageState()`. Nota
   importante: o efeito COMPLETO deste cmdlet só aparece após reiniciar o Windows — se a releitura
   ainda mostrar o estado antigo, a mensagem genérica de mismatch já cobre essa possibilidade
   explicitamente ("...ou o efeito pode exigir reinício..."), então não há risco de mensagem
   enganosa mesmo nesse caso limítrofe.

**Ações que continuam só com checagem de código de saída (decisão deliberada)**:
- Reversões (`restore*`) — fora do escopo pedido (o problema relatado era sobre "a mudança
  aconteceu", não sobre "a reversão aconteceu"); mudar isso é um passo natural futuro, mas não foi
  puxado para não inflar ainda mais esta tarefa.
- `killProcess`/`restoreProcess` — já usa `ProcessHandle.destroy()`/checagem própria, não passa por
  `reg`/`Set-Service`/exit code de comando externo; fora do padrão que motivou a tarefa.
- `disableRecallFeature`/`restoreRecallFeature` (DISM) — já tinha uma interpretação de código de
  saída própria e cuidadosa (`interpretDismResult`, códigos 0/3010/740/87/11), decisão anterior já
  bem fundamentada; não haveria releitura simples e confiável (não existe um "scanner" de recursos
  opcionais do Windows no projeto).
- `uninstallOneDriveCompletely`/`restoreOneDriveInstallation`, limpeza de RAM, SFC/DISM, reparo de
  rede (`NetworkRepairTool`) — deliberadamente fora (ações pontuais/irreversíveis, já tratadas com
  cautela específica documentada em fases anteriores; `NetworkRepairTool` já tem sua própria detecção
  de falha por elevação da Fase 15, mantida intacta, sem duplicar).
- `runServiceAction` com `actionType="enable"` — ver item 3 acima.

### `setTelemetryValue` vs `applyRegistryDwordChange`: NÃO foram unificados

Avaliado e descartado deliberadamente. As duas fazem o mesmo `reg add` por baixo, mas
`setTelemetryValue` usa `itemName = definition.id()` (ex: `"allow_telemetry"`) enquanto
`applyRegistryDwordChange` usa `itemName = friendlyName` (nome de exibição) — essa diferença afeta a
chave usada pelo `LockManager`/catálogo/histórico para telemetria, um comportamento já validado desde
a Fase 3 que não vale o risco de mudar só para reduzir duplicação de código. Em vez de unificar as
duas, ambas passaram a reutilizar os MESMOS blocos de baixo nível (`verifyPostAction` e
`queryRegistryDwordValue`) — elimina a duplicação da lógica de verificação (o pedaço novo desta
tarefa) sem tocar no comportamento antigo já testado.

### Testes novos

- `core/RegistryValueUtilsTest.java` (7 testes) — `dwordValuesEqual` (hex vs decimal, iguais,
  diferentes, não-numérico) e `parseRegQueryValue` com strings fixas simulando a saída real do
  `reg query` (inclusive o formato real confirmado nesta máquina — ver validação end-to-end abaixo).
- `actions/ActionExecutorVerificationTest.java` (5 testes) — cobre `verifyPostAction` diretamente,
  com callbacks fixos (nenhum comando real chamado): (a) comando com sucesso + releitura confirma →
  sucesso; (b) comando com sucesso + releitura mostra valor diferente → falha detectada, com o valor
  atual/esperado na mensagem; (c) releitura lança exceção → cai para o resultado original com nota
  explícita na mensagem; mais o caso de comando já falho (releitura nem é tentada) e o padrão real de
  `Optional.orElseThrow()` usado nos call sites.

### Validação end-to-end nesta máquina (chave HKCU de teste, sem precisar de Administrador)

Rodado meio manualmente (via `reg add`/`reg query`/`reg delete` diretos, os MESMOS comandos que
`ActionExecutor` executa por baixo) contra `HKCU\Software\NitroBoostTest\Reliability\TestValue`
(chave de teste própria, nunca uma chave real do usuário):
1. `reg add ... /d 1 /f` → código 0; `reg query` releu `TestValue REG_DWORD 0x1` — formato idêntico
   ao que `RegistryValueUtils.parseRegQueryValue` espera (confirmado, não só assumido).
2. `reg add ... /d 2 /f` → código 0; `reg query` releu `0x2`, confirmando que a releitura reflete a
   escrita mais recente (o "novo valor" de verdade, não um valor em cache).
3. `reg delete HKCU\Software\NitroBoostTest /f` → código 0 (chave de teste removida por completo).
4. `reg query` final na chave já removida → código 1 ("não pôde localizar"), confirmando que a
   limpeza funcionou e não sobrou nada da chave de teste nesta máquina.

### Build e testes

- `./mvnw -q compile` — OK, sem erros.
- `./mvnw -q test` — **95/95 testes passando** (83 já existentes, sem nenhuma regressão, + 7 de
  `RegistryValueUtilsTest` + 5 de `ActionExecutorVerificationTest`).

### Bloqueios

Nenhum.

## 2026-07-30 — Fase 16: Rodada 2 de validação executada numa máquina real elevada (autoteste rodou pela primeira vez)

Primeira execução real do botão "🧪 Autoteste (Fase 16)" (ferramenta construída em 2026-07-29, ver
entrada acima), rodada pelo usuário como Administrador numa máquina com GPU dedicada, com o
checkbox "Incluir SFC/DISM completo" marcado. Relatório bruto trazido de volta:
`docs/fase16-autoteste-2026-07-30_16-20-11.md`.

**Resultado:** 17 passaram, 2 falharam, 5 pulados deliberadamente, 8 exigem confirmação visual
(32 itens no total). Resumo completo e detalhamento por seção em `TESTING.md` → "Rodada 2 —
Validação com Administrador".

### Os 2 itens que falharam

1. **Limpeza de RAM não aparecia como registrada no histórico** — investigado e corrigido: era um
   bug real no *autoteste em si* (`Fase16ValidationRunner.checkRamCleanupHistory()` comparava
   `item_type` em vez de `action_type` — a limpeza de RAM sempre foi gravada corretamente no
   histórico desde a Fase 10, `MemoryCleaner` nunca teve o bug). Corrigido trocando a comparação
   para `h.actionType()`. Ver `BLOCKERS.md` item 14 para o detalhe completo.
2. **DISM falhou com o código `-2146498283` (`0x800F0915`)** — investigado (pesquisa web): é um
   erro conhecido e documentado do próprio Windows (component store corrompido / Windows Update
   inacessível / deadlock do servicing stack), não um bug do NITRO BOOST. O código já capturou e
   reportou a falha corretamente, sem travar. Ver `BLOCKERS.md` item 13 para o detalhe completo e
   as fontes consultadas.

### O que ficou pendente

Os 8 itens `REQUER_CONFIRMACAO_VISUAL` (tema, velocímetro/gráfico do Dashboard, barra de progresso
do scan, navegação pelas 7 telas, indicador de limpeza de RAM, comparação de RAM com o Gerenciador
de Tarefas, ícone do Copilot na barra de tarefas, comparação da taxa de tela) continuam exigindo
confirmação visual humana — nunca são automatizáveis por decisão de projeto (ver Javadoc de
`Fase16ValidationRunner`). Os 5 itens `PULADO_DELIBERADAMENTE` (desinstalar Copilot Appx, serviço de
GPU de maior impacto, Winsock Reset, TCP/IP Reset, empacotamento `.exe`) continuam pendentes de
teste manual dedicado, mesma cautela documentada desde a criação da ferramenta.

### Build e testes

Este ambiente de desenvolvimento só tinha JRE 8 disponível no início desta sessão (sem JDK 21, exigido
por `maven.compiler.release=21` do `pom.xml`) - **instalado o Eclipse Temurin JDK 21** via
`winget install --id EclipseAdoptium.Temurin.21.JDK` (instalador oficial via GitHub Releases da
Adoptium, hash verificado pelo próprio winget; configurou `JAVA_HOME`/`PATH` a nível de máquina
automaticamente). Com o JDK 21 disponível:
- `./mvnw.cmd -q compile` — OK, sem erros.
- `./mvnw.cmd test` — **95/95 testes passando**, nenhuma regressão da correção do item 1 acima.
- `./mvnw.cmd -q package -DskipTests` — OK, gera `target/nitroboost.jar` sem erros.

### Bloqueios

2 novos (`BLOCKERS.md` itens 13 e 14, ver acima) - item 14 já resolvido e confirmado via build/testes
reais; item 13 pendente de investigação pelo usuário na própria máquina (falha do DISM do Windows).

## 2026-08-07 — Investigação concluída: "sugestões clicadas não aplicam mudança real" NÃO reproduziu (resumo consolidado para a sessão da máquina de desenvolvimento)

Continuação direta de `docs/prompt-investigacao-sugestoes-nao-aplicadas.md` (commit `5c7401f`, o
último trazido da máquina gamer). Rodado nesta sessão **na própria máquina gamer**, com VSCode e o
terminal genuinamente elevados (confirmado via `whoami /groups | findstr /i "S-1-5-32-544"` e
`IsInRole(Administrator) = true`, no mesmo terminal que rodaria o app).

**Resultado da investigação: o bug relatado (clicar em "Aplicar" não muda nada no Windows) não
reproduziu.** Em vez de propor um fix às cegas, foi criado um script de reprodução temporário
(`Phase16ReproConsoleDemo.java`, removido ao final) que reproduz exatamente o caminho de código de
`AuditView.applySingle()` (`SystemAuditEngine` → `AuditFinding` → `SystemScanTask.buildItem` →
`ItemActionDispatcher.performPrimaryAction` → `ActionExecutor`) sem precisar clicar em nada:

- Testado com um item de Performance (`GPU Hardware-Accelerated Scheduling`, categoria nunca
  exercitada por esse caminho específico antes) — **o valor mudou de verdade no Windows** (`reg
  query` nativo confirmou antes/depois), backup criado e revertido corretamente ao final.
- Conferido o histórico real de tentativas feitas nesta mesma máquina, via a UI de verdade, já antes
  desta investigação começar hoje: sucesso real confirmado em 3 categorias diferentes (Modo de Jogo,
  Botão Visão de Tarefas, Caixa de Pesquisa) — nenhum sinal do problema generalizado relatado.
- Conclusão: não há nenhuma mudança de código entre o teste original (que gerou o relatório de bug) e
  agora que explicasse a diferença — a hipótese mais provável é que a sessão de teste original não
  estava, de fato, herdando a elevação (mesma suspeita já levantada no prompt de investigação,
  "Hipótese A"), não um bug de lógica no `ActionExecutor`/`verifyPostAction`. **Nenhum fix foi
  aplicado** — não haveria o que corrigir sem uma causa raiz reproduzível, e a regra do prompt de
  investigação foi seguida à risca (nunca "tentar um fix" sem reproduzir primeiro).

**Achado secundário real, não relacionado ao bug investigado:** durante a checagem do histórico, uma
falha isolada e genuína apareceu — "Ícone de Widgets na Barra de Tarefas" (`TaskbarDa`, uma chave
`HKCU`) recusa escrita com "Acesso negado", **mesmo rodando `reg add` manualmente, fora do NITRO
BOOST inteiramente**. A ACL da chave mostra `FullControl` para o usuário/Administradores/SYSTEM, então
não é uma ACL comum — é quase certamente uma proteção do próprio Windows 11 contra edição direta de
valores ligados a Widgets/Copilot (padrão conhecido de builds recentes, para dificultar ferramentas de
"debloat"). Não é um bug do NITRO BOOST e não há nada a corrigir no app - documentado em
`BLOCKERS.md` item 15 (achado secundário).

### Sincronização entre máquinas nesta sessão

A pasta local (nesta máquina) não tinha `.git` configurado, apesar do conteúdo já estar idêntico ao
último commit do repositório remoto (`JBergaminPurpletrap/nitroboost`, provavelmente por causa do
OneDrive sincronizando a pasta `Documentos`). Instalado Git + GitHub CLI nesta sessão,
autenticado (`gh auth login`), e o repositório local foi inicializado apontando pro remoto existente
(`git init` + `git remote add origin` + `git fetch` + `git reset origin/master`, preservando os
arquivos de trabalho intactos) — confirmado por hash SHA-256 de todos os ~150 arquivos que o único
conteúdo realmente divergente eram os arquivos já editados nesta própria sessão (o resto era
idêntico, ignorando diferenças de quebra de linha CRLF/LF do Git no Windows).

### Build e testes

- `./mvnw.cmd -q compile` — OK.
- `Phase16ReproConsoleDemo` rodou com sucesso, efeito revertido ao final, máquina no mesmo estado de
  antes.
- `Phase16ReproConsoleDemo.java` foi **removido** após a investigação (não fazia parte do roadmap
  numerado, só uma ferramenta de reprodução pontual - mesma regra de nunca deixar artefato de teste
  para trás).

### Bloqueios

1 novo, não é bug do app (`BLOCKERS.md` item 15, achado secundário - `TaskbarDa`/Widgets protegido
pelo próprio Windows).

### Próximos passos (para quem continuar, em qualquer máquina)

Com a investigação encerrada, retomar o checklist completo de
`docs/NITRO-BOOST-fase16-validacao-administrador.md` a partir da seção 1 (itens visuais, que
continuam exigindo confirmação humana direta) — a seção 2 (ações de escrita) já está coberta por
evidência real desta sessão e pelo autoteste anterior.

## 2026-08-07 — [Confiabilidade] Corrigido o bug de lock "órfão" de Telemetria (aberto desde a Fase 3)

Correção do único bug de código genuinamente aberto que restava no projeto, registrado em
`BLOCKERS.md` (item **7b**) desde a Fase 9 Parte 1 e deliberadamente adiado desde então ("fica para
uma fase de manutenção/polimento futura").

### O bug

`ActionExecutor.setTelemetryValue` usava `definition.id()` (ex: `allow_telemetry_policy`) como nome
do item para catálogo/lock/histórico, enquanto **toda** a camada de cima sempre usou
`definition.friendlyName()` (ex: `ID de Publicidade`):

- `SystemScanTask.scanTelemetry` (tela "Resultados da Varredura") — cria o `ScannedItem` com `friendlyName()`
- `SystemAuditEngine.auditTelemetry` (tela "Diagnóstico do Sistema") — mesma coisa
- `ItemDetailView` / `ScanResultsView` — o botão "Bloquear" grava o lock com `item.name()`

Como `LockManager.isLocked` compara o par (nome, tipo) por igualdade exata de string, o lock gravado
pela interface nunca era encontrado por `refuseIfLocked`. Efeito prático: **bloquear um item de
Telemetria pela interface não impedia que ele fosse alterado** — o cadeado aparecia na tela, o usuário
confiava nele, e a ação passava direto. Um furo justamente na "regra de ouro" do projeto (item
bloqueado nunca deve ser alterado), com falha silenciosa: nada de exceção, nada no log.

### A correção

Uma linha em `ActionExecutor.setTelemetryValue` (`definition.id()` → `definition.friendlyName()`),
mais um comentário explicando por que o `friendlyName` é a chave canônica do item no projeto inteiro.

**`restoreTelemetryValue` não precisou mudar** — ele já derivava o nome de `backup.itemName()` (o
nome gravado no próprio backup), nunca de `definition.id()`. Ou seja, backups criados antes desta
correção continuam restaurando normalmente: **nenhuma migração de dados foi necessária**. O único
resíduo é uma linha órfã na tabela `items` por item de telemetria que já tenha sido alterado antes
(chaveada pelo id antigo), inofensiva.

### Teste de regressão (novo, `ActionExecutorTelemetryLockTest`, 3 testes)

Escrito **antes** da correção e confirmado que falhava sem ela (o teste principal reportava
`success=true` com o item bloqueado — o bug reproduzido de forma inequívoca):

1. Bloqueia o item pelo `friendlyName()` (exatamente como a UI faz) e confirma que `setTelemetryValue`
   é recusado com mensagem de "bloqueado".
2. Confirma que a recusa é registrada no histórico sob o nome amigável (o mesmo que o usuário vê na
   tela), não sob o id interno.
3. Teste de controle: sem lock gravado, a ação **não** pode passar a ser recusada por bloqueio —
   protege contra um "fix" exagerado que recusasse tudo.

Detalhes de segurança do próprio teste: usa um banco SQLite temporário (`@TempDir` + o construtor
`DatabaseManager(Path)`, que existia desde a Fase 0 marcado como "util para testes" mas nunca tinha
sido usado por nenhum teste), então nunca toca o banco real do usuário. E nunca escreve no registro,
porque `refuseIfLocked` roda antes de qualquer `reg add`. Os testes ainda revertem qualquer escrita
que porventura aconteça **antes** de qualquer asserção (para a limpeza não depender de o teste passar).

### Validação real, além dos testes

Round-trip completo contra o banco REAL e o Windows REAL, em sessão elevada de verdade nesta máquina
gamer: bloquear "ID de Publicidade" → tentar alterar → recusa confirmada (*"Acao 'set' recusada: o
item 'ID de Publicidade' esta bloqueado (protegido)"*) → desbloquear. Estado da máquina restaurado ao
final. O script usado foi temporário e removido em seguida.

### Build e testes

- `./mvnw.cmd -q compile` — OK.
- `./mvnw.cmd test` — **98/98 testes passando** (95 anteriores sem nenhuma regressão + 3 novos).

### Ajuste de documentação junto

`BLOCKERS.md` tinha **dois itens numerados como 7** (o de escrita em HKLM e o de lock de Telemetria),
e as referências cruzadas em `TESTING.md`/`PROGRESS.md` apontavam ambiguamente para "item 7".
O de Telemetria foi renumerado para **7b**, com nota explicando, e a referência correspondente em
`PROGRESS.md` (Fase 8 - Ajuste) foi atualizada.

### Bloqueios

Nenhum novo. Com este item fechado, **não há mais nenhum bug de código conhecido em aberto** no
projeto — o que resta em `BLOCKERS.md` são limitações de ambiente/sistema operacional (itens 4, 13,
15) e itens de validação manual pendentes da Fase 16.

## 2026-12-11 — [RAM] Os 4 comandos "Empty" do RAMMap no painel, RAM livre real e Modo Pré-Jogo

Sessão sem Administrador (máquina do trabalho). Tudo o que exige elevação ficou num roteiro para
rodar em casa: `docs/roteiro-testes-elevados.md`.

### O que mudou

- **Os 4 comandos do RAMMap na interface.** `MemoryCleaner` tinha os 4 desde a Fase 10, mas o painel
  só usava `purgeStandbyList`. Agora há um botão para cada um: Empty Standby List, Empty Working Sets,
  Empty Modified Page List e Empty Priority 0 Standby List. Os 4 usam o mesmo fluxo (confirmação →
  roda em thread de fundo → antes/depois) e ficam todos desabilitados enquanto um deles roda.
- **🎮 Modo Pré-Jogo** (`MemoryCleaner.preGameCleanup()`): botão em destaque que roda Working Sets →
  Modified → Standby, nessa ordem. Working Sets empurra memória dos processos para as listas Modified
  e Standby, então essas precisam ser esvaziadas depois para a RAM sair como livre. Para no primeiro
  passo que falhar e devolve o erro desse passo. Cada passo continua registrado no histórico
  separadamente (3 linhas `memory_cleanup` por uso). O nome é "pré-jogo" para não confundir com o
  item "Modo de Jogo" (Game Mode do Windows) que já existe no Diagnóstico.
- **Bug corrigido: o antes/depois quase não mudava.** O painel mostrava `GlobalMemory.getAvailable()`
  do OSHI, que é a memória *disponível*: para o Windows, ela já inclui a standby list. Esvaziar o
  standby só move páginas de "standby" para "free", as duas dentro de "disponível", então a diferença
  mostrada ficava perto de zero mesmo com a limpeza funcionando. Agora é usado
  `MemoryCleaner.freeMemoryBytes()`, que lê o contador PDH `\Memory\Free & Zero Page List Bytes` (o
  mesmo "Free" do RAMMap, sem exigir Administrador). Se a leitura falhar, devolve -1, e a tela avisa
  em vez de mostrar um número errado.
- **Autoteste da Fase 16 cobre os 5.** A seção 3 do `Fase16ValidationRunner` testava só
  `purgeStandbyList` e media com o `getAvailable()`. Agora roda os 4 comandos e o Modo Pré-Jogo, cada
  um como um item do relatório, medindo com `freeMemoryBytes()`. O check de histórico passou de
  "existe alguma linha `memory_cleanup`" para "os 4 comandos aparecem no histórico". O item visual de
  comparação passou a ser contra o RAMMap, não o Gerenciador de Tarefas, já que o Gerenciador também
  mostra a memória "disponível".
- **`scripts/jpackage-build.bat`:** `call mvnw.cmd` → `call .\mvnw.cmd`. Sem o `.\`, o script falha
  quando `NoDefaultCurrentDirectoryInExePath` está definido, porque o `cmd` deixa de procurar programas
  na pasta atual. Era o caso deste ambiente.
- README atualizado (descrição do painel e contagem de testes).

### Testes e build

- `./mvnw.cmd test`: **99/99 passando** (98 anteriores + `MemoryCleanerFreeMemoryTest`, que lê o
  contador PDH real e confere que o valor é positivo e menor que a RAM total).
- `scripts\jpackage-build.bat`: gera `target\dist\NitroBoost\NitroBoost.exe` (154 MB com a JVM
  embutida). O `.exe` abriu e ficou rodando 10 s sem cair. A janela não foi conferida visualmente.
- **Não testado:** os 4 comandos e o Modo Pré-Jogo de verdade, porque precisam de Administrador.
  Sem testes de unidade para `preGameCleanup()`, porque o resultado depende da elevação. Ele é coberto
  pelo autoteste.

### Próximo passo

Rodar `docs/roteiro-testes-elevados.md` numa sessão elevada (PC de casa) e registrar o resultado em
`TESTING.md` como "Rodada 3".

## 2026-12-11 — [RAM] Itens "fica para depois" da banca de revisão

Os itens que o Chefe deixou para depois em `docs/revisoes/2026-12-11-banca-5-chefe.md`, todos feitos.
Sessão sem Administrador.

- **Resultado no painel:** se a RAM livre não sobe (Working Sets e Modified mandam a memória para o
  Standby, não para a lista livre), a mensagem sai em estilo neutro, não em verde, e explica que é para
  usar o Modo Pré-Jogo ou Esvaziar Standby. Quando a leitura da RAM falha, a mensagem diz que a limpeza
  foi feita e que só o antes/depois ficou indisponível.
- **Mensagens de erro com "o que fazer":** a falta de privilégio diz como abrir como Administrador
  (`run-as-admin.bat` ou clique direito → "Executar como administrador"). NTSTATUS conhecidos ganham
  explicação (`MemoryCleaner.ntStatusHint`): 0xc0000061/0xc0000022 = sem privilégio, 0xc0000003/0xc0000002
  = não suportado nesta versão do Windows.
- **Textos:** botões em português ("ESVAZIAR STANDBY", "ESVAZIAR WORKING SETS", "ESVAZIAR MODIFIED",
  "ESVAZIAR STANDBY (PRIORIDADE 0)"); a confirmação mantém o nome do RAMMap ("Empty Standby List"...).
  "Comandos individuais" agora diz que são opcionais e que o Modo Pré-Jogo já roda os três principais.
  "Modo Pré-Jogo" acentuado em todo lugar da tela.
- **Thread de limpeza:** se o comando lançar exceção, vira uma falha na tela e os botões voltam (antes
  ficariam desabilitados para sempre).
- **Autoteste (Fase 16):** o check de histórico conta só limpezas **com sucesso** e só linhas gravadas
  depois do início da seção de RAM (filtro por id, não mais "as 10 mais recentes"). Sem Administrador,
  esse item agora sai FALHOU (antes passava porque as falhas também eram gravadas).
- Nomes de comando do histórico viraram constantes públicas em `MemoryCleaner`, usadas pelo autoteste.
- Roteiro de testes elevados: termos explicados, link do RAMMap, linha solta corrigida, botões renomeados.

### Testes

- `./mvnw.cmd test`: **105/105 passando**. Novos: `MemoryCleanerPreGameTest` (sem Administrador o
  Modo Pré-Jogo para no 1º passo, grava só 1 linha no histórico e a mensagem cita o `run-as-admin.bat`;
  pulado quando elevado, para não limpar a RAM de verdade) e `Fase16RamCheckTest` (status dos itens de
  RAM e do check de histórico, sem rodar limpeza nenhuma).
- **Não testado:** a tela (precisa abrir o app) e os comandos com Administrador: estão no roteiro.
