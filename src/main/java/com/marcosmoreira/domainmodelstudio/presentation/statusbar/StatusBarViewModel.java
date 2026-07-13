package com.marcosmoreira.domainmodelstudio.presentation.statusbar;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;

/** Estado informativo inferior de la aplicación. */
public final class StatusBarViewModel {

    private final StringProperty message = new SimpleStringProperty(
            "Listo. Crea un proyecto, abre un .dms o importa un modelo Markdown."
    );
    private final StringProperty projectState = new SimpleStringProperty("Sin proyecto");
    private final StringProperty notation = new SimpleStringProperty("—");
    private final StringProperty zoom = new SimpleStringProperty("100%");
    private final StringProperty elementCount = new SimpleStringProperty("Sin proyecto abierto");
    private final StringProperty saveState = new SimpleStringProperty("Sin proyecto");
    private final BooleanProperty operationRunning = new SimpleBooleanProperty(false);
    private final DoubleProperty operationProgress = new SimpleDoubleProperty(-1.0);
    private final StringProperty operationMessage = new SimpleStringProperty("Procesando…");

    public StringProperty messageProperty() {
        return message;
    }

    public StringProperty projectStateProperty() {
        return projectState;
    }

    public StringProperty notationProperty() {
        return notation;
    }

    public StringProperty zoomProperty() {
        return zoom;
    }

    public StringProperty elementCountProperty() {
        return elementCount;
    }

    public StringProperty saveStateProperty() {
        return saveState;
    }

    public BooleanProperty operationRunningProperty() {
        return operationRunning;
    }

    public DoubleProperty operationProgressProperty() {
        return operationProgress;
    }

    public StringProperty operationMessageProperty() {
        return operationMessage;
    }

    public void beginOperation(String message) {
        operationMessage.set(normalizeOperationMessage(message));
        operationProgress.set(-1.0);
        operationRunning.set(true);
        setMessage(operationMessage.get());
    }

    public void updateOperation(String message, double progress) {
        operationMessage.set(normalizeOperationMessage(message));
        operationProgress.set(Double.isFinite(progress)
                ? Math.max(0.0, Math.min(1.0, progress))
                : -1.0);
        operationRunning.set(true);
        setMessage(operationMessage.get());
    }

    public void completeOperation(String message) {
        operationRunning.set(false);
        operationProgress.set(1.0);
        if (message != null && !message.isBlank()) {
            setMessage(message);
        }
    }

    public void failOperation(String message) {
        operationRunning.set(false);
        operationProgress.set(0.0);
        setMessage(message == null || message.isBlank() ? "La operación no pudo completarse." : message);
    }

    public void setMessage(String message) {
        this.message.set(message == null || message.isBlank() ? "Listo." : message.trim());
    }

    public void setProjectState(String projectState) {
        this.projectState.set(projectState == null || projectState.isBlank() ? "Sin proyecto" : projectState.trim());
    }

    public void setSaveState(String saveState) {
        this.saveState.set(saveState == null || saveState.isBlank() ? "Sin proyecto" : saveState.trim());
    }

    public void setNotation(String notation) {
        this.notation.set(notation == null || notation.isBlank() ? "—" : notation.trim());
    }

    public void setZoom(String zoom) {
        this.zoom.set(zoom == null || zoom.isBlank() ? "100%" : zoom);
    }

    public void setElementCount(String elementCount) {
        this.elementCount.set(elementCount == null || elementCount.isBlank() ? "Sin proyecto abierto" : elementCount.trim());
    }

    private String normalizeOperationMessage(String message) {
        return message == null || message.isBlank() ? "Procesando…" : message.trim();
    }
}
