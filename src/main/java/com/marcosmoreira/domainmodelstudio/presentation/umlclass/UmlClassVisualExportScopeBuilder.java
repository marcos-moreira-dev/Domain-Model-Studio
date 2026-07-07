package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramViewKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.List;

/** Construye una copia acotada del documento para exportar solo la vista visual activa. */
final class UmlClassVisualExportScopeBuilder {

    UmlClassDiagramDocument build(
            UmlClassDiagramDocument document,
            UmlClassDiagramView selectedView,
            UmlClassDiagramFilterResult filtered
    ) {
        UmlClassDiagramFilterResult safeFiltered = filtered == null
                ? new UmlClassDiagramFilterResult(List.of(), List.of(), List.of())
                : filtered;
        String viewName = selectedView == null ? "Vista activa" : selectedView.displayName();
        UmlClassDiagramView exportView = new UmlClassDiagramView(
                "export_active_view",
                selectedView == null ? UmlClassDiagramViewKind.CUSTOM : selectedView.kind(),
                "Exportación - " + viewName,
                "Vista filtrada exportada desde el lienzo UML Clases activo.",
                selectedView == null ? List.of() : selectedView.sourceRootIds(),
                safeFiltered.modules().stream().map(UmlModuleGroup::id).toList(),
                safeFiltered.classes().stream().map(UmlClassNode::id).toList(),
                safeFiltered.relations().stream().map(UmlClassRelation::id).toList(),
                "Exportación visual acotada; el documento .dms conserva el modelo completo.");
        return new UmlClassDiagramDocument(
                document.projectName(), document.version(), document.documentDate(),
                safeFiltered.modules(), safeFiltered.classes(), safeFiltered.relations(),
                List.of(exportView), document.notes());
    }
}
