package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjection;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Mantiene y recalcula la explicación de cobertura de la vista UML activa. */
final class UmlClassViewCoverageCoordinator {
    private final UmlClassViewCoveragePolicy policy = new UmlClassViewCoveragePolicy();
    private final ObjectProperty<UmlClassViewCoverageSnapshot> snapshot =
            new SimpleObjectProperty<>(UmlClassViewCoverageSnapshot.empty());

    ObjectProperty<UmlClassViewCoverageSnapshot> property() {
        return snapshot;
    }

    UmlClassViewCoverageSnapshot current() {
        return snapshot.get();
    }

    void reset() {
        snapshot.set(UmlClassViewCoverageSnapshot.empty());
    }

    void update(
            UmlClassDiagramDocument document,
            UmlClassDiagramView selectedView,
            UmlClassDiagramFilterEngine filterEngine,
            UmlClassSearchIndex searchIndex,
            UmlClassDiagramFilterResult filtered,
            UmlClassMultiLevelProjection projection
    ) {
        if (document == null) {
            reset();
            return;
        }
        UmlClassDiagramFilterState viewOnlyState = new UmlClassDiagramFilterState(
                selectedView == null ? "" : selectedView.id(), "", null, null);
        UmlClassDiagramFilterResult viewScoped = filterEngine.apply(document, viewOnlyState, searchIndex);
        snapshot.set(policy.measure(document, selectedView, viewScoped, filtered, projection));
    }
}
