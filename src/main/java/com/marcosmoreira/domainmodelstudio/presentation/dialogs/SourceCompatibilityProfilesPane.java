package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPreview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNotice;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityOverride;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Editor de perfiles por source root con overrides explícitos y reevaluación inmediata. */
public final class SourceCompatibilityProfilesPane extends VBox {
    private final SourceCodeImportRequest baseRequest;
    private final Function<SourceCodeImportRequest, SourceCodeImportPreview> previewer;
    private final BooleanSupplier includeTests;
    private final Map<String, SourceCompatibilityOverride> overrides = new LinkedHashMap<>();

    private final TableView<ProfileRow> profileTable = new TableView<>();
    private final ComboBox<TechnologyOption> technologySelector = new ComboBox<>();
    private final TextField overrideVersion = new TextField();
    private final TextArea evidenceArea = new TextArea();
    private final TextArea noticesArea = new TextArea();
    private final Label overrideCount = new Label();
    private SourceCodeImportPreview preview;

    public SourceCompatibilityProfilesPane(
            SourceCodeImportPreview initialPreview,
            SourceCodeImportRequest baseRequest,
            Function<SourceCodeImportRequest, SourceCodeImportPreview> previewer,
            BooleanSupplier includeTests
    ) {
        super(8);
        this.preview = initialPreview;
        this.baseRequest = baseRequest;
        this.previewer = previewer;
        this.includeTests = includeTests == null ? baseRequest::includeTests : includeTests;
        for (SourceCompatibilityOverride override : baseRequest.compatibilityOverrides()) {
            overrides.put(override.key(), override);
        }
        setPadding(new Insets(4));
        configureTable();
        configureEditors();
        configureDetails();
        getChildren().addAll(
                new Label("Perfiles versionados por módulo / source root"),
                profileTable,
                editorRow(),
                overrideCount,
                new Label("Evidencia de la tecnología seleccionada"),
                evidenceArea,
                new Label("Avisos que requieren atención"),
                noticesArea);
        VBox.setVgrow(profileTable, Priority.ALWAYS);
        refreshFrom(initialPreview, "", "");
    }

    public SourceCodeImportRequest request() {
        return new SourceCodeImportRequest(
                baseRequest.projectRoot(),
                baseRequest.preferredLanguageVersions(),
                includeTests.getAsBoolean(),
                List.copyOf(overrides.values()));
    }

    private void configureTable() {
        profileTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        profileTable.setPrefHeight(210);
        profileTable.setPlaceholder(new Label("No se detectaron perfiles versionados para revisar."));
        profileTable.getColumns().add(column("Módulo / raíz", row -> row.displayRoot()));
        profileTable.getColumns().add(column("Lenguaje", ProfileRow::language));
        profileTable.getColumns().add(column("Detectada", ProfileRow::detectedVersion));
        profileTable.getColumns().add(column("Efectiva", ProfileRow::effectiveVersion));
        profileTable.getColumns().add(column("Modo", ProfileRow::mode));
        profileTable.getColumns().add(column("Evaluación", ProfileRow::status));
        profileTable.getSelectionModel().selectedItemProperty().addListener((ignored, previous, current) -> {
            populateTechnologies(current);
            updateEvidence();
        });
    }

    private void configureEditors() {
        technologySelector.setPrefWidth(230);
        technologySelector.setPromptText("Tecnología del perfil");
        technologySelector.valueProperty().addListener((ignored, previous, current) -> syncOverrideEditor());
        overrideVersion.setPromptText("Versión explícita, por ejemplo 21 o 5.6.2");
        overrideVersion.setTooltip(new Tooltip(
                "El override se aplica solo al source root seleccionado y conserva la versión detectada como evidencia."));
    }

    private void configureDetails() {
        evidenceArea.setEditable(false);
        evidenceArea.setWrapText(true);
        evidenceArea.setPrefRowCount(4);
        noticesArea.setEditable(false);
        noticesArea.setWrapText(true);
        noticesArea.setPrefRowCount(5);
    }

