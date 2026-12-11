# Banca 1 - Hacker (720af1f..812535c)

Foco: seguranca. Nada CRITICO ou ALTO encontrado. Nao rodei o app nem os comandos de RAM.

## Achados

1. **MEDIO - guarda do teste falha "aberta" se a checagem de elevacao falhar.**
   `MemoryCleanerPreGameTest.java:25` usa `assumeFalse(ElevationChecker.isElevated())`. `ElevationChecker.java:22-28` devolve `false` quando OSHI lanca excecao (comentario: "assume nao elevado"). Se a consulta falhar numa maquina que e Administrador, o teste NAO e pulado e chama `preGameCleanup()` de verdade (`MemoryCleaner.java:162-172`: NtSetSystemInformation real, os 3 passos). Em condicao normal a protecao basta (sem elevacao, `enablePrivilege` falha antes de qualquer chamada nativa, linhas 162-168, e o teste comprova so 1 linha no historico), mas o fallback do `isElevated` e a direcao errada para uma guarda de teste.
   Sugestao: no teste, tratar "nao deu para determinar" como pular (ex.: guarda propria que usa `OperatingSystem.isElevated()` e pula em excecao), ou so rodar sob uma propriedade explicita (`-Dnitroboost.destructive=true` desligada por padrao).

2. **BAIXO - o teste depende de o token nao ter os privilegios.**
   Um processo nao-elevado com `SeProfileSingleProcessPrivilege` e `SeIncreaseQuotaPrivilege` (conta de servico/CI) passaria por `enablePrivilege` (`MemoryCleaner.java:208-243`) e executaria a limpeza real, mesmo com `isElevated()==false`. NAO CONFIRMADO que exista esse cenario aqui; so e plausivel em CI. O teste afirma `history.size()==1` e falharia, mas depois de rodar o 1o passo.
   Sugestao: mesma do item 1 (propriedade explicita).

3. **BAIXO - mensagens de erro com detalhes internos vao para a UI e para o historico.**
   `MemoryCleaner.java:184` (`t.getMessage()`), `DashboardView.java:224` ( `"Erro inesperado ao limpar a RAM: " + t`, inclui nome da classe) e `MemoryCleaner.java:254-255` grava `result.message()` em `actions_history.error_message`. Conteudo: codigos de erro Win32/NTSTATUS e nomes de privilegio, nada de segredo ou caminho de usuario. App local, sem exposicao remota; risco so cosmetico. Sugestao: nenhuma obrigatoria; opcionalmente nao exibir `t` inteiro ao usuario.

4. **BAIXO - privilegios ficam habilitados no token do processo.**
   `MemoryCleaner.java:208-243` habilita `SeProfileSingleProcessPrivilege`/`SeIncreaseQuotaPrivilege` e nunca desabilita. Ja existia antes do diff (nao e regressao deste commit). Sugestao: desabilitar no `finally` apos `NtSetSystemInformation`, se quiser minimo privilegio.

## Verificado sem problema

- Chamadas nativas: o diff nao altera JNA nem o token; so troca nomes por constantes (`MemoryCleaner.java:54-57`) e adiciona `ntStatusHint` (switch puro sobre `int`, sem I/O). `commandValue` vem de constantes internas, sem entrada do usuario.
- Injecao: `record(...)` (`MemoryCleaner.java:254`) usa o repositorio existente; nenhuma concatenacao de SQL ou shell no diff. `RUN_AS_ADMIN_HINT` e texto fixo; `run-as-admin.bat` existe na raiz.
- Historico: so grava nome do comando fixo, tipo, sucesso e mensagem; sem dados pessoais. O autoteste (`Fase16ValidationRunner.ramHistoryResult`) apenas le e filtra por `id > afterId` e `success`; falha em `lastHistoryId` retorna 0 (considera tudo, pode dar falso PASSOU com linhas antigas bem-sucedidas, impacto so de confiabilidade do relatorio, nao de seguranca).
- Relatorio do autoteste: `ramCheckResult` inclui MB de RAM livre e `cleanupResult.message()`; sem segredos.
- Segredos no diff: grep por password/senha/token/secret/api key/C:\Users nas docs do diff sem resultado; codigo sem credenciais.
- `Fase16RamCheckTest` nao chama nenhum comando real (usa lambdas); so le o contador PDH (somente leitura, sem Administrador).
- Testes nao executados por mim (so leitura de codigo).
