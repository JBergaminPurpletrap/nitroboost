# Banca 5 - Chefe (84f3cb4..HEAD)

Veredito: APROVADO COM RESSALVAS. Nenhum critico/alto real; 3 correcoes pequenas antes de subir.
(Os 3 ALTO do Usuario confuso sao texto/UX, rebaixados para "depois", exceto o item 3 abaixo.)

## Corrigir antes
1. core/MemoryCleaner.java:135 - CONFIRMADO (CStatus e int; PDH_CSTATUS_NO_OBJECT 0xC0000BB8 e negativo, `> 1` deixa passar o erro e a UI mostraria "0 MB"). Correcao: `raw.CStatus != 0 && raw.CStatus != 1`.
2. validation/Fase16ValidationRunner.java:394-399 (ramCheck) - CONFIRMADO (Testador + Senior): leitura -1 vira "-0.0 MB" e o item sai PASSOU, escondendo falha de leitura. Correcao: se freeBefore<0 || freeAfter<0, status REQUER_CONFIRMACAO_VISUAL (ou FALHOU) e escrever "indisponivel" no lugar do numero.
3. core/MemoryCleaner.java:107-109 - CONFIRMADO (Usuario 3 / Senior BAIXO-3): se o pre-jogo falha no passo 2 ou 3, o usuario ve so "Comando 'X'..." e nao sabe que os passos anteriores ja rodaram. Correcao: no ramo de falha devolver `new MemoryCleanupResult(false, "Modo pre-jogo interrompido (passos anteriores ja foram feitos). " + result.message())`.

## Fica para depois
- Hacker 1/2/3: privilegios nunca revertidos e getMessage no historico: BAIXO, processo ja e Admin, sem segredo. O 3 virou o item 1 acima.
- ui/DashboardView.java:234 - delta negativo ("-12 MB") em verde parece que piorou (Working Sets/Modified nao sobem o Free); avisar no texto do botao ou usar texto neutro.
- ui/DashboardView.java:231-232 - "nao foi possivel ler a RAM livre" em verde, sem dizer que a limpeza funcionou.
- core/MemoryCleaner.java:156-158 - dizer COMO abrir como Administrador (run-as-admin.bat/clique direito).
- core/MemoryCleaner.java:165-166 - NTSTATUS cru, sem "o que fazer".
- ui/DashboardView.java:143-175 - botoes "EMPTY ..." em ingles e "Comandos individuais" sem dizer que sao opcionais e que o Modo Pre-Jogo ja faz tudo; mistura de acento (PRE-JOGO x "pre-jogo").
- ui/DashboardView.java:212-217 - sem try/finally, botoes ficam travados se a thread lancar (hoje MemoryCleaner captura Throwable: so risco latente).
- Fase16ValidationRunner.java:406-411 - checkRamCleanupHistory nao filtra success; janela findRecent(10) fragil se alguem somar um ramCheck.
- Nomes de comando duplicados em MemoryCleaner/Fase16/DashboardView: constantes so se for mexer ali de novo.
- Testes: so caminho feliz de freeMemoryBytes; sem teste de preGameCleanup parando no 1o erro, nem de ramCheck/checkRamCleanupHistory; teste depende do PDH do host (Windows).
- roteiro-testes-elevados.md: linha 50 solta, pressupoe RAMMap instalado, termos sem explicacao; comando Get-Counter do roteiro falha em pt-BR (usar nome local).

## Descartado
- Hacker "NAO CONFIRMADO" do CStatus: confirmado (item 1). Usuario 7 (reentrada por Enter): descartado, botoes desabilitados e dialogo modal (Senior). jpackage-build.bat: sem problema.
