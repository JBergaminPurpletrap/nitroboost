# Banca 4 - Testador (2026-12-11)

Escopo: `git diff 84f3cb4..HEAD`. Máquina sem Administrador.

## Resultados rodados
- `.\mvnw.cmd test`: 99 testes, 0 falhas, 0 erros, 0 pulados (BUILD SUCCESS, 31 s). Soma dos `target/surefire-reports/*.txt` também 99/0/0/0.
- `-Dtest=MemoryCleanerFreeMemoryTest`: 1/1 passou (13 s, a maior parte é o OSHI `SystemInfo`).
- `MemoryCleaner.freeMemoryBytes()` x Windows (teste JUnit temporário, já apagado; `git status` limpo):
  - Get-Counter antes: 7.417.856 B (7,1 MB); método: 209.862.656 B (200 MB); Get-Counter depois: 284.823.552 B (272 MB).
  - O contador varia de 7 MB a 285 MB em ~20 s (o Maven rodando mexe na RAM), então a diferença exata NÃO é mensurável. O valor do método está entre as duas leituras do Windows e na mesma ordem de grandeza: leitura plausível, sem prova de igualdade fina.
  - Observação: neste Windows (pt-BR) `Get-Counter '\Memory\...'` falha ("objeto não encontrado"); o nome local é `\Memória\Bytes da Lista de Páginas Livre e Zero`. O código usa `PdhAddEnglishCounter`, que funciona, mas quem rodar o comando do roteiro/instrução em PowerShell pt-BR precisa do nome local.

## Achados
(sem CRÍTICO nem ALTO)

### MÉDIO-1: caminhos novos sem teste, mas só 1 deles precisa de Administrador
| Item | Cobertura | Testável sem Admin? |
|---|---|---|
| `preGameCleanup()` parar no 1º passo (MemoryCleaner.java:99-111) | nenhuma | Parcial. Sem Admin o `enablePrivilege` falha e `emptyWorkingSets` retorna `success=false`, então dá para afirmar que devolve essa falha e a mensagem do passo 1 (e que não chama os outros, via spy/refactor). O caminho feliz (3 passos + mensagem final) exige Admin ou injetar os passos. |
| `freeMemoryBytes()` | 1 teste (>0 e <= total) | Sim, já testado. Não cobre o retorno -1 (falha do PDH). |
| `checkRamCleanupHistory` (Fase16ValidationRunner, trecho `recorded.containsAll(expected)`) | nenhuma | Sim: é lógica pura sobre `ActionHistoryRepository`; dá para semear linhas `memory_cleanup` num banco temporário e conferir. |
| `ramCheck` (Fase16ValidationRunner) | nenhuma | Sim, com `Supplier` fake retornando sucesso/falha. |
| UI `DashboardView` (`onCleanRamClicked`, desabilitar botões, texto antes/depois) | nenhuma | Não em teste automatizado (JavaFX, e o `javafx:run` trava este ambiente); verificação manual. A lógica de texto (-1 / antes-depois) poderia ser extraída para função estática testável. |

### BAIXO-1: `ramCheck` com -1 mostra "-0.0 MB"
Fase16ValidationRunner (`ramCheck`): `freeBefore / 1024.0 / 1024.0` com -1 vira `-0.0 MB` nos detalhes, e o resultado fica PASSOU se o comando passou. Confirmado só por leitura do código (formato `%.1f`), NÃO executado. Diferente da UI, que trata -1 com mensagem própria ("nao foi possivel ler a RAM livre"). O validador deveria sinalizar a leitura inválida.

### BAIXO-2: teste novo depende de OSHI e do contador real
`MemoryCleanerFreeMemoryTest` instancia `SystemInfo` (13 s) e depende do PDH do host. Pode falhar em CI/Windows sem o contador. NÃO CONFIRMADO em outro ambiente.

## NÃO CONFIRMADO
- Efeito real das limpezas e dos números antes/depois (exige Administrador e foi proibido chamar).
- `scripts/jpackage-build.bat` (proibido rodar).
- Comportamento visual da UI.