    private HBox editorRow() {
        Button apply = new Button("Aplicar override");
        apply.setOnAction(ignored -> applyOverride());
        Button clear = new Button("Restaurar auto");
        clear.setOnAction(ignored -> clearOverride());
        HBox row = new HBox(8, technologySelector, overrideVersion, apply, clear);
        HBox.setHgrow(overrideVersion, Priority.ALWAYS);
        return row;
    }

    private void applyOverride() {
        ProfileRow row = profileTable.getSelectionModel().getSelectedItem();
        TechnologyOption technology = technologySelector.getValue();
        String version = overrideVersion.getText() == null ? "" : overrideVersion.getText().strip();
        if (row == null || technology == null || version.isBlank()) {
            return;
        }
        SourceCompatibilityOverride override = new SourceCompatibilityOverride(
                row.review().profile().sourceRootId(),
                technology.selection().technology().id(),
                version);
        overrides.put(override.key(), override);
        reevaluate(row.review().profile().sourceRootId(), technology.selection().technology().id());
    }

    private void clearOverride() {
        ProfileRow row = profileTable.getSelectionModel().getSelectedItem();
        TechnologyOption technology = technologySelector.getValue();
        if (row == null || technology == null) {
            return;
        }
        String key = key(row.review().profile().sourceRootId(), technology.selection().technology().id());
        overrides.remove(key);
        reevaluate(row.review().profile().sourceRootId(), technology.selection().technology().id());
    }

    private void reevaluate(String sourceRootId, String technologyId) {
        if (previewer == null) {
            syncOverrideEditor();
            updateOverrideCount();
            return;
        }
        try {
            SourceCodeImportPreview refreshed = previewer.apply(request());
            refreshFrom(refreshed, sourceRootId, technologyId);
        } catch (RuntimeException exception) {
            noticesArea.setText("No se pudo reevaluar el perfil.\nAcción: revisa el override o los descriptores del proyecto.\nDetalle: "
                    + detail(exception));
        }
    }

    private void refreshFrom(SourceCodeImportPreview refreshed, String sourceRootId, String technologyId) {
        this.preview = refreshed;
        List<ProfileRow> rows = refreshed.compatibilityProfiles().stream().map(ProfileRow::new).toList();
        profileTable.setItems(FXCollections.observableArrayList(rows));
        ProfileRow selected = rows.stream()
                .filter(row -> row.review().profile().sourceRootId().equals(sourceRootId))
                .findFirst()
                .orElse(rows.isEmpty() ? null : rows.getFirst());
        if (selected != null) {
            profileTable.getSelectionModel().select(selected);
            populateTechnologies(selected);
            TechnologyOption technology = technologySelector.getItems().stream()
                    .filter(option -> option.selection().technology().id().equals(technologyId))
                    .findFirst()
                    .orElse(technologySelector.getItems().isEmpty() ? null : technologySelector.getItems().getFirst());
            if (technology != null) {
                technologySelector.setValue(technology);
            }
        } else {
            technologySelector.getItems().clear();
        }
        updateNotices();
        updateEvidence();
        updateOverrideCount();
    }

    private void populateTechnologies(ProfileRow row) {
        List<TechnologyOption> items = row == null
                ? List.of()
                : row.review().profile().selections().stream().map(TechnologyOption::new).toList();
        technologySelector.setItems(FXCollections.observableArrayList(items));
        if (!items.isEmpty()) {
            technologySelector.getSelectionModel().selectFirst();
        }
        syncOverrideEditor();
    }

