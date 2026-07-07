package com.marcosmoreira.domainmodelstudio.presentation.canvas;

import com.marcosmoreira.domainmodelstudio.application.export.RasterExportPlan;
import com.marcosmoreira.domainmodelstudio.application.export.RasterExportPlanningPolicy;
import com.marcosmoreira.domainmodelstudio.application.export.VisualExportViewport;
import com.marcosmoreira.domainmodelstudio.application.export.VisualExportViewportPolicy;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.OptimizedPngWriter;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.TiledJavaFxPngExporter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/**
 * Exporta el diagrama actual a PNG a partir de un render limpio.
 *
 * <p>La exportación queda fuera de {@link DiagramCanvasView} para mantener separada
 * la interacción del lienzo respecto a la generación de archivos.</p>
 *
 * <p>Si el raster extremo excede el presupuesto de memoria, el mensaje indica que usa SVG
 * como alternativa segura para conservar resolución vectorial.</p>
 */
final class CanvasPngExporter {

    private static final double EXPORT_PADDING = VisualExportViewportPolicy.DEFAULT_EXPORT_PADDING;
    private static final long MAX_RAW_SNAPSHOT_BYTES = VisualExportViewportPolicy.DEFAULT_MAX_RAW_SNAPSHOT_BYTES;

    private final RasterExportPlanningPolicy rasterPlanningPolicy = new RasterExportPlanningPolicy();
    private final TiledJavaFxPngExporter pngExporter =
            new TiledJavaFxPngExporter(new OptimizedPngWriter());

    private final DiagramCanvasViewModel viewModel;
    private final ChenDiagramRenderer chenRenderer;
    private final CrowsFootDiagramRenderer crowsFootRenderer;
    private final VisualExportViewportPolicy viewportPolicy;

    CanvasPngExporter(
            DiagramCanvasViewModel viewModel,
            ChenDiagramRenderer chenRenderer,
            CrowsFootDiagramRenderer crowsFootRenderer
    ) {
        this.viewModel = viewModel;
        this.chenRenderer = chenRenderer;
        this.crowsFootRenderer = crowsFootRenderer;
        this.viewportPolicy = new VisualExportViewportPolicy(EXPORT_PADDING, MAX_RAW_SNAPSHOT_BYTES);
    }

    void export(Path targetFile) throws IOException {
        Path normalizedTarget = normalizeTarget(targetFile);
        DiagramProject project = viewModel.currentProject();
        if (project == null) {
            throw new IllegalStateException("No hay proyecto abierto para exportar PNG.");
        }
        Group rendered = switch (project.metadata().activeNotation()) {
            case CHEN -> chenRenderer.render(project, Set.of());
            case CROWS_FOOT -> crowsFootRenderer.render(project, Set.of());
        };

        Group measureRoot = new Group(rendered);
        Scene measureScene = new Scene(measureRoot);
        String css = getClass().getResource("/css/app-light.css") == null
                ? null
                : getClass().getResource("/css/app-light.css").toExternalForm();
        if (css != null) {
            measureScene.getStylesheets().add(css);
        }
        measureRoot.applyCss();
        measureRoot.layout();

        Bounds bounds = measureRoot.getBoundsInLocal();
        VisualExportViewport viewport = viewportPolicy.viewportFor(
                bounds.getMinX(), bounds.getMinY(), bounds.getWidth(), bounds.getHeight());
        int width = viewport.pixelWidth();
        int height = viewport.pixelHeight();
        assertReasonableSnapshotSize(width, height);

        Rectangle background = new Rectangle(viewport.minX(), viewport.minY(), viewport.width(), viewport.height());
        background.setFill(exportBackgroundColor());
        Group exportRoot = new Group(background, rendered);
        Scene exportScene = new Scene(exportRoot, width, height);
        if (css != null) {
            exportScene.getStylesheets().add(css);
        }
        exportRoot.applyCss();
        exportRoot.layout();

        RasterExportPlan plan = rasterPlanningPolicy.plan(viewport.width(), viewport.height(), 1.0);
        pngExporter.export(
                exportRoot,
                new Rectangle2D(viewport.minX(), viewport.minY(), viewport.width(), viewport.height()),
                exportBackgroundColor(),
                plan,
                normalizedTarget);
    }

    private void assertReasonableSnapshotSize(int width, int height) throws IOException {
        viewportPolicy.assertReasonableSnapshotSize(width, height);
    }



    private static Path normalizeTarget(Path targetFile) throws IOException {
        if (targetFile == null) {
            throw new IOException("No se indicó archivo destino para PNG.");
        }
        Path normalized = targetFile.toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return normalized;
    }


    private Color exportBackgroundColor() {
        DiagramProject project = viewModel.currentProject();
        if (project == null) {
            return Color.WHITE;
        }
        try {
            return Color.web(project.styleSheet().appearance().diagramBackground().toHex());
        } catch (IllegalArgumentException exception) {
            return Color.WHITE;
        }
    }
}
