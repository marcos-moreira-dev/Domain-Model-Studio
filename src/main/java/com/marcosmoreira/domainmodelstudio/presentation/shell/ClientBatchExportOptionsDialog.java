package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.presentation.dialogs.DialogStyleSupport;

import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportMode;
import java.nio.file.Path;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

/** Diálogo para elegir el modo y destino de Exportar abiertos. */
final class ClientBatchExportOptionsDialog {

    private static final ButtonType EXPORT_BUTTON = new ButtonType("Exportar", ButtonBar.ButtonData.OK_DONE);

    private ClientBatchExportOptionsDialog() {
    }

    static Optional<ClientBatchExportOptions> show(Window owner) {
        Dialog<ClientBatchExportOptions> dialog = new Dialog<>();
        DialogStyleSupport.applyApplicationTheme(dialog);
        dialog.setTitle("Exportar proyectos abiertos");
        dialog.setHeaderText("Elige qué tipo de salida quieres generar.");
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.getDialogPane().getButtonTypes().setAll(EXPORT_BUTTON, ButtonType.CANCEL);

        ComboBox<ClientBatchExportMode> modeCombo = new ComboBox<>();
        modeCombo.getItems().setAll(ClientBatchExportMode.values());
        modeCombo.setCellFactory(list -> modeCell());
        modeCombo.setButtonCell(modeCell());
        modeCombo.getSelectionModel().select(ClientBatchExportMode.FINAL_DELIVERABLES_FLAT);
        modeCombo.setMaxWidth(Double.MAX_VALUE);

        Label description = new Label(ClientBatchExportMode.FINAL_DELIVERABLES_FLAT.description());
        description.setWrapText(true);
        description.getStyleClass().add("dialog-muted-text");

        CheckBox includeSvg = new CheckBox("Incluir SVG editable cuando aplique");
        CheckBox includeMarkdown = new CheckBox("Incluir Markdown editable/actualizado cuando aplique");
        CheckBox generateIndex = new CheckBox("Generar README/índice de exportación");
        CheckBox openFolder = new CheckBox("Abrir carpeta al terminar");
        openFolder.setSelected(true);
        applyModeDefaults(modeCombo.getValue(), includeSvg, includeMarkdown, generateIndex);

        modeCombo.valueProperty().addListener((observable, previous, selected) -> {
            ClientBatchExportMode mode = selected == null ? ClientBatchExportMode.FINAL_DELIVERABLES_FLAT : selected;
            description.setText(mode.description());
            applyModeDefaults(mode, includeSvg, includeMarkdown, generateIndex);
        });

        TextField destination = new TextField();
        destination.setEditable(false);
        destination.setPromptText("Selecciona una carpeta destino...");
        destination.setMaxWidth(Double.MAX_VALUE);

        final Path[] selectedDestination = new Path[1];
        Button chooseFolder = new Button("Seleccionar carpeta...");
        chooseFolder.setOnAction(event -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle("Elegir carpeta base de exportación");
            java.io.File selected = chooser.showDialog(owner);
            if (selected == null) {
                return;
            }
            selectedDestination[0] = selected.toPath();
            destination.setText(selectedDestination[0].toAbsolutePath().toString());
        });

        VBox checkboxes = new VBox(6, includeSvg, includeMarkdown, generateIndex, openFolder);
        checkboxes.setPadding(new Insets(4, 0, 0, 0));
        HBox destinationRow = new HBox(10, destination, chooseFolder);
        HBox.setHgrow(destination, Priority.ALWAYS);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.add(label("Modo de exportación"), 0, 0);
        form.add(modeCombo, 1, 0);
        form.add(description, 1, 1);
        form.add(label("Opciones"), 0, 2);
        form.add(checkboxes, 1, 2);
        form.add(label("Destino"), 0, 3);
        form.add(destinationRow, 1, 3);
        GridPane.setHgrow(modeCombo, Priority.ALWAYS);
        GridPane.setHgrow(destinationRow, Priority.ALWAYS);
        form.setPrefWidth(760);
        dialog.getDialogPane().setContent(form);

        Node exportButton = dialog.getDialogPane().lookupButton(EXPORT_BUTTON);
        exportButton.disableProperty().bind(destination.textProperty().isEmpty());

        dialog.setResultConverter(button -> {
            if (button != EXPORT_BUTTON || selectedDestination[0] == null) {
                return null;
            }
            return new ClientBatchExportOptions(
                    selectedDestination[0],
                    modeCombo.getValue(),
                    includeSvg.isSelected(),
                    includeMarkdown.isSelected(),
                    generateIndex.isSelected(),
                    openFolder.isSelected());
        });
        return dialog.showAndWait();
    }

    private static void applyModeDefaults(
            ClientBatchExportMode mode,
            CheckBox includeSvg,
            CheckBox includeMarkdown,
            CheckBox generateIndex
    ) {
        boolean technical = mode == ClientBatchExportMode.COMPLETE_PACKAGE || mode == ClientBatchExportMode.EDITABLES_ONLY;
        includeSvg.setSelected(technical);
        includeMarkdown.setSelected(technical);
        generateIndex.setSelected(technical);
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("dialog-field-label");
        return label;
    }

    private static ListCell<ClientBatchExportMode> modeCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(ClientBatchExportMode item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.displayName());
            }
        };
    }
}
