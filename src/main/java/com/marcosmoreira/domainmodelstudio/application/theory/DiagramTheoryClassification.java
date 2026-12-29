package com.marcosmoreira.domainmodelstudio.application.theory;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import java.util.Map;

/**
 * Clasificación honesta de tipos de diagrama respecto a estándares de la industria.
 *
 * <p>La guía académica no debe presentar como "estándar" un lenguaje propio de DMS.
 * Esta clasificación fija esa frontera: {@code STANDARD} para notaciones con fuente
 * reconocida, {@code DMS_ADAPTATION} para notaciones inspiradas en un estándar pero
 * con reglas propias, y {@code DMS_PROPRIETARY} para lenguajes de dominio creados en DMS.</p>
 */
public final class DiagramTheoryClassification {

    public enum Category {
        STANDARD("Estándar"),
        DMS_ADAPTATION("Adaptación DMS"),
        DMS_PROPRIETARY("Propio de DMS");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }
    }

    private static final Map<DiagramTypeId, Category> CATEGORIES = Map.ofEntries(
            Map.entry(DiagramTypeId.UML_USE_CASE, Category.STANDARD),
            Map.entry(DiagramTypeId.UML_ACTIVITY, Category.STANDARD),
            Map.entry(DiagramTypeId.UML_SEQUENCE, Category.STANDARD),
            Map.entry(DiagramTypeId.UML_STATE, Category.STANDARD),
            Map.entry(DiagramTypeId.UML_CLASS, Category.STANDARD),
            Map.entry(DiagramTypeId.BPMN_BASIC, Category.STANDARD),
            Map.entry(DiagramTypeId.C4_CONTEXT, Category.STANDARD),
            Map.entry(DiagramTypeId.C4_CONTAINERS, Category.STANDARD),
            Map.entry(DiagramTypeId.TECHNICAL_DEPLOYMENT, Category.STANDARD),
            Map.entry(DiagramTypeId.CONCEPTUAL_MODEL, Category.DMS_ADAPTATION),
            Map.entry(DiagramTypeId.ADMIN_MODULE_MAP, Category.DMS_ADAPTATION),
            Map.entry(DiagramTypeId.SCREEN_FLOW, Category.DMS_ADAPTATION),
            Map.entry(DiagramTypeId.OPERATIONAL_FLOW, Category.DMS_ADAPTATION),
            Map.entry(DiagramTypeId.ADMIN_WIREFRAMES, Category.DMS_ADAPTATION),
            Map.entry(DiagramTypeId.DATA_DICTIONARY, Category.DMS_PROPRIETARY),
            Map.entry(DiagramTypeId.ROLES_PERMISSIONS_MAP, Category.DMS_PROPRIETARY),
            Map.entry(DiagramTypeId.FREE_GRAPH, Category.DMS_PROPRIETARY),
            Map.entry(DiagramTypeId.LOGICAL_BUSINESS_INTAKE, Category.DMS_PROPRIETARY),
            Map.entry(DiagramTypeId.LOGICAL_BUSINESS_GRAPH, Category.DMS_PROPRIETARY));

    private DiagramTheoryClassification() {
    }

    public static Category category(DiagramTypeId type) {
        if (type == null) {
            return Category.DMS_PROPRIETARY;
        }
        return CATEGORIES.getOrDefault(type, Category.DMS_PROPRIETARY);
    }

    private static final Map<DiagramTypeId, String> STANDARD_REFERENCES = Map.ofEntries(
            Map.entry(DiagramTypeId.UML_USE_CASE, "OMG UML 2.5.1"),
            Map.entry(DiagramTypeId.UML_ACTIVITY, "OMG UML 2.5.1"),
            Map.entry(DiagramTypeId.UML_SEQUENCE, "OMG UML 2.5.1"),
            Map.entry(DiagramTypeId.UML_STATE, "OMG UML 2.5.1"),
            Map.entry(DiagramTypeId.UML_CLASS, "OMG UML 2.5.1"),
            Map.entry(DiagramTypeId.BPMN_BASIC, "OMG BPMN 2.0"),
            Map.entry(DiagramTypeId.C4_CONTEXT, "C4 Model (Simon Brown)"),
            Map.entry(DiagramTypeId.C4_CONTAINERS, "C4 Model (Simon Brown)"),
            Map.entry(DiagramTypeId.TECHNICAL_DEPLOYMENT, "C4 Model (Simon Brown)"));

    /** Referencia estándar reconocida para los tipos STANDARD; vacío para adaptaciones y propios. */
    public static String standardReference(DiagramTypeId type) {
        return STANDARD_REFERENCES.getOrDefault(type, "");
    }
}
