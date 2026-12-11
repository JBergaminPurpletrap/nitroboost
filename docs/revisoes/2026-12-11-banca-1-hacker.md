# Banca 1 - Hacker (seguranca) - 84f3cb4..HEAD

Contagem: CRITICO 0 | ALTO 0 | MEDIO 0 | BAIXO 3

## BAIXO
1. Privilegios nunca revertidos. MemoryCleaner.java:186-221 (enablePrivilege) habilita SeProfileSingleProcessPrivilege e SeIncreaseQuotaPrivilege com SE_PRIVILEGE_ENABLED no token do processo e nao desabilita depois (nem usa SE_PRIVILEGE_REMOVED). Ficam ativos ate o fim do processo. Ja era assim antes do diff; preGameCleanup (l.99-109) so aumenta a frequencia de chamadas (3 passos = 6 AdjustTokenPrivileges). Impacto pratico baixo: o processo ja e Administrador, e o privilegio so serve a NtSetSystemInformation.
2. Mensagem de excecao gravada no historico. MemoryCleaner.java:173 e 232-233: t.getMessage() de Throwable vai para actions_history.error_message e para a UI. Pode vazar caminho/detalhe interno, mas nao ha segredo envolvido. SQL e parametrizado (ActionHistoryRepository.java:41-45, 70-73, 86-90), sem injecao.
3. freeMemoryBytes (MemoryCleaner.java:128-144): checa CStatus > 1 mas CStatus negativo (erro PDH como 0x800007D1 e int negativo se lido com sinal) passaria como valido. NAO CONFIRMADO: depende do tipo de PDH_RAW_COUNTER.CStatus no JNA (nao abri a fonte do jar). Pior caso: numero errado na tela, sem risco de memoria. Handles: query e fechada no finally (l.139-141), counter e liberado junto com a query; sem vazamento.

## Verificado sem achado
- JNA NtSetSystemInformation (l.160-161): IntByReference de 4 bytes, length Integer.BYTES, correto. Token fechado no finally (l.218-220). Retorno de AdjustTokenPrivileges + ERROR_NOT_ALL_ASSIGNED tratado.
- preGameCleanup para no primeiro erro; cada passo grava historico. Nao grava dado sensivel (so nome do comando e sucesso/erro).
- Fase16ValidationRunner: so compara nomes de comandos; nenhum segredo nem dado pessoal no relatorio (apenas MB livres e mensagens).
- scripts/jpackage-build.bat: mudanca unica `call mvnw.cmd` -> `call .\mvnw.cmd`, que na verdade reduz risco (nao resolve mvnw.cmd pelo PATH). Ja faz `cd /d "%~dp0.."`, caminhos entre aspas, sem variaveis de entrada do usuario. `jpackage` vem do PATH (pre-existente, fora do diff): quem controla o PATH pode trocar o binario; risco aceitavel para script de build local.
- Sem segredos/credenciais no diff (grep por password/token/secret/api key sem resultado; "token" so aparece como token de processo no codigo existente).
- DashboardView: strings fixas, sem entrada do usuario indo para comando; botoes desabilitados durante a execucao (evita chamadas concorrentes).
