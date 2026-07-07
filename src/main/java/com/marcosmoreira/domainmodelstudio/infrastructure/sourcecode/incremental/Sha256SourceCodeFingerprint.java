package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Optional;

/** Huella de contenido determinista; no confía únicamente en mtime/tamaño. */
final class Sha256SourceCodeFingerprint {

    Optional<SourceCodeAnalysisCacheKey> keyFor(
            SourceCodeParseRequest request,
            SourceCodeParserCapability capability
    ) {
        if (request == null || capability == null || request.files().isEmpty()) {
            return Optional.empty();
        }
        try {
            MessageDigest filesDigest = sha256();
            for (SourceFileCandidate file : request.files().stream()
                    .sorted(Comparator.comparing(candidate -> normalize(candidate.relativePath())))
                    .toList()) {
                Path path = file.absolutePath();
                if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
                    return Optional.empty();
                }
                update(filesDigest, normalize(file.relativePath()));
                update(filesDigest, file.language().id());
                update(filesDigest, Long.toString(Files.size(path)));
                try (InputStream input = Files.newInputStream(path)) {
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = input.read(buffer)) >= 0) {
                        if (read > 0) {
                            filesDigest.update(buffer, 0, read);
                        }
                    }
                }
            }
            String profile = request.compatibilityProfileOptional().map(Object::toString).orElse("");
            return Optional.of(new SourceCodeAnalysisCacheKey(
                    request.sourceRoot().id(),
                    normalize(request.sourceRoot().path()),
                    request.languageVersion().language(),
                    request.languageVersion().versionHint(),
                    capability.backend().id(),
                    capability.effectiveVersion(),
                    digestText(capability.toString()),
                    digestText(profile),
                    HexFormat.of().formatHex(filesDigest.digest())
            ));
        } catch (IOException | RuntimeException exception) {
            return Optional.empty();
        }
    }

    private static String digestText(String value) {
        MessageDigest digest = sha256();
        update(digest, value == null ? "" : value);
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible en la JVM.", exception);
        }
    }

    private static void update(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update((byte) (bytes.length >>> 24));
        digest.update((byte) (bytes.length >>> 16));
        digest.update((byte) (bytes.length >>> 8));
        digest.update((byte) bytes.length);
        digest.update(bytes);
    }

    private static String normalize(Path path) {
        return path == null ? "" : path.toString().replace('\\', '/');
    }
}
