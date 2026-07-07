package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportMode;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportPreview;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportRequest;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualThresholds;
import com.marcosmoreira.domainmodelstudio.application.export.VisualExportViewportPolicy;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjection;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjectionPolicy;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectedRelation;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectedRelationRoutingService;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpoint;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpointKind;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Congela la proyección visual 073 sin regenerar el layout del proyecto. */
final class UmlClassVisualExportSnapshotBuilder {
    private static final double PREVIEW_PADDING = 48.0;

    private final UmlClassMultiLevelProjectionPolicy projectionPolicy = new UmlClassMultiLevelProjectionPolicy();
    private final UmlClassProjectedRelationRoutingService routingService = new UmlClassProjectedRelationRoutingService();
    private final VisualExportViewportPolicy viewportPolicy = new VisualExportViewportPolicy();

    UmlClassVisualExportSnapshot build(UmlClassDiagramViewModel viewModel, UmlClassVisualExportRequest request) {
        Objects.requireNonNull(viewModel, "viewModel");
        UmlClassVisualExportRequest safeRequest = request == null
                ? UmlClassVisualExportRequest.currentView()
                : request;
        if (!viewModel.active() || viewModel.currentDocument() == null || viewModel.currentProject() == null) {
            throw new IllegalStateException("No hay un UML de clases activo para congelar la exportación.");
        }

        ProjectionScope scope = projectionScope(viewModel, safeRequest);
        List<NodeLayout> nodeLayouts = nodeLayouts(viewModel, scope, safeRequest.mode());
        Map<DiagramElementId, ConnectorLayout> connectorLayouts = connectorLayouts(viewModel, scope.relations(), nodeLayouts);
        DiagramLayout frozenLayout = new DiagramLayout(
                viewModel.currentProject().layouts().activeLayout().notation(),
                nodeLayouts,
                List.copyOf(connectorLayouts.values()));
        UmlClassVisualExportPreview preview = preview(scope, frozenLayout);

        return new UmlClassVisualExportSnapshot(
                viewModel.currentProject().metadata().title(),
                scope.label(),
                safeRequest.mode(),
                scope.level(),
                viewModel.activeRenderProfile(),
                frozenVisualThresholds(),
                scope.modules(),
                scope.classes(),
                scope.relations(),
                scope.collapsedModuleIds(),
                viewModel.currentProject().styleSheet(),
                frozenLayout,
                preview);
    }

    private static UmlClassVisualThresholds frozenVisualThresholds() {
        UmlClassSourceSizeIndicatorSettings.Thresholds thresholds =
                UmlClassSourceSizeIndicatorSettings.shared().thresholds();
        return new UmlClassVisualThresholds(thresholds.warning(), thresholds.critical());
    }

    private ProjectionScope projectionScope(
            UmlClassDiagramViewModel viewModel,
            UmlClassVisualExportRequest request
    ) {
        return switch (request.mode()) {
            case CURRENT_VIEW -> currentScope(viewModel);
            case SELECTION -> selectionScope(viewModel);
            case MODULE -> moduleScope(viewModel, request.moduleId());
            case COMPLETE_DIAGRAM -> projectedScope(
                    viewModel.currentDocument().modules(),
                    viewModel.currentDocument().classes(),
                    viewModel.currentDocument().relations(),
                    Set.of(),
                    Set.of(),
                    UmlClassSemanticZoomLevel.DETAIL,
                    "Diagrama completo");
            case FIXED_SEMANTIC_LEVEL -> fixedLevelScope(viewModel, request.semanticLevel());
        };
    }

    private ProjectionScope currentScope(UmlClassDiagramViewModel viewModel) {
        return new ProjectionScope(
                "Vista actual · " + viewModel.viewCoverage().viewLabel(),
                viewModel.semanticZoomLevel(),
                List.copyOf(viewModel.modules()),
                List.copyOf(viewModel.classes()),
                List.copyOf(viewModel.projectedRelations()),
                viewModel.effectiveCollapsedModuleIdsForExport());
    }

    private ProjectionScope fixedLevelScope(UmlClassDiagramViewModel viewModel, UmlClassSemanticZoomLevel level) {
        UmlClassDiagramFilterResult filtered = viewModel.filteredResultForExport();
        return projectedScope(
                filtered.modules(), filtered.classes(), filtered.relations(),
                viewModel.manuallyCollapsedModuleIdsForExport(),
                viewModel.manuallyExpandedModuleIdsForExport(),
                level,
                "Vista activa · nivel " + level.name().toLowerCase(java.util.Locale.ROOT));
    }

