package com.marketplace.service;

import org.junit.jupiter.api.Test;

import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotDePasseServiceTest {
    @Test
    void hacheEtVerifieLeMotDePasseAvecLeSelAssocie()
            throws GeneralSecurityException {
        char[] password = "mot-de-passe-test".toCharArray();
        MotDePasseService.Empreinte empreinte = MotDePasseService.hacher(password);

        assertTrue(MotDePasseService.verifier(
                password, empreinte.hache(), empreinte.sel()));
        assertFalse(MotDePasseService.verifier(
                "mauvais-mot-de-passe".toCharArray(),
                empreinte.hache(), empreinte.sel()));
    }
}
