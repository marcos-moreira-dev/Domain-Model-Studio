package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceFileFingerprint;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifestPort;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** Produce manifiestos de workspace por archivo usando contenido SHA-256 real. */
public final class Sha256SourceWorkspaceManifestFactory implements SourceWorkspaceManifestPort {
    @Override
    public SourceWorkspaceManifest create(SourceScanResult scanResult) {
        if (scanResult == null) {
            return SourceWorkspaceManifest.unavailable();
        }
        List<SourceWorkspaceFileFingerprint> fingerprints = new ArrayList<>();
        for (SourceFileCandidate file : scanResult.files()) {
            SourceWorkspaceFileFingerprint fingerprint = fingerprint(file);
            if (fingerprint == null) {
                return SourceWorkspaceManifest.unavailable();
            }
            fingerprints.add(fingerprint);
        }
        return new SourceWorkspaceManifest("1", fingerprints);
    }

    private SourceWorkspaceFileFingerprint fingerprint(SourceFileCandidate file) {
        try {
            if (!Files.isRegularFile(file.absolutePath()) || !Files.isReadable(file.absolutePath())) {
                return null;
            }
            MessageDigest digest = sha256();
            try (InputStream input = Files.newInputStream(file.absolutePath())) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = input.read(buffer)) >= 0) {
                    if (read > 0) {
                        digest.update(buffer, 0, read);
                    }
                }
            }
            return new SourceWorkspaceFileFingerprint(
                    file.sourceRootId(),
                    file.relativePath().toString(),
                    file.language(),
                    Files.size(file.absolutePath()),
                    HexFormat.of().formatHex(digest.digest()));
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible en la JVM.", exception);
        }
    }
}
