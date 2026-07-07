package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileDetectorPort;
import java.util.ArrayList;
import java.util.List;

/**
 * Autodetector conservador de versiones por módulo/source root.
 *
 * <p>La fachada solo orquesta por lenguaje. La lectura de evidencias se divide por ecosistema
 * para mantener Maven/Gradle, workspaces TypeScript y packaging Python revisables por separado.</p>
 */
public final class FileSystemSourceCompatibilityProfileDetector implements SourceCompatibilityProfileDetectorPort {

    @Override
    public SourceCompatibilityDetectionResult detect(SourceCompatibilityDetectionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud de autodetección no puede ser nula.");
        }

        List<SourceCompatibilityProfile> profiles = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (SourceRoot root : request.sourceRoots()) {
            CompatibilityDetectionAccumulator accumulator = new CompatibilityDetectionAccumulator(root, warnings);
            SourceLanguage language = primaryLanguage(root);
            accumulator.ensureLanguage(language);
            try {
                switch (language) {
                    case JAVA -> JavaCompatibilityEvidenceDetector.detectJava(root.path(), request.projectRoot(), accumulator);
                    case TYPESCRIPT -> TypeScriptCompatibilityEvidenceDetector.detectTypeScript(root.path(), request.projectRoot(), accumulator);
                    case PYTHON -> PythonCompatibilityEvidenceDetector.detectPython(root.path(), request.projectRoot(), accumulator);
                    case UNKNOWN -> warnings.add("No se pudo autodetectar compatibilidad para la raíz sin lenguaje: "
                            + root.displayName() + ".");
                }
            } catch (RuntimeException exception) {
                warnings.add("La autodetección de " + root.displayName() + " quedó parcial: " + exception.getMessage());
            }
            profiles.add(accumulator.toProfile(request.mode()));
        }
        return new SourceCompatibilityDetectionResult(request.projectRoot(), profiles, warnings);
    }

    private static SourceLanguage primaryLanguage(SourceRoot root) {
        return root.languageVersions().stream()
                .map(version -> version.language())
                .filter(language -> language != SourceLanguage.UNKNOWN)
                .findFirst()
                .orElse(SourceLanguage.UNKNOWN);
    }
}
