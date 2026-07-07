package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.nio.file.Path;
import java.util.List;

/** Inventario conservador de dependencias y tecnologías observadas en el proyecto. */
public record SourceTechnologyInventory(
        Path projectRoot,
        List<DetectedSourceTechnology> technologies,
        List<String> warnings
) {
    public SourceTechnologyInventory {
        if (projectRoot == null) {
            throw new IllegalArgumentException("La raíz del inventario no puede ser nula.");
        }
        technologies = List.copyOf(technologies == null ? List.of() : technologies);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }
}
