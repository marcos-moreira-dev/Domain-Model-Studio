package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import javafx.beans.value.ChangeListener;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Diálogo transversal para operaciones pesadas cancelables sin bloquear visualmente el shell. */
public final class OperationProgressDialog {
    private static final ButtonType CANCEL = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

    private final Dialog<Void> dialog;
    private final Label stageLabel;
    private final Label detailLabel;
    private final ProgressBar progressBar;
    private final ProgressIndicator indicator;
    private final Window owner;
    private Button cancelButton;
    private ChangeListener<Boolean> ownerShowingListener;
    private boolean cancellationRequested;
    private boolean shown;

    private OperationProgressDialog(
            Dialog<Void> dialog,
            Label stageLabel,
            Label detailLabel,
            ProgressBar progressBar,
            ProgressIndicator indicator,
            Window owner
    ) {
        this.dialog = dialog;
        this.stageLabel = stageLabel;
        this.detailLabel = detailLabel;
        this.progressBar = progressBar;
        this.indicator = indicator;
        this.owner = owner;
    }

    public static OperationProgressDialog create(Window owner, String title, String header, String scope) {
        Dialog<Void> dialog = new Dialog<>();
        DialogStyleSupport.applyApplicationTheme(dialog);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setResizable(false);
        dialog.getDialogPane().getButtonTypes().add(CANCEL);

        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setPrefSize(52, 52);
        Label stage = new Label("Preparando...");
        stage.getStyleClass().add("operation-progress-stage");
        Label detail = new Label(scope == null ? "" : scope);
        detail.setWrapText(true);
        detail.getStyleClass().add("muted-label");
        ProgressBar bar = new ProgressBar(ProgressIndicator.INDETERMINATE_PROGRESS);
        bar.setMaxWidth(Double.MAX_VALUE);

        VBox texts = new VBox(7, stage, detail, bar);
        HBox.setHgrow(texts, Priority.ALWAYS);
        HBox content = new HBox(14, indicator, texts);
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(650);
        return new OperationProgressDialog(dialog, stage, detail, bar, indicator, owner);
    }

    public void bind(Task<?> task) {
        unbind();
        detachOwnerLifecycle();
        cancellationRequested = false;
        stageLabel.textProperty().bind(task.messageProperty());
        progressBar.progressProperty().bind(task.progressProperty());
        indicator.progressProperty().bind(task.progressProperty());
        cancelButton = (Button) dialog.getDialogPane().lookupButton(CANCEL);
        cancelButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            event.consume();
            requestCancellation(task);
        });
        dialog.setOnCloseRequest(event -> {
            if (!task.isDone() && !cancellationRequested) {
                event.consume();
                requestCancellation(task);
            }
        });
        attachOwnerLifecycle(task);
    }

    public void updateDetail(String detail) {
        detailLabel.setText(detail == null ? "" : detail);
    }

    public void show() {
        if (!shown) {
            shown = true;
            dialog.show();
        }
    }

    public void close() {
        unbind();
        detachOwnerLifecycle();
        if (shown) {
            dialog.close();
            shown = false;
        }
    }

    private void requestCancellation(Task<?> task) {
        if (cancellationRequested) {
            return;
        }
        cancellationRequested = true;
        unbind();
        stageLabel.setText("Cancelando operación...");
        progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
        indicator.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
        if (cancelButton != null) {
            cancelButton.setDisable(true);
        }
        task.cancel(true);
        detachOwnerLifecycle();
        if (shown) {
            dialog.hide();
            shown = false;
        }
    }

    private void attachOwnerLifecycle(Task<?> task) {
        if (owner == null) {
            return;
        }
        ownerShowingListener = (observable, wasShowing, isShowing) -> {
            if (!isShowing && !task.isDone()) {
                requestCancellation(task);
            }
        };
        owner.showingProperty().addListener(ownerShowingListener);
    }

    private void detachOwnerLifecycle() {
        if (owner != null && ownerShowingListener != null) {
            owner.showingProperty().removeListener(ownerShowingListener);
            ownerShowingListener = null;
        }
    }

    private void unbind() {
        if (stageLabel.textProperty().isBound()) {
            stageLabel.textProperty().unbind();
        }
        if (progressBar.progressProperty().isBound()) {
            progressBar.progressProperty().unbind();
        }
        if (indicator.progressProperty().isBound()) {
            indicator.progressProperty().unbind();
        }
    }
}
