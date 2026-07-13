package com.marcosmoreira.domainmodelstudio.presentation.statusbar;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/** Barra de estado inferior con desplazamiento horizontal real y modo concentración transversal. */
public final class StatusBarView {

    private final StatusBarViewModel viewModel;
    private final ObservableBooleanValue focusModeActive;
    private final Runnable focusModeToggle;
    private final HBox content = new HBox(8);
    private final ScrollPane scroller = new ScrollPane(content);
    private final BorderPane root = new BorderPane();

    public StatusBarView(StatusBarViewModel viewModel) {
        this(viewModel, null, () -> { });
    }

    public StatusBarView(
            StatusBarViewModel viewModel,
            ObservableBooleanValue focusModeActive,
            Runnable focusModeToggle
    ) {
        this.viewModel = viewModel;
        this.focusModeActive = focusModeActive;
        this.focusModeToggle = focusModeToggle == null ? () -> { } : focusModeToggle;
        build();
    }

    public Parent getRoot() {
        return root;
    }

    private void build() {
        root.getStyleClass().add("status-bar-shell");
        configureScroller();
        buildContent();
        root.setCenter(scroller);
        root.setRight(buildRightArea());
    }

    private HBox buildRightArea() {
        Label operationLabel = new Label();
        operationLabel.getStyleClass().add("status-operation-label");
        operationLabel.textProperty().bind(viewModel.operationMessageProperty());

        ProgressBar progress = new ProgressBar();
        progress.getStyleClass().add("status-operation-progress");
        progress.progressProperty().bind(viewModel.operationProgressProperty());

        HBox operation = new HBox(7, operationLabel, progress);
        operation.getStyleClass().add("status-operation-box");
        operation.visibleProperty().bind(viewModel.operationRunningProperty());
        operation.managedProperty().bind(viewModel.operationRunningProperty());

        HBox right = new HBox(4, operation);
        right.getStyleClass().add("status-right-area");
        if (focusModeActive != null) {
            right.getChildren().add(buildFocusModeButton());
        }
        return right;
    }

    private void configureScroller() {
        scroller.getStyleClass().add("status-bar-scroll");
        scroller.setFitToWidth(false);
        scroller.setFitToHeight(true);
        scroller.setPannable(true);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroller.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroller.addEventFilter(ScrollEvent.SCROLL, this::redirectWheelToHorizontalScroll);
        content.getStyleClass().add("status-bar");
        content.setPadding(new Insets(3, 8, 3, 8));
        content.setMinWidth(Region.USE_PREF_SIZE);
    }

    private void buildContent() {
        Label message = statusLabel();
        message.textProperty().bind(viewModel.messageProperty());

        Label state = prefixed("Estado", viewModel.projectStateProperty());
        Label notation = prefixed("Vista", viewModel.notationProperty());
        Label zoom = prefixed("Zoom", viewModel.zoomProperty());
        Label elements = statusLabel();
        elements.textProperty().bind(viewModel.elementCountProperty());
        Label saveState = statusLabel();
        saveState.textProperty().bind(viewModel.saveStateProperty());

        content.getChildren().addAll(
                message,
                new Separator(), state,
                new Separator(), notation,
                new Separator(), zoom,
                new Separator(), elements,
                new Separator(), saveState
        );
    }

    private ToggleButton buildFocusModeButton() {
        ToggleButton button = new ToggleButton();
        button.getStyleClass().add("status-focus-mode-toggle");
        button.setFocusTraversable(false);
        button.setMinWidth(218);
        button.setPrefWidth(232);

        SVGPath focusGlyph = new SVGPath();
        focusGlyph.setContent(
                "M2 8 V2 H8 M16 2 H22 V8 M22 16 V22 H16 M8 22 H2 V16 "
                        + "M8 8 H16 V16 H8 Z");
        focusGlyph.getStyleClass().add("status-focus-mode-glyph");
        StackPane icon = new StackPane(focusGlyph);
        icon.getStyleClass().add("status-focus-mode-icon");

        Label title = new Label("Modo concentración");
        title.getStyleClass().add("status-focus-mode-title");
        Label state = new Label();
        state.getStyleClass().add("status-focus-mode-state");

        HBox graphic = new HBox(9, icon, title, state);
        graphic.getStyleClass().add("status-focus-mode-content");
        button.setGraphic(graphic);

        button.setSelected(focusModeActive.get());
        updateFocusModeVisualState(button, state, focusModeActive.get());
        focusModeActive.addListener((observable, previous, current) -> {
            button.setSelected(current);
            updateFocusModeVisualState(button, state, current);
        });
        button.setOnAction(event -> focusModeToggle.run());
        return button;
    }

    private void updateFocusModeVisualState(ToggleButton button, Label state, boolean active) {
        state.setText(active ? "ON" : "OFF");
        button.setAccessibleText("Modo concentración " + (active ? "activado" : "desactivado"));
        button.setTooltip(new Tooltip(active
                ? "Desactivar modo concentración y restaurar menús y barras"
                : "Activar pantalla completa y ocultar menús y barras"));
    }

    private void redirectWheelToHorizontalScroll(ScrollEvent event) {
        if (scroller.getHmax() <= scroller.getHmin()) {
            return;
        }
        double dominantDelta = Math.abs(event.getDeltaX()) > Math.abs(event.getDeltaY())
                ? event.getDeltaX()
                : event.getDeltaY();
        if (dominantDelta == 0.0) {
            return;
        }
        double direction = dominantDelta > 0.0 ? -1.0 : 1.0;
        double span = scroller.getHmax() - scroller.getHmin();
        double step = Math.max(0.04, Math.min(0.16, Math.abs(dominantDelta) / 400.0));
        double next = scroller.getHvalue() + direction * span * step;
        scroller.setHvalue(Math.max(scroller.getHmin(), Math.min(scroller.getHmax(), next)));
        event.consume();
    }

    private Label prefixed(String prefix, javafx.beans.value.ObservableValue<String> value) {
        Label label = statusLabel();
        label.textProperty().bind(Bindings.concat(prefix, ": ", value));
        return label;
    }

    private Label statusLabel() {
        Label label = new Label();
        label.getStyleClass().add("status-label");
        label.setWrapText(false);
        label.setMinWidth(Region.USE_PREF_SIZE);
        label.setMaxWidth(Region.USE_PREF_SIZE);
        return label;
    }
}