    private ProjectionScope moduleScope(UmlClassDiagramViewModel viewModel, String moduleId) {
        String normalized = normalize(moduleId);
        if (normalized.isBlank()) {
            normalized = viewModel.selectedModuleProperty().get() == null
                    ? ""
                    : viewModel.selectedModuleProperty().get().id();
        }
        final String selectedId = normalized;
        UmlClassDiagramDocument document = viewModel.currentDocument();
        UmlModuleGroup selected = document.moduleById(selectedId)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona un paquete/módulo válido antes de exportar."));
        Set<String> includedModuleIds = descendantModuleIds(selected, document.modules());
        List<UmlModuleGroup> modules = document.modules().stream()
                .filter(module -> includedModuleIds.contains(module.id()))
                .toList();
        List<UmlClassNode> classes = document.classes().stream()
                .filter(node -> includedModuleIds.contains(node.moduleId()))
                .toList();
        Set<String> classIds = classes.stream().map(UmlClassNode::id).collect(java.util.stream.Collectors.toSet());
        List<UmlClassRelation> relations = document.relations().stream()
                .filter(relation -> classIds.contains(relation.sourceClassId()) && classIds.contains(relation.targetClassId()))
                .toList();
        return projectedScope(modules, classes, relations, Set.of(), Set.of(), viewModel.semanticZoomLevel(),
                "Módulo · " + selected.displayName());
    }

    private ProjectionScope selectionScope(UmlClassDiagramViewModel viewModel) {
        ProjectionScope current = currentScope(viewModel);
        LinkedHashSet<String> classIds = new LinkedHashSet<>();
        LinkedHashSet<String> moduleIds = new LinkedHashSet<>();
        if (viewModel.selectedClassProperty().get() != null) classIds.add(viewModel.selectedClassProperty().get().id());
        if (viewModel.selectedModuleProperty().get() != null) moduleIds.add(viewModel.selectedModuleProperty().get().id());
        if (viewModel.selectedRelationProperty().get() != null) {
            classIds.add(viewModel.selectedRelationProperty().get().sourceClassId());
            classIds.add(viewModel.selectedRelationProperty().get().targetClassId());
        }
        if (classIds.isEmpty() && moduleIds.isEmpty()) {
            throw new IllegalArgumentException("No hay una selección UML exportable.");
        }
        current.classes().stream().filter(node -> classIds.contains(node.id()))
                .map(UmlClassNode::moduleId).forEach(moduleIds::add);
        List<UmlModuleGroup> modules = current.modules().stream().filter(module -> moduleIds.contains(module.id())).toList();
        List<UmlClassNode> classes = current.classes().stream().filter(node -> classIds.contains(node.id())).toList();
        Set<String> visibleEndpointTokens = new LinkedHashSet<>();
        modules.forEach(module -> visibleEndpointTokens.add("m:" + module.id()));
        classes.forEach(node -> visibleEndpointTokens.add("c:" + node.id()));
        List<UmlClassProjectedRelation> relations = current.relations().stream()
                .filter(relation -> visibleEndpointTokens.contains(relation.source().stableToken()))
                .filter(relation -> visibleEndpointTokens.contains(relation.target().stableToken()))
                .toList();
        return new ProjectionScope(
                "Selección actual",
                current.level(),
                modules,
                classes,
                relations,
                current.collapsedModuleIds().stream().filter(moduleIds::contains).collect(java.util.stream.Collectors.toSet()));
    }

    private ProjectionScope projectedScope(
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations,
            Set<String> collapsed,
            Set<String> expanded,
            UmlClassSemanticZoomLevel level,
            String label
    ) {
        UmlClassMultiLevelProjection projection = projectionPolicy.project(
                modules, classes, relations, collapsed, expanded, level);
        return new ProjectionScope(
                label,
                projection.level(),
                projection.modules(),
                projection.classes(),
                projection.relations(),
                projection.effectiveCollapsedModuleIds());
    }

    private List<NodeLayout> nodeLayouts(
            UmlClassDiagramViewModel viewModel,
            ProjectionScope scope,
            UmlClassVisualExportMode mode
    ) {
        List<NodeLayout> result = new ArrayList<>();
        DiagramLayout persisted = viewModel.currentProject().layouts().activeLayout();
        boolean current = mode == UmlClassVisualExportMode.CURRENT_VIEW || mode == UmlClassVisualExportMode.SELECTION;
        for (UmlModuleGroup module : scope.modules()) {
            NodeLayout layout = current && viewModel.modules().stream().anyMatch(candidate -> candidate.id().equals(module.id()))
                    ? viewModel.layoutForModule(module)
                    : persisted.nodeFor(VisualElementLayoutIds.umlModule(module.id())).orElse(null);
            if (layout == null) throw missingLayout("módulo", module.id());
            result.add(layout);
        }
        for (UmlClassNode node : scope.classes()) {
            NodeLayout layout = current && viewModel.classes().stream().anyMatch(candidate -> candidate.id().equals(node.id()))
                    ? viewModel.layoutForClass(node)
                    : persisted.nodeFor(VisualElementLayoutIds.umlClass(node.id())).orElse(null);
            if (layout == null) throw missingLayout("clase", node.id());
            result.add(layout);
        }
        return List.copyOf(result);
    }

