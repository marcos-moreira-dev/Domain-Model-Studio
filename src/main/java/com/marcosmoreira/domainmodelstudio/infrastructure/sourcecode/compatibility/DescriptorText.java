package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidenceKind;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Texto UTF-8 de un descriptor con utilidades de evidencia y línea aproximada. */
record DescriptorText(Path path, String content, List<String> lines) {
    static DescriptorText read(Path path) throws IOException {
        String content = Files.readString(path, StandardCharsets.UTF_8);
        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }
        return new DescriptorText(path, content, content.lines().toList());
    }

    CompatibilityEvidence evidence(
            CompatibilityEvidenceKind kind,
            String key,
            String observedValue,
            ParsedCodeConfidence confidence,
            String lineNeedle
    ) {
        int line = lineOf(lineNeedle == null || lineNeedle.isBlank() ? observedValue : lineNeedle);
        ParsedCodeSourceSpan span = line > 0
                ? ParsedCodeSourceSpan.line(path, line)
                : new ParsedCodeSourceSpan(path, -1, -1, -1, -1);
        return new CompatibilityEvidence(
                kind,
                path.toString(),
                key,
                observedValue,
                confidence,
                span
        );
    }

    int lineOf(String needle) {
        String normalized = needle == null ? "" : needle;
        if (normalized.isBlank()) {
            return -1;
        }
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).contains(normalized)) {
                return index + 1;
            }
        }
        return -1;
    }
}
