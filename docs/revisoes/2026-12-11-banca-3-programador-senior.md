# Banca 3 - Programador sênior (84f3cb4..HEAD)

Foco: correção e manutenção. Só itens confirmados no código.

## API PDH (OK)
Assinaturas conferidas com `javap` no jna-platform 5.19.1: PdhOpenQuery(String, DWORD_PTR, HANDLEByReference), PdhAddEnglishCounter, PdhCollectQueryData, PdhGetRawCounterValue(HANDLE, DWORDByReference, PDH_RAW_COUNTER) e PdhCloseQuery existem como usadas. `CStatus` é int e `FirstValue` é long. CStatus 0/1 como válido e o close no finally estão corretos (MemoryCleaner.java:125-144). Para um contador LARGE_RAWCOUNT, uma coleta só basta. Que o contador "Free & Zero Page List Bytes" exista no Windows 11: NÃO CONFIRMADO (não rodei), o teste real cobre.

## Achados

### MÉDIO-1. -1 vira "-0.0 MB" e o check passa mesmo sem leitura
Fase16ValidationRunner.java:~392-400 (ramCheck): freeBefore/freeAfter = -1 são formatados com `/1024.0/1024.0`, o que dá "antes: -0.0 MB | depois: -0.0 MB". O status depende só de `cleanupResult.success()`, então o relatório diz PASSOU com números inválidos. DashboardView.java:231 trata o -1, mas o runner não repete o tratamento. Correção: se qualquer um for <0, escrever "indisponível" (e talvez marcar REQUER_CONFIRMACAO_VISUAL).

### BAIXO-1. checkRamCleanupHistory não filtra `success` e aceita linhas antigas
Fase16ValidationRunner.java:406-411. Filtra só actionType e itemName. runCommand (MemoryCleaner.java:176) grava a linha mesmo na falha, então o check pode passar com comandos que falharam (o ramCheck correspondente já daria FALHOU, mas o check de histórico fica enganoso). Se recordHistoryQuiet falhar (MemoryCleaner.java:234, só loga), as linhas de uma execução anterior dentro das últimas 10 podem fazer o check passar. Premissa do `findRecent(10)`: no caminho feliz são 4+3=7 linhas e nada mais grava entre elas (ordem `performed_at DESC, id DESC`, ActionHistoryRepository.java:87), então a janela cobre. Se o pré-jogo parar no 1º passo, grava 1 linha, e o `containsAll` dos 4 nomes ainda vale porque vêm dos 4 ramCheck anteriores. A premissa é correta, mas frágil: o comentário "7 linhas" quebra se alguém adicionar um ramCheck.

### BAIXO-2. Botões ficam travados se a thread de limpeza lançar
DashboardView.java:212-217. Não há try/finally em volta de `command.get()`; se estourar RuntimeException, `showCleanRamResult` nunca roda e os 4+1 botões ficam desabilitados e o spinner fica visível. Hoje MemoryCleaner captura Throwable (MemoryCleaner.java:169) e freeMemoryBytes também, então é só risco latente.

### BAIXO-3. Mensagem de falha do pré-jogo não diz qual passo falhou
MemoryCleaner.java:99-110 devolve o resultado do passo que falhou. A mensagem de falha de privilégio (MemoryCleaner.java:156) não cita o comando. O usuário clica em "Pré-Jogo" e vê "Falha: Nao foi possivel habilitar um privilegio..." sem saber o passo. A parada no 1º erro faz sentido (os passos exigem o mesmo privilégio).

### BAIXO-4. Duplicação de nomes de comando e rótulos
Os nomes "MemoryPurgeStandbyList" etc. estão literais em MemoryCleaner.java:77-91, em Fase16ValidationRunner.java:409-410 e nos rótulos de DashboardView.java:150-160 / Fase16:123-127. Mudar um quebra o check de histórico sem erro de compilação. Constantes públicas em MemoryCleaner resolveriam.

### BAIXO-5. Teste só cobre o caminho feliz e depende do Windows
MemoryCleanerFreeMemoryTest.java:12-16: `free > 0` e `free <= total` são valores que o código realmente gera, sem teste do -1 nem do preGame. Quebra em ambiente sem PDH (CI não-Windows). Aceitável pelo padrão do projeto (JNA real em outros testes).

### BAIXO-6. "Antes/depois" de Working Sets pode ser enganoso
O "Free" não sobe com emptyWorkingSets (a memória vai para Modified/Standby), então o delta mostrado (DashboardView.java:234) pode ser ~0 ou negativo e parecer falha. Não é bug de código, é de expectativa; o texto do botão poderia avisar.

## Itens verificados, sem problema
- Concorrência JavaFX: UI só é tocada em Platform.runLater; o duplo clique é bloqueado porque o diálogo é modal e todos os botões são desabilitados antes da thread (DashboardView.java:200-204). View descartada no meio: o runLater só atualiza nós órfãos, inofensivo. A thread é daemon.
- Removido o uso de `memory.getAvailable()` fora do poller (menos acesso concorrente ao OSHI).
- Nomes de comando e actionType "memory_cleanup" do check batem com MemoryCleaner.java:77,82,91,120.
- scripts/jpackage-build.bat: `call .\mvnw.cmd` após `cd /d "%~dp0.."` está correto.

## Contagem
CRÍTICO 0 | ALTO 0 | MÉDIO 1 | BAIXO 6
