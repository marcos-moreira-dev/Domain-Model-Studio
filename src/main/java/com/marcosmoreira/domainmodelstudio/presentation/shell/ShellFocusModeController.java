package com.marcosmoreira.domainmodelstudio.presentation.shell;

import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Parent;
import javafx.stage.Stage;

/**
 * Controla el modo concentración transversal del shell.
 *
 * <p>Oculta el área superior completa (menú y toolbars) y fuerza pantalla completa. La barra de
 * estado permanece visible para conservar el toggle de salida. No conoce tipos de diagrama.</p>
 */
final class ShellFocusModeController {

    private final Parent shellRoot;
    private final Consumer<String> statusConsumer;
    private final SimpleBooleanProperty active = new SimpleBooleanProperty(false);
    private Parent topArea;
    private boolean fullScreenBeforeFocus;

    ShellFocusModeController(Parent shellRoot, Consumer<String> statusConsumer) {
        this.shellRoot = Objects.requireNonNull(shellRoot, "shellRoot");
        this.statusConsumer = statusConsumer == null ? ignored -> { } : statusConsumer;
    }

    void attachTopArea(Parent topArea) {
        this.topArea = Objects.requireNonNull(topArea, "topArea");
    }

    ReadOnlyBooleanProperty activeProperty() {
        return active;
    }

    void toggle() {
        setActive(!active.get());
    }

    void setActive(boolean enabled) {
        if (active.get() == enabled) {
            return;
        }
        Stage stage = currentStage();
        if (enabled) {
            fullScreenBeforeFocus = stage != null && stage.isFullScreen();
            setTopAreaVisible(false);
            active.set(true);
            if (stage != null) {
                stage.setFullScreen(true);
            }
            statusConsumer.accept("Modo concentración activado. Menú y toolbars ocultos.");
            return;
        }
        setTopAreaVisible(true);
        active.set(false);
        if (stage != null) {
            stage.setFullScreen(fullScreenBeforeFocus);
        }
        statusConsumer.accept("Modo concentración desactivado.");
    }

    private void setTopAreaVisible(boolean visible) {
        if (topArea == null) {
            return;
        }
        topArea.setVisible(visible);
        topArea.setManaged(visible);
    }

    private Stage currentStage() {
        if (shellRoot.getScene() == null || !(shellRoot.getScene().getWindow() instanceof Stage stage)) {
            return null;
        }
        return stage;
    }
}
