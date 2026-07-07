package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPreview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodeRelationReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertionStatus;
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

/** Revisión filtrable de relaciones neutrales y candidatas antes del mapper UML. */
public final class SourceRelationReviewPane extends VBox {
    private final List<SourceCodeRelationReview> all;
    private final CheckBox confirmed = new CheckBox("Confirmadas");
    private final CheckBox candidates = new CheckBox("Candidatas");
    private final CheckBox unresolved = new CheckBox("No resueltas");
    private final CheckBox lowConfidence = new CheckBox("Solo confianza baja/desconocida");
    private final TextField search = new TextField();
    private final Label overview = new Label();
    private final TableView<Row> table = new TableView<>();
    private final TextArea details = new TextArea();

    public SourceRelationReviewPane(SourceCodeImportPreview preview) {
        super(10);
        setPadding(new Insets(8));
        this.all = preview.relationReviews();
        configureFilters();
        configureTable();
        configureDetails();
        getChildren().addAll(overview, filters(), table, details);
        VBox.setVgrow(table, Priority.ALWAYS);
        refresh();
    }

    private void configureFilters() {
        confirmed.setSelected(true);
        candidates.setSelected(true);
        unresolved.setSelected(true);
        search.setPromptText("Filtrar por origen, destino, tipo, evidencia o plugin");
        confirmed.setOnAction(event -> refresh());
        candidates.setOnAction(event -> refresh());
        unresolved.setOnAction(event -> refresh());
        lowConfidence.setOnAction(event -> refresh());
        search.textProperty().addListener((ignored, previous, current) -> refresh());
    }

    private HBox filters() {
        HBox box = new HBox(10, confirmed, candidates, unresolved, lowConfidence, search);
        HBox.setHgrow(search, Priority.ALWAYS);
        return box;
    }

    private void configureTable() {
        table.getColumns().setAll(List.of(
                column("Origen", Row::source),
                column("Destino", Row::target),
                column("Relación", Row::kind),
                column("Estado", Row::status),
                column("Confianza", Row::confidence),
                column("Evidencia", Row::evidenceKind),
                column("UML por defecto", Row::display)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay relaciones que coincidan con los filtros."));
        table.getSelectionModel().selectedItemProperty()
                .addListener((ignored, previous, current) -> updateDetails(current));
    }

    private void configureDetails() {
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(9);
    }

    private void refresh() {
        String needle = normalize(search.getText()).toLowerCase(Locale.ROOT);
        List<Row> rows = all.stream()
                .filter(this::statusVisible)
                .filter(this::confidenceVisible)
                .filter(review -> matches(review, needle))
                .map(Row::new)
                .toList();
        table.setItems(FXCollections.observableArrayList(rows));
        long reviewCount = all.stream().filter(SourceCodeRelationReview::requiresReview).count();
        long confirmedCount = all.stream()
                .filter(review -> review.status() == SourceCodeSemanticAssertionStatus.CONFIRMED)
                .count();
        overview.setText("Relaciones detectadas: " + all.size()
                + " · confirmadas: " + confirmedCount
                + " · requieren revisión: " + reviewCount
                + " · visibles con filtros: " + rows.size());
        overview.setWrapText(true);
        if (!rows.isEmpty()) {
            table.getSelectionModel().selectFirst();
        } else {
            details.clear();
        }
    }

    private boolean statusVisible(SourceCodeRelationReview review) {
        return switch (review.status()) {
            case CONFIRMED -> confirmed.isSelected();
            case CANDIDATE -> candidates.isSelected();
            case UNRESOLVED, IGNORED -> unresolved.isSelected();
        };
    }

    private boolean confidenceVisible(SourceCodeRelationReview review) {
        return !lowConfidence.isSelected()
                || review.confidence().name().equals("LOW")
                || review.confidence().name().equals("UNKNOWN");
    }

    private static boolean matches(SourceCodeRelationReview review, String needle) {
        if (needle.isBlank()) {
            return true;
        }
        String haystack = String.join(" ",
                review.sourceTypeName(), review.targetTypeName(), review.kind().name(), review.status().name(),
                review.confidence().name(), review.evidenceKind().name(), review.evidence(),
                review.sourceLocation(), review.semanticPluginId()).toLowerCase(Locale.ROOT);
        return haystack.contains(needle);
    }

    private void updateDetails(Row row) {
        if (row == null) {
            details.clear();
            return;
        }
        SourceCodeRelationReview review = row.review();
        StringBuilder text = new StringBuilder();
        text.append("Relación: ").append(review.relationId()).append('\n');
        text.append("Origen: ").append(review.sourceTypeName()).append(" [").append(review.sourceTypeId()).append("]\n");
        text.append("Destino: ").append(review.targetTypeName()).append('\n');
        text.append("Tipo: ").append(review.kind()).append('\n');
        text.append("Estado: ").append(review.status()).append('\n');
        text.append("Confianza: ").append(review.confidence()).append(" · score ").append(review.evidenceScore()).append('\n');
        text.append("Evidencia primaria: ").append(review.evidenceKind()).append('\n');
        text.append("Política de visualización: ").append(review.displayPolicy()).append('\n');
        text.append("Destino resuelto: ").append(review.resolved() ? "sí" : "no").append('\n');
        if (!review.sourceLocation().isBlank()) text.append("Ubicación: ").append(review.sourceLocation()).append('\n');
        if (!review.semanticPluginId().isBlank()) text.append("Plugin semántico: ").append(review.semanticPluginId()).append('\n');
        if (!review.evidence().isBlank()) text.append("\nJustificación:\n").append(review.evidence());
        details.setText(text.toString().strip());
    }

    private static TableColumn<Row, String> column(String title, Function<Row, String> value) {
        TableColumn<Row, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record Row(SourceCodeRelationReview review) {
        private String source() { return review.sourceTypeName(); }
        private String target() { return review.targetTypeName(); }
        private String kind() { return review.kind().name(); }
        private String status() { return review.status().name(); }
        private String confidence() { return review.confidence().name() + " (" + review.evidenceScore() + ")"; }
        private String evidenceKind() { return review.evidenceKind().name(); }
        private String display() { return review.visibleByDefault() ? "sí" : "revisar"; }
    }
}
