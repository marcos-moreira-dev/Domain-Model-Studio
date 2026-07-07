package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.util.List;

/** Resultado auditable de contrastar un JDK descubierto con un requirement del proyecto. */
public record JavaToolchainMatch(boolean matches, List<String> findings) {
    public JavaToolchainMatch {
        findings = List.copyOf(findings == null ? List.of() : findings);
    }

    public static JavaToolchainMatch unconstrained() {
        return new JavaToolchainMatch(true, List.of("El proyecto no declara restricciones adicionales de toolchain Java."));
    }
}
