package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramViewKind;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Selecciona una vista inicial que realmente contenga clases; evita aperturas en blanco por vistas obsoletas. */
final class UmlClassInitialViewPolicy {

    Optional<UmlClassDiagramView> choose(
            UmlClassDiagramDocument document,
            UmlClassDiagramFilterEngine filterEngine,
            UmlClassSearchIndex searchIndex
    ) {
        if (document == null || document.classes().isEmpty() || document.views().isEmpty()) {
            return Optional.empty();
        }
        List<UmlClassDiagramView> ordered = document.views().stream()
                .sorted(Comparator.comparingInt(this::priority))
                .toList();
        for (UmlClassDiagramView view : ordered) {
            UmlClassDiagramFilterResult result = filterEngine.apply(
                    document,
                    new UmlClassDiagramFilterState(view.id(), "", null, null),
                    searchIndex);
            if (!result.classes().isEmpty()) {
                return Optional.of(view);
            }
        }
        // Si todas las vistas persistidas quedaron obsoletas, null significa vista global sin filtro.
        return Optional.empty();
    }

    private int priority(UmlClassDiagramView view) {
        return switch (view.kind()) {
            case SUMMARY -> 0;
            case BACKEND, FRONTEND, SOURCE_ROOT, INTEGRATION -> 1;
            case CUSTOM -> 2;
            case FULL -> 3;
        };
    }
}
