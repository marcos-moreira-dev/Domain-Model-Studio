package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPreview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootImportPreview;

import java.util.Optional;
import java.util.function.Function;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Diálogo de revisión antes de convertir un directorio de código en UML Clases. */
public final class SourceCodeImportPreviewDialog {

    private SourceCodeImportPreviewDialog() {
    }

    public static Optional<SourceCodeImportRequest> showConfirmation(
            Window owner,
            SourceCodeImportPreview preview,
            SourceCodeImportRequest baseRequest
    ) {
        return showConfirmation(owner, preview, baseRequest, null);
    }

    public static Optional<SourceCodeImportRequest> showConfirmation(
            Window owner,
            SourceCodeImportPreview preview,
            SourceCodeImportRequest baseRequest,
            Function<SourceCodeImportRequest, SourceCodeImportPreview> previewer
    ) {
        Dialog<SourceCodeImportRequest> dialog = new Dialog<>();
        dialog.setTitle("Vista previa de importación desde código");
        dialog.setHeaderText("Revisa raíces, perfiles, tecnologías detectadas y riesgos semánticos antes de generar el UML.");
        if (owner != null) {
            dialog.initOwner(owner);
        }
        ButtonType importButton = new ButtonType("Generar UML");
        dialog.getDialogPane().getButtonTypes().setAll(importButton, ButtonType.CANCEL);
        DialogStyleSupport.applyApplicationTheme(dialog);
        dialog.getDialogPane().getStyleClass().add("source-code-import-preview-dialog-pane");

        CheckBox includeTests = new CheckBox("Incluir también archivos de prueba (*.spec.ts, *Test.java, src/test)");
        includeTests.setTooltip(new Tooltip(
                "Déjalo desmarcado para diagramas de arquitectura del sistema. Márcalo solo si quieres ver clases de test."));
        includeTests.setSelected(baseRequest.includeTests());

        TextArea summary = new TextArea(summaryText(preview));
        summary.setEditable(false);
        summary.setWrapText(true);
        summary.setPrefColumnCount(86);
        summary.setPrefRowCount(18);
        summary.getStyleClass().add("source-code-import-preview-summary");

        VBox summaryContent = new VBox(10,
                new Label("Carpeta: " + preview.projectRoot().toAbsolutePath()),
                includeTests,
                summary);
        summaryContent.setPadding(new Insets(8));
        summaryContent.getStyleClass().add("source-code-import-preview-summary-content");

        SourceCompatibilityProfilesPane profilesPane = new SourceCompatibilityProfilesPane(
                preview,
                baseRequest,
                previewer,
                includeTests::isSelected);
        SemanticTechnologyRiskPane technologyRiskPane = new SemanticTechnologyRiskPane(preview);
        SourceRelationReviewPane relationReviewPane = new SourceRelationReviewPane(preview);
        SourcePreviewWarningsPane warningsPane = new SourcePreviewWarningsPane(preview);

        TabPane tabs = new TabPane(
                tab("Resumen", summaryContent),
                tab("Perfiles y overrides", profilesPane),
                tab("Tecnologías y riesgo", technologyRiskPane),
                tab("Relaciones y confianza", relationReviewPane),
                tab("Warnings", warningsPane));
        tabs.setPrefSize(980, 650);
        tabs.getStyleClass().addAll("dms-styled-tab-pane", "source-code-import-preview-tabs");
        dialog.getDialogPane().setContent(tabs);
        dialog.getDialogPane().setPrefSize(1020, 720);

        dialog.setResultConverter(button -> {
            if (button != importButton) {
                return null;
            }
            return profilesPane.request().withIncludeTests(includeTests.isSelected());
        });
        return dialog.showAndWait();
    }

    private static Tab tab(String title, javafx.scene.Node content) {
        Tab tab = new Tab(title, content);
        tab.setClosable(false);
        return tab;
    }

    private static String summaryText(SourceCodeImportPreview preview) {
        StringBuilder builder = new StringBuilder();
        builder.append("Archivos detectados: ").append(preview.totalFiles()).append('\n');
        builder.append("Rutas ignoradas: ").append(preview.ignoredPathCount()).append('\n');
        builder.append("Lenguajes: ").append(languageSummary(preview)).append("\n\n");
        builder.append("Raíces detectadas:\n");
        for (SourceRootImportPreview root : preview.roots()) {
            builder.append("- ").append(root.kind().displayName())
                    .append(" · ").append(root.displayName())
                    .append(" · ").append(root.totalFiles()).append(" archivos")
                    .append(" · ").append(root.path().toAbsolutePath())
                    .append('\n');
        }
        builder.append("\nVistas sugeridas:\n");
        for (String view : preview.suggestedViews()) {
            builder.append("- ").append(view).append('\n');
        }
        if (!preview.warnings().isEmpty()) {
            builder.append("\nAdvertencias técnicas:\n");
            for (String warning : preview.warnings()) {
                builder.append("- ").append(warning).append('\n');
            }
        }
        if (preview.hasActionableNotices()) {
            builder.append("\nHay ").append(preview.actionableNotices().size())
                    .append(" aviso(s) que requieren atención. Revisa la pestaña 'Perfiles y overrides'.\n");
        }
        if (preview.hasSemanticRisks()) {
            builder.append("\nHay ").append(preview.semanticAttentionCount())
                    .append(" tecnología(s) con posible semántica estructural no soportada. ")
                    .append("Revisa la pestaña 'Tecnologías y riesgo'.\n");
        }
        builder.append("\nRelaciones detectadas en preview: ").append(preview.relationReviews().size()).append('\n');
        builder.append("Relaciones candidatas/no resueltas: ").append(preview.relationReviewCount()).append('\n');
        builder.append("Warnings estructurados: ").append(preview.structuredWarnings().size()).append('\n');
        if (preview.structuredWarningAttentionCount() > 0) {
            builder.append("Warnings con acción requerida: ")
                    .append(preview.structuredWarningAttentionCount()).append('\n');
        }
        return builder.toString();
    }

    private static String languageSummary(SourceCodeImportPreview preview) {
        StringBuilder builder = new StringBuilder();
        preview.fileCountByLanguage().forEach((language, count) -> {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            String label = language == SourceLanguage.UNKNOWN ? "Desconocido" : language.displayName();
            builder.append(label).append('=').append(count);
        });
        return builder.length() == 0 ? "sin archivos soportados" : builder.toString();
    }
}
