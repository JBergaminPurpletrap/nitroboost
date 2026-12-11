# Banca 4 - Testador (720af1f..812535c)

## Resultado real dos testes
`.\mvnw.cmd test` (nesta máquina, sem Administrador): **Tests run: 105, Failures: 0, Errors: 0, Skipped: 0 - BUILD SUCCESS** (33 s).
- `MemoryCleanerPreGameTest`: 1 teste, **rodou** (1,1 s, skipped=0; XML em target/surefire-reports). Passou.
- `Fase16RamCheckTest`: 5 testes, **rodaram** (skipped=0). Passaram.
- `MemoryCleanerFreeMemoryTest`: 1 teste, 13,4 s (lê contador PDH real).

## Docs x realidade
- "105/105" em docs/PROGRESS.md e no roteiro: **confere** (sem Administrador, 0 pulados).
- "Elevado, 1 teste pulado": **NÃO CONFIRMADO** (não rodei elevado). O código confere: `assumeFalse(ElevationChecker.isElevated(), ...)` em MemoryCleanerPreGameTest.java. É o único `assume*` que vi nos testes novos; não varri os demais.
- Detalhe: se elevado, a contagem vira "105 rodados, 1 pulado" (104 passam); o texto "105/105" ao lado de "1 pulado" é ambíguo. BAIXO.

## Cobertura que falta
- **MÉDIO** `showCleanRamResult` (DashboardView.java:234): as 4 ramificações (falha / leitura -1 / ganho < 1 MB neutro / sucesso verde) e a classe CSS de cor não têm teste. Nada confirmado em execução. Dá para testar sem Administrador se a decisão (texto + estilo) for extraída para um método estático puro, recebendo `result, freeBefore, freeAfter`. Hoje depende de nós JavaFX, então só com toolkit.
- **MÉDIO** `catch (Throwable)` da thread (DashboardView.java:222): sem teste. Também exige extração (ex.: um método que envolve `command.get()`), e daí testa com um Supplier que lança, sem Administrador.
- **BAIXO** `ntStatusHint` (MemoryCleaner.java:192): é package-private e estático, então **testável sem Administrador** de forma trivial (switch puro com 0xC0000061, 0xC0000022, 0xC0000003/2 e default). Nenhum teste o chama (busca por nome nos testes novos: não aparece).
- **BAIXO** `lastHistoryId` / ids no autoteste: `ramHistoryResult` é coberto por 3 testes com dados sintéticos (Fase16RamCheckTest). A captura real de `lastHistoryId` antes da execução não é testada. NÃO CONFIRMADO além disso.
- **BAIXO** `preGameCleanup` ramo de "interrompido no meio" (passo 2 ou 3 falhando) e ramo de sucesso: não cobertos. Exigem Administrador ou injeção do comando; o teste atual só prova o 1º passo falhando.

## Fragilidade / dependência de ambiente
- **MÉDIO** `MemoryCleanerPreGameTest` assume que "não elevado" implica falha no 1º passo. Se o app rodar sem elevação mas o privilégio estiver concedido por outro meio, ou `ElevationChecker` errar, o teste chamaria a limpeza real. Também exige que a mensagem contenha "run-as-admin.bat" (acoplado ao texto de `RUN_AS_ADMIN_HINT`) e `findRecent(10)` com 1 entrada (usa um banco temporário, isso está certo).
- **BAIXO** `ramCheckPassaQuandoOComandoFuncionaEARamELida` depende do contador PDH real do Windows (admite no próprio comentário); falha em ambiente sem PDH/CI não-Windows. Não pula, falha.
- **BAIXO** Em máquina elevada (CI com admin, por exemplo) o teste de pré-jogo é pulado, então nessa máquina a cobertura de `preGameCleanup` é zero.
- Observação: no console do PowerShell apareceu texto com acentos quebrados ("SÃ³ nÃ£o") em strings do DashboardView.java; provavelmente só leitura em codificação errada do PowerShell 5.1. NÃO CONFIRMADO se o arquivo está de fato com mojibake.
- docs/revisoes contém r2-banca-1 e r2-banca-3 ainda não rastreados (git status), só informativo.
