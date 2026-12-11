# Banca 3 - Programador senior (720af1f..812535c)

Resultado: nenhum CRITICO ou ALTO. 2 MEDIOS, 4 BAIXOS. Tudo abaixo foi confirmado lendo o codigo (nada foi executado).

## O que esta correto
- `switch` de `ntStatusHint` (MemoryCleaner.java:192-200): literais `0xC0000061` etc. sao `int` negativos validos em Java; `NtSetSystemInformation` devolve `int` (MemoryCleaner.java:75), entao compila e casa. Os valores NTSTATUS (PRIVILEGE_NOT_HELD, ACCESS_DENIED, INVALID_INFO_CLASS, NOT_IMPLEMENTED) conferem.
- Filtro `h.id() > afterId` (Fase16ValidationRunner.java ~ramHistoryResult): `id` e crescente; `findRecent` ordena por `performed_at DESC, id DESC` (ActionHistoryRepository.java:87) e `performed_at` e `datetime('now')` (schema.sql:57), monotonico na pratica. 200 linhas cobrem folgado as ~7 que a secao grava. `findRecent(1)` devolve a maior id enquanto o relogio nao voltar.
- Tamanho/ordem dos campos de `HistoryEntry` nos testes bate com o `record` (ActionHistoryRepository.java:22) e com `recordHistoryQuiet` (MemoryCleaner.java:254).
- Constantes de nome: `grep` nao acha mais os literais `"MemoryPurgeStandbyList"`/`"MemoryEmptyWorkingSets"` fora de MemoryCleaner.java. Duplicacao resolvida.
- Estado do label: `showCleanRamResult` remove `text-danger/text-success` antes de decidir (DashboardView.java:238) e o clique tambem limpa (linha 212). O caso neutro fica so com `text-secondary` (linha 166). Sem classe residual entre cliques.
- `catch Throwable` na thread (DashboardView.java:218-224): evita botoes presos desabilitados. `runCommand` ja nunca lanca, entao e rede de seguranca redundante, mas inofensiva.

## Achados

### MEDIO 1 - Mensagem "RAM livre nao subiu" mente para Standby/Priority 0
DashboardView.java:249-255. O limiar `afterMb - beforeMb < 1` e aplicado a qualquer comando. Se o usuario clica "Esvaziar Standby" (ou Prioridade 0) com a standby ja pequena, ou se outro processo consome RAM no meio, o texto diz que "a memoria foi para o cache (Standby)" e manda usar "Esvaziar Standby" ou o Modo Pre-Jogo, o que o usuario acabou de fazer. Tambem aparece depois do proprio Modo Pre-Jogo. Os textos so sao verdadeiros para Working Sets/Modified. Sugestao: mensagem generica ("a RAM livre nao subiu") ou escolher o texto pelo comando.
Sobre o limiar em si: 1 MB e ruido pequeno para a RAM livre (varia varios MB sozinha); aceitavel, mas queda grande tambem cai no ramo neutro com a explicacao errada.

### MEDIO 2 - `lastHistoryId()` devolve 0 em erro e o teste de historico passa a aceitar rodadas antigas
Fase16ValidationRunner.java (lastHistoryId, `catch SQLException -> return 0`). Com 0, `ramHistoryResult` considera todo o historico e pode dar PASSOU por linhas de execucoes anteriores, exatamente o que o filtro por id queria evitar. O comentario admite ("ai a checagem considera tudo"), mas e a direcao insegura para um autoteste. Sugestao: em erro, `Long.MAX_VALUE`/sinalizar FALHOU ou "requer confirmacao".

### BAIXO 1 - Teste de historico fraco por causa do Modo Pre-Jogo
`ramHistoryResult` exige 4 nomes com sucesso, mas o Modo Pre-Jogo (rodado antes da checagem, MemoryCleaner.java:109-122) grava 3 deles (WorkingSets, Modified, Standby). So `PurgeLowPriorityStandbyList` depende de um comando individual. Se os 3 comandos individuais nao gravassem historico, o item ainda passaria. Os proprios `ramCheck` ja pegam falha do comando, entao o risco e baixo.

### BAIXO 2 - `Fase16RamCheckTest.ramCheckPassaQuandoOComandoFuncionaEARamELida` e fragil
Depende do contador PDH real (Fase16ValidationRunner.ramCheckResult chama `MemoryCleaner.freeMemoryBytes()` duas vezes, MemoryCleaner.java:134). Se o PDH falhar na maquina de CI/sem contador em ingles, o status e REQUER_CONFIRMACAO_VISUAL e o teste quebra. O comentario do teste admite a dependencia; mesma fragilidade de MemoryCleanerFreeMemoryTest. Alternativa: injetar leitor de RAM (ou `assumeTrue(MemoryCleaner.freeMemoryBytes() > 0)`).

### BAIXO 3 - Lacunas de teste
- `ntStatusHint` (package-private, feito para ser testado) nao tem teste: nenhum dos 4 NTSTATUS nem o `default`.
- Logica de cor/texto do `showCleanRamResult` sem teste (e dificil: depende de JavaFX), inclusive o limiar.
- `ramHistoryResult`: sem teste da fronteira `id == afterId` (deve ser ignorado) e de linhas de outro `actionType`.
- `MemoryCleanerPreGameTest` assume que sem elevacao `enablePrivilege` falha ("privilegio negado antes de qualquer chamada nativa"). NAO CONFIRMADO: nao li `enablePrivilege` por inteiro nem rodei o teste; se `AdjustTokenPrivileges` devolver sucesso com ERROR_NOT_ALL_ASSIGNED sem ser tratado, o teste nao reflete o que diz.

### BAIXO 4 - Comentarios/textos
- DashboardView.java ~178: texto "Comandos individuais (opcionais: o Modo Pre-Jogo ja roda Working Sets, Modified e Standby...)" nao menciona que Prioridade 0 e redundante com Standby; ok, so observacao. Nada que minta.
- Comentario "o autoteste da Fase 16 procura por eles" (MemoryCleaner.java, constantes) esta correto.
- `Erro inesperado ... + t` (DashboardView) usa `toString` enquanto MemoryCleaner usa `getMessage()` (pode ser null); inconsistencia pequena.
