package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import java.nio.file.Path;

/** Referencia acotada a un archivo del source root; el protocolo no envía código ejecutable. */
public record PythonAnalysisFile(Path absolutePath, Path relativePath, long sizeBytes) {
    public PythonAnalysisFile {
        if (absolutePath == null || relativePath == null) {
            throw new IllegalArgumentException("Las rutas del archivo Python son obligatorias.");
        }
        absolutePath = absolutePath.toAbsolutePath().normalize();
        relativePath = relativePath.normalize();
        if (relativePath.isAbsolute() || relativePath.startsWith("..")) {
            throw new IllegalArgumentException("La ruta relativa Python debe permanecer dentro del source root.");
        }
        if (sizeBytes < 0) {
            throw new IllegalArgumentException("El tamaño del archivo Python no puede ser negativo.");
        }
    }
}
