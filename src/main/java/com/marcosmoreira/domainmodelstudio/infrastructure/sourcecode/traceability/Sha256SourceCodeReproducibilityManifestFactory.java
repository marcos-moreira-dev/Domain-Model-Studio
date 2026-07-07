package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.traceability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability.SourceCodeReproducibilityManifest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability.SourceCodeReproducibilityManifestPort;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Implementación SHA-256 determinista e independiente de la ruta física del checkout. */
public final class Sha256SourceCodeReproducibilityManifestFactory implements SourceCodeReproducibilityManifestPort {
    public static final String SCHEMA_VERSION = "1";
    public static final String ALGORITHM_REVISION = "dms-source-analysis-2026.07.05-t049";
    private final DeterministicParsedCodeProjectSerializer serializer = new DeterministicParsedCodeProjectSerializer();

    @Override
    public SourceCodeReproducibilityManifest create(
            SourceScanResult scan,
            List<SourceCompatibilityProfile> compatibilityProfiles,
            List<SourceCodeParserExecutionTrace> parserExecutions,
            ParsedCodeProject normalizedProject
    ) {
        if (scan == null || normalizedProject == null) return SourceCodeReproducibilityManifest.unavailable();
        try {
            List<String> inputLines = inputLines(scan);
            List<String> configurationLines = configurationLines(compatibilityProfiles);
            List<String> executionLines = executionLines(parserExecutions);
            String outputCanonical = serializer.serialize(normalizedProject);

            String input = digestLines(inputLines);
            String configuration = digestLines(configurationLines);
            String execution = digestLines(executionLines);
            String output = digest(outputCanonical.getBytes(StandardCharsets.UTF_8));
            String run = digestText(String.join("\n", List.of(
                    "schema=" + SCHEMA_VERSION,
                    "algorithm=" + ALGORITHM_REVISION,
                    "input=" + input,
                    "configuration=" + configuration,
                    "execution=" + execution,
                    "output=" + output)));

            List<String> trace = new ArrayList<>();
            trace.addAll(inputLines);
            trace.addAll(configurationLines);
            trace.addAll(executionLines);
            trace.add("output|modules=" + normalizedProject.modules().size()
                    + "|types=" + normalizedProject.types().size()
                    + "|relations=" + normalizedProject.relations().size()
                    + "|warnings=" + normalizedProject.warnings().size());
            return new SourceCodeReproducibilityManifest(
                    SCHEMA_VERSION, ALGORITHM_REVISION, input, configuration, execution, output, run,
                    scan.sourceRoots().size(), scan.files().size(), trace);
        } catch (IOException | RuntimeException exception) {
            return SourceCodeReproducibilityManifest.unavailable();
        }
    }

    private List<String> inputLines(SourceScanResult scan) throws IOException {
        List<String> lines = new ArrayList<>();
        for (SourceFileCandidate file : scan.files().stream().sorted(Comparator
                .comparing(SourceFileCandidate::sourceRootId)
                .thenComparing(f -> f.language().id())
                .thenComparing(f -> normalize(f.relativePath().toString()))).toList()) {
            if (!Files.isRegularFile(file.absolutePath()) || !Files.isReadable(file.absolutePath())) {
                throw new IOException("Archivo no reproducible: " + file.relativePath());
            }
            lines.add("input|root=" + clean(file.sourceRootId())
                    + "|language=" + clean(file.language().id())
                    + "|path=" + normalize(file.relativePath().toString())
                    + "|sha256=" + digestFile(file.absolutePath()));
        }
        return List.copyOf(lines);
    }

    private List<String> configurationLines(List<SourceCompatibilityProfile> profiles) {
        List<String> lines = new ArrayList<>();
        for (SourceCompatibilityProfile profile : (profiles == null ? List.<SourceCompatibilityProfile>of() : profiles).stream()
                .sorted(Comparator.comparing(SourceCompatibilityProfile::id)).toList()) {
            lines.add("profile|id=" + clean(profile.id()) + "|module=" + clean(profile.moduleId())
                    + "|root=" + clean(profile.sourceRootId()) + "|mode=" + profile.mode());
            for (VersionedTechnologySelection selection : profile.selections().stream()
                    .sorted(Comparator.comparing(item -> item.technology().id())).toList()) {
                lines.add("selection|profile=" + clean(profile.id())
                        + "|technology=" + clean(selection.technology().id())
                        + "|kind=" + selection.technology().kind()
                        + "|language=" + clean(selection.technology().language().id())
                        + "|requested=" + clean(selection.requestedVersion())
                        + "|detected=" + clean(selection.detectedVersion())
                        + "|effective=" + clean(selection.effectiveVersion(profile.mode()).orElse(""))
                        + "|confidence=" + selection.detectionConfidence());
            }
        }
        return List.copyOf(lines);
    }

    private List<String> executionLines(List<SourceCodeParserExecutionTrace> executions) {
        return (executions == null ? List.<SourceCodeParserExecutionTrace>of() : executions).stream()
                .sorted(Comparator.comparing(SourceCodeParserExecutionTrace::sourceRootId)
                        .thenComparing(trace -> trace.language().id())
                        .thenComparing(SourceCodeParserExecutionTrace::backendId))
                .map(trace -> "parser|root=" + clean(trace.sourceRootId())
                        + "|language=" + clean(trace.language().id())
                        + "|requested=" + clean(trace.requestedVersion())
                        + "|profile=" + clean(trace.profileId())
                        + "|profileMode=" + trace.profileMode()
                        + "|profileVersion=" + clean(trace.profileEffectiveVersion())
                        + "|status=" + trace.status()
                        + "|backend=" + clean(trace.backendId())
                        + "|backendVersion=" + clean(trace.parserEffectiveVersion())
                        + "|capability=" + trace.capabilityLevel()
                        + "|syntaxEnforced=" + trace.syntaxVersionEnforced())
                .toList();
    }

    private String digestFile(java.nio.file.Path path) throws IOException {
        MessageDigest digest = sha256();
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) >= 0) if (read > 0) digest.update(buffer, 0, read);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private String digestLines(List<String> lines) {
        return digestText(String.join("\n", lines));
    }

    private String digestText(String value) {
        return digest((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
    }

    private String digest(byte[] value) {
        MessageDigest digest = sha256();
        digest.update(value);
        return HexFormat.of().formatHex(digest.digest());
    }

    private MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible en la JVM.", exception);
        }
    }

    private String normalize(String value) {
        return clean(value).replace('\\', '/');
    }

    private String clean(String value) {
        return value == null ? "" : value.strip();
    }
}
