# Tanda 007 — Mapa de módulos y modelo conceptual profesional

## Objetivo

Alinear dos artefactos sensibles para entrega técnica:

- Mapa de módulos: hacer explícita la dirección de dependencias y detectar telarañas/ciclos.
- Modelo conceptual: proteger relaciones críticas de dominio administrativo, entidades débiles y movimientos de inventario.

## Cambios realizados

### Mapa de módulos

- Nueva clase `ModuleMapProfessionalSemantics`.
- `ValidateModuleMapUseCase` ahora incorpora validaciones profesionales.
- El Markdown exportado incluye `# Leyenda` con la convención `A -> B significa: A depende de B / A usa B`.
- El parser conserva `# Leyenda`, `# Observaciones` y `# Notas` como notas, no como módulos falsos.
- El SVG especializado agrega una leyenda visual antes de los nodos para evitar ambigüedad documental.

### Modelo conceptual

- Nueva clase `ConceptualModelProfessionalSemantics`.
- `DiagramModelValidator` incorpora validaciones profesionales adicionales.
- Nuevos códigos estables de validación para:
  - entidad débil sin clave parcial;
  - configuración aislada;
  - movimiento de inventario sin relación a producto;
  - movimiento de inventario sin origen compra/venta/referencia.

## Tests agregados

- `ModuleMapProfessionalSemanticsTest`
- `ModuleMapProfessionalMarkdownTest`
- `ConceptualModelProfessionalSemanticsTest`
- `SpecializedModuleMapSvgLegendTest`
- `Tanda007ModuleMapConceptualProfessionalSourceTest`

## Criterio de cierre

El proyecto debe poder exportar e importar mapas de módulos con leyenda, avisar sobre dependencias peligrosas y detectar errores conceptuales frecuentes sin bloquear el trabajo del usuario.
