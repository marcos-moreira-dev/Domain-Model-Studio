package com.marcosmoreira.domainmodelstudio.application.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.er.AttributeElement;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityElement;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipElement;
import org.junit.jupiter.api.Test;

class ConceptualLabelSizePolicyTest {

    private final ConceptualLabelSizePolicy policy = new ConceptualLabelSizePolicy();

    @Test
    void shortLabelsKeepChenMinimumSizes() {
        assertEquals(ChenLayoutDefaults.ENTITY_WIDTH,
                policy.chenEntitySize(EntityElement.strong("producto", "Producto", java.util.List.of())).width());
        assertEquals(ChenLayoutDefaults.ATTRIBUTE_WIDTH,
                policy.chenAttributeSize(AttributeElement.normal("id", "id")).width());
        assertEquals(ChenLayoutDefaults.RELATIONSHIP_WIDTH,
                policy.chenRelationshipSize(RelationshipElement.between(
                        "r", "Posee", "a", "b", "1", "0..M")).width());
    }

    @Test
    void longLabelsGrowFiguresSoTextFitsInsideChenSymbols() {
        assertTrue(policy.chenEntitySize(EntityElement.strong(
                "linea_compra", "Línea de compra con nombre visible largo", java.util.List.of())).width()
                > ChenLayoutDefaults.ENTITY_WIDTH);
        assertTrue(policy.chenAttributeSize(AttributeElement.normal(
                "nombre_producto_instantanea", "nombre_producto_instantanea")).width()
                > ChenLayoutDefaults.ATTRIBUTE_WIDTH);
        assertTrue(policy.chenRelationshipSize(RelationshipElement.between(
                "producto_linea", "Producto aparece en línea de compra", "producto", "linea", "1", "0..M")).width()
                > ChenLayoutDefaults.RELATIONSHIP_WIDTH);
    }

    @Test
    void crowsFootWidthConsidersEntityAndAttributeLabels() {
        EntityElement entity = EntityElement.strong("producto", "Producto", java.util.List.of(
                AttributeElement.normal("nombre_producto_instantanea", "nombre_producto_instantanea")));

        assertTrue(policy.crowsFootEntityWidth(entity) > ChenLayoutDefaults.CROWS_FOOT_ENTITY_WIDTH);
    }
}
