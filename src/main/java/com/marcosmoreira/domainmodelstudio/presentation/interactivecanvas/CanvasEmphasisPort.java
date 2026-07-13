package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Proyección visual temporal que atenúa elementos ajenos a un foco semántico. */
public interface CanvasEmphasisPort {
    default double opacityForNode(String nodeId) { return 1.0; }
    default double opacityForConnector(String connectorId) { return 1.0; }
    default CanvasNodeEmphasis emphasisForNode(String nodeId) { return CanvasNodeEmphasis.NONE; }
    default String emphasisFingerprint() { return ""; }
}
