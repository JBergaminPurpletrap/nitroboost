# Roteiro de testes com Administrador

Testes que não rodam sem elevação, para fazer no PC de casa. Está na ordem: do mais leve ao mais
pesado e do que não muda nada ao que muda o sistema. Marque `[x]` conforme for passando e anote o
que falhar na coluna de observação de `TESTING.md`.

Estado de partida (2026-12-11): compila e **105/105 testes de unidade passam**, rodados sem
Administrador. O que vem abaixo é o que esses testes não conseguem cobrir.

---

## 0. Preparar (5 min)

- [ ] JDK 21 ou mais novo instalado (`java -version`)
- [ ] `git pull` na pasta do projeto
- [ ] Abrir o PowerShell **como Administrador** (clique direito → "Executar como administrador")
- [ ] Confirmar elevação: `whoami /groups | findstr /i "S-1-5-32-544"` → tem que aparecer `Enabled`
- [ ] `.\mvnw.cmd test` → tem que dar 105/105 também nessa máquina. Elevado, 1 teste aparece como
      **pulado** (`MemoryCleanerPreGameTest`: ele só roda sem Administrador, senão limparia a RAM de verdade)
- [ ] Baixar o **RAMMap** (grátis, da Microsoft/Sysinternals):
      https://learn.microsoft.com/sysinternals/downloads/rammap → descompactar e abrir `RAMMap64.exe` como Administrador
- [ ] Abrir o app: `.\mvnw.cmd clean javafx:run`

## 1. Limpeza de RAM: os 4 botões novos (10 min) ⭐ novo

O painel agora tem os 4 comandos do menu "Empty" do RAMMap, e o antes/depois mostra a RAM
**livre** (o "Free" do RAMMap), não a "disponível" (que já contava o cache e por isso quase não mudava).

Os termos, como o RAMMap mostra (aba "Use Counts"):
- **Active**: memória que os programas estão usando agora.
- **Working Sets**: a parte da memória de cada processo que está na RAM física.
- **Modified**: páginas alteradas que ainda precisam ser gravadas em disco antes de liberar.
- **Standby**: cache. Coisas que o Windows guardou por precaução (arquivos, programas fechados).
- **Free** (+ *Zero*): RAM realmente livre. É este número que o app mostra no antes/depois.

Deixe o **RAMMap** aberto ao lado (aba "Use Counts", linhas *Active*, *Standby*, *Modified* e *Free*).
Aperte F5 nele antes e depois de cada botão.

