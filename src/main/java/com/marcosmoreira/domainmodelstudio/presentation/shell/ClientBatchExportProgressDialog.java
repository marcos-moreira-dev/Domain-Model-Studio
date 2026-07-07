package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.presentation.dialogs.DialogStyleSupport;

import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportMode;
import java.nio.file.Path;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Diálogo liviano para exportaciones masivas sin dejar la ventana principal en "No responde". */
final class ClientBatchExportProgressDialog {

    private static final ButtonType CANCEL = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

    private final Dialog<Void> dialog;
    private final Label statusLabel;
    private final ProgressIndicator progressIndicator;
    private boolean shown;
    private volatile boolean cancellationRequested;
    private Runnable cancelAction = () -> { };

    private ClientBatchExportProgressDialog(Dialog<Void> dialog, Label statusLabel, ProgressIndicator progressIndicator) {
        this.dialog = dialog;
        this.statusLabel = statusLabel;
        this.progressIndicator = progressIndicator;
    }

    static ClientBatchExportProgressDialog forExport(Path destinationRoot, ClientBatchExportMode mode, int projectCount) {
        Dialog<Void> dialog = new Dialog<>();
        DialogStyleSupport.applyApplicationTheme(dialog);
        dialog.setTitle("Exportando proyectos abiertos");
        dialog.setHeaderText("Exportación en progreso");
        dialog.setResizable(false);
        dialog.getDialogPane().getButtonTypes().add(CANCEL);

        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setPrefSize(54, 54);
        Label status = new Label("Preparando exportación...");
        status.setWrapText(true);
        Label detail = new Label(projectCount + " proyectos · " + mode.displayName()
                + "\nDestino base: " + destinationRoot.toAbsolutePath());
        detail.setWrapText(true);
        detail.getStyleClass().add("muted-label");

        VBox texts = new VBox(8, status, detail);
        HBox.setHgrow(texts, Priority.ALWAYS);
        HBox content = new HBox(14, indicator, texts);
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(660);
        return new ClientBatchExportProgressDialog(dialog, status, indicator);
    }

    void bind(Task<?> task) {
        statusLabel.textProperty().bind(task.messageProperty());
        progressIndicator.progressProperty().bind(task.progressProperty());
        setCancelAction(() -> task.cancel(true));
        Button cancelButton = (Button) dialog.getDialogPane().lookupButton(CANCEL);
        cancelButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume();
            requestCancellation();
            cancelButton.setDisable(true);
        });
    }

    void setCancelAction(Runnable cancelAction) {
        this.cancelAction = cancelAction == null ? () -> { } : cancelAction;
    }

    boolean cancellationRequested() {
        return cancellationRequested;
    }

    void requestCancellation() {
        cancellationRequested = true;
        if (statusLabel.textProperty().isBound()) {
            statusLabel.textProperty().unbind();
        }
        statusLabel.setText("Cancelando exportación...");
        cancelAction.run();
    }

    void update(String message) {
        if (statusLabel.textProperty().isBound()) {
            statusLabel.textProperty().unbind();
        }
        statusLabel.setText(message);
        if (progressIndicator.progressProperty().isBound()) {
            progressIndicator.progressProperty().unbind();
        }
        progressIndicator.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
    }

    void show() {
        if (!shown) {
            shown = true;
            dialog.show();
        }
    }

    void close() {
        if (shown) {
            dialog.close();
            shown = false;
        }
    }
}
