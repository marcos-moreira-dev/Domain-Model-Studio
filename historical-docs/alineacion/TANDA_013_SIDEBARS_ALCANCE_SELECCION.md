# Tanda 013 — Sidebars: alcance de estilo por selección

## Objetivo

Hacer que el panel lateral de apariencia de los diagramas visuales respete una regla UX profesional:

- si hay selección activa, los cambios de color/grosor se aplican solo a los elementos seleccionados de la categoría editada;
- si no hay selección activa, la fila conserva su comportamiento de estilo por categoría y afecta a todos los elementos de esa categoría.

## Cambios

- Se agregó `CanvasAppearanceScopePolicy`.
- `CanvasAppearancePanel` ahora calcula el alcance antes de aplicar color o grosor.
- El texto de ayuda del panel explica la regla selección/categoría.
- Si la selección activa no contiene elementos de la fila editada, se muestra un mensaje y no se modifica toda la categoría por accidente.

## Tests

- `CanvasAppearanceScopePolicyTest`
- `Tanda013CanvasAppearanceSelectionScopeSourceTest`

## Criterio de aceptación manual

1. Abrir un diagrama con varios casos de uso.
2. Seleccionar un solo caso de uso.
3. Cambiar el color de la fila "Casos de uso".
4. Verificar que solo cambie el caso seleccionado.
5. Limpiar selección.
6. Cambiar el color de la fila "Casos de uso".
7. Verificar que cambien todos los casos de uso.
