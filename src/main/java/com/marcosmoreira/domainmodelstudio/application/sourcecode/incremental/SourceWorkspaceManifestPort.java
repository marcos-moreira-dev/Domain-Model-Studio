package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;

/** Frontera para fingerprint por archivo sin acoplar aplicación a Files/MessageDigest. */
@FunctionalInterface
public interface SourceWorkspaceManifestPort {
    SourceWorkspaceManifest create(SourceScanResult scanResult);

    static SourceWorkspaceManifestPort disabled() {
        return ignored -> SourceWorkspaceManifest.unavailable();
    }
}
