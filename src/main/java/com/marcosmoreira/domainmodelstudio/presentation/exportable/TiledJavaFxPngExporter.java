package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import com.marcosmoreira.domainmodelstudio.application.export.RasterExportMode;
import com.marcosmoreira.domainmodelstudio.application.export.RasterExportPlan;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;

/**
 * Rasterizador JavaFX seguro para lienzos grandes.
 *
 * <p>Los planes pequeños conservan {@link OptimizedPngWriter}. Los grandes se
 * capturan en franjas con altura acotada y se entregan fila a fila a
 * {@link StreamingPngWriter}; nunca existe un bitmap completo del lienzo.</p>
 */
public final class TiledJavaFxPngExporter {

    private final OptimizedPngWriter optimizedWriter;
    private final StreamingPngWriter streamingWriter;

    public TiledJavaFxPngExporter() {
        this(new OptimizedPngWriter());
    }

    public TiledJavaFxPngExporter(OptimizedPngWriter optimizedWriter) {
        this.optimizedWriter = Objects.requireNonNull(optimizedWriter, "optimizedWriter");
        this.streamingWriter = new StreamingPngWriter();
    }

    public void export(
            Node root,
            Rectangle2D logicalViewport,
            Color fill,
            RasterExportPlan plan,
            Path targetFile
    ) throws IOException {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(logicalViewport, "logicalViewport");
        Objects.requireNonNull(plan, "plan");
        Color safeFill = fill == null ? Color.WHITE : fill;
        if (plan.mode() == RasterExportMode.SINGLE_IMAGE) {
            writeSingle(root, logicalViewport, safeFill, plan, targetFile);
            return;
        }
        StripRowSource rows = new StripRowSource(root, logicalViewport, safeFill, plan);
        streamingWriter.write(plan.pixelWidth(), plan.pixelHeight(), targetFile, rows::readRow);
    }

    private void writeSingle(
            Node root,
            Rectangle2D viewport,
            Color fill,
            RasterExportPlan plan,
            Path targetFile
    ) throws IOException {
        WritableImage image = new WritableImage(plan.pixelWidth(), plan.pixelHeight());
        root.snapshot(parameters(viewport, fill, plan.effectiveScale()), image);
        optimizedWriter.write(SwingFXUtils.fromFXImage(image, null), targetFile);
    }

    private static SnapshotParameters parameters(Rectangle2D viewport, Color fill, double scale) {
        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setFill(fill);
        parameters.setTransform(Transform.scale(scale, scale));
        parameters.setViewport(viewport);
        return parameters;
    }

    private static final class StripRowSource {
        private final Node root;
        private final Rectangle2D viewport;
        private final Color fill;
        private final RasterExportPlan plan;
        private WritableImage strip;
        private PixelReader reader;
        private int stripStartY = -1;
        private int stripHeight;

        private StripRowSource(Node root, Rectangle2D viewport, Color fill, RasterExportPlan plan) {
            this.root = root;
            this.viewport = viewport;
            this.fill = fill;
            this.plan = plan;
        }

        private void readRow(int y, int[] destination) throws IOException {
            ensureStrip(y);
            int localY = y - stripStartY;
            try {
                reader.getPixels(0, localY, plan.pixelWidth(), 1,
                        PixelFormat.getIntArgbInstance(), destination, 0, plan.pixelWidth());
            } catch (RuntimeException exception) {
                throw new IOException("No se pudo leer la franja raster PNG en y=" + y + ".", exception);
            }
        }

        private void ensureStrip(int y) throws IOException {
            if (reader != null && y >= stripStartY && y < stripStartY + stripHeight) {
                return;
            }
            stripStartY = (y / plan.tileHeight()) * plan.tileHeight();
            stripHeight = Math.min(plan.tileHeight(), plan.pixelHeight() - stripStartY);
            strip = new WritableImage(plan.pixelWidth(), stripHeight);
            double scale = plan.effectiveScale();
            double logicalY = viewport.getMinY() + stripStartY / scale;
            double logicalHeight = stripHeight / scale;
            Rectangle2D stripViewport = new Rectangle2D(
                    viewport.getMinX(), logicalY, viewport.getWidth(), logicalHeight);
            try {
                root.snapshot(parameters(stripViewport, fill, scale), strip);
                reader = strip.getPixelReader();
            } catch (RuntimeException exception) {
                throw new IOException("No se pudo rasterizar la franja PNG "
                        + stripStartY + ".." + (stripStartY + stripHeight - 1) + ".", exception);
            }
            if (reader == null) {
                throw new IOException("JavaFX no entregó lector de píxeles para la franja PNG.");
            }
        }
    }
}
