package com.marketplace.performance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PeuplementBDDTest {
    @Test
    void construitUnPrefixeEtUnTermeDeRechercheDeterministes() {
        String runId = "123e4567-e89b-12d3-a456-426614174000";

        assertEquals("J4BENCH-" + runId + "-", PeuplementBDD.prefixeProduits(runId));
        assertEquals("J4TARGET123E4567", PeuplementBDD.termeRecherche(runId));
    }

    @Test
    void refuseUnRunIdQuiNEstPasUnUuid() {
        assertThrows(IllegalArgumentException.class,
                () -> PeuplementBDD.prefixeProduits("run-1"));
    }
}
