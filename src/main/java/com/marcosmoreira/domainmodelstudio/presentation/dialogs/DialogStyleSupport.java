package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import java.net.URL;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;

/** Aplica el tema visual transversal de Domain Model Studio a diálogos JavaFX. */
public final class DialogStyleSupport {

    private static final String APP_STYLESHEET = "/css/app-light.css";
    private static final String DIALOG_STYLE_CLASS = "dms-dialog-pane";

    private DialogStyleSupport() {
    }

    public static void applyApplicationTheme(Dialog<?> dialog) {
        if (dialog != null) {
            applyApplicationTheme(dialog.getDialogPane());
        }
    }

    public static void applyApplicationTheme(DialogPane pane) {
        if (pane == null) {
            return;
        }
        if (!pane.getStyleClass().contains(DIALOG_STYLE_CLASS)) {
            pane.getStyleClass().add(DIALOG_STYLE_CLASS);
        }
        URL stylesheet = DialogStyleSupport.class.getResource(APP_STYLESHEET);
        if (stylesheet == null) {
            return;
        }
        String externalForm = stylesheet.toExternalForm();
        if (!pane.getStylesheets().contains(externalForm)) {
            pane.getStylesheets().add(externalForm);
        }
    }
}
