package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Rol semántico de un target JavaFX dentro del lienzo interactivo. */
public enum CanvasInteractionTargetKind {
    NODE,
    BEND_POINT,
    RESIZE_HANDLE,
    CONNECTOR_LABEL,
    CONNECTOR,
    CONTAINER_BACKGROUND,
    BACKGROUND,
    UNKNOWN;

    public boolean blocksConnectorPicking() {
        return this == NODE || this == BEND_POINT || this == RESIZE_HANDLE || this == CONNECTOR_LABEL;
    }
}
