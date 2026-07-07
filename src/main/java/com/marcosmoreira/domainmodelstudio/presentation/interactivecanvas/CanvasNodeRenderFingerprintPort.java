package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Puerto opcional para invalidar selectivamente nodos cuyo contenido semántico cambió. */
public interface CanvasNodeRenderFingerprintPort {

    String renderFingerprintForNode(String nodeId);
}
