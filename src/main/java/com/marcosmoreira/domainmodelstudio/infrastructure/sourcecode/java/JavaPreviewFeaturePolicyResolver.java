package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Detecta activación declarativa de --enable-preview sin ejecutar código de build. */
final class JavaPreviewFeaturePolicyResolver {
    JavaPreviewFeaturePolicy resolve(SourceRoot sourceRoot) {
        if (sourceRoot == null || sourceRoot.path() == null) {
            return JavaPreviewFeaturePolicy.disabled();
        }
        Path base = projectBase(sourceRoot.path());
        List<String> evidence = new ArrayList<>();
        inspect(base.resolve("pom.xml"), evidence, true);
        inspect(base.resolve("build.gradle"), evidence, false);
        inspect(base.resolve("build.gradle.kts"), evidence, false);
        String configured = System.getenv("DMS_JAVA_ENABLE_PREVIEW");
        if (configured != null && Boolean.parseBoolean(configured.strip())) {
            evidence.add("DMS_JAVA_ENABLE_PREVIEW=true");
        }
        return new JavaPreviewFeaturePolicy(!evidence.isEmpty(), evidence);
    }

    private static void inspect(Path file, List<String> evidence, boolean maven) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            String normalized = (maven ? text : stripGradleComments(text)).toLowerCase(Locale.ROOT);
            boolean enabled = normalized.contains("--enable-preview")
                    || (maven && normalized.matches("(?s).*<enablepreview>\\s*true\\s*</enablepreview>.*"))
                    || (maven && normalized.matches("(?s).*<maven\\.compiler\\.enablepreview>\\s*true\\s*</maven\\.compiler\\.enablepreview>.*"));
            if (enabled) {
                evidence.add(file.toAbsolutePath().normalize() + " activa preview Java");
            }
        } catch (IOException ignored) {
            // La incapacidad de leer un descriptor no se convierte en una habilitación inventada.
        }
    }

    private static String stripGradleComments(String text) {
        StringBuilder out = new StringBuilder();
        boolean single = false;
        boolean doubleQuoted = false;
        boolean lineComment = false;
        boolean blockComment = false;
        boolean escaped = false;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            if (lineComment) {
                if (current == '\n') {
                    lineComment = false;
                    out.append(current);
                }
                continue;
            }
            if (blockComment) {
                if (current == '*' && next == '/') {
                    blockComment = false;
                    i++;
                }
                continue;
            }
            if (!single && !doubleQuoted && current == '/' && next == '/') {
                lineComment = true;
                i++;
                continue;
            }
            if (!single && !doubleQuoted && current == '/' && next == '*') {
                blockComment = true;
                i++;
                continue;
            }
            out.append(current);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (current == '\\' && (single || doubleQuoted)) {
                escaped = true;
            } else if (current == '\'' && !doubleQuoted) {
                single = !single;
            } else if (current == '"' && !single) {
                doubleQuoted = !doubleQuoted;
            }
        }
        return out.toString();
    }

    private static Path projectBase(Path sourcePath) {
        Path current = sourcePath.toAbsolutePath().normalize();
        if (Files.isRegularFile(current)) {
            current = current.getParent();
        }
        Path fallback = current;
        while (current != null) {
            if (Files.isRegularFile(current.resolve("pom.xml"))
                    || Files.isRegularFile(current.resolve("build.gradle"))
                    || Files.isRegularFile(current.resolve("build.gradle.kts"))) {
                return current;
            }
            current = current.getParent();
        }
        return fallback;
    }
}
