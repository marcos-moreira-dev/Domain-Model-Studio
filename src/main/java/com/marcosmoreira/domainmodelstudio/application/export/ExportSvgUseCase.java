package com.marcosmoreira.domainmodelstudio.application.export;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Caso de uso para exportar el proyecto activo a SVG vectorial real. */
/**
 * Caso de uso para exportar diagramas visuales a SVG.
 *
 * <p>El caso de uso conserva la frontera: recibe un proyecto de dominio y usa un exportador
 * especializado para producir contenido vectorial, sin depender de JavaFX.</p>
 */
public final class ExportSvgUseCase {

    private final SvgDiagramExporter svgDiagramExporter;
    private final ExportTargetPathPolicy targetPathPolicy;
    private final SvgExportReadabilityPolicy readabilityPolicy;
    private final SvgExportOptimizer exportOptimizer;

    public ExportSvgUseCase(SvgDiagramExporter svgDiagramExporter) {
        this(svgDiagramExporter, new ExportTargetPathPolicy(), new SvgExportReadabilityPolicy(), new SvgExportOptimizer());
    }

    ExportSvgUseCase(SvgDiagramExporter svgDiagramExporter, ExportTargetPathPolicy targetPathPolicy) {
        this(svgDiagramExporter, targetPathPolicy, new SvgExportReadabilityPolicy(), new SvgExportOptimizer());
    }

    ExportSvgUseCase(
            SvgDiagramExporter svgDiagramExporter,
            ExportTargetPathPolicy targetPathPolicy,
            SvgExportReadabilityPolicy readabilityPolicy
    ) {
        this(svgDiagramExporter, targetPathPolicy, readabilityPolicy, new SvgExportOptimizer());
    }

    ExportSvgUseCase(
            SvgDiagramExporter svgDiagramExporter,
            ExportTargetPathPolicy targetPathPolicy,
            SvgExportReadabilityPolicy readabilityPolicy,
            SvgExportOptimizer exportOptimizer
    ) {
        this.svgDiagramExporter = Objects.requireNonNull(svgDiagramExporter, "svgDiagramExporter");
        this.targetPathPolicy = Objects.requireNonNull(targetPathPolicy, "targetPathPolicy");
        this.readabilityPolicy = Objects.requireNonNull(readabilityPolicy, "readabilityPolicy");
        this.exportOptimizer = Objects.requireNonNull(exportOptimizer, "exportOptimizer");
    }

    public Path export(DiagramProject project, Path targetFile) throws IOException {
        Objects.requireNonNull(project, "El proyecto no puede ser null");
        Objects.requireNonNull(targetFile, "El archivo destino no puede ser null");
        Path normalized = targetPathPolicy.ensureSvgExtension(targetFile);
        Path parent = normalized.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String svg = readabilityPolicy.normalizeAndValidate(svgDiagramExporter.export(project));
        Files.writeString(normalized, exportOptimizer.optimize(svg), StandardCharsets.UTF_8);
        return normalized;
    }

}
