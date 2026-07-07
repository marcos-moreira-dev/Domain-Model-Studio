package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPreview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticSupportCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticTechnologyReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceTechnologyEvidence;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Revisión previa de tecnologías detectadas, cobertura semántica real y riesgo de omisiones. */
public final class SemanticTechnologyRiskPane extends VBox {
    private final Label overview = new Label();
    private final Label caution = new Label();
    private final TableView<Row> table = new TableView<>();
    private final TextArea details = new TextArea();

    public SemanticTechnologyRiskPane(SourceCodeImportPreview preview) {
        super(10);
        setPadding(new Insets(8));
        configureOverview(preview);
        configureTable(preview.semanticTechnologyReviews());
        configureDetails();
        getChildren().addAll(overview, caution, table, details);
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private void configureOverview(SourceCodeImportPreview preview) {
        long supported = preview.semanticTechnologyReviews().stream()
                .filter(review -> review.resolution().support().hasStructuralSemantics())
                .count();
        long generic = preview.semanticTechnologyReviews().stream()
                .filter(review -> !review.resolution().support().hasStructuralSemantics())
                .filter(review -> !review.requiresAttention())
                .count();
        overview.setText("Detectadas: " + preview.semanticTechnologyReviews().size()
                + " · soporte estructural: " + supported
                + " · análisis genérico/informativo: " + generic
                + " · revisar: " + preview.semanticAttentionCount());
        overview.setWrapText(true);

        caution.setWrapText(true);
        caution.setText(preview.hasSemanticRisks()
                ? "Atención: algunas dependencias podrían expresar estructura mediante APIs propias que DMS no interpreta. "
                    + "El análisis continuará con la semántica estándar del lenguaje; revisa el diagrama antes de asumir que esas relaciones están completas."
                : "DMS distingue compatibilidad de versiones de soporte semántico. Una tecnología detectada no se considera comprendida salvo que el catálogo declare capacidades concretas.");
    }

    private void configureTable(List<SemanticTechnologyReview> reviews) {
        table.getColumns().setAll(List.of(
                column("Tecnología", Row::technology),
                column("Raíz", Row::root),
                column("Versión", Row::version),
                column("Soporte semántico", Row::support),
                column("Riesgo", Row::risk)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No se detectaron tecnologías o dependencias inventariables."));
        table.setItems(FXCollections.observableArrayList(
                reviews == null ? List.of() : reviews.stream().map(Row::new).toList()));
        table.getSelectionModel().selectedItemProperty()
                .addListener((ignored, previous, current) -> updateDetails(current));
        if (!table.getItems().isEmpty()) {
            table.getSelectionModel().selectFirst();
        }
    }

    private void configureDetails() {
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(12);
    }

    private void updateDetails(Row row) {
        if (row == null) {
            details.clear();
            return;
        }
        SemanticTechnologyReview review = row.review();
        StringBuilder text = new StringBuilder();
        text.append("Tecnología detectada: ").append(review.detection().displayName()).append('\n');
        text.append("Identidad resuelta: ").append(review.resolution().support().technologyId()).append('\n');
        text.append("Raíz: ").append(review.detection().sourceRootId()).append('\n');
        text.append("Lenguaje: ").append(review.detection().language().displayName()).append('\n');
        text.append("Versión observada: ").append(blank(review.detection().versionHint())).append('\n');
        text.append("Soporte: ").append(review.supportLabel()).append('\n');
        text.append("Coincidencia de catálogo: ").append(review.resolution().matchedByCatalog() ? "sí" : "no").append("\n\n");

        review.resolution().matchedProfile().ifPresent(profile -> {
            text.append("Capacidades declaradas:\n");
            for (SemanticSupportCapability capability : profile.capabilities()) {
                text.append("- ").append(capability.displayName())
                        .append(" [").append(capability.supportLevel().name()).append("]\n")
                        .append("  ").append(capability.supportedSemantics()).append('\n');
                for (String limitation : capability.limitations()) {
                    text.append("  Límite: ").append(limitation).append('\n');
                }
            }
            text.append('\n');
        });

        String cautionMessage = review.resolution().support().cautionMessage();
        if (!cautionMessage.isBlank()) {
            text.append("Cautela:\n").append(cautionMessage).append("\n\n");
        }
        text.append("Evidencia de detección:\n");
        for (SourceTechnologyEvidence evidence : review.detection().evidence()) {
            text.append("- ").append(evidence.kind().name());
            if (!evidence.location().isBlank()) text.append(" · ").append(evidence.location());
            if (!evidence.detail().isBlank()) text.append(" · ").append(evidence.detail());
            text.append('\n');
        }
        details.setText(text.toString().strip());
    }

    private static TableColumn<Row, String> column(String title, Function<Row, String> value) {
        TableColumn<Row, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? "sin dato" : value;
    }

    private record Row(SemanticTechnologyReview review) {
        private String technology() { return review.resolution().support().displayName(); }
        private String root() { return review.detection().sourceRootId(); }
        private String version() { return blank(review.detection().versionHint()); }
        private String support() { return review.supportLabel(); }
        private String risk() { return review.riskLabel(); }
    }
}
