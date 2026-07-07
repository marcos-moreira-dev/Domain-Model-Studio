package com.marcosmoreira.domainmodelstudio.domain.validation;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramModel;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityElement;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityKind;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipElement;
import java.util.Locale;
import java.util.Objects;

/** Reglas semánticas profesionales para modelos conceptuales administrativos. */
public final class ConceptualModelProfessionalSemantics {

    public ValidationResult validate(DiagramModel model) {
        Objects.requireNonNull(model, "model");
        ValidationResult result = ValidationResult.ok();
        for (EntityElement entity : model.entities()) {
            result = result.merge(validateWeakEntity(entity));
            result = result.merge(validateConfigurationEntity(model, entity));
            result = result.merge(validateInventoryMovementEntity(model, entity));
        }
        return result;
    }

    private ValidationResult validateWeakEntity(EntityElement entity) {
        if (entity.kind() != EntityKind.WEAK || entity.attributes().stream().anyMatch(attribute -> attribute.isPartialKey())) {
            return ValidationResult.ok();
        }
        return ValidationResult.ok().plus(ValidationIssue.warning(
                ValidationCode.CONCEPTUAL_WEAK_ENTITY_WITHOUT_PARTIAL_KEY,
                entity.id(),
                "La entidad débil '" + entity.name() + "' no tiene atributo marcado como [partial_key]; en Chen conviene distinguir su clave parcial."));
    }

    private ValidationResult validateConfigurationEntity(DiagramModel model, EntityElement entity) {
        if (!looksLikeConfiguration(entity) || touchesAnyRelationship(model, entity.id())) {
            return ValidationResult.ok();
        }
        return ValidationResult.ok().plus(ValidationIssue.warning(
                ValidationCode.CONCEPTUAL_CONFIGURATION_ISOLATED,
                entity.id(),
                "La entidad de configuración '" + entity.name() + "' queda aislada; márcala como singleton en descripción o conéctala al onboarding/instalación."));
    }

    private ValidationResult validateInventoryMovementEntity(DiagramModel model, EntityElement entity) {
        if (!looksLikeInventoryMovement(entity)) {
            return ValidationResult.ok();
        }
        ValidationResult result = ValidationResult.ok();
        if (!hasRelationToKind(model, entity.id(), "producto")) {
            result = result.plus(ValidationIssue.warning(
                    ValidationCode.CONCEPTUAL_INVENTORY_MOVEMENT_WITHOUT_PRODUCT_RELATION,
                    entity.id(),
                    "Movimiento de inventario debe relacionarse con Producto para explicar qué stock cambia."));
        }
        if (!hasRelationToKind(model, entity.id(), "compra") && !hasRelationToKind(model, entity.id(), "venta")
                && !mentionsReference(entity)) {
            result = result.plus(ValidationIssue.warning(
                    ValidationCode.CONCEPTUAL_INVENTORY_MOVEMENT_WITHOUT_SOURCE_RELATION,
                    entity.id(),
                    "Movimiento de inventario necesita origen conceptual: compra, venta o referencia documentada."));
        }
        return result;
    }

    private static boolean touchesAnyRelationship(DiagramModel model, DiagramElementId entityId) {
        return model.relationships().stream().anyMatch(relation -> touches(relation, entityId));
    }

    private static boolean hasRelationToKind(DiagramModel model, DiagramElementId entityId, String token) {
        String expected = normalize(token);
        for (RelationshipElement relationship : model.relationships()) {
            if (!touches(relationship, entityId)) {
                continue;
            }
            DiagramElementId otherId = relationship.fromEntityId().equals(entityId)
                    ? relationship.toEntityId() : relationship.fromEntityId();
            var other = model.entityById(otherId);
            if (other.isPresent() && normalize(other.get().name() + " " + other.get().id().value()).contains(expected)) {
                return true;
            }
        }
        return false;
    }

    private static boolean touches(RelationshipElement relationship, DiagramElementId entityId) {
        return relationship.fromEntityId().equals(entityId) || relationship.toEntityId().equals(entityId);
    }

    private static boolean looksLikeConfiguration(EntityElement entity) {
        String value = normalize(entity.name() + " " + entity.id().value() + " " + entity.description());
        return value.contains("configuracion") || value.contains("configuración") || value.contains("tienda");
    }

    private static boolean looksLikeInventoryMovement(EntityElement entity) {
        String value = normalize(entity.name() + " " + entity.id().value());
        return (value.contains("movimiento") && value.contains("inventario")) || value.contains("kardex");
    }

    private static boolean mentionsReference(EntityElement entity) {
        String value = normalize(entity.description());
        return value.contains("referencia") || value.contains("origen") || value.contains("compra") || value.contains("venta");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }
}
