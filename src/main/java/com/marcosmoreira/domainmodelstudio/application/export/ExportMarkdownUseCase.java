package com.marcosmoreira.domainmodelstudio.application.export;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Caso de uso para exportar el proyecto activo a Markdown actualizado. */
/**
 * Caso de uso para exportar un proyecto como Markdown canónico.
 *
 * <p>Valida que exista un exportador para el tipo de proyecto y delega el formato concreto a
 * un puerto. No decide rutas de UI ni escribe mensajes visuales.</p>
 */
public final class ExportMarkdownUseCase {

    private final MarkdownDiagramExporter markdownDiagramExporter;
    private final ExportTargetPathPolicy targetPathPolicy;
    private final MarkdownExportReadabilityPolicy readabilityPolicy;

    public ExportMarkdownUseCase(MarkdownDiagramExporter markdownDiagramExporter) {
        this(markdownDiagramExporter, new ExportTargetPathPolicy(), new MarkdownExportReadabilityPolicy());
    }

    ExportMarkdownUseCase(MarkdownDiagramExporter markdownDiagramExporter, ExportTargetPathPolicy targetPathPolicy) {
        this(markdownDiagramExporter, targetPathPolicy, new MarkdownExportReadabilityPolicy());
    }

    ExportMarkdownUseCase(
            MarkdownDiagramExporter markdownDiagramExporter,
            ExportTargetPathPolicy targetPathPolicy,
            MarkdownExportReadabilityPolicy readabilityPolicy
    ) {
        this.markdownDiagramExporter = Objects.requireNonNull(markdownDiagramExporter, "markdownDiagramExporter");
        this.targetPathPolicy = Objects.requireNonNull(targetPathPolicy, "targetPathPolicy");
        this.readabilityPolicy = Objects.requireNonNull(readabilityPolicy, "readabilityPolicy");
    }

    public Path export(DiagramProject project, Path targetFile) throws IOException {
        Objects.requireNonNull(project, "El proyecto no puede ser null");
        Objects.requireNonNull(targetFile, "El archivo destino no puede ser null");
        Path normalized = targetPathPolicy.ensureMarkdownExtension(targetFile);
        Path parent = normalized.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String markdown = readabilityPolicy.normalize(markdownDiagramExporter.export(project));
        Files.writeString(normalized, markdown, StandardCharsets.UTF_8);
        return normalized;
    }

}
