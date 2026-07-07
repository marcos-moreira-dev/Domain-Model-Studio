package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisFile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineLimits;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Construye la solicitud versionada a partir de archivos ya escaneados, sin leer ni ejecutar código. */
final class PythonAnalysisRequestFactory {

    PythonAnalysisRequest from(SourceCodeParseRequest request) {
        if (request == null) throw new IllegalArgumentException("La solicitud de parseo Python no puede ser nula.");
        List<SourceFileCandidate> ordered = request.files().stream()
                .sorted(Comparator.comparing(file -> file.relativePath().toString()))
                .toList();
        List<PythonAnalysisFile> files = new ArrayList<>(ordered.size());
        for (SourceFileCandidate candidate : ordered) {
            files.add(new PythonAnalysisFile(
                    candidate.absolutePath(),
                    candidate.relativePath(),
                    fileSize(candidate)));
        }
        String requestId = "python-ast-" + Integer.toUnsignedString(stableHash(request, ordered), 16);
        return new PythonAnalysisRequest(
                requestId,
                request.sourceRoot().path(),
                request.languageVersion(),
                files,
                PythonEngineLimits.defaults());
    }

    private static long fileSize(SourceFileCandidate candidate) {
        try {
            return Files.size(candidate.absolutePath());
        } catch (IOException exception) {
            throw new PythonEngineExecutionException(
                    PythonEngineFailureReason.REQUEST_LIMIT,
                    "No se pudo medir el archivo Python " + candidate.relativePath() + ".",
                    exception);
        }
    }

    private static int stableHash(SourceCodeParseRequest request, List<SourceFileCandidate> files) {
        int hash = request.sourceRoot().path().toAbsolutePath().normalize().toString().hashCode();
        hash = 31 * hash + request.languageVersion().versionHint().hashCode();
        for (SourceFileCandidate file : files) {
            hash = 31 * hash + file.relativePath().toString().replace('\\', '/').hashCode();
        }
        return hash;
    }
}
