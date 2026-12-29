package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.workspace.WorkspaceKind;
import java.util.Objects;
import java.util.function.Supplier;
import javafx.scene.Parent;

/** Fábrica de módulos laterales transversales usados por varias familias visuales. */
public final class StandardSideDockModules {

    private StandardSideDockModules() {
    }

    public static SideDockModule appearance(Parent content) {
        return StaticSideDockModule.of(
                SideDockModuleId.APPEARANCE,
                "Apariencia",
                Objects.requireNonNull(content, "content")
        );
    }

    public static SideDockModule operationalHelp(WorkspaceKind kind, String title, String subtitle) {
        return operationalHelp(kind, (DiagramTypeId) null, title, subtitle);
    }

    public static SideDockModule operationalHelp(
            WorkspaceKind kind, DiagramTypeId diagramTypeId, String title, String subtitle) {
        Objects.requireNonNull(kind, "kind");
        return StaticSideDockModule.of(
                SideDockModuleId.HELP,
                "Ayuda",
                OperationalHelpContent.create(kind, diagramTypeId, title, subtitle)
        );
    }

    /** Módulo de ayuda que resuelve el tipo activo al abrirse (el proyecto puede cambiar después). */
    public static SideDockModule operationalHelp(
            WorkspaceKind kind, Supplier<DiagramTypeId> diagramTypeIdSupplier, String title, String subtitle) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(diagramTypeIdSupplier, "diagramTypeIdSupplier");
        return new SideDockModule() {
            @Override
            public SideDockModuleId id() {
                return SideDockModuleId.HELP;
            }

            @Override
            public String title() {
                return "Ayuda";
            }

            @Override
            public Parent createView(SideDockContext context) {
                return OperationalHelpContent.create(kind, diagramTypeIdSupplier.get(), title, subtitle);
            }
        };
    }
}
