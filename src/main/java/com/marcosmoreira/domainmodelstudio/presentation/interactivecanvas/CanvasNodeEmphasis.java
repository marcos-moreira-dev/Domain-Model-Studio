package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Rol visual efímero de un nodo dentro de un foco semántico. */
public enum CanvasNodeEmphasis {
    NONE(""),
    PRIMARY("interactive-canvas-node-emphasis-primary"),
    ADJACENT("interactive-canvas-node-emphasis-adjacent");

    private final String styleClass;
    CanvasNodeEmphasis(String styleClass) { this.styleClass = styleClass; }
    public String styleClass() { return styleClass; }
}
