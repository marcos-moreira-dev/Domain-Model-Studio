package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.diagram.ProjectType;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

final class SequenceVisualSvgDiagramExporterTest {

    @Test
    void exportsSequenceAsVectorLifelinesAndMessages() {
        BehaviorNode user = new BehaviorNode("usuario", BehaviorNodeKind.PARTICIPANT, "Usuario", "", "", "", 0);
        BehaviorNode screen = new BehaviorNode("pantalla", BehaviorNodeKind.PARTICIPANT, "Pantalla", "", "", "", 1);
        BehaviorNode service = new BehaviorNode("servicio", BehaviorNodeKind.PARTICIPANT, "Servicio", "", "", "", 2);
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Login",
                "borrador",
                LocalDate.now(),
                BehaviorDiagramKind.UML_SEQUENCE,
                List.of(user, screen, service),
                List.of(
                        new BehaviorEdge("m1", "usuario", "pantalla", BehaviorEdgeKind.MESSAGE, "ingresa credenciales", "", ""),
                        new BehaviorEdge("m2", "pantalla", "servicio", BehaviorEdgeKind.MESSAGE, "validar", "", ""),
                        new BehaviorEdge("m3", "servicio", "pantalla", BehaviorEdgeKind.RETURN_MESSAGE, "respuesta", "", "")
                ),
                "");
        DiagramProject project = DiagramProject.blank("login", "Login", ProjectType.CONCEPTUAL_MODEL, DiagramTypeId.UML_SEQUENCE)
                .withBehaviorDiagram(document);
        project = new VisualLayoutService().ensureVisualLayout(project);

        String svg = new SpecializedVisualSvgDiagramExporter().export(project);

        assertTrue(svg.contains("sequence-lifeline"));
        assertTrue(svg.contains("sequence-message"));
        assertTrue(svg.contains("sequence-message-return"));
        assertFalse(svg.contains("data:image"));
        assertFalse(svg.contains("<image"));
    }

    @Test
    void exportsSequenceRowsWithReadableVerticalSpacingAndWrappedLabels() {
        BehaviorNode user = new BehaviorNode("usuario", BehaviorNodeKind.PARTICIPANT, "Usuario", "", "", "", 0);
        BehaviorNode api = new BehaviorNode("api", BehaviorNodeKind.PARTICIPANT, "API de identidad", "", "", "", 1);
        BehaviorNode db = new BehaviorNode("db", BehaviorNodeKind.PARTICIPANT, "Base de datos", "", "", "", 2);
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Autenticación profesional",
                "borrador",
                LocalDate.now(),
                BehaviorDiagramKind.UML_SEQUENCE,
                List.of(user, api, db),
                List.of(
                        new BehaviorEdge("relacion_1", "usuario", "api", BehaviorEdgeKind.MESSAGE,
                                "envía credenciales capturadas desde el formulario principal", "", ""),
                        new BehaviorEdge("relacion_2", "api", "db", BehaviorEdgeKind.MESSAGE,
                                "consulta usuario, estado y permisos", "", ""),
                        new BehaviorEdge("relacion_3", "db", "api", BehaviorEdgeKind.RETURN_MESSAGE,
                                "devuelve datos de identidad", "", "")
                ),
                "");
        DiagramProject project = DiagramProject.blank("auth", "Autenticación", ProjectType.CONCEPTUAL_MODEL, DiagramTypeId.UML_SEQUENCE)
                .withBehaviorDiagram(document);
        project = new VisualLayoutService().ensureVisualLayout(project);

        String svg = new SpecializedVisualSvgDiagramExporter().export(project);

        assertTrue(svg.contains("y1=\"230.00\""));
        assertTrue(svg.contains("y1=\"338.00\""));
        assertTrue(svg.contains("y1=\"446.00\""));
        assertTrue(svg.contains("<tspan"), "las etiquetas largas deben poder ocupar varias líneas SVG");
        assertTrue(svg.contains("sequence-message-return"));
        assertTrue(svg.contains("sequence-arrow-open"));
    }

    @Test
    void exportsCombinedFragmentAtTimelinePositionWithoutTreatingItAsGenericNote() {
        BehaviorNode actor = new BehaviorNode("actor", BehaviorNodeKind.PARTICIPANT, "Usuario", "", "", "", 0);
        BehaviorNode api = new BehaviorNode("api", BehaviorNodeKind.PARTICIPANT, "API", "", "", "", 1);
        BehaviorNode fragment = new BehaviorNode("alt_error", BehaviorNodeKind.FRAGMENT,
                "alt | id: alt-error | titulo: Credenciales inválidas | rango: 2..3 | operandos: [Usuario inexistente]; [Contraseña incorrecta]",
                "", "", "", 2);
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Alternativas",
                "borrador",
                LocalDate.now(),
                BehaviorDiagramKind.UML_SEQUENCE,
                List.of(actor, api, fragment),
                List.of(
                        new BehaviorEdge("relacion_1", "actor", "api", BehaviorEdgeKind.MESSAGE, "enviar credenciales", "", ""),
                        new BehaviorEdge("relacion_2", "api", "actor", BehaviorEdgeKind.RETURN_MESSAGE, "mostrar error", "", "")
                ),
                "");
        DiagramProject project = DiagramProject.blank("alt", "Alternativas", ProjectType.CONCEPTUAL_MODEL, DiagramTypeId.UML_SEQUENCE)
                .withBehaviorDiagram(document);
        project = new VisualLayoutService().ensureVisualLayout(project);

        String svg = new SpecializedVisualSvgDiagramExporter().export(project);

        assertTrue(svg.contains("sequence-fragment"));
        assertTrue(svg.contains(">alt<"));
        assertTrue(svg.contains("Usuario inexistente"));
        assertTrue(svg.contains("Contraseña incorrecta"));
        assertTrue(svg.contains("y=\"304.00\""),
                "el fragmento debe seguir la línea temporal de la secuencia, no el offset genérico de nodos");
    }

}
