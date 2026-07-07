package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPreview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarning;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarningCategory;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarningSeverity;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Inventario filtrable de warnings técnicos previos a la importación. */
public final class SourcePreviewWarningsPane extends VBox {
    private final List<SourceCodePreviewWarning> all;
    private final CheckBox info = new CheckBox("Info");
    private final CheckBox warning = new CheckBox("Warning");
    private final CheckBox action = new CheckBox("Acción requerida");
    private final TextField search = new TextField();
    private final Label overview = new Label();
    private final TableView<Row> table = new TableView<>();
    private final TextArea details = new TextArea();

    public SourcePreviewWarningsPane(SourceCodeImportPreview preview) {
        super(10);
        setPadding(new Insets(8));
        this.all = preview.structuredWarnings();
        configureFilters();
        configureTable();
        configureDetails();
        getChildren().addAll(overview, filters(), table, details);
        VBox.setVgrow(table, Priority.ALWAYS);
        refresh();
    }

    private void configureFilters() {
        info.setSelected(true);
        warning.setSelected(true);
        action.setSelected(true);
        search.setPromptText("Filtrar por mensaje, categoría u origen");
        info.setOnAction(event -> refresh());
        warning.setOnAction(event -> refresh());
        action.setOnAction(event -> refresh());
        search.textProperty().addListener((ignored, previous, current) -> refresh());
    }

    private HBox filters() {
        HBox box = new HBox(10, info, warning, action, search);
        HBox.setHgrow(search, Priority.ALWAYS);
        return box;
    }

    private void configureTable() {
        table.getColumns().setAll(List.of(
                column("Severidad", Row::severity),
                column("Categoría", Row::category),
                column("Origen", Row::source),
                column("Mensaje", Row::message)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay warnings que coincidan con los filtros."));
        table.getSelectionModel().selectedItemProperty()
                .addListener((ignored, previous, current) -> updateDetails(current));
    }

    private void configureDetails() {
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(7);
    }

    private void refresh() {
        String needle = normalize(search.getText()).toLowerCase(Locale.ROOT);
        List<Row> rows = all.stream()
                .filter(this::severityVisible)
                .filter(item -> matches(item, needle))
                .map(Row::new)
                .toList();
        table.setItems(FXCollections.observableArrayList(rows));
        long attention = all.stream().filter(SourceCodePreviewWarning::requiresAttention).count();
        overview.setText("Warnings estructurados: " + all.size()
                + " · acción requerida: " + attention
                + " · visibles con filtros: " + rows.size());
        if (!rows.isEmpty()) {
            table.getSelectionModel().selectFirst();
        } else {
            details.clear();
        }
    }

    private boolean severityVisible(SourceCodePreviewWarning item) {
        return switch (item.severity()) {
            case INFO -> info.isSelected();
            case WARNING -> warning.isSelected();
            case ACTION_REQUIRED -> action.isSelected();
        };
    }

    private static boolean matches(SourceCodePreviewWarning item, String needle) {
        if (needle.isBlank()) {
            return true;
        }
        String haystack = String.join(" ", item.message(), item.source(), item.category().name(), item.severity().name())
                .toLowerCase(Locale.ROOT);
        return haystack.contains(needle);
    }

    private void updateDetails(Row row) {
        if (row == null) {
            details.clear();
            return;
        }
        SourceCodePreviewWarning item = row.warning();
        details.setText(("ID: " + item.id() + "\n"
                + "Severidad: " + item.severity() + "\n"
                + "Categoría: " + item.category() + "\n"
                + "Origen: " + (item.source().isBlank() ? "sin dato" : item.source()) + "\n\n"
                + item.message()).strip());
    }

    private static TableColumn<Row, String> column(String title, Function<Row, String> value) {
        TableColumn<Row, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record Row(SourceCodePreviewWarning warning) {
        private String severity() { return warning.severity().name(); }
        private String category() { return warning.category().name(); }
        private String source() { return warning.source().isBlank() ? "sin dato" : warning.source(); }
        private String message() { return warning.message(); }
    }
}
