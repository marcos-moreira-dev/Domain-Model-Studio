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
                "Ayuda de herramienta: cómo usar el diagrama activo. La guía académica y los recursos IA están en sus propias secciones.",
                "module-help-note"
        ));
        root.getChildren().add(section("Qué puedes hacer aquí"));
        for (OperationalHelpSection section : profile.sections()) {
            root.getChildren().add(section(section.title()));
            for (String line : section.items()) {
                root.getChildren().add(bullet(line));
            }
        }
        addAnnotatedFigure(root, diagramTypeId);
        root.getChildren().add(section("Capas de consulta"));
        root.getChildren().add(bullet("Esta ayuda: cómo usar la herramienta, seleccionar, inspeccionar y revisar."));
        root.getChildren().add(bullet("Guía académica: teoría, notación, fundamentos y errores conceptuales."));
        root.getChildren().add(bullet("Recursos IA: plantillas y ejemplos para preparar contenido compatible y revisable."));
        return root;
    }

    private static void addAnnotatedFigure(VBox root, DiagramTypeId diagramTypeId) {
        if (diagramTypeId == null) {
            return;
        }
        THEORY_CATALOG.findByDiagramType(diagramTypeId)
                .flatMap(OperationalHelpContent::firstFigure)
                .ifPresent(figure -> {
                    root.getChildren().add(section("Figura anotada"));
                    root.getChildren().add(ManualFigureNodeFactory.create(figure));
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
