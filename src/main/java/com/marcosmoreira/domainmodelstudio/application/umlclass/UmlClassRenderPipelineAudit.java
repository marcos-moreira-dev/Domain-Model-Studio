package com.marcosmoreira.domainmodelstudio.application.umlclass;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Auditoría pequeña y determinista del pipeline código -> UML -> vista -> layout -> canvas.
 *
 * <p>No renderiza ni relee el repositorio. Solo contrasta contratos ya materializados para
 * localizar la primera frontera donde desaparecen clases que sí existían en la etapa anterior.</p>
 */
public final class UmlClassRenderPipelineAudit {

    public enum Stage {
        SOURCE_MODEL,
        UML_MAPPING,
        ACTIVE_VIEW,
        VISUAL_LAYOUT,
        CANVAS,
        READY
    }

    public record Report(
            Stage stage,
            boolean ready,
            int parsedTypeCount,
            int umlClassCount,
            int visibleClassCount,
            int layoutClassCount,
            int canvasClassCount,
            List<String> missingIds,
            String message
    ) {
        public Report {
            stage = stage == null ? Stage.SOURCE_MODEL : stage;
            missingIds = List.copyOf(missingIds == null ? List.of() : missingIds);
            message = message == null ? "" : message.strip();
        }

        public static Report notAudited() {
            return new Report(Stage.SOURCE_MODEL, false, 0, 0, 0, 0, 0, List.of(),
                    "Pipeline UML todavía no auditado.");
        }
    }

    public Report auditMapping(int parsedTypeCount, UmlClassDiagramDocument document) {
        int safeParsed = Math.max(0, parsedTypeCount);
        int umlClasses = document == null ? 0 : document.classes().size();
        if (safeParsed == 0) {
            return new Report(Stage.SOURCE_MODEL, false, 0, umlClasses, 0, 0, 0, List.of(),
                    "El modelo neutral no contiene tipos para proyectar a UML.");
        }
        if (umlClasses == 0) {
            return new Report(Stage.UML_MAPPING, false, safeParsed, 0, 0, 0, 0, List.of(),
                    "El modelo neutral contiene tipos, pero el mapper UML produjo cero clases.");
        }
        return new Report(Stage.READY, true, safeParsed, umlClasses, 0, 0, 0, List.of(),
                "Mapeo código -> UML consistente.");
    }

    public void requireMappingIntegrity(int parsedTypeCount, UmlClassDiagramDocument document) {
        Report report = auditMapping(parsedTypeCount, document);
        if (report.stage() == Stage.UML_MAPPING) {
            throw new IllegalStateException(report.message());
        }
    }

    public Report auditVisual(
            UmlClassDiagramDocument document,
            Collection<UmlClassNode> visibleClasses,
            DiagramLayout layout
    ) {
        int umlClasses = document == null ? 0 : document.classes().size();
        Set<String> visibleIds = classIds(visibleClasses);
        if (umlClasses == 0) {
            return new Report(Stage.UML_MAPPING, false, 0, 0, visibleIds.size(), 0, 0, List.of(),
                    "El documento UML no contiene clases renderizables.");
        }
        if (visibleIds.isEmpty()) {
            return new Report(Stage.ACTIVE_VIEW, false, 0, umlClasses, 0, 0, 0, List.of(),
                    "El documento contiene clases, pero la vista o filtros activos producen cero clases visibles.");
        }
        Set<String> layoutIds = new LinkedHashSet<>();
        if (layout != null) {
            for (UmlClassNode node : visibleClasses == null ? List.<UmlClassNode>of() : visibleClasses) {
                if (layout.nodeFor(VisualElementLayoutIds.umlClass(node.id())).isPresent()) {
                    layoutIds.add(node.id());
                }
            }
        }
        List<String> missing = visibleIds.stream().filter(id -> !layoutIds.contains(id)).toList();
        if (!missing.isEmpty()) {
            return new Report(Stage.VISUAL_LAYOUT, false, 0, umlClasses, visibleIds.size(), layoutIds.size(), 0,
                    missing, "Hay clases visibles sin NodeLayout; el canvas puede quedar parcial o en blanco.");
        }
        return new Report(Stage.CANVAS, false, 0, umlClasses, visibleIds.size(), layoutIds.size(), 0, List.of(),
                "Vista y layout UML consistentes; falta auditar los nodos emitidos por el canvas.");
    }

    public Report auditCanvas(
            UmlClassDiagramDocument document,
            Collection<UmlClassNode> visibleClasses,
            DiagramLayout layout,
            Collection<String> canvasClassIds
    ) {
        Report visual = auditVisual(document, visibleClasses, layout);
        if (visual.stage() != Stage.CANVAS) {
            return visual;
        }
        Set<String> visibleIds = classIds(visibleClasses);
        Set<String> canvasIds = normalizedIds(canvasClassIds);
        List<String> missing = visibleIds.stream().filter(id -> !canvasIds.contains(id)).toList();
        if (!missing.isEmpty()) {
            return new Report(Stage.CANVAS, false, visual.parsedTypeCount(), visual.umlClassCount(),
                    visual.visibleClassCount(), visual.layoutClassCount(), canvasIds.size(), missing,
                    "El adapter del canvas omitió clases que sí tienen vista y layout.");
        }
        return new Report(Stage.READY, true, visual.parsedTypeCount(), visual.umlClassCount(),
                visual.visibleClassCount(), visual.layoutClassCount(), canvasIds.size(), List.of(),
                "Pipeline UML listo hasta el canvas.");
    }

    private static Set<String> classIds(Collection<UmlClassNode> classes) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        if (classes != null) {
            for (UmlClassNode node : classes) {
                if (node != null && !node.id().isBlank()) {
                    ids.add(node.id());
                }
            }
        }
        return ids;
    }

    private static Set<String> normalizedIds(Collection<String> ids) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (ids != null) {
            for (String id : ids) {
                String normalized = Objects.toString(id, "").strip();
                if (!normalized.isBlank()) {
                    result.add(normalized);
                }
            }
        }
        return result;
    }
}
