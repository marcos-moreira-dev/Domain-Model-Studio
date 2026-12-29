package com.marcosmoreira.domainmodelstudio.application.catalog;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import java.util.Set;

/**
 * Cardinalidad de instancias de un tipo de proyecto.
 *
 * <p>Un tipo {@code SINGLE} documenta el dominio en un único artefacto; un tipo
 * {@code MULTIPLE} se descompone en varios artefactos por aspecto (un diagrama de
 * secuencia por interacción, una actividad por proceso, una pantalla por wireframe,
 * etc.). Esta distinción es la base para agrupar proyectos del mismo tipo en una
 * colección con subpestañas.</p>
 */
public final class DiagramCardinality {

    public enum Cardinality {
        SINGLE("Instancia única"),
        MULTIPLE("Múltiples instancias");

        private final String displayName;

        Cardinality(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }
    }

    private static final Set<DiagramTypeId> MULTIPLE = Set.of(
            DiagramTypeId.UML_USE_CASE,
            DiagramTypeId.UML_ACTIVITY,
            DiagramTypeId.UML_SEQUENCE,
            DiagramTypeId.UML_STATE,
            DiagramTypeId.UML_CLASS,
            DiagramTypeId.BPMN_BASIC,
            DiagramTypeId.OPERATIONAL_FLOW,
            DiagramTypeId.SCREEN_FLOW,
            DiagramTypeId.ADMIN_WIREFRAMES);

    private DiagramCardinality() {
    }

    public static Cardinality cardinality(DiagramTypeId type) {
        if (type == null) {
            return Cardinality.SINGLE;
        }
        return MULTIPLE.contains(type) ? Cardinality.MULTIPLE : Cardinality.SINGLE;
    }
}
