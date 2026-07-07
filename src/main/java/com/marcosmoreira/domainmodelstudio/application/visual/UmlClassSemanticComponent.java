package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;

/** Componente fuertemente conexa estable del grafo semántico UML. */
public record UmlClassSemanticComponent(
        String id,
        List<String> classIds,
        boolean cyclic
) {
    public UmlClassSemanticComponent {
        id = id == null ? "" : id.strip();
        classIds = List.copyOf(classIds == null ? List.of() : classIds);
        if (id.isBlank()) throw new IllegalArgumentException("El id de la componente no puede estar vacío.");
        if (classIds.isEmpty()) throw new IllegalArgumentException("Una componente debe contener al menos una clase.");
    }
}
