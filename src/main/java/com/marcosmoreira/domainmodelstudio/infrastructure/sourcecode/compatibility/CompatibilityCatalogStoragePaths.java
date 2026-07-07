package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import java.nio.file.Path;

/** Ubicación local estable del catálogo activo; no depende del proyecto importado. */
public final class CompatibilityCatalogStoragePaths {
    private CompatibilityCatalogStoragePaths() {
    }

    public static Path defaultDirectory() {
        return Path.of(System.getProperty("user.home", "."), ".domain-model-studio", "compatibility")
                .toAbsolutePath()
                .normalize();
    }
}
