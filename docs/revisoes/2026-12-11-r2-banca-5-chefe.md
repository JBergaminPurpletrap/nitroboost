# Banca 5 - Chefe (720af1f..812535c)

Veredito: APROVADO COM RESSALVAS. Nenhum critico. O unico ALTO (Usuario 2) foi rebaixado para MEDIO:
a mensagem ja oferece uma alternativa que funciona (clique direito no NitroBoost.exe). Testes: 105/105
sem Administrador (Testador).

## Corrigir antes
1. core/MemoryCleaner.java:60-61 (Usuario ALTO-1, rebaixado) - CONFIRMADO: `run-as-admin.bat` fica na
   raiz do repo e nao vai junto com `target\dist\NitroBoost` (jpackage-build.bat:51/66). A mensagem do
   app deve comecar pelo clique direito no NitroBoost.exe e citar o .bat so para quem roda pelo projeto.
2. ui/DashboardView.java:249-254 (Senior MEDIO-1 + Usuario MEDIO-1) - CONFIRMADO: o texto "foi para o
   cache, use o Modo Pre-Jogo ou Esvaziar Standby" aparece tambem depois do proprio Pre-Jogo/Standby,
   mandando repetir o que acabou de fazer. Explicacao do cache so para Working Sets/Modified; nos
   outros, texto generico.
3. validation/Fase16ValidationRunner.java (lastHistoryId) (Senior MEDIO-2 + Hacker) - CONFIRMADO: 0 em
   erro faz a checagem aceitar linhas de rodadas antigas (falso PASSOU). Em erro, devolver
   Long.MAX_VALUE (nada conta, sai FALHOU).
4. MemoryCleanerPreGameTest.java:25 (Hacker MEDIO-1 + Testador) - CONFIRMADO: ElevationChecker devolve
   false quando o OSHI falha, entao a guarda "falha aberta" e o teste rodaria a limpeza real numa
   maquina elevada. Usar a consulta do OSHI direto: se lancar, o teste da erro em vez de limpar.
5. ui/DashboardView.java:206-207 (Usuario MEDIO-3, parte) - CONFIRMADO: dialogo de confirmacao ainda
   sem acento ("E seguro", "e temporario", "rele"); era parte do item de acentuacao da rodada anterior.

## Fica para depois
- Usuario MEDIO-2: mensagens de erro longas (erro tecnico + dica no mesmo rotulo); "anote o codigo no
  relatorio de testes" e frase de desenvolvedor.
- Usuario MEDIO-3 (parte): titulo do dialogo com o nome do RAMMap em ingles (decisao consciente,
  comentada em DashboardView:149).
- Usuario MEDIO-4: Working Sets/Modified/Standby sem tooltip no painel; rotulo "Comandos individuais" longo.
- Testador MEDIO: ramos de cor/texto de showCleanRamResult e o catch da thread sem teste (exige extrair
  a decisao para metodo puro).
- BAIXOs: ntStatusHint sem teste; Fase16RamCheckTest depende do PDH real; preGameCleanup sem cobertura
  quando elevado; privilegios nunca desabilitados (pre-existente); getMessage vs toString; "105/105"
  ambiguo quando elevado (105 com 1 pulado); contraste do texto neutro (#7A7A7A).

## Descartado
- Hacker BAIXO-2 (token nao elevado com os privilegios): coberto pela mesma guarda do item 4 so em
  parte, mas cenario nao confirmado em nenhuma maquina do projeto.
- Testador "acentos quebrados no PowerShell": leitura em codificacao errada; o arquivo e UTF-8 e
  compila.
