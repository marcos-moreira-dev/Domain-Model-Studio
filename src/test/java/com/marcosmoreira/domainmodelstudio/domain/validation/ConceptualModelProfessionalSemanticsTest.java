package com.marcosmoreira.domainmodelstudio.domain.validation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramModel;
import com.marcosmoreira.domainmodelstudio.domain.er.AttributeElement;
import com.marcosmoreira.domainmodelstudio.domain.er.AttributeTag;
import com.marcosmoreira.domainmodelstudio.domain.er.Cardinality;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityElement;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityKind;
import com.marcosmoreira.domainmodelstudio.domain.er.ParticipationType;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipElement;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipKind;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConceptualModelProfessionalSemanticsTest {

    private final DiagramModelValidator validator = new DiagramModelValidator();

    @Test
    void weakEntityShouldDeclarePartialKey() {
        EntityElement compra = strong("compra", "Compra");
        EntityElement linea = new EntityElement(DiagramElementId.of("linea_compra"), "Línea de compra",
                EntityKind.WEAK, "compras", "", List.of(AttributeElement.normal("numero", "numero")));
        RelationshipElement identifies = new RelationshipElement(DiagramElementId.of("compra_tiene_linea"), "Tiene",
                compra.id(), linea.id(), Cardinality.of("1"), Cardinality.of("1..M"),
                RelationshipKind.IDENTIFYING, ParticipationType.TOTAL, ParticipationType.TOTAL, "");

        ValidationResult result = validator.validate(new DiagramModel(List.of(compra, linea), List.of(identifies)));

        assertTrue(result.warnings().stream().anyMatch(issue -> issue.code()
                == ValidationCode.CONCEPTUAL_WEAK_ENTITY_WITHOUT_PARTIAL_KEY));
    }

    @Test
    void inventoryMovementShouldKeepProductAndSourceRelationships() {
        EntityElement movimiento = strong("movimiento_inventario", "Movimiento de inventario");
        EntityElement producto = strong("producto", "Producto");
        RelationshipElement affects = new RelationshipElement(DiagramElementId.of("movimiento_producto"), "Afecta",
                movimiento.id(), producto.id(), Cardinality.of("M"), Cardinality.of("1"),
                RelationshipKind.REGULAR, ParticipationType.UNSPECIFIED, ParticipationType.UNSPECIFIED, "");

        ValidationResult result = validator.validate(new DiagramModel(List.of(movimiento, producto), List.of(affects)));

        assertTrue(result.warnings().stream().anyMatch(issue -> issue.code()
                == ValidationCode.CONCEPTUAL_INVENTORY_MOVEMENT_WITHOUT_SOURCE_RELATION));
    }

    private static EntityElement strong(String id, String name) {
        return new EntityElement(DiagramElementId.of(id), name, EntityKind.STRONG, "", "",
                List.of(AttributeElement.withTags(id + "_id", "id", Set.of(AttributeTag.PRIMARY_KEY))));
    }
}
