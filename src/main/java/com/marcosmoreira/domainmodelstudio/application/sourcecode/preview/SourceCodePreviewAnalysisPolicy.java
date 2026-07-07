package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import java.util.Objects;

/** Decide cuándo la vista previa puede permitirse un parseo neutral profundo. */
public final class SourceCodePreviewAnalysisPolicy {
    static final int DEFAULT_MAX_DEEP_PREVIEW_FILES = 120;
    static final int DEFAULT_MAX_PYTHON_DEEP_PREVIEW_FILES = 40;

    private final int maxDeepPreviewFiles;
    private final int maxPythonDeepPreviewFiles;

    public SourceCodePreviewAnalysisPolicy() {
        this(DEFAULT_MAX_DEEP_PREVIEW_FILES, DEFAULT_MAX_PYTHON_DEEP_PREVIEW_FILES);
    }

    public SourceCodePreviewAnalysisPolicy(int maxDeepPreviewFiles, int maxPythonDeepPreviewFiles) {
        if (maxDeepPreviewFiles < 1 || maxPythonDeepPreviewFiles < 1) {
            throw new IllegalArgumentException("Los límites de preview profundo deben ser positivos.");
        }
        this.maxDeepPreviewFiles = maxDeepPreviewFiles;
        this.maxPythonDeepPreviewFiles = maxPythonDeepPreviewFiles;
    }

    public Decision decide(SourceScanResult scan) {
        Objects.requireNonNull(scan, "scan");
        int totalFiles = scan.files().size();
        if (totalFiles == 0) {
            return Decision.allow();
        }

        boolean containsPython = scan.files().stream()
                .anyMatch(file -> file.language() == SourceLanguage.PYTHON);
        if (containsPython && totalFiles > maxPythonDeepPreviewFiles) {
            return Decision.defer("La vista previa omitió el parseo profundo de relaciones porque el proyecto Python tiene "
                    + totalFiles + " archivos. El análisis completo se ejecutará una sola vez al confirmar la importación.");
        }
        if (totalFiles > maxDeepPreviewFiles) {
            return Decision.defer("La vista previa omitió el parseo profundo de relaciones porque el repositorio tiene "
                    + totalFiles + " archivos. El análisis completo se ejecutará al confirmar la importación.");
        }
        return Decision.allow();
    }

    public record Decision(boolean deepAnalysisAllowed, String message) {
        public Decision {
            message = message == null ? "" : message.strip();
        }

        static Decision allow() {
            return new Decision(true, "");
        }

        static Decision defer(String message) {
            return new Decision(false, message);
        }
    }
}
