package com.nitroboost.core;

import org.junit.jupiter.api.Test;
import oshi.SystemInfo;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le o contador PDH real (nao exige Administrador): a RAM livre tem que ser valida e menor que o total. */
class MemoryCleanerFreeMemoryTest {

    @Test
    void freeMemoryIsReadAndWithinTotal() {
        long free = MemoryCleaner.freeMemoryBytes();
        long total = new SystemInfo().getHardware().getMemory().getTotal();
        assertTrue(free > 0, "leitura do contador PDH falhou: " + free);
        assertTrue(free <= total, "RAM livre (" + free + ") maior que o total (" + total + ")");
    }
}
