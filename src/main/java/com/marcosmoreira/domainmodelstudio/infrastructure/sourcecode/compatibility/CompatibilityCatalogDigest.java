package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** SHA-256 estable para verificar snapshots candidatos antes de activarlos. */
final class CompatibilityCatalogDigest {
    private CompatibilityCatalogDigest() {
    }

    static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible en este runtime.", exception);
        }
    }
}
