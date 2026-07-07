package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/**
 * Configuración de coherencia source/.d.ts enviada al analizador TypeScript externo.
 */
public record TypeScriptDeclarationCoherenceSettings(
        TypeScriptDeclarationCoherencePolicy policy,
        long freshnessToleranceMillis
) {
    public TypeScriptDeclarationCoherenceSettings {
        policy = policy == null ? TypeScriptDeclarationCoherencePolicy.AUTO : policy;
        if (freshnessToleranceMillis < 0 || freshnessToleranceMillis > 60_000) {
            throw new IllegalArgumentException("La tolerancia de freshness debe estar entre 0 y 60000 ms.");
        }
    }

    public static TypeScriptDeclarationCoherenceSettings defaults() {
        return new TypeScriptDeclarationCoherenceSettings(TypeScriptDeclarationCoherencePolicy.AUTO, 1_000);
    }

    /** Lee overrides seguros; cualquier valor inválido vuelve al default conservador. */
    public static TypeScriptDeclarationCoherenceSettings fromSystem() {
        TypeScriptDeclarationCoherenceSettings defaults = defaults();
        String policyRaw = firstNonBlank(
                System.getProperty("dms.typescript.declarations.policy"),
                System.getenv("DMS_TYPESCRIPT_DECLARATIONS_POLICY")
        );
        String toleranceRaw = firstNonBlank(
                System.getProperty("dms.typescript.declarations.freshnessToleranceMillis"),
                System.getenv("DMS_TYPESCRIPT_DECLARATIONS_FRESHNESS_TOLERANCE_MILLIS")
        );
        long tolerance = defaults.freshnessToleranceMillis();
        if (!toleranceRaw.isBlank()) {
            try {
                tolerance = Math.max(0, Math.min(60_000, Long.parseLong(toleranceRaw)));
            } catch (NumberFormatException ignored) {
                tolerance = defaults.freshnessToleranceMillis();
            }
        }
        return new TypeScriptDeclarationCoherenceSettings(
                TypeScriptDeclarationCoherencePolicy.parse(policyRaw, defaults.policy()),
                tolerance
        );
    }

    private static String firstNonBlank(String... values) {
        for (String value : values == null ? new String[0] : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }
}
