package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import java.util.Objects;

/** Fachada del prototipo Tanda 051: detecta raíces y produce un recorrido semántico reproducible. */
public final class UmlClassSemanticLayoutPrototype {
    private final UmlClassSemanticTraversalPolicy traversalPolicy = new UmlClassSemanticTraversalPolicy();
    private final UmlClassSemanticGraphAnalyzer graphAnalyzer = new UmlClassSemanticGraphAnalyzer();
    private final UmlClassHierarchicalLayoutPolicy hierarchicalLayoutPolicy = new UmlClassHierarchicalLayoutPolicy();

    public UmlClassSemanticCondensationPlan condensationPlan(UmlClassDiagramDocument document) {
        return graphAnalyzer.analyze(document);
    }

    public UmlClassHierarchicalLayoutPlan hierarchicalPlan(UmlClassDiagramDocument document) {
        return hierarchicalLayoutPolicy.plan(document);
    }

    public UmlClassSemanticLayoutPlan plan(UmlClassDiagramDocument document) {
        Objects.requireNonNull(document, "document");
        UmlClassSemanticTraversalPolicy.Traversal traversal =
                traversalPolicy.traverse(document.classes(), document.relations());
        return new UmlClassSemanticLayoutPlan(
                traversal.rootIds(),
                traversal.orderedNodes().stream().map(node -> node.id()).toList(),
                traversal.depthById());
    }
}