    private void syncOverrideEditor() {
        ProfileRow row = profileTable.getSelectionModel().getSelectedItem();
        TechnologyOption technology = technologySelector.getValue();
        if (row == null || technology == null) {
            overrideVersion.clear();
            return;
        }
        String key = key(row.review().profile().sourceRootId(), technology.selection().technology().id());
        SourceCompatibilityOverride override = overrides.get(key);
        overrideVersion.setText(override == null ? "" : override.requestedVersion());
        updateEvidence();
    }

    private void updateEvidence() {
        TechnologyOption technology = technologySelector.getValue();
        if (technology == null) {
            evidenceArea.clear();
            return;
        }
        VersionedTechnologySelection selection = technology.selection();
        StringBuilder text = new StringBuilder();
        text.append("Detectada: ").append(blankAsUnknown(selection.detectedVersion())).append('\n');
        text.append("Override: ").append(blankAsUnknown(selection.requestedVersion())).append('\n');
        text.append("Confianza: ").append(selection.detectionConfidence().name()).append('\n');
        for (CompatibilityEvidence evidence : selection.evidence()) {
            text.append("- ").append(evidence.kind().name())
                    .append(" · ").append(blankAsUnknown(evidence.key()))
                    .append(" = ").append(blankAsUnknown(evidence.observedValue()));
            if (!evidence.location().isBlank()) {
                text.append(" · ").append(evidence.location());
            }
            text.append('\n');
        }
        evidenceArea.setText(text.toString().strip());
    }

    private void updateNotices() {
        if (preview.actionableNotices().isEmpty()) {
            noticesArea.setText("Sin avisos accionables para los perfiles detectados.");
            return;
        }
        StringBuilder text = new StringBuilder();
        for (CompatibilityProfileNotice notice : preview.actionableNotices()) {
            text.append('[').append(notice.severity().name()).append("] ")
                    .append(notice.message()).append('\n')
                    .append("Acción: ").append(notice.action()).append('\n');
            if (!notice.reference().isBlank()) {
                text.append("Referencia: ").append(notice.reference()).append('\n');
            }
            text.append('\n');
        }
        noticesArea.setText(text.toString().strip());
    }

    private void updateOverrideCount() {
        overrideCount.setText(overrides.isEmpty()
                ? "Overrides: ninguno; se conserva autodetección por source root."
                : "Overrides explícitos: " + overrides.size() + ". Solo afectan la raíz y tecnología seleccionadas.");
    }

    private static TableColumn<ProfileRow, String> column(
            String title,
            Function<ProfileRow, String> value
    ) {
        TableColumn<ProfileRow, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private static String key(String sourceRootId, String technologyId) {
        return sourceRootId + "::" + technologyId;
    }

    private static String blankAsUnknown(String value) {
        return value == null || value.isBlank() ? "sin dato" : value;
    }

    private static String detail(RuntimeException exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? exception.getClass().getSimpleName()
                : exception.getMessage().strip();
    }

    private record ProfileRow(SourceCompatibilityProfileReview review) {
        private String displayRoot() {
            SourceCompatibilityProfile profile = review.profile();
            return profile.moduleId().isBlank() ? profile.sourceRootId() : profile.moduleId();
        }

        private String language() {
            return review.profile().sourceLanguage().displayName();
        }

        private String detectedVersion() {
            return review.profile().primaryLanguageSelection()
                    .map(VersionedTechnologySelection::detectedVersion)
                    .filter(value -> !value.isBlank())
                    .orElse("—");
        }

        private String effectiveVersion() {
            return review.profile().effectiveLanguageVersion()
                    .map(version -> version.versionHint().isBlank() ? "—" : version.versionHint())
                    .orElse("—");
        }

        private String mode() {
            return review.profile().mode().name();
        }

        private String status() {
            return review.assessment().status().name();
        }
    }

    private record TechnologyOption(VersionedTechnologySelection selection) {
        @Override
        public String toString() {
            String detected = selection.detectedVersion().isBlank() ? "sin detectar" : selection.detectedVersion();
            return selection.technology().displayName() + " · detectada " + detected;
        }
    }
}
