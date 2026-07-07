package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import java.nio.file.Path;
import java.util.List;

/** Solicitud de análisis por referencias de archivo, validada antes de cruzar el proceso externo. */
public record PythonAnalysisRequest(
        String requestId,
        Path sourceRoot,
        SourceLanguageVersion requestedLanguageVersion,
        List<PythonAnalysisFile> files,
        PythonEngineLimits limits
) {
    public PythonAnalysisRequest {
        requestId = requestId == null ? "" : requestId.strip();
        if (requestId.isBlank()) {
            throw new IllegalArgumentException("requestId no puede estar vacío.");
        }
        if (sourceRoot == null) {
            throw new IllegalArgumentException("sourceRoot no puede ser nulo.");
        }
        sourceRoot = sourceRoot.toAbsolutePath().normalize();
        requestedLanguageVersion = requestedLanguageVersion == null
                ? SourceLanguageVersion.flexible(SourceLanguage.PYTHON)
                : requestedLanguageVersion;
        if (requestedLanguageVersion.language() != SourceLanguage.PYTHON) {
            throw new IllegalArgumentException("La solicitud del motor Python debe usar SourceLanguage.PYTHON.");
        }
        files = List.copyOf(files == null ? List.of() : files);
        limits = limits == null ? PythonEngineLimits.defaults() : limits;
        validateFiles(sourceRoot, files, limits);
    }

    private static void validateFiles(Path root, List<PythonAnalysisFile> files, PythonEngineLimits limits) {
        if (files.size() > limits.maxFiles()) {
            throw new IllegalArgumentException("La solicitud Python supera el límite de archivos.");
        }
        long total = 0;
        for (PythonAnalysisFile file : files) {
            if (!file.absolutePath().startsWith(root)) {
                throw new IllegalArgumentException("Un archivo Python queda fuera del source root.");
            }
            total = Math.addExact(total, file.sizeBytes());
            if (total > limits.maxTotalSourceBytes()) {
                throw new IllegalArgumentException("La solicitud Python supera el límite total de bytes fuente.");
            }
        }
    }
}
