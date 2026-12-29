package com.marcosmoreira.domainmodelstudio.application.layout;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipElement;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.infrastructure.markdown.MarkdownDiagramParser;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConceptualAutoLayoutReadabilityTest {

    @Test
    void relationshipDiamondsFindFreeSpotsAndConnectorsAvoidTopDetours() throws Exception {
        DiagramProject imported = new MarkdownDiagramParser()
                .parse(Path.of("examples", "markdown", "diagramas", "conceptual_model_colegio_minimo_importable.md"));
        DiagramProject laid = new GenerateInitialChenLayoutUseCase().generate(imported);
        var layout = laid.layouts().activeLayout();
        double top = layout.nodes().stream().mapToDouble(NodeLayout::y).min().orElse(0.0);

        for (ConnectorLayout connector : layout.connectors()) {
            for (var bend : connector.bendPoints()) {
                assertTrue(bend.y() >= top,
                        "Ningún conector debe rutearse por encima del diagrama (tope feo): " + connector.connectorId());
            }
        }

        Set<DiagramElementId> relationshipIds = new HashSet<>();
        for (RelationshipElement relationship : laid.model().relationships()) {
            relationshipIds.add(relationship.id());
        }
        for (DiagramElementId relationshipId : relationshipIds) {
            NodeLayout diamond = layout.nodeFor(relationshipId).orElseThrow();
            for (NodeLayout node : layout.nodes()) {
                if (relationshipIds.contains(node.elementId())) {
                    continue;
                }
                boolean overlap = diamond.x() < node.x() + node.width()
                        && node.x() < diamond.x() + diamond.width()
                        && diamond.y() < node.y() + node.height()
                        && node.y() < diamond.y() + diamond.height();
                assertFalse(overlap, "El rombo de relación no debe pisar a " + node.elementId());
            }
        }
    }
}
