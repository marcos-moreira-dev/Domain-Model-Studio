package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/**
 * Permite mover manualmente una conexión como unidad visual.
 *
 * <p>El caso principal es UML Secuencia: cada mensaje mantiene su orden semántico,
 * pero el usuario puede desplazar verticalmente la flecha para corregir legibilidad.
 * La etiqueta viaja con la flecha porque el desplazamiento pertenece a la relación.</p>
 */
public interface CanvasConnectorMovePort {

    default boolean supportsConnectorMove(String connectorId) {
        return false;
    }

    void moveConnectorBy(String connectorId, double deltaX, double deltaY);
}
