package com.marketplace.performance;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MesurePerformanceTest {
    @Test
    void calculeLesPercentilesEtLeDebit() {
        MesurePerformance.Resultat resultat = MesurePerformance.calculer(
                "run-1",
                "baseline",
                Instant.parse("2026-01-01T00:00:00Z"),
                2,
                2_000_000_000L,
                100,
                20,
                1,
                List.of(1_000_000L, 2_000_000L, 3_000_000L, 4_000_000L),
                null);

        assertEquals(10.0, resultat.debitOperationsSeconde());
        assertEquals(2.5, resultat.latenceMoyenneMs());
        assertEquals(2.0, resultat.latenceP50Ms());
        assertEquals(4.0, resultat.latenceP95Ms());
    }
}
