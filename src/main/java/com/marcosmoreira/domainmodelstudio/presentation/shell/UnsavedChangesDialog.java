package com.marcosmoreira.domainmodelstudio.presentation.shell;

import java.util.Collection;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

/**
 * Diálogo de confirmación para acciones que pueden descartar cambios de un proyecto abierto.
 */
final class UnsavedChangesDialog {

    private final MainShellState shellState;
    private final BooleanSupplier saveAction;
    private final BooleanSupplier saveAllAction;

    UnsavedChangesDialog(MainShellState shellState, BooleanSupplier saveAction) {
        this(shellState, saveAction, () -> false);
    }

    UnsavedChangesDialog(MainShellState shellState, BooleanSupplier saveAction, BooleanSupplier saveAllAction) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
        this.saveAction = Objects.requireNonNull(saveAction, "saveAction");
        this.saveAllAction = Objects.requireNonNull(saveAllAction, "saveAllAction");
    }

    boolean confirmBeforeApplicationExit(Collection<ProjectSession> sessions) {
        long dirtyCount = sessions.stream().filter(session -> session.dirty).count();
        if (dirtyCount == 0) {
            return true;
        }
        ButtonType saveAll = new ButtonType("Guardar todos y salir", ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType("Salir sin guardar", ButtonBar.ButtonData.NO);
        ButtonType cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Cambios sin guardar");
        alert.setHeaderText("Hay " + dirtyCount + " pestaña(s) con cambios sin guardar.");
        alert.setContentText("Puedes guardar todos los proyectos con cambios, salir descartando cambios pendientes o cancelar la salida.");
        alert.getButtonTypes().setAll(saveAll, discard, cancel);
        ButtonType selected = alert.showAndWait().orElse(cancel);
        if (selected == saveAll) {
            return saveAllAction.getAsBoolean();
        }
        return selected == discard;
    }

    boolean confirmBefore(String actionDescription) {
        if (!shellState.hasUnsavedChanges()) {
            return true;
        }
        ButtonType save = new ButtonType("Guardar", ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType("No guardar", ButtonBar.ButtonData.NO);
        ButtonType cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Cambios sin guardar");
        alert.setHeaderText("¿Deseas guardar los cambios del proyecto actual?");
        alert.setContentText("Antes de " + actionDescription
                + ", puedes guardar el proyecto, continuar sin guardar o cancelar la acción.");
        alert.getButtonTypes().setAll(save, discard, cancel);

        ButtonType selected = alert.showAndWait().orElse(cancel);
        if (selected == save) {
            return saveAction.getAsBoolean();
        }
        return selected == discard;
    }
}
