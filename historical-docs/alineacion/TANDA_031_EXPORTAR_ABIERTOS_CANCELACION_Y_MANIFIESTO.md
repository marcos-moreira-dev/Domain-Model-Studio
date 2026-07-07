# Tanda 031 — Exportar abiertos: cancelación, progreso y manifiesto opcional

## Objetivo

Corregir la regresión detectada durante `Exportar abiertos` después de agregar opciones y procesamiento gradual.

## Problemas corregidos

1. El diálogo podía quedarse abierto indefinidamente porque la fase de PNG ocurría después del `Task` principal y el botón Cancelar solo cancelaba ese `Task`.
2. `ClientBatchExportProgressDialog.update(...)` intentaba asignar progreso indeterminado a un `ProgressIndicator` cuya propiedad seguía enlazada al `Task`, provocando:
   `ProgressIndicator.progress : A bound value cannot be set`.
3. En modo `Solo entregables finales`, aunque el usuario no quisiera Markdown/índices, se generaba siempre `MANIFEST_EXPORTACION.md`.

## Decisiones

- El progreso manual de la fase PNG des-enlaza `progressProperty` antes de modificarlo.
- El diálogo conserva una bandera de cancelación transversal para la fase del `Task` y la fase gradual de PNG.
- El manifiesto Markdown se genera solo cuando la opción `Generar README/índice de exportación` está activa.
- Para modos de entregables finales, la opción de índice queda desactivada por defecto.

## Criterio de cierre

- `Exportar abiertos` no debe lanzar excepción por progreso enlazado.
- Cancelar durante la fase de PNG debe cerrar el diálogo y actualizar el estado.
- Si `Generar README/índice de exportación` está desactivado, no debe aparecer `MANIFEST_EXPORTACION.md` ni `README_EXPORTACION.md`.
