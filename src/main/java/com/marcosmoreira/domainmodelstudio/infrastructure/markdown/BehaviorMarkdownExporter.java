package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import com.marcosmoreira.domainmodelstudio.application.behavior.SequenceMessageOrderPolicy;
import com.marcosmoreira.domainmodelstudio.application.export.MarkdownDiagramExporter;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.SequenceCombinedFragmentSpec;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.util.List;
import java.util.Objects;

/** Exporta Markdown oficial para BPMN básico, flujo operativo y UML de comportamiento. */
public final class BehaviorMarkdownExporter implements MarkdownDiagramExporter {

    private final SequenceMessageOrderPolicy sequenceMessageOrderPolicy = new SequenceMessageOrderPolicy();

    @Override
    public String export(DiagramProject project) {
        Objects.requireNonNull(project, "project");
        BehaviorDiagramDocument document = project.behaviorDiagram()
                .orElseThrow(() -> new IllegalArgumentException("El proyecto no contiene diagrama de comportamiento."));
        StringBuilder builder = new StringBuilder();
        builder.append("---\n");
        builder.append("dms_version: \"1\"\n");
        builder.append("diagram_type: \"").append(document.diagramKind().diagramTypeId().value()).append("\"\n");
        builder.append("name: \"").append(escape(document.projectName())).append("\"\n");
        builder.append("sample_kind: \"exported\"\n");
        builder.append("domain: \"general\"\n");
        builder.append("status: \"importable\"\n");
        builder.append("importable: true\n");
        builder.append("intended_output: \"diagrama visual\"\n");
        builder.append("---\n\n");
        writeBody(builder, document);
        return builder.toString();
    }

    private void writeBody(StringBuilder builder, BehaviorDiagramDocument document) {
        if (document.diagramKind() == BehaviorDiagramKind.UML_SEQUENCE) {
            writeSequenceBody(builder, document);
            return;
        }
        BehaviorDiagramKind kind = document.diagramKind();
        if (kind == BehaviorDiagramKind.UML_USE_CASE) {
            writeUseCaseBody(builder, document);
            return;
        }
        if (kind == BehaviorDiagramKind.UML_STATE) {
            writeStateBody(builder, document);
            return;
        }
        builder.append("# ").append(kind.displayName()).append("\n\n");
        builder.append("Nombre: ").append(document.projectName()).append("\n\n");
        if (!document.notes().isBlank()) {
            builder.append("# Notas\n\n").append(document.notes()).append("\n\n");
        }
        builder.append("# Flujo\n\n");
        for (BehaviorNode node : document.nodes()) {
            writeNodeLine(builder, node);
        }
        if (!document.edges().isEmpty()) {
            builder.append("\n# Relaciones\n\n");
            for (BehaviorEdge edge : document.edges()) {
                writeEdge(builder, document, edge, false, 0);
            }
        }
    }

    private void writeUseCaseBody(StringBuilder builder, BehaviorDiagramDocument document) {
        builder.append("# UML Casos de uso\n\n");
        builder.append("Nombre: ").append(document.projectName()).append("\n\n");
        if (!document.notes().isBlank()) {
            builder.append("# Notas\n\n").append(document.notes()).append("\n\n");
        }
        writeNodesSection(builder, "Límite del sistema", document, BehaviorNodeKind.SYSTEM_BOUNDARY);
        writeNodesSection(builder, "Actores", document, BehaviorNodeKind.ACTOR);
        writeNodesSection(builder, "Casos de uso", document, BehaviorNodeKind.USE_CASE);
        if (!document.edges().isEmpty()) {
            builder.append("# Relaciones\n\n");
            for (BehaviorEdge edge : document.edges()) {
                writeEdge(builder, document, edge, false, 0);
            }
            builder.append("\n");
        }
    }

    private void writeStateBody(StringBuilder builder, BehaviorDiagramDocument document) {
        builder.append("# UML Estados\n\n");
        builder.append("Nombre: ").append(document.projectName()).append("\n\n");
        if (!document.notes().isBlank()) {
            builder.append("# Notas\n\n").append(document.notes()).append("\n\n");
        }
        writeNodesSection(builder, "Estado inicial", document, BehaviorNodeKind.INITIAL_STATE);
        writeNodesSection(builder, "Estados", document, BehaviorNodeKind.STATE);
        writeNodesSection(builder, "Estados finales", document, BehaviorNodeKind.FINAL_STATE);
        writeNodesSection(builder, "Notas", document, BehaviorNodeKind.NOTE);
        if (!document.edges().isEmpty()) {
            builder.append("# Transiciones\n\n");
            for (BehaviorEdge edge : document.edges()) {
                writeEdge(builder, document, edge, false, 0);
            }
            builder.append("\n");
        }
    }

    private void writeNodesSection(StringBuilder builder, String title, BehaviorDiagramDocument document, BehaviorNodeKind kind) {
        List<BehaviorNode> nodes = document.nodes().stream().filter(node -> node.kind() == kind).toList();
        if (nodes.isEmpty()) {
            return;
        }
        builder.append("# ").append(title).append("\n\n");
        for (BehaviorNode node : nodes) {
            writeNodeLine(builder, node);
        }
        builder.append("\n");
    }

