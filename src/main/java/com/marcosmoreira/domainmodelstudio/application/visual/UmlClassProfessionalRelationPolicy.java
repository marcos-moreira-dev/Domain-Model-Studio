package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.List;

/** Prioriza relaciones estructurales para construir la columna vertebral del UML. */
final class UmlClassProfessionalRelationPolicy {

    List<UmlClassRelation> hierarchyRelations(List<UmlClassRelation> relations) {
        return filter(relations, UmlClassStructuralRelationTier.HIERARCHY);
    }

    UmlClassBackboneSelection backboneSelection(List<UmlClassRelation> relations) {
        List<UmlClassRelation> hierarchy = filter(relations, UmlClassStructuralRelationTier.HIERARCHY);
        if (!hierarchy.isEmpty()) return new UmlClassBackboneSelection(UmlClassStructuralRelationTier.HIERARCHY, hierarchy);

        List<UmlClassRelation> ownership = filter(relations, UmlClassStructuralRelationTier.OWNERSHIP);
        if (!ownership.isEmpty()) return new UmlClassBackboneSelection(UmlClassStructuralRelationTier.OWNERSHIP, ownership);

        List<UmlClassRelation> associations = filter(relations, UmlClassStructuralRelationTier.ASSOCIATION);
        if (!associations.isEmpty()) {
            return new UmlClassBackboneSelection(UmlClassStructuralRelationTier.ASSOCIATION, associations);
        }

        List<UmlClassRelation> dependencies = filter(relations, UmlClassStructuralRelationTier.DEPENDENCY);
        if (!dependencies.isEmpty()) {
            return new UmlClassBackboneSelection(UmlClassStructuralRelationTier.DEPENDENCY, dependencies);
        }
        return new UmlClassBackboneSelection(UmlClassStructuralRelationTier.NONE, List.of());
    }

    /**
     * Para ordenar módulos las dependencias débiles solo mandan cuando no existe ninguna
     * relación estructural más fuerte en el documento.
     */
    List<UmlClassRelation> moduleOrderingRelations(List<UmlClassRelation> relations) {
        List<UmlClassRelation> safe = relations == null ? List.of() : relations.stream()
                .filter(java.util.Objects::nonNull)
                .toList();
        List<UmlClassRelation> structural = safe.stream()
                .filter(relation -> relation.kind() != UmlRelationKind.DEPENDENCY)
                .toList();
        return structural.isEmpty() ? safe : structural;
    }

    int priorityOf(UmlClassRelation relation) {
        UmlClassStructuralRelationTier tier = tierOf(relation);
        return switch (tier) {
            case HIERARCHY -> 0;
            case OWNERSHIP -> 10;
            case ASSOCIATION -> 20;
            case DEPENDENCY -> 30;
            case NONE -> 40;
        };
    }

    private static List<UmlClassRelation> filter(
            List<UmlClassRelation> relations,
            UmlClassStructuralRelationTier tier
    ) {
        List<UmlClassRelation> safe = relations == null ? List.of() : relations;
        return safe.stream()
                .filter(java.util.Objects::nonNull)
                .filter(relation -> tierOf(relation) == tier)
                .toList();
    }

    private static UmlClassStructuralRelationTier tierOf(UmlClassRelation relation) {
        if (relation == null || relation.kind() == null) return UmlClassStructuralRelationTier.NONE;
        return switch (relation.kind()) {
            case INHERITANCE, IMPLEMENTATION -> UmlClassStructuralRelationTier.HIERARCHY;
            case COMPOSITION, AGGREGATION -> UmlClassStructuralRelationTier.OWNERSHIP;
            case ASSOCIATION -> UmlClassStructuralRelationTier.ASSOCIATION;
            case DEPENDENCY -> UmlClassStructuralRelationTier.DEPENDENCY;
        };
    }
}
