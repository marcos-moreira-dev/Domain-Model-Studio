package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.util.List;

/** Selección explícita de relaciones que gobiernan niveles y proximidad primaria. */
record UmlClassBackboneSelection(
        UmlClassStructuralRelationTier tier,
        List<UmlClassRelation> relations
) {
    UmlClassBackboneSelection {
        tier = tier == null ? UmlClassStructuralRelationTier.NONE : tier;
        relations = List.copyOf(relations == null ? List.of() : relations);
    }
}
