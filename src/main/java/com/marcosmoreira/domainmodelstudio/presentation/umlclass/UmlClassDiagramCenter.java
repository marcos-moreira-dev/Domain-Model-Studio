package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.export.DiagramExportHeaderMetadata;
import com.marcosmoreira.domainmodelstudio.application.export.DiagramExportHeaderPolicy;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayerOrderCommand;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualNodeSizeCommand;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectedRelation;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.CanvasInitialFitScheduler;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ViewportFitMode;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.InteractiveCanvasSurfaceView;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.InteractiveCanvasPngExporter;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasRenderMetricsSnapshot;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.VisualCommentCanvasAdapter;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.VisualCommentRenderKit;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.collections.ListChangeListener;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

/** Centro visual de UML Clases montado sobre la superficie canónica. */
final class UmlClassDiagramCenter {

    private final UmlClassDiagramViewModel viewModel;
    private final VisualCommentCanvasAdapter canvasAdapter;
    private final VisualCommentRenderKit renderKit;
    private final ZoomableDiagramSurface surface = new ZoomableDiagramSurface();
    private final InteractiveCanvasSurfaceView surfaceView;
    private final InteractiveCanvasPngExporter pngExporter;
    private final BorderPane root = new BorderPane();
    private final HBox coverageBar = new HBox(10);
    private final Label activeViewLabel = new Label();
    private final Label coverageLabel = new Label();
    private final Label zoomLevelLabel = new Label();
    private final Label renderMetricsLabel = new Label();
    private final Tooltip coverageTooltip = new Tooltip();
    private final Tooltip renderMetricsTooltip = new Tooltip();
    private final CanvasInitialFitScheduler initialFitScheduler = new CanvasInitialFitScheduler();
    private final AnimationTimer semanticZoomTransitionTimer = new AnimationTimer() {
        @Override public void handle(long now) {
            requestCanvasRefresh();
            if (!viewModel.semanticLayoutTransitionActive()) stop();
        }
    };
    private boolean canvasRefreshQueued;

    UmlClassDiagramCenter(UmlClassDiagramViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.canvasAdapter = new VisualCommentCanvasAdapter(new UmlClassCanvasAdapter(viewModel));
        this.renderKit = new VisualCommentRenderKit(new UmlClassRenderKit(viewModel));
        this.surfaceView = new InteractiveCanvasSurfaceView(canvasAdapter, renderKit, surface);
        this.surfaceView.onRenderMetricsChanged(this::syncRenderMetrics);
        this.pngExporter = new InteractiveCanvasPngExporter(canvasAdapter, renderKit, "uml-class-export-surface", this::exportHeaderMetadata);
        surface.onZoomFactorChanged(this::handleSemanticZoomChanged);
        build();
        bindViewModel();
        refreshAndFitIfNeeded();
    }

    Parent root() {
        return root;
    }


    Parent appearancePanel() {
        return new com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasAppearancePanel(
                () -> canvasAdapter,
                this::requestCanvasRefresh
        ).root();
    }

