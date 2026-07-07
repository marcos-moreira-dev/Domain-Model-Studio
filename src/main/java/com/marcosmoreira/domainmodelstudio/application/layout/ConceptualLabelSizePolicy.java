package com.marcosmoreira.domainmodelstudio.application.layout;

import com.marcosmoreira.domainmodelstudio.domain.er.AttributeElement;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityElement;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipElement;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramSize;

/**
 * Calcula tamaños mínimos legibles para figuras del modelo conceptual.
 *
 * <p>Chen no debe tratar entidades, atributos y relaciones como cajas de tamaño fijo:
 * el nombre visible es parte del símbolo. Esta política usa una aproximación estable
 * de ancho de texto para que las etiquetas quepan dentro de rectángulos, elipses y
 * rombos sin convertir el layout automático en un editor tipográfico.</p>
 */
public final class ConceptualLabelSizePolicy {

    private static final double AVERAGE_CHAR_WIDTH = 7.2;
    private static final double ENTITY_HORIZONTAL_PADDING = 56.0;
    private static final double ATTRIBUTE_HORIZONTAL_PADDING = 64.0;
    private static final double RELATIONSHIP_HORIZONTAL_PADDING = 92.0;
    private static final double CROWS_FOOT_HORIZONTAL_PADDING = 72.0;
    private static final double MAX_SINGLE_FIGURE_WIDTH = 340.0;
    private static final double LINE_HEIGHT = 18.0;

    public DiagramSize chenEntitySize(EntityElement entity) {
        String label = entity == null ? "" : entity.name();
        int lines = estimatedLines(label, MAX_SINGLE_FIGURE_WIDTH - ENTITY_HORIZONTAL_PADDING);
        return DiagramSize.of(
                boundedWidth(ChenLayoutDefaults.ENTITY_WIDTH, label, ENTITY_HORIZONTAL_PADDING),
                Math.max(ChenLayoutDefaults.ENTITY_HEIGHT, 28.0 + lines * LINE_HEIGHT)
        );
    }

    public DiagramSize chenAttributeSize(AttributeElement attribute) {
        String label = attribute == null ? "" : attribute.name();
        int lines = estimatedLines(label, MAX_SINGLE_FIGURE_WIDTH - ATTRIBUTE_HORIZONTAL_PADDING);
        return DiagramSize.of(
                boundedWidth(ChenLayoutDefaults.ATTRIBUTE_WIDTH, label, ATTRIBUTE_HORIZONTAL_PADDING),
                Math.max(ChenLayoutDefaults.ATTRIBUTE_HEIGHT, 24.0 + lines * LINE_HEIGHT)
        );
    }

    public DiagramSize chenRelationshipSize(RelationshipElement relationship) {
        String label = relationship == null ? "" : relationship.name();
        int lines = estimatedLines(label, MAX_SINGLE_FIGURE_WIDTH - RELATIONSHIP_HORIZONTAL_PADDING);
        return DiagramSize.of(
                boundedWidth(ChenLayoutDefaults.RELATIONSHIP_WIDTH, label, RELATIONSHIP_HORIZONTAL_PADDING),
                Math.max(ChenLayoutDefaults.RELATIONSHIP_HEIGHT, 34.0 + lines * LINE_HEIGHT)
        );
    }

    public double crowsFootEntityWidth(EntityElement entity) {
        double width = ChenLayoutDefaults.CROWS_FOOT_ENTITY_WIDTH;
        if (entity == null) {
            return width;
        }
        width = Math.max(width, textWidth(entity.name()) + CROWS_FOOT_HORIZONTAL_PADDING);
        for (AttributeElement attribute : entity.attributes()) {
            width = Math.max(width, textWidth(attribute.name()) + CROWS_FOOT_HORIZONTAL_PADDING);
        }
        return Math.min(420.0, width);
    }

    private static double boundedWidth(double minimum, String label, double padding) {
        return Math.min(MAX_SINGLE_FIGURE_WIDTH, Math.max(minimum, textWidth(label) + padding));
    }

    private static double textWidth(String label) {
        return (label == null ? 0.0 : label.strip().length() * AVERAGE_CHAR_WIDTH);
    }

    private static int estimatedLines(String label, double usableWidth) {
        double width = Math.max(1.0, usableWidth);
        return Math.max(1, (int) Math.ceil(textWidth(label) / width));
    }
}
