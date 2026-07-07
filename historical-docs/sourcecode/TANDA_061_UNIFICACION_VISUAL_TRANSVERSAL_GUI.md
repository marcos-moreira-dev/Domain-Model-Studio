# Tanda 061 — Unificación visual transversal de la GUI

## Objetivo

Evitar controles JavaFX crudos cuando Domain Model Studio ya dispone de identidad visual compartida.

## Cambios

- Se incorpora `DialogStyleSupport` para aplicar `app-light.css` de forma idempotente a diálogos JavaFX.
- La vista previa de importación desde código usa el tema global y tabs reutilizables `dms-styled-tab-pane`.
- Los diálogos directos que no cargaban tema pasan por el soporte transversal.
- Los umbrales `Aviso` y `Crítico` usan texto negro explícito sobre toolbar clara.
- El selector de vistas UML usa `displayName()` también mediante `StringConverter`, evitando exponer `record.toString()` técnico.

## Invariante

La presentación no debe depender de que un `Dialog` herede accidentalmente estilos de la escena propietaria. El tema se aplica de forma explícita y deduplicada.
