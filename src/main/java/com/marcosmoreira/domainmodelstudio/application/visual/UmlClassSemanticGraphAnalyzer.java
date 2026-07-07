package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import java.util.Objects;

/** Fachada Tanda 052 para ciclos, SCC y condensación DAG del grafo UML semántico. */
public final class UmlClassSemanticGraphAnalyzer {
    private final UmlClassStronglyConnectedComponentsPolicy sccPolicy = new UmlClassStronglyConnectedComponentsPolicy();
    private final UmlClassCondensationDagPolicy condensationPolicy = new UmlClassCondensationDagPolicy();

    public UmlClassSemanticCondensationPlan analyze(UmlClassDiagramDocument document) {
        Objects.requireNonNull(document, "document");
        UmlClassSemanticDirectedGraph graph = UmlClassSemanticDirectedGraph.from(document.classes(), document.relations());
        return condensationPolicy.condense(graph, sccPolicy.analyze(graph));
    }
}
