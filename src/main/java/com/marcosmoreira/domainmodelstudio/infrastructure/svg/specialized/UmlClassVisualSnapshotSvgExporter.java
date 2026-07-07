package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpoint;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpointKind;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.style.ElementStyle;
import com.marcosmoreira.domainmodelstudio.domain.style.StrokePattern;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** SVG de snapshot UML 073: consume nodos, proyección 072 y rutas congeladas sin relayout. */
public final class UmlClassVisualSnapshotSvgExporter
        implements com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualSnapshotSvgExporter {

    private final SpecializedVisualSvgWriter writer;

    public UmlClassVisualSnapshotSvgExporter() {
        this(new SpecializedVisualSvgWriter());
    }

    public UmlClassVisualSnapshotSvgExporter(SpecializedVisualSvgWriter writer) {
        this.writer = Objects.requireNonNull(writer, "writer");
    }

    @Override
    public String export(UmlClassVisualExportSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        List<SpecializedSvgNode> nodes = new ArrayList<>();
        snapshot.modules().forEach(module -> nodes.add(new SpecializedSvgNode(
                VisualElementLayoutIds.umlModule(module.id()),
                module.displayName(),
                snapshot.collapsedModuleIds().contains(module.id()) ? "Paquete / módulo resumido" : "Paquete / módulo",
                details(module.path(), module.description(), module.notes()),
                "node-group " + styleToken(VisualElementLayoutIds.umlModule(module.id())))));
        snapshot.classes().forEach(umlClass -> nodes.add(new SpecializedSvgNode(
                VisualElementLayoutIds.umlClass(umlClass.id()),
                umlClass.displayName(),
                umlClass.kind().displayName(),
                details(umlClass.packageName(), umlClass.responsibility(), memberSummary(umlClass), umlClass.notes()),
                "node-uml-class " + styleToken(VisualElementLayoutIds.umlClass(umlClass.id())))));

        List<SpecializedSvgConnector> connectors = snapshot.relations().stream()
                .map(relation -> new SpecializedSvgConnector(
                        VisualElementLayoutIds.umlRelation(relation.id()),
                        endpointLayoutId(relation.source()),
                        endpointLayoutId(relation.target()),
                        relation.label().isBlank() ? relation.kind().displayName() : relation.label(),
                        relation.kind().displayName(),
                        "connector-uml connector-uml-" + relation.kind().name().toLowerCase(Locale.ROOT).replace('_', '-')
                                + " " + styleToken(VisualElementLayoutIds.umlRelation(relation.id()))))
                .toList();

        SpecializedSvgModel model = new SpecializedSvgModel(
                DiagramTypeId.UML_CLASS,
                snapshot.title(),
                "UML Clases",
                List.of(snapshot.scopeLabel(), "Nivel: " + snapshot.semanticLevel().name()),
                nodes,
                connectors);
        String svg = writer.write(model, snapshot.layout());
        return injectFrozenStyles(svg, snapshot);
    }

    private static String injectFrozenStyles(String svg, UmlClassVisualExportSnapshot snapshot) {
        String marker = "  ]]></style>";
        int index = svg.indexOf(marker);
        if (index < 0 || snapshot.styleSheet().stylesByElementId().isEmpty()) return svg;
        Set<DiagramElementId> visibleIds = java.util.stream.Stream.concat(
                        snapshot.layout().nodes().stream().map(node -> node.elementId()),
                        snapshot.layout().connectors().stream().map(connector -> connector.connectorId()))
                .collect(Collectors.toSet());
        StringBuilder css = new StringBuilder(2048);
        snapshot.styleSheet().stylesByElementId().forEach((elementId, style) -> {
            if (visibleIds.contains(elementId)) appendStyleRule(css, styleToken(elementId), style);
        });
        return svg.substring(0, index) + css + svg.substring(index);
    }

    private static void appendStyleRule(StringBuilder css, String token, ElementStyle style) {
        String fill = style.fill().color().toHex();
        String stroke = style.stroke().color().toHex();
        String text = style.text().color().toHex();
        css.append("    .").append(token).append(" .body, .").append(token).append(" .header { fill: ")
                .append(fill).append("; fill-opacity: ").append(formatOpacity(style.fill().color().opacity()))
                .append("; stroke: ").append(stroke).append("; stroke-opacity: ")
                .append(formatOpacity(style.stroke().color().opacity())).append("; stroke-width: ")
                .append(style.stroke().width()).append("; ").append(dashArray(style.stroke().pattern())).append(" }\n");
        css.append("    .").append(token).append(" text { fill: ").append(text)
                .append("; fill-opacity: ").append(formatOpacity(style.text().color().opacity()))
                .append("; font-family: '").append(cssEscape(style.text().fontFamily())).append("'; font-size: ")
                .append(style.text().fontSize()).append("px; font-weight: ")
                .append(style.text().weight().name().equals("BOLD") ? "700" : "400")
                .append("; font-style: ").append(style.text().posture().name().equals("ITALIC") ? "italic" : "normal")
                .append("; }\n");
        css.append("    .").append(token).append(" .connector-line { stroke: ").append(stroke)
                .append("; stroke-opacity: ").append(formatOpacity(style.stroke().color().opacity()))
                .append("; stroke-width: ").append(style.stroke().width()).append("; ")
                .append(dashArray(style.stroke().pattern())).append(" }\n");
        css.append("    .").append(token).append(" .connector-label { fill: ").append(text)
                .append("; fill-opacity: ").append(formatOpacity(style.text().color().opacity()))
                .append("; font-family: '").append(cssEscape(style.text().fontFamily())).append("'; font-size: ")
                .append(style.text().fontSize()).append("px; }\n");
    }

    private static String dashArray(StrokePattern pattern) {
        return switch (pattern == null ? StrokePattern.SOLID : pattern) {
            case DASHED -> "stroke-dasharray: 8 6;";
            case DOTTED -> "stroke-dasharray: 2 5;";
            case SOLID -> "stroke-dasharray: none;";
        };
    }

    private static String formatOpacity(double value) {
        if (value <= 0.0) return "0";
        if (value >= 1.0) return "1";
        return String.format(Locale.ROOT, "%.4f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static String cssEscape(String value) {
        return (value == null ? "" : value).replace("\\", "\\\\").replace("'", "\\'");
    }

    private static String styleToken(DiagramElementId elementId) {
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(elementId.value().getBytes(StandardCharsets.UTF_8));
        return "dms-wysiwyg-" + encoded;
    }

    private static com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId endpointLayoutId(
            UmlClassProjectionEndpoint endpoint
    ) {
        return endpoint.kind() == UmlClassProjectionEndpointKind.MODULE
                ? VisualElementLayoutIds.umlModule(endpoint.id())
                : VisualElementLayoutIds.umlClass(endpoint.id());
    }

    private static List<String> details(String... values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            String normalized = value == null ? "" : value.strip();
            if (!normalized.isBlank()) result.add(normalized);
        }
        return result;
    }

    private static String memberSummary(UmlClassNode node) {
        long attributes = node.members().stream()
                .filter(member -> member.kind() == com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlMemberKind.ATTRIBUTE)
                .count();
        long methods = node.members().stream()
                .filter(member -> member.kind() == com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlMemberKind.METHOD)
                .count();
        return attributes + " atributos · " + methods + " métodos";
    }
}
