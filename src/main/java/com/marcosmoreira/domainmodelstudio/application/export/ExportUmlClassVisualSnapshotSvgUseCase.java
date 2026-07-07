package com.marcosmoreira.domainmodelstudio.application.export;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/** Exporta SVG desde un snapshot WYSIWYG UML sin reconstruir el proyecto. */
public final class ExportUmlClassVisualSnapshotSvgUseCase {
    private final UmlClassVisualSnapshotSvgExporter exporter;
    private final ExportTargetPathPolicy targetPathPolicy;
    private final SvgExportReadabilityPolicy readabilityPolicy;
    private final SvgExportOptimizer optimizer;

    public ExportUmlClassVisualSnapshotSvgUseCase(UmlClassVisualSnapshotSvgExporter exporter) {
        this(exporter, new ExportTargetPathPolicy(), new SvgExportReadabilityPolicy(), new SvgExportOptimizer());
    }

    ExportUmlClassVisualSnapshotSvgUseCase(
            UmlClassVisualSnapshotSvgExporter exporter,
            ExportTargetPathPolicy targetPathPolicy,
            SvgExportReadabilityPolicy readabilityPolicy,
            SvgExportOptimizer optimizer
    ) {
        this.exporter = Objects.requireNonNull(exporter, "exporter");
        this.targetPathPolicy = Objects.requireNonNull(targetPathPolicy, "targetPathPolicy");
        this.readabilityPolicy = Objects.requireNonNull(readabilityPolicy, "readabilityPolicy");
        this.optimizer = Objects.requireNonNull(optimizer, "optimizer");
    }

    public Path export(UmlClassVisualExportSnapshot snapshot, Path targetFile) throws IOException {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(targetFile, "targetFile");
        Path normalized = targetPathPolicy.ensureSvgExtension(targetFile);
        Path parent = normalized.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        String svg = readabilityPolicy.normalizeAndValidate(exporter.export(snapshot));
        Files.writeString(normalized, optimizer.optimize(svg), StandardCharsets.UTF_8);
        return normalized;
    }
}
