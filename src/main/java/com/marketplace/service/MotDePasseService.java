package com.marketplace.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class MotDePasseService {
    private static final int ITERATIONS = 210_000;
    private static final int TAILLE_CLE_BITS = 256;
    private static final int TAILLE_SEL_OCTETS = 32;
    private static final SecureRandom ALEATOIRE = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();
    private static final String FORMAT = "pbkdf2-sha256$" + ITERATIONS + "$";

    private MotDePasseService() {
    }

    public static Empreinte hacher(char[] motDePasse) throws GeneralSecurityException {
        byte[] sel = new byte[TAILLE_SEL_OCTETS];
        ALEATOIRE.nextBytes(sel);
        byte[] hache = derivation(motDePasse, sel);
        return new Empreinte(FORMAT + HEX.formatHex(hache), HEX.formatHex(sel));
    }

    public static boolean verifier(char[] motDePasse, String hacheStocke, String selStocke)
            throws GeneralSecurityException {
        try {
            if (hacheStocke == null || selStocke == null
                    || !hacheStocke.startsWith(FORMAT)) {
                return false;
            }
            byte[] hacheAttendu = HEX.parseHex(hacheStocke.substring(FORMAT.length()));
            byte[] sel = HEX.parseHex(selStocke);
            if (hacheAttendu.length != TAILLE_CLE_BITS / 8
                    || sel.length != TAILLE_SEL_OCTETS) {
                return false;
            }
            return MessageDigest.isEqual(hacheAttendu, derivation(motDePasse, sel));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] derivation(char[] motDePasse, byte[] sel)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, ITERATIONS, TAILLE_CLE_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    public record Empreinte(String hache, String sel) {
    }
}
