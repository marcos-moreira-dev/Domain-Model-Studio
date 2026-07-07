package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;
import java.util.Objects;

/** Componente débilmente conexa de un grafo UML Clases. */
public record UmlClassDisconnectedComponent(
        String id,
        List<String> classIds,
        int internalRelationCount
) {
    public UmlClassDisconnectedComponent {
        id = Objects.requireNonNull(id, "id");
        classIds = List.copyOf(classIds == null ? List.of() : classIds);
        internalRelationCount = Math.max(0, internalRelationCount);
        if (classIds.isEmpty()) {
            throw new IllegalArgumentException("Una componente desconectada debe contener al menos una clase.");
        }
    }

    public int classCount() {
        return classIds.size();
    }
}
