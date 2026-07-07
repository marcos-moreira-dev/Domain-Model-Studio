package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.List;

/** Resultado de instalación segura de un snapshot candidato. */
public record CompatibilityCatalogUpdateResult(
        CompatibilityCatalogUpdateStatus status,
        CompatibilityCatalogMetadata activeMetadata,
        String sha256,
        List<String> messages
) {
    public CompatibilityCatalogUpdateResult {
        status = status == null ? CompatibilityCatalogUpdateStatus.REJECTED : status;
        activeMetadata = activeMetadata == null ? CompatibilityCatalogMetadata.unspecified() : activeMetadata;
        sha256 = normalize(sha256);
        messages = List.copyOf(messages == null ? List.of() : messages);
    }

    public boolean activated() {
        return status == CompatibilityCatalogUpdateStatus.UPDATED;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase();
    }
}
