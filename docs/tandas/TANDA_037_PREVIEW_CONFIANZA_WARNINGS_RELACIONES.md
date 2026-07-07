# Tanda 037 — Preview de importación: confianza, warnings, filtros y relaciones candidatas

## Objetivo

La vista previa de importación deja de mostrar solo raíces, perfiles y tecnologías. Antes de generar UML puede inspeccionar el mismo modelo neutral que alimentará al mapper y exponer:

- relaciones confirmadas, candidatas y no resueltas;
- confianza y score de evidencia;
- evidencia primaria;
- política de visualización (`DEFAULT`, `REVIEW_ONLY`, `HIDDEN`);
- procedencia de plugin semántico cuando exista;
- warnings estructurados y filtrables.

## Regla de seguridad semántica

Una relación candidata permanece en el modelo neutral y puede revisarse, pero no se promociona a conector UML normal. La visibilidad por defecto continúa gobernada por `SourceCodeRelationInferencePolicy.visibleByDefault`.

## Pipeline

```text
scan
  → perfiles de compatibilidad
  → revisión de tecnologías
  → parser neutral real
  → normalización
  → SourceCodeRelationReview
  → SourceCodePreviewWarning
  → filtros de preview
  → confirmación del usuario
  → mapper UML existente
```

La preview reutiliza `SourceCodeProjectParserUseCase`; no introduce un segundo parser heurístico.

## Warnings estructurados

Categorías:

- `SCAN`
- `COMPATIBILITY`
- `SEMANTIC_SUPPORT`
- `PARSER`
- `RELATION_RESOLUTION`

Severidades:

- `INFO`
- `WARNING`
- `ACTION_REQUIRED`

La lista textual histórica de warnings se conserva por compatibilidad.

## Filtros de relaciones

La pestaña **Relaciones y confianza** permite filtrar:

- confirmadas;
- candidatas;
- no resueltas;
- solo confianza baja o desconocida;
- búsqueda por origen, destino, tipo de relación, evidencia, ubicación o plugin.

## Filtros de warnings

La pestaña **Warnings** permite filtrar:

- info;
- warning;
- acción requerida;
- búsqueda por mensaje, categoría u origen.

## No objetivos

Esta tanda no permite aceptar manualmente una relación candidata ni reescribir el modelo neutral. Tampoco cambia el mapper para dibujar candidatas. Esas hipótesis siguen siendo `REVIEW_ONLY`.
