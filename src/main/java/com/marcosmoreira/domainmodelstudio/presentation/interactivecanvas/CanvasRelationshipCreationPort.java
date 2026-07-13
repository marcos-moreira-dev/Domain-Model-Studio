package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/**
 * Puerto opcional para herramientas que crean relaciones eligiendo sus extremos en el canvas.
 *
 * <p>La superficie común solo coordina el gesto. La validación semántica y la mutación
 * definitiva pertenecen al ViewModel/caso de uso de cada tipo de diagrama.</p>
 */
public interface CanvasRelationshipCreationPort {

    boolean relationshipCreationActive();

    /**
     * Consume un clic sobre un nodo mientras la herramienta está activa.
     *
     * @param nodeId identificador visual del nodo
     * @return {@code true} si el clic pertenecía al flujo de creación
     */
    boolean handleRelationshipNodeClick(String nodeId);

    /** Cancela el gesto pendiente sin modificar el documento. */
    void cancelRelationshipCreation();
}
