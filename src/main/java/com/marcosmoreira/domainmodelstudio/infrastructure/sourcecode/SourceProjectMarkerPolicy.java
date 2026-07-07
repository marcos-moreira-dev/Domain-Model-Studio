package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** Marcadores conservadores de proyectos fuente legacy y modernos. */
final class SourceProjectMarkerPolicy {
    private static final Set<String> JAVA_DESCRIPTOR_NAMES = Set.of(
            "pom.xml", "build.gradle", "build.gradle.kts", "settings.gradle", "settings.gradle.kts",
            "build.xml", "ivy.xml"
    );
    private static final Set<String> TYPESCRIPT_DESCRIPTOR_NAMES = Set.of(
            "package.json", "angular.json", "tsconfig.json", "deno.json", "deno.jsonc",
            "typings.json", "tslint.json"
    );
    private static final Set<String> PYTHON_DESCRIPTOR_NAMES = Set.of(
            "pyproject.toml", "requirements.txt", "Pipfile", "setup.py", "setup.cfg",
            ".python-version", "tox.ini", "poetry.lock", "pdm.lock", "uv.lock", "runtime.txt"
    );

    private SourceProjectMarkerPolicy() {
    }

    static boolean hasAnyProjectMarker(Path directory) {
        return hasJavaMarkers(directory) || hasTypeScriptMarkers(directory) || hasPythonMarkers(directory);
    }

    static boolean hasMarkers(Path directory, SourceLanguage language) {
        return switch (language == null ? SourceLanguage.UNKNOWN : language) {
            case JAVA -> hasJavaMarkers(directory);
            case TYPESCRIPT -> hasTypeScriptMarkers(directory);
            case PYTHON -> hasPythonMarkers(directory);
            case UNKNOWN -> false;
        };
    }

    static boolean hasJavaMarkers(Path directory) {
        return hasAnyNamedFile(directory, JAVA_DESCRIPTOR_NAMES)
                || exists(directory.resolve("src/main/java"))
                || exists(directory.resolve("src/test/java"))
                || exists(directory.resolve("src/java"));
    }

    static boolean hasTypeScriptMarkers(Path directory) {
        return hasAnyNamedFile(directory, TYPESCRIPT_DESCRIPTOR_NAMES)
                || exists(directory.resolve("src/app"))
                || exists(directory.resolve("src/main.ts"))
                || exists(directory.resolve("src/index.ts"));
    }

    static boolean hasPythonMarkers(Path directory) {
        return hasAnyNamedFile(directory, PYTHON_DESCRIPTOR_NAMES)
                || exists(directory.resolve("src/__init__.py"));
    }

    private static boolean hasAnyNamedFile(Path directory, Set<String> names) {
        for (String name : names) {
            if (Files.exists(directory.resolve(name))) {
                return true;
            }
        }
        return false;
    }

    private static boolean exists(Path path) {
        return Files.exists(path);
    }
}