    private Map<DiagramElementId, ConnectorLayout> connectorLayouts(
            UmlClassDiagramViewModel viewModel,
            List<UmlClassProjectedRelation> relations,
            List<NodeLayout> visibleNodes
    ) {
        Map<DiagramElementId, ConnectorLayout> routed = new LinkedHashMap<>(routingService.route(relations, visibleNodes));
        DiagramLayout persisted = viewModel.currentProject().layouts().activeLayout();
        for (UmlClassProjectedRelation relation : relations) {
            if (!relation.usesOriginalConnectorLayout()) continue;
            DiagramElementId originalId = VisualElementLayoutIds.umlRelation(relation.sourceRelationIds().getFirst());
            persisted.connectorById(originalId).ifPresent(layout -> routed.put(VisualElementLayoutIds.umlRelation(relation.id()), layout));
        }
        return routed;
    }

    private UmlClassVisualExportPreview preview(ProjectionScope scope, DiagramLayout layout) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (NodeLayout node : layout.nodes()) {
            minX = Math.min(minX, node.x());
            minY = Math.min(minY, node.y());
            maxX = Math.max(maxX, node.x() + node.width());
            maxY = Math.max(maxY, node.y() + node.height());
        }
        for (ConnectorLayout connector : layout.connectors()) {
            for (BendPoint point : connector.bendPoints()) {
                minX = Math.min(minX, point.x());
                minY = Math.min(minY, point.y());
                maxX = Math.max(maxX, point.x());
                maxY = Math.max(maxY, point.y());
            }
        }
        if (!Double.isFinite(minX)) {
            minX = minY = 0.0;
            maxX = 880.0;
            maxY = 600.0;
        }
        var viewport = viewportPolicy.viewportFor(minX, minY, Math.max(1.0, maxX - minX), Math.max(1.0, maxY - minY));
        int width = viewport.pixelWidth();
        int height = viewport.pixelHeight();
        long rawBytes;
        try {
            rawBytes = Math.multiplyExact(Math.multiplyExact((long) width, (long) height), 4L);
        } catch (ArithmeticException exception) {
            rawBytes = Long.MAX_VALUE;
        }
        int summarized = scope.relations().stream()
                .filter(relation -> !relation.usesOriginalConnectorLayout())
                .mapToInt(relation -> relation.sourceRelationIds().size())
                .sum();
        String notice = readabilityNotice(width, height, scope.classes().size(), scope.relations().size());
        return new UmlClassVisualExportPreview(
                scope.label(), width, height, scope.classes().size(), scope.modules().size(),
                scope.relations().size(), summarized, rawBytes, notice);
    }

    private static String readabilityNotice(int width, int height, int classes, int connectors) {
        if (width > 14_000 || height > 14_000) {
            return "Proyección muy extensa: revisa la vista antes de exportar; la estrategia profesional de diagramas gigantes corresponde a 074.";
        }
        if (classes > 220 || connectors > 600) {
            return "Alta densidad visual: confirma que la proyección elegida sea realmente la que deseas entregar.";
        }
        return "Composición congelada y comparable con la proyección elegida.";
    }

    private static IllegalStateException missingLayout(String kind, String id) {
        return new IllegalStateException("La proyección elegida contiene " + kind + " sin layout ya calculado: " + id
                + ". Abre/materializa esa vista antes de exportarla; 073 no recalcula layouts a escondidas.");
    }

    private static Set<String> descendantModuleIds(UmlModuleGroup root, List<UmlModuleGroup> modules) {
        String rootPath = canonicalPath(root.path());
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        ids.add(root.id());
        if (rootPath.isBlank()) return ids;
        for (UmlModuleGroup module : modules) {
            String path = canonicalPath(module.path());
            if (path.equals(rootPath) || path.startsWith(rootPath + "/")) ids.add(module.id());
        }
        return ids;
    }

    private static String canonicalPath(String value) {
        return normalize(value).replace('\\', '/').replace('.', '/').replaceAll("/+", "/").replaceAll("^/|/$", "");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record ProjectionScope(
            String label,
            UmlClassSemanticZoomLevel level,
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes,
            List<UmlClassProjectedRelation> relations,
            Set<String> collapsedModuleIds
    ) {
        ProjectionScope {
            modules = List.copyOf(modules == null ? List.of() : modules);
            classes = List.copyOf(classes == null ? List.of() : classes);
            relations = List.copyOf(relations == null ? List.of() : relations);
            collapsedModuleIds = Set.copyOf(collapsedModuleIds == null ? Set.of() : collapsedModuleIds);
        }
    }
}
