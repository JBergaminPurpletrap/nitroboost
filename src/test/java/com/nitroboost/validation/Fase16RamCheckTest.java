package com.nitroboost.validation;

import com.nitroboost.core.MemoryCleaner;
import com.nitroboost.db.ActionHistoryRepository.HistoryEntry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Logica de status dos itens de RAM do autoteste, sem chamar nenhum comando de limpeza real. */
class Fase16RamCheckTest {

    private static final List<String> ALL = List.of(MemoryCleaner.PURGE_STANDBY_LIST,
            MemoryCleaner.EMPTY_WORKING_SETS, MemoryCleaner.FLUSH_MODIFIED_LIST,
            MemoryCleaner.PURGE_LOW_PRIORITY_STANDBY_LIST);

    @Test
    void ramCheckFalhaQuandoOComandoFalha() {
        ValidationResult r = Fase16ValidationRunner.ramCheckResult("x",
                () -> new MemoryCleaner.MemoryCleanupResult(false, "sem privilegio"));
        assertEquals(ValidationStatus.FALHOU, r.status());
    }

    @Test
    void ramCheckPassaQuandoOComandoFuncionaEARamELida() {
        // Le o contador PDH real (mesma dependencia de MemoryCleanerFreeMemoryTest).
        ValidationResult r = Fase16ValidationRunner.ramCheckResult("x",
                () -> new MemoryCleaner.MemoryCleanupResult(true, "ok"));
        assertEquals(ValidationStatus.PASSOU, r.status());
    }

    @Test
    void historicoPassaComOs4ComandosComSucessoDepoisDoInicio() {
        assertEquals(ValidationStatus.PASSOU, Fase16ValidationRunner.ramHistoryResult(entries(11, true), 10).status());
    }

    @Test
    void historicoIgnoraFalhas() {
        assertEquals(ValidationStatus.FALHOU, Fase16ValidationRunner.ramHistoryResult(entries(11, false), 10).status());
    }

    @Test
    void historicoIgnoraLinhasDeRodadasAnteriores() {
        assertEquals(ValidationStatus.FALHOU, Fase16ValidationRunner.ramHistoryResult(entries(1, true), 10).status());
    }

    private static List<HistoryEntry> entries(long firstId, boolean success) {
        return java.util.stream.IntStream.range(0, ALL.size())
                .mapToObj(i -> new HistoryEntry(firstId + i, null, ALL.get(i), "memory", "memory_cleanup",
                        null, null, success, null, "2026-12-11 00:00:00"))
                .toList();
    }
}
