# Banca 2 - Usuário confuso (diff 84f3cb4..HEAD)

Contagem: CRÍTICO 0 | ALTO 3 | MÉDIO 5 | BAIXO 3

## ALTO
1. **Erro sem saída (sem Administrador).** MemoryCleaner.java:156-158 diz "precisa estar rodando como Administrador", mas não diz COMO (fechar e abrir pelo run-as-admin.bat / clique direito). DashboardView.java:233 só prefixa "Falha: ". Os 5 botões continuam clicáveis e falham igual. Sem aviso prévio na tela de que precisa de Administrador.
2. **Jargão cru nos botões e na confirmação.** DashboardView.java:~150-162 (botões "EMPTY STANDBY LIST / WORKING SETS / MODIFIED PAGE LIST / PRIORITY 0 STANDBY", em inglês) e a explicação do Modo Pré-Jogo ("esvazia os Working Sets, grava e libera a Modified Page List... Standby List"). Leigo não sabe o que são nem qual usar. "Comandos individuais:" não diz que são opcionais/avançados nem que o Modo Pré-Jogo já faz tudo.
3. **Falha no meio do Modo Pré-Jogo é confusa.** MemoryCleaner.java:97-110 para no 1º erro e devolve a mensagem do passo que falhou ("Comando 'MemoryFlushModifiedList'..."). O usuário clicou "Modo Pré-Jogo" e vê um nome de comando que nunca viu; não é dito que os passos anteriores JÁ rodaram (parcial) nem que o resto foi pulado.

## MÉDIO
4. **Número cai em vez de subir não é explicado.** DashboardView.java:~232 mostra "%+.0f MB" sem tratar delta negativo (Working Sets, Modified, Priority 0 podem manter ou reduzir "livre"; o roteiro roteiro-testes-elevados.md:32 até diz que Standby/Modified sobem). Leigo acha que o app piorou. Só o Standby List promete aumento (roteiro:39).
5. **Falha de leitura da RAM: mensagem vaga.** DashboardView.java:228-229 "(nao foi possivel ler a RAM livre para comparar)" fica verde (text-success) sem dizer que a limpeza funcionou mesmo assim nem o que fazer.
6. **NTSTATUS exposto ao usuário.** MemoryCleaner.java:165-166 "(codigo NTSTATUS 0x...)" sem tradução; só o roteiro (linha 52) explica 0xc0000061/0xc0000003, o app não. Código sem "o que fazer".
7. **Duplo clique / segunda limpeza.** Botões são desabilitados durante a execução (DashboardView ~205), OK; mas o resultado anterior só é trocado por "Limpando..." após confirmar. NÃO CONFIRMADO se há reentrada via teclado (Enter no Alert). Menor risco.
8. **Roteiro: passos que o leigo não segue.** roteiro-testes-elevados.md:17 `whoami /groups | findstr /i "S-1-5-32-544"` pede para interpretar "Enabled" (na verdade o grupo admin aparece "Group used for deny only" quando NÃO elevado - a dica ajuda, mas não explica); linha 26-27 pressupõe RAMMap instalado (sem link/onde baixar); linhas 31-34 usam "Use Counts", "Priority Summary" sem explicar; linha 45 ("RAM livre subindo mais do que com o Standby sozinho") exige rodar um comparativo que o roteiro não manda fazer antes.

## BAIXO
9. Roteiro:50 solta, sem item pai, fora da lista do Modo Pré-Jogo, e diz "as 4 limpezas" quando com o Modo Pré-Jogo são 7 linhas de histórico (consistente com Fase16ValidationRunner "7 linhas", mas confunde).
10. Mistura de idiomas e acentos: botão "MODO PRÉ-JOGO" acentuado vs. resto sem acento ("Modo pre-jogo concluido", MemoryCleaner.java:108); botões "EMPTY ..." em inglês; ícone 🧹 só no primeiro botão.
11. Autoteste: itens "Limpeza de RAM - Priority 0..." etc. (Fase16ValidationRunner.java:~123-127) usam os nomes técnicos; "RAM livre comparada com o RAMMap" exige o RAMMap instalado e o resultado visual sem dizer o que fazer se não tiver (NÃO CONFIRMADO o texto do relatório final).

## NÃO CONFIRMADO
- Como o app se comporta ao rodar sem elevação na tela inicial (há aviso global?): só vi menções em SystemRepairView.java:533/667, não no Painel.
