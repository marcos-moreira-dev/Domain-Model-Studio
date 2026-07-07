package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.export.ProfessionalExportFormat;
import com.marcosmoreira.domainmodelstudio.application.export.ProfessionalExportPreset;
import com.marcosmoreira.domainmodelstudio.application.export.ProfessionalGiantDiagramExportPlan;
import com.marcosmoreira.domainmodelstudio.application.export.ProfessionalGiantDiagramExportPlanner;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportMode;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportPreview;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportRequest;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ExportFormat;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.UmlClassExportModuleOption;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.UmlClassVisualExportProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** Selector y preview 073 para congelar explícitamente la proyección UML exportada. */
public final class UmlClassVisualExportDialog {
    private UmlClassVisualExportDialog() { }

    public static Optional<UmlClassVisualExportSnapshot> show(
            UmlClassVisualExportProvider provider,
            ExportFormat format
    ) {
        Objects.requireNonNull(provider, "provider");
        ExportFormat safeFormat = Objects.requireNonNull(format, "format");

        Dialog<UmlClassVisualExportSnapshot> dialog = new Dialog<>();
        dialog.setTitle("Preparar exportación UML Clases");
        dialog.setHeaderText("Elige qué proyección exacta exportar como " + safeFormat.displayName() + ".");
        ButtonType exportButton = new ButtonType("Exportar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(exportButton, ButtonType.CANCEL);

        ChoiceBox<UmlClassVisualExportMode> mode = new ChoiceBox<>();
        List<UmlClassVisualExportMode> modes = new ArrayList<>(List.of(UmlClassVisualExportMode.values()));
        if (!provider.hasSelection()) modes.remove(UmlClassVisualExportMode.SELECTION);
        if (provider.moduleOptions().isEmpty()) modes.remove(UmlClassVisualExportMode.MODULE);
        mode.getItems().setAll(modes);
        mode.setValue(UmlClassVisualExportMode.CURRENT_VIEW);
        mode.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(UmlClassVisualExportMode value) {
                return value == null ? "" : value.displayName();
            }
            @Override public UmlClassVisualExportMode fromString(String value) { return null; }
        });

        ComboBox<UmlClassExportModuleOption> module = new ComboBox<>();
        module.getItems().setAll(provider.moduleOptions());
        if (!module.getItems().isEmpty()) module.setValue(module.getItems().getFirst());
        module.setMaxWidth(Double.MAX_VALUE);

        ChoiceBox<UmlClassSemanticZoomLevel> semanticLevel = new ChoiceBox<>();
        semanticLevel.getItems().setAll(UmlClassSemanticZoomLevel.values());
        semanticLevel.setValue(UmlClassSemanticZoomLevel.DETAIL);
        semanticLevel.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(UmlClassSemanticZoomLevel value) { return semanticLabel(value); }
            @Override public UmlClassSemanticZoomLevel fromString(String value) { return null; }
        });

        Label formatAndScale = new Label("Formato: " + safeFormat.displayName() + " · escala de preview: 1×");
        Label dimensions = new Label();
        Label content = new Label();
        Label memory = new Label();
        Label notice = new Label();
        Label professionalPlan = new Label();
        professionalPlan.setWrapText(true);
        professionalPlan.setMaxWidth(520.0);
        notice.setWrapText(true);
        notice.setMaxWidth(520.0);
        Label error = new Label();
        error.setWrapText(true);
        error.setMaxWidth(520.0);
        error.getStyleClass().add("validation-error");

        GridPane form = new GridPane();
        form.setHgap(10.0);
        form.setVgap(8.0);
        form.addRow(0, new Label("Proyección:"), mode);
        form.addRow(1, new Label("Módulo:"), module);
        form.addRow(2, new Label("Nivel semántico:"), semanticLevel);

        VBox preview = new VBox(4.0,
                new Label("Preview de la proyección congelada"),
                formatAndScale, dimensions, content, memory, professionalPlan, notice, error);
        VBox root = new VBox(14.0, form, preview);
        root.setPadding(new Insets(4.0));
        dialog.getDialogPane().setContent(root);
        dialog.getDialogPane().setPrefWidth(620.0);

        AtomicReference<UmlClassVisualExportSnapshot> prepared = new AtomicReference<>();
        ProfessionalGiantDiagramExportPlanner professionalPlanner = new ProfessionalGiantDiagramExportPlanner();
        Node okNode = dialog.getDialogPane().lookupButton(exportButton);
        Runnable refresh = () -> {
            UmlClassVisualExportMode selectedMode = mode.getValue();
            module.setDisable(selectedMode != UmlClassVisualExportMode.MODULE);
            semanticLevel.setDisable(selectedMode != UmlClassVisualExportMode.FIXED_SEMANTIC_LEVEL);
            String moduleId = module.getValue() == null ? "" : module.getValue().id();
            UmlClassVisualExportRequest request = new UmlClassVisualExportRequest(
                    selectedMode,
                    moduleId,
                    semanticLevel.getValue());
            try {
                UmlClassVisualExportSnapshot snapshot = provider.prepare(request);
                prepared.set(snapshot);
                UmlClassVisualExportPreview p = snapshot.preview();
                dimensions.setText("Dimensiones lógicas: " + p.dimensionsLabel());
                content.setText("Clases: " + p.materializedClassCount()
                        + " · módulos: " + p.moduleCount()
                        + " · conectores: " + p.visibleConnectorCount()
                        + " · relaciones fuente resumidas: " + p.summarizedSourceRelationCount());
                memory.setText("RAM raster bruta estimada a escala 1×: " + p.estimatedMemoryLabel());
                ProfessionalGiantDiagramExportPlan plan = professionalPlanner.plan(
                        snapshot,
                        safeFormat == ExportFormat.PNG ? ProfessionalExportPreset.PRESENTATION : ProfessionalExportPreset.PRINT,
                        professionalFormat(safeFormat));
                professionalPlan.setText("Plan profesional 074: " + plan.summary()
                        + (plan.warnings().isEmpty() ? "" : " · " + String.join(" · ", plan.warnings())));
                notice.setText(p.readabilityNotice());
                error.setText("");
                okNode.setDisable(false);
            } catch (IllegalArgumentException | IllegalStateException exception) {
                prepared.set(null);
                dimensions.setText("");
                content.setText("");
                memory.setText("");
                professionalPlan.setText("");
                notice.setText("");
                error.setText(exception.getMessage());
                okNode.setDisable(true);
            }
        };
        mode.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        module.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        semanticLevel.valueProperty().addListener((obs, oldValue, newValue) -> refresh.run());
        refresh.run();

        dialog.setResultConverter(button -> button == exportButton ? prepared.get() : null);
        return dialog.showAndWait();
    }

    private static ProfessionalExportFormat professionalFormat(ExportFormat format) {
        return switch (format) {
            case SVG -> ProfessionalExportFormat.SVG;
            case PNG -> ProfessionalExportFormat.PNG;
            case PDF -> ProfessionalExportFormat.PDF;
            case MARKDOWN -> ProfessionalExportFormat.SVG;
        };
    }

    private static String semanticLabel(UmlClassSemanticZoomLevel level) {
        if (level == null) return "";
        return switch (level) {
            case OVERVIEW -> "Overview / módulos";
            case STRUCTURE -> "Structure / clases";
            case DETAIL -> "Detail / miembros";
        };
    }
}
