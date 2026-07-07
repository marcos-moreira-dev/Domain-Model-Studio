package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportMode;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportPreview;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualThresholds;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectedRelation;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpoint;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlSourceImportRenderProfile;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorMarker;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.MarkerOrientation;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.notation.NotationType;
import com.marcosmoreira.domainmodelstudio.domain.style.DiagramStyleSheet;
import com.marcosmoreira.domainmodelstudio.domain.style.ElementStyle;
import com.marcosmoreira.domainmodelstudio.domain.style.FillStyle;
import com.marcosmoreira.domainmodelstudio.domain.style.RgbaColor;
import com.marcosmoreira.domainmodelstudio.domain.style.StrokePattern;
import com.marcosmoreira.domainmodelstudio.domain.style.StrokeStyle;
import com.marcosmoreira.domainmodelstudio.domain.style.TextStyle;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class Tanda073UmlSnapshotSvgParityTest {

    @Test
    void svgConsumesFrozenRouteAndFrozenExplicitStylesWithoutRelayout() {
        UmlClassNode a = node("a");
        UmlClassNode b = node("b");
        UmlClassProjectedRelation relation = new UmlClassProjectedRelation(
                "r1", UmlClassProjectionEndpoint.umlClass("a"), UmlClassProjectionEndpoint.umlClass("b"),
                UmlRelationKind.DEPENDENCY, "usa", List.of("r1"));
        NodeLayout aLayout = NodeLayout.at("uml-class:a", 40, 80, 180, 110);
        NodeLayout bLayout = NodeLayout.at("uml-class:b", 620, 320, 180, 110);
        ConnectorLayout route = new ConnectorLayout(
                VisualElementLayoutIds.umlRelation("r1"), aLayout.elementId(), bLayout.elementId(),
                AnchorSide.RIGHT, AnchorSide.LEFT, ConnectorPathKind.ORTHOGONAL,
                List.of(BendPoint.of(360, 135), BendPoint.of(360, 375)),
                ConnectorMarker.NONE, ConnectorMarker.NONE,
                MarkerOrientation.AUTO, MarkerOrientation.AUTO, true);
        DiagramLayout layout = new DiagramLayout(NotationType.CHEN, List.of(aLayout, bLayout), List.of(route));
        ElementStyle explicit = new ElementStyle(
                FillStyle.of(RgbaColor.rgb(12, 34, 56)),
                new StrokeStyle(RgbaColor.rgb(210, 40, 60), 3.0, StrokePattern.DASHED),
                TextStyle.defaultDesktop().withColor(RgbaColor.rgb(5, 6, 7)));
        DiagramStyleSheet styleSheet = DiagramStyleSheet.defaults()
                .withElementStyle(aLayout.elementId(), explicit)
                .withElementStyle(route.connectorId(), explicit);
        UmlClassVisualExportSnapshot snapshot = new UmlClassVisualExportSnapshot(
                "Proyecto", "Vista actual", UmlClassVisualExportMode.CURRENT_VIEW,
                UmlClassSemanticZoomLevel.DETAIL, UmlSourceImportRenderProfile.DETAILED, UmlClassVisualThresholds.defaults(), List.of(), List.of(a, b), List.of(relation), Set.of(),
                styleSheet, layout,
                new UmlClassVisualExportPreview("Vista actual", 900, 600, 2, 0, 1, 0, 2_160_000, "Lista"));

        String svg = new UmlClassVisualSnapshotSvgExporter().export(snapshot);

        Matcher points = Pattern.compile("<polyline class=\"connector-line\" points=\"([^\"]+)\"")
                .matcher(svg);
        assertTrue(points.find(), "debe exportar la polilínea congelada");
        String[] routePoints = points.group(1).strip().split("\\s+");
        assertTrue(routePoints.length >= 4, "la ruta debe conservar sus dos codos");
        double[] firstBend = xy(routePoints[1]);
        double[] secondBend = xy(routePoints[2]);
        assertTrue(Math.abs(firstBend[0] - secondBend[0]) < 0.001,
                "los codos congelados comparten el mismo canal vertical");
        assertTrue(Math.abs((secondBend[1] - firstBend[1]) - 240.0) < 0.001,
                "el SVG debe conservar la distancia exacta entre codos del snapshot");
        assertTrue(svg.contains("#0C2238"), "debe congelar el relleno explícito del nodo");
        assertTrue(svg.contains("#D2283C"), "debe congelar el trazo explícito");
        assertTrue(svg.contains("stroke-width: 3.0"));
    }

    private static double[] xy(String point) {
        String[] parts = point.split(",");
        return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1])};
    }

    private static UmlClassNode node(String id) {
        return new UmlClassNode(id, "", id.toUpperCase(), "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }
}
