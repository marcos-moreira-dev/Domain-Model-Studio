package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Adapta el estado mutable del ViewModel al puerto pequeño del coordinador de layout. */
final class UmlClassDiagramLayoutPortAdapter implements UmlClassDiagramLayoutCoordinator.Port {
    private final Supplier<DiagramProject> projectSupplier;
    private final Supplier<UmlClassDiagramDocument> documentSupplier;
    private final Consumer<DiagramProject> projectReplacer;
    private final Supplier<UmlClassDiagramView> selectedViewSupplier;
    private final Supplier<String> searchQuerySupplier;
    private final Supplier<UmlClassKind> classKindSupplier;
    private final Supplier<UmlRelationKind> relationKindSupplier;
    private final Runnable changeNotifier;
    private final Consumer<String> statusConsumer;

    UmlClassDiagramLayoutPortAdapter(
            Supplier<DiagramProject> projectSupplier,
            Supplier<UmlClassDiagramDocument> documentSupplier,
            Consumer<DiagramProject> projectReplacer,
            Supplier<UmlClassDiagramView> selectedViewSupplier,
            Supplier<String> searchQuerySupplier,
            Supplier<UmlClassKind> classKindSupplier,
            Supplier<UmlRelationKind> relationKindSupplier,
            Runnable changeNotifier,
            Consumer<String> statusConsumer
    ) {
        this.projectSupplier = projectSupplier;
        this.documentSupplier = documentSupplier;
        this.projectReplacer = projectReplacer;
        this.selectedViewSupplier = selectedViewSupplier;
        this.searchQuerySupplier = searchQuerySupplier;
        this.classKindSupplier = classKindSupplier;
        this.relationKindSupplier = relationKindSupplier;
        this.changeNotifier = changeNotifier;
        this.statusConsumer = statusConsumer;
    }

    @Override public DiagramProject currentProject() { return projectSupplier.get(); }
    @Override public UmlClassDiagramDocument currentDocument() { return documentSupplier.get(); }
    @Override public void replaceCurrentProject(DiagramProject project) { projectReplacer.accept(project); }
    @Override public UmlClassDiagramView selectedView() { return selectedViewSupplier.get(); }
    @Override public String searchQuery() { return searchQuerySupplier.get(); }
    @Override public UmlClassKind classKindFilter() { return classKindSupplier.get(); }
    @Override public UmlRelationKind relationKindFilter() { return relationKindSupplier.get(); }
    @Override public void notifyProjectChanged() { changeNotifier.run(); }
    @Override public void status(String message) { statusConsumer.accept(message); }
}
