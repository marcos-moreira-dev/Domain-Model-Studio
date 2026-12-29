package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.toolbar.DefaultDiagramToolbarActionProvider;
import com.marcosmoreira.domainmodelstudio.presentation.toolbar.DiagramToolbarAction;
import java.util.List;
import java.util.Objects;

/** Formatea las acciones de toolbar como ayuda operativa legible por tipo. */
public final class ToolbarActionHelpFormatter {

    private final DefaultDiagramToolbarActionProvider actionProvider;

    public ToolbarActionHelpFormatter() {
        this(new DefaultDiagramToolbarActionProvider());
    }

    public ToolbarActionHelpFormatter(DefaultDiagramToolbarActionProvider actionProvider) {
        this.actionProvider = Objects.requireNonNull(actionProvider, "actionProvider");
    }

    public List<String> describeToolbar(DiagramTypeId type) {
        return actionProvider.actionsFor(type).stream()
                .map(ToolbarActionHelpFormatter::describe)
                .toList();
    }

    private static String describe(DiagramToolbarAction action) {
        return action.text() + " — " + action.tooltip();
    }
}