| Botão | O que deve acontecer no RAMMap | Mensagem esperada no app | OK? | Observação |
|---|---|---|---|---|
| ESVAZIAR STANDBY | *Standby* cai para perto de zero, *Free* sobe muito | verde, `(+Z MB)` | [ ] | |
| ESVAZIAR WORKING SETS | *Active* cai, *Standby*/*Modified* sobem; *Free* quase não muda | neutra (sem verde), "A RAM livre não subiu..." | [ ] | |
| ESVAZIAR MODIFIED | *Modified* cai para perto de zero, *Standby* sobe | neutra (sem verde), "A RAM livre não subiu..." | [ ] | |
| ESVAZIAR STANDBY (PRIORIDADE 0) | Só a prioridade 0 do standby zera (aba "Priority Summary") | verde se *Free* subir; neutra ("o cache já estava quase vazio...") se a prioridade 0 já estava vazia | [ ] | |

Para cada botão:
- [ ] Aparece a confirmação com o nome do comando do RAMMap ("Empty Standby List" etc.)
- [ ] Os 4 botões ficam desabilitados enquanto roda e voltam depois, sem travar a interface
- [ ] O número do app bate (mais ou menos) com o *Free* do RAMMap
- [ ] Histórico: a limpeza aparece com tipo `memory_cleanup` e **sem** botão de reverter (é o esperado)

**🎮 MODO PRÉ-JOGO** (botão grande, acima dos 4): roda Working Sets → Modified → Standby, nessa ordem.

- [ ] Abrir umas abas do navegador/apps pesados, anotar o *Free* do RAMMap, clicar em MODO PRÉ-JOGO
- [ ] Mensagem verde "Modo Pré-Jogo concluído", com a RAM livre subindo **mais** do que com o Esvaziar Standby sozinho
- [ ] No RAMMap: *Active*, *Modified* e *Standby* caem, *Free* sobe muito
- [ ] Histórico: aparecem 3 linhas (`MemoryEmptyWorkingSets`, `MemoryFlushModifiedList`, `MemoryPurgeStandbyList`)
- [ ] Abrir um jogo logo depois: abre normal? (pode ter 1-2s de lentidão no começo, porque o Windows recarrega o que foi tirado)

**Mensagem de erro sem Administrador** (opcional, 2 min): abra o app **sem** elevar (`.\mvnw.cmd javafx:run`
num PowerShell normal) e clique em MODO PRÉ-JOGO.
- [ ] Mensagem vermelha que diz como abrir como Administrador (`run-as-admin.bat` ou clique direito), sem "interrompido no meio"

Se algum botão der "Falha: ... NTSTATUS 0x...", a mensagem já diz o que fazer. Anote o código mesmo
assim: `0xc0000061` = falta privilégio (o app não está elevado de verdade), `0xc0000003` = comando não
suportado nessa versão do Windows.

## 2. Autoteste automático (5 min, ou 30-40 min com SFC/DISM)

Tela **Reparo do Sistema** → seção **Autoteste (Fase 16)**. Ele testa sozinho e reverte o que mudar:
elevação, os 4 comandos de RAM + Modo Pré-Jogo (com RAM livre antes/depois de cada um), serviços, registro, startup, bloqueio, histórico, Copilot, telemetria de
GPU, rede (DNS/ARP/IP), Modo de Jogo e taxa da tela.

- [ ] 1ª rodada **sem** marcar "Incluir SFC/DISM completo" → baixar o relatório (botão abaixo do autoteste)
- [ ] Todos os itens automáticos em verde. O que vier "manual/visual" é para conferir nas seções 3-6.
      O item "Limpeza de RAM - registrada no historico" agora só passa se os 4 comandos tiverem dado
      **certo** nesta rodada (sem Administrador ele sai como falha, é o esperado)
- [ ] (opcional, demora) 2ª rodada **com** SFC/DISM marcado → baixar o relatório de novo

Guarde os relatórios. São a evidência para colar em `TESTING.md`.

## 3. Conferência visual (10 min)

- [ ] Tema Carbono & Verde Turbo certo (fundo preto carbono, verde neon)
- [ ] Velocímetro e gráfico de CPU/RAM atualizam a cada ~2s sem travar
- [ ] "ESCANEAR SISTEMA": a barra de progresso anda suave, sem pular de 0% para 100%
- [ ] Todas as telas da barra lateral abrem sem erro: Painel, Resultados, Diagnóstico, Reparo, BIOS/Drivers, Histórico, Tutoriais

## 4. Ações que mudam o Windows, conferidas por fora do app (15 min)

O autoteste já faz aplicar/reverter. Aqui é olhar **no próprio Windows** se mudou de verdade.

- [ ] **Modo de Jogo:** ver o estado em Configurações → Jogos → Modo de Jogo. Se estiver desligado, o
      Diagnóstico tem que oferecer **"Ativar Modo de Jogo"**. Aplicar → no Windows ficou **ligado**? → Reverter → voltou?
- [ ] **Copilot:** `Get-AppxPackage *Copilot*` (tem pacote separado?). Desativar → o ícone some da barra de tarefas? → Reverter → volta?
- [ ] **GPU:** a varredura mostra os serviços certos da sua placa (NVIDIA: `NvTelemetryContainer`).
      Desativar/reverter **só** o de telemetria. ⚠️ **Não mexer** em `NVDisplay.ContainerLocalSystem` (afeta overlay/G-SYNC).
      O painel da NVIDIA/AMD continua abrindo depois?
- [ ] **Taxa da tela:** a taxa atual e a máxima do app batem com Configurações → Tela → Exibição avançada.
      "Abrir Configurações de Tela" abre a tela certa?
- [ ] **Bloqueio:** bloquear um item qualquer → tentar aplicar → tem que ser recusado → desbloquear

## 5. Reparo do sistema e de rede (30-40 min, o mais pesado)

Faça por último. O SFC/DISM demora e usa muito disco.

- [ ] "Verificar e Reparar Sistema": o log ao vivo mostra **DISM primeiro, depois SFC**
- [ ] A barra de progresso segue o percentual real (não fica parada em 0%)
- [ ] Os outros botões ficam desabilitados durante a execução
- [ ] O resultado final (nenhum problema / corrigido / não corrigiu tudo) bate com o que o log bruto diz
- [ ] Rede: "Limpar Cache de DNS" roda e volta sem travar
- [ ] Rede: "Renovar IP" avisa antes que a conexão vai cair por um instante
- [ ] ⚠️ **Winsock Reset / TCP-IP Reset:** só teste se puder reiniciar o PC logo em seguida. Se pular, anote "não testado", não "falha"

## 6. Executável empacotado (15 min)

- [ ] `scripts\jpackage-build.bat` gera `target\dist\NitroBoost\NitroBoost.exe` sem erro
      (já gerou certo no PC do trabalho em 2026-12-11, mas a pasta `target` não vai pelo git: gere de novo aí)
- [ ] `run-as-admin.bat` pede o UAC e abre o app já elevado
- [ ] Repetir pelo `.exe` a seção 1 (os 4 botões de RAM) e a seção 3, para ver se o empacotamento não quebrou nada

---

## Depois de testar

- [ ] Colar os resultados em `TESTING.md` numa seção nova "Rodada 3 — Administrador (data)"
- [ ] O que falhar de verdade vira um item novo em `BLOCKERS.md`
- [ ] Resumo em `PROGRESS.md`

Ou só me mande os relatórios do autoteste e as anotações que eu atualizo esses três arquivos.