    void refresh() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        refreshCanvasOnly();
        scheduleInitialFitIfNeeded();
    }

    void refreshCanvasOnly() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        surfaceView.refreshPreservingViewport();
    }

    void requestCanvasRefresh() {
        if (canvasRefreshQueued) {
            return;
        }
        canvasRefreshQueued = true;
        if (!Platform.isFxApplicationThread()) {
            runQueuedCanvasRefresh();
            return;
        }
        Platform.runLater(this::runQueuedCanvasRefresh);
    }

    private void runQueuedCanvasRefresh() {
        canvasRefreshQueued = false;
        refreshCanvasOnly();
    }

    void refreshAndFitIfNeeded() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        refreshCanvasOnly();
        scheduleInitialFitIfNeeded();
    }

    void refitOnActivation() {
        if (surface.viewportAdjustedByUser()) {
            refresh();
            return;
        }
        forceFitToContent();
    }

    void fitDiagram() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        forceFitToContent();
    }

    void centerDiagram() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        forceCenterContent();
    }

    void centerSelection() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        refreshCanvasOnly();
        selectionBounds().ifPresentOrElse(surface::centerOn, this::forceCenterContent);
    }

    boolean deleteSelectedBendPoint() {
        return surfaceView.deleteSelectedBendPoint();
    }

    void activateVisualCommentTool() {
        canvasAdapter.activateCommentPlacement();
    }

    boolean reorderSelectedVisualComment(VisualLayerOrderCommand command) {
        return canvasAdapter.reorderSelectedVisualComment(command);
    }

    boolean resizeSelectedVisualComment(VisualNodeSizeCommand command) {
        return canvasAdapter.resizeSelectedVisualComment(command.factor());
    }

    void exportVisualAsPng(Path targetFile) throws IOException {
        refresh();
        pngExporter.export(targetFile);
    }

    void exportVisualSnapshotAsPng(UmlClassVisualExportSnapshot snapshot, Path targetFile) throws IOException {
        Objects.requireNonNull(snapshot, "snapshot");
        UmlClassSnapshotCanvasAdapter snapshotAdapter = new UmlClassSnapshotCanvasAdapter(snapshot);
        UmlClassRenderKit snapshotRenderKit = new UmlClassRenderKit(
                new UmlClassSnapshotRenderState(snapshot));
        new InteractiveCanvasPngExporter(
                snapshotAdapter,
                snapshotRenderKit,
                "uml-class-export-surface",
                () -> DiagramExportHeaderMetadata.of(
                        snapshot.title(),
                        snapshot.scopeLabel() + " · Nivel " + snapshot.semanticLevel().name(),
                        "UML Clases"))
                .export(targetFile);
    }


    private DiagramExportHeaderMetadata exportHeaderMetadata() {
        return DiagramExportHeaderPolicy.forProject(viewModel.currentProject(), "Diagrama UML de clases");
    }

    private void build() {
        root.getStyleClass().add("uml-class-diagram-center");
        configureCoverageBar();
        root.setTop(coverageBar);
        root.setCenter(surfaceView.root());
    }

    private void configureCoverageBar() {
        coverageBar.getStyleClass().add("uml-class-coverage-bar");
        coverageBar.setAlignment(Pos.CENTER_LEFT);
        coverageBar.setPadding(new Insets(6, 10, 6, 10));
        activeViewLabel.getStyleClass().add("uml-class-coverage-view");
        coverageLabel.getStyleClass().add("uml-class-coverage-count");
        zoomLevelLabel.getStyleClass().add("uml-class-coverage-zoom");
        renderMetricsLabel.getStyleClass().add("uml-class-coverage-render-metrics");
        renderMetricsLabel.setTooltip(renderMetricsTooltip);
        coverageBar.getChildren().addAll(activeViewLabel, coverageLabel, zoomLevelLabel, renderMetricsLabel);
        syncRenderMetrics(CanvasRenderMetricsSnapshot.empty());
        Tooltip.install(coverageBar, coverageTooltip);
        syncCoverage(viewModel.viewCoverage());
    }

    private void bindViewModel() {
        viewModel.modules().addListener((ListChangeListener<UmlModuleGroup>) change -> requestCanvasRefresh());
        viewModel.classes().addListener((ListChangeListener<UmlClassNode>) change -> requestCanvasRefresh());
        viewModel.relations().addListener((ListChangeListener<UmlClassRelation>) change -> requestCanvasRefresh());
        viewModel.projectedRelations().addListener((ListChangeListener<UmlClassProjectedRelation>) change -> requestCanvasRefresh());
        viewModel.viewCoverageProperty().addListener((observable, previous, current) -> syncCoverage(current));
        // La selección de nodos UML se pinta localmente durante el gesto para no reconstruir
        // todo el canvas en medio de un clic/arrastre. Las listas/filtros siguen refrescando
        // el lienzo; la selección desde paneles laterales llama refreshCanvas explícitamente.
    }

    private void syncCoverage(UmlClassViewCoverageSnapshot snapshot) {
        UmlClassViewCoverageSnapshot safeSnapshot = snapshot == null
                ? UmlClassViewCoverageSnapshot.empty()
                : snapshot;
        activeViewLabel.setText("Vista: " + safeSnapshot.viewLabel());
        coverageLabel.setText(safeSnapshot.metricsSummary());
        zoomLevelLabel.setText("Zoom: " + safeSnapshot.zoomDisplayName());
        coverageTooltip.setText(safeSnapshot.detailSummary());
    }

    private void syncRenderMetrics(CanvasRenderMetricsSnapshot snapshot) {
        CanvasRenderMetricsSnapshot safe = snapshot == null ? CanvasRenderMetricsSnapshot.empty() : snapshot;
        renderMetricsLabel.setText(safe.compactSummary());
        renderMetricsTooltip.setText(
                "Pulsos: " + safe.pulseCount()
                        + " · Máximo: " + String.format(java.util.Locale.ROOT, "%.1f ms", safe.maxPulseMillis())
                        + " · Cola: " + safe.queuedElementCount()
                        + " · Reutilizados: " + safe.reusedNodeCount());
    }

    private void handleSemanticZoomChanged(double zoomFactor) {
        if (viewModel.updateSemanticZoomFactor(zoomFactor)) {
            requestCanvasRefresh();
            semanticZoomTransitionTimer.start();
        }
    }

    private void scheduleInitialFitIfNeeded() {
        if (!viewModel.active()) {
            clearInactiveSurface();
            return;
        }
        initialFitScheduler.schedule(
                currentProjectId(),
                !(viewModel.modules().isEmpty() && viewModel.classes().isEmpty()),
                surface,
                ViewportFitMode.FIT_TO_CONTENT,
                surfaceView.semanticContentBounds());
    }

    private void forceFitToContent() {
        surfaceView.refresh();
        initialFitScheduler.reset();
        surface.clearViewportAdjustedByUser();
        surface.fitToContentWhenReady(ViewportFitMode.FIT_TO_CONTENT, surfaceView.semanticContentBounds());
    }

    private void forceCenterContent() {
        surfaceView.refresh();
        initialFitScheduler.reset();
        surface.fitToContentWhenReady(ViewportFitMode.CENTER_CONTENT, surfaceView.semanticContentBounds());
    }

    private Optional<Bounds> selectionBounds() {
        double originX = surface.config().contentOriginX();
        double originY = surface.config().contentOriginY();
        if (viewModel.selectedClassProperty().get() != null) {
            NodeLayout layout = viewModel.layoutForClass(viewModel.selectedClassProperty().get());
            return Optional.of(new BoundingBox(originX + layout.x(), originY + layout.y(), layout.width(), layout.height()));
        }
        if (viewModel.selectedModuleProperty().get() != null) {
            NodeLayout layout = viewModel.layoutForModule(viewModel.selectedModuleProperty().get());
            return Optional.of(new BoundingBox(originX + layout.x(), originY + layout.y(), layout.width(), layout.height()));
        }
        return Optional.empty();
    }

    private void clearInactiveSurface() {
        semanticZoomTransitionTimer.stop();
        surfaceView.clear();
        initialFitScheduler.reset();
    }

    private String currentProjectId() {
        return viewModel.currentProject() == null ? "" : viewModel.currentProject().metadata().id();
    }


}
