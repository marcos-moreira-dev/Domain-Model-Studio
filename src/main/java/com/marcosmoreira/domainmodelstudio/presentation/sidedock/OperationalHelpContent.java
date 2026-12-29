package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import com.marcosmoreira.domainmodelstudio.application.theory.DefaultTheoryCatalog;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryFigureReference;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryTopic;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.dialogs.ManualFigureNodeFactory;
import com.marcosmoreira.domainmodelstudio.presentation.workspace.WorkspaceKind;
import java.util.Optional;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;

/** Ayuda operativa breve del módulo activo; complementa la referencia académica. */
final class OperationalHelpContent {

    private static final String LOGICAL_BUSINESS_DOCUMENT_SCOPE = "LOGICAL_BUSINESS_DOCUMENT";
    private static final DefaultTheoryCatalog THEORY_CATALOG = new DefaultTheoryCatalog();

    private OperationalHelpContent() {
    }

    static Parent create(WorkspaceKind kind, String title, String subtitle) {
        return create(kind, null, title, subtitle);
    }

    static Parent create(WorkspaceKind kind, DiagramTypeId diagramTypeId, String title, String subtitle) {
        OperationalHelpProfile profile = OperationalHelpCatalog.withToolbarHelp(
                OperationalHelpCatalog.profile(kind, diagramTypeId, title, subtitle), diagramTypeId);
        VBox root = new VBox(10);
        root.getProperties().put("logicalBusinessScope", LOGICAL_BUSINESS_DOCUMENT_SCOPE);
        root.getStyleClass().add("module-operational-help");
        root.getChildren().add(label(profile.title(), "module-help-title"));
        if (!profile.subtitle().isBlank()) {
            root.getChildren().add(label(profile.subtitle(), "module-help-text"));
        }
        root.getChildren().add(label(
                "Ayuda de herramienta: operación del módulo activo. La guía académica y los recursos IA viven en sus espacios propios.",
                "module-help-note"
        ));
        root.getChildren().add(section("Qué puedes hacer aquí"));
        boolean first = true;
        for (OperationalHelpSection section : profile.sections()) {
            VBox body = new VBox(6);
            body.getStyleClass().add("module-help-disclosure-body");
            for (String line : section.items()) {
                body.getChildren().add(bullet(line));
            }
            root.getChildren().add(disclosure(section.title(), body, first));
            first = false;
        }
        addAnnotatedFigure(root, diagramTypeId);
        VBox layers = new VBox(6);
        layers.getStyleClass().add("module-help-disclosure-body");
        layers.getChildren().addAll(
                bullet("SideDock: uso de la herramienta, selección, inspección y revisión inmediata."),
                bullet("Guía académica: teoría, notación, fundamentos y errores conceptuales."),
                bullet("Recursos IA: plantillas y ejemplos para generar Markdown compatible y revisable."));
        root.getChildren().add(disclosure("Capas de consulta", layers, false));
        return root;
    }

    private static void addAnnotatedFigure(VBox root, DiagramTypeId diagramTypeId) {
        if (diagramTypeId == null) {
            return;
        }
        THEORY_CATALOG.findByDiagramType(diagramTypeId)
                .flatMap(OperationalHelpContent::firstFigure)
                .ifPresent(figure -> {
                    VBox body = new VBox(6);
                    body.getStyleClass().add("module-help-disclosure-body");
                    body.getChildren().add(ManualFigureNodeFactory.create(figure));
                    root.getChildren().add(disclosure("Figura anotada", body, false));
                });
    }

    private static Optional<TheoryFigureReference> firstFigure(TheoryTopic topic) {
        return topic.sections().stream()
                .flatMap(section -> section.figures().stream())
                .findFirst();
    }

    private static Label section(String text) {
        return label(text, "module-help-section");
    }

    private static TitledPane disclosure(String title, VBox body, boolean expanded) {
        TitledPane pane = new TitledPane(title, body);
        pane.getStyleClass().add("module-help-disclosure");
        pane.setExpanded(expanded);
        pane.setAnimated(false);
        pane.setMaxWidth(Double.MAX_VALUE);
        return pane;
    }

    private static Label bullet(String text) {
        return label("• " + text, "module-help-text");
    }

    private static Label label(String text, String styleClass) {
        Label label = new Label(text == null ? "" : text.strip());
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);
        return label;
    }
}
