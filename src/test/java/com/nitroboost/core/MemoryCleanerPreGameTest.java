package com.nitroboost.core;

import com.nitroboost.db.ActionHistoryRepository;
import com.nitroboost.db.DatabaseManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import oshi.SystemInfo;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Sem Administrador o 1o passo do Modo Pre-Jogo falha de verdade (privilegio negado antes de
 * qualquer chamada nativa), entao da para provar que ele para ali. Elevado, o teste e pulado:
 * rodaria a limpeza de RAM de verdade.
 */
class MemoryCleanerPreGameTest {

    @Test
    void preGameCleanupParaNoPrimeiroPassoSemAdministrador(@TempDir Path tempDir) throws Exception {
        // OSHI direto, nao ElevationChecker: aquele devolve false se a consulta falhar, e aqui a falha
        // tem que derrubar o teste, nunca deixar rodar a limpeza real numa maquina elevada.
        assumeFalse(new SystemInfo().getOperatingSystem().isElevated(), "elevado: o teste limparia a RAM de verdade");

        DatabaseManager db = new DatabaseManager(tempDir.resolve("nitroboost-test.db"));
        db.initializeSchema();

        MemoryCleaner.MemoryCleanupResult result = new MemoryCleaner(db).preGameCleanup();

        assertFalse(result.success());
        assertFalse(result.message().contains("interrompido"), "falhou no 1o passo, nada rodou: " + result.message());
        assertTrue(result.message().contains("run-as-admin.bat"), "mensagem sem o 'como resolver': " + result.message());

        List<ActionHistoryRepository.HistoryEntry> history = new ActionHistoryRepository(db).findRecent(10);
        assertEquals(1, history.size(), "so o 1o passo deveria ter rodado: " + history);
        assertEquals(MemoryCleaner.EMPTY_WORKING_SETS, history.get(0).itemName());
    }
}
