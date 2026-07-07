package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import java.util.Set;

/** Diferencias semánticas estables entre el UML vigente y una nueva lectura del código. */
public record SourceCodeSemanticDiff(
        Set<String> addedModuleIds,
        Set<String> removedModuleIds,
        Set<String> modifiedModuleIds,
        Set<String> addedClassIds,
        Set<String> removedClassIds,
        Set<String> modifiedClassIds,
        Set<String> addedRelationIds,
        Set<String> removedRelationIds,
        Set<String> modifiedRelationIds,
        Set<String> affectedModuleIds
) {
    public SourceCodeSemanticDiff {
        addedModuleIds = immutable(addedModuleIds);
        removedModuleIds = immutable(removedModuleIds);
        modifiedModuleIds = immutable(modifiedModuleIds);
        addedClassIds = immutable(addedClassIds);
        removedClassIds = immutable(removedClassIds);
        modifiedClassIds = immutable(modifiedClassIds);
        addedRelationIds = immutable(addedRelationIds);
        removedRelationIds = immutable(removedRelationIds);
        modifiedRelationIds = immutable(modifiedRelationIds);
        affectedModuleIds = immutable(affectedModuleIds);
    }

    public boolean hasChanges() {
        return !(addedModuleIds.isEmpty()
                && removedModuleIds.isEmpty()
                && modifiedModuleIds.isEmpty()
                && addedClassIds.isEmpty()
                && removedClassIds.isEmpty()
                && modifiedClassIds.isEmpty()
                && addedRelationIds.isEmpty()
                && removedRelationIds.isEmpty()
                && modifiedRelationIds.isEmpty());
    }

    public int changeCount() {
        return addedModuleIds.size() + removedModuleIds.size() + modifiedModuleIds.size()
                + addedClassIds.size() + removedClassIds.size() + modifiedClassIds.size()
                + addedRelationIds.size() + removedRelationIds.size() + modifiedRelationIds.size();
    }

    public String summary() {
        if (!hasChanges()) {
            return "sin cambios semánticos";
        }
        return addedClassIds.size() + " clases nuevas, "
                + removedClassIds.size() + " eliminadas, "
                + modifiedClassIds.size() + " modificadas; "
                + addedRelationIds.size() + " relaciones nuevas, "
                + removedRelationIds.size() + " eliminadas y "
                + modifiedRelationIds.size() + " modificadas";
    }

    private static Set<String> immutable(Set<String> values) {
        return Set.copyOf(values == null ? Set.of() : values);
    }
}
