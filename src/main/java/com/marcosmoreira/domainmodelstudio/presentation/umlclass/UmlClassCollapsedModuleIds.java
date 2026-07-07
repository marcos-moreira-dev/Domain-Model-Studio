package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import java.util.LinkedHashSet;
import java.util.Set;

/** Filtra el estado de colapso persistido para conservar solo módulos UML existentes. */
final class UmlClassCollapsedModuleIds {
    private UmlClassCollapsedModuleIds() {
    }

    static Set<String> from(DiagramProject project, UmlClassDiagramDocument document) {
        if (project == null || document == null) {
            return Set.of();
        }
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String groupId : project.viewState().collapsedGroups()) {
            if (document.moduleById(groupId).isPresent()) {
                result.add(groupId);
            }
        }
        return Set.copyOf(result);
    }
}
