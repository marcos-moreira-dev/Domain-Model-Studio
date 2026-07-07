package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.nio.file.Path;

/** Runtime concreto capaz de ejecutar el TypeScript Compiler API, con procedencia y confianza auditables. */
public record TypeScriptCompilerApiRuntime(
        String nodeExecutable,
        String nodeVersion,
        Path compilerModulePath,
        String compilerVersion,
        TypeScriptCompilerApiRuntimeOrigin origin,
        TypeScriptCompilerApiRuntimeTrust trust
) {
    public TypeScriptCompilerApiRuntime {
        nodeExecutable = required(nodeExecutable, "nodeExecutable");
        nodeVersion = normalize(nodeVersion);
        if (compilerModulePath == null) {
            throw new IllegalArgumentException("La ruta del módulo TypeScript no puede ser nula.");
        }
        compilerModulePath = compilerModulePath.toAbsolutePath().normalize();
        compilerVersion = required(compilerVersion, "compilerVersion");
        origin = origin == null ? TypeScriptCompilerApiRuntimeOrigin.UNKNOWN : origin;
        trust = trust == null ? TypeScriptCompilerApiRuntimeTrust.UNTRUSTED : trust;
    }

    /** Compatibilidad con constructores previos: una ruta suministrada directamente se considera configuración del usuario. */
    public TypeScriptCompilerApiRuntime(
            String nodeExecutable,
            String nodeVersion,
            Path compilerModulePath,
            String compilerVersion
    ) {
        this(nodeExecutable, nodeVersion, compilerModulePath, compilerVersion,
                TypeScriptCompilerApiRuntimeOrigin.EXPLICIT_OVERRIDE,
                TypeScriptCompilerApiRuntimeTrust.USER_CONFIGURED);
    }

    public boolean executionAllowed() {
        return trust.executionAllowed();
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