    private void writeNodeLine(StringBuilder builder, BehaviorNode node) {
        builder.append("- ")
                .append(node.kind().displayName().toLowerCase(java.util.Locale.ROOT))
                .append(": ")
                .append(node.displayName());
        if (!node.description().isBlank()) {
            builder.append(" — ").append(node.description());
        }
        builder.append("\n");
    }

    private void writeSequenceBody(StringBuilder builder, BehaviorDiagramDocument document) {
        builder.append("# UML Secuencia\n\n");
        builder.append("Nombre: ").append(document.projectName()).append("\n\n");
        if (!document.notes().isBlank()) {
            builder.append("# Notas generales\n\n").append(document.notes()).append("\n\n");
        }
        writeSequenceNodes(builder, "Participantes", document, BehaviorNodeKind.PARTICIPANT);
        writeSequenceNodes(builder, "Activaciones", document, BehaviorNodeKind.ACTIVATION);
        writeSequenceFragments(builder, document);
        writeSequenceNodes(builder, "Notas", document, BehaviorNodeKind.NOTE);
        List<BehaviorEdge> messages = sequenceMessageOrderPolicy.orderedMessages(document);
        if (!messages.isEmpty()) {
            builder.append("# Mensajes\n\n");
            int index = 1;
            for (BehaviorEdge edge : messages) {
                writeEdge(builder, document, edge, true, index++);
            }
            builder.append("\n");
        }
    }

    private void writeSequenceNodes(StringBuilder builder, String title, BehaviorDiagramDocument document, BehaviorNodeKind kind) {
        List<BehaviorNode> nodes = document.nodes().stream().filter(node -> node.kind() == kind).toList();
        if (nodes.isEmpty()) {
            return;
        }
        builder.append("# ").append(title).append("\n\n");
        for (BehaviorNode node : nodes) {
            builder.append("- ");
            if (kind != BehaviorNodeKind.PARTICIPANT) {
                builder.append(kind.displayName().toLowerCase(java.util.Locale.ROOT)).append(": ");
            }
            builder.append(node.displayName());
            if (!node.owner().isBlank()) {
                builder.append(" @").append(node.owner());
            }
            if (!node.description().isBlank()) {
                builder.append(": ").append(node.description());
            }
            builder.append("\n");
        }
        builder.append("\n");
    }

    private void writeSequenceFragments(StringBuilder builder, BehaviorDiagramDocument document) {
        List<BehaviorNode> fragments = document.nodes().stream()
                .filter(node -> node.kind() == BehaviorNodeKind.FRAGMENT)
                .toList();
        if (fragments.isEmpty()) {
            return;
        }
        builder.append("# Fragmentos combinados\n\n");
        for (BehaviorNode fragment : fragments) {
            SequenceCombinedFragmentSpec spec = SequenceCombinedFragmentSpec.fromNode(fragment);
            builder.append(spec.canonicalMarkdownLine(fragment.id())).append("\n");
        }
        builder.append("\n");
    }

    private void writeEdge(StringBuilder builder, BehaviorDiagramDocument document, BehaviorEdge edge, boolean numbered, int number) {
        String source = document.nodeById(edge.sourceNodeId()).map(BehaviorNode::displayName).orElse(edge.sourceNodeId());
        String target = document.nodeById(edge.targetNodeId()).map(BehaviorNode::displayName).orElse(edge.targetNodeId());
        builder.append(numbered ? number + ". " : "- ").append(source).append(" -> ").append(target);
        String label = visibleEdgeLabel(edge);
        if (!label.isBlank()) {
            builder.append(": ").append(label);
        }
        builder.append("\n");
    }

    private static String visibleEdgeLabel(BehaviorEdge edge) {
        if (edge == null) {
            return "";
        }
        String label = edge.label() == null ? "" : edge.label().strip();
        String condition = edge.condition() == null ? "" : edge.condition().strip();
        if (edge.kind() == BehaviorEdgeKind.INCLUDE) {
            return label.isBlank() || label.equalsIgnoreCase("include") ? "<<include>>" : label;
        }
        if (edge.kind() == BehaviorEdgeKind.EXTEND) {
            return label.isBlank() || label.equalsIgnoreCase("extend") ? "<<extend>>" : label;
        }
        if (edge.kind() == BehaviorEdgeKind.ASSOCIATION) {
            return label.equalsIgnoreCase("asociación") || label.equalsIgnoreCase("asociacion") ? "" : label;
        }
        if (edge.kind() == BehaviorEdgeKind.TRANSITION) {
            return !label.isBlank() && !label.equalsIgnoreCase("transición") && !label.equalsIgnoreCase("transicion")
                    ? label
                    : condition;
        }
        return label.isBlank() ? edge.kind().displayName() : label;
    }

    private static String escape(String text) {
        return text == null ? "" : text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
