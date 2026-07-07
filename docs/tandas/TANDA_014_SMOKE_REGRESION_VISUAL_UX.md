# Tanda 014 — Smoke/regresión visual final de UX

## Objetivo

Cerrar la ronda post-prueba 012–014 con un smoke visual explícito para la aplicación JavaFX.

La tanda no cambia semántica de diagramas. Agrega candados documentales y de scripts para que las correcciones recientes se validen manualmente antes de declarar un release candidate local.

## Cobertura

- UML Secuencia:
  - una acción debe ocupar una fila temporal distinguible;
  - etiquetas largas no deben quedar montadas con la acción siguiente;
  - fragmentos `alt/opt/loop` se revisan como marcos temporales.
- Sidebars:
  - con selección activa se pinta solo la selección;
  - sin selección se pinta la categoría completa;
  - si la selección no corresponde a la fila editada, no debe pintarse toda la categoría por accidente.
- Exportaciones:
  - Exportar SVG debe conservar legibilidad documental.
  - Exportar PNG debe conservar legibilidad documental.
- Shell:
  - `Guardar todo` y `Cerrar todos` deben respetar cambios pendientes.
- RC:
  - ningún reporte queda aprobado automáticamente.

## Archivos agregados

- `docs/tandas/SMOKE_UX_REGRESION_VISUAL_TANDA_014.md`
- `docs/tandas/REPORTE_SMOKE_UX_VISUAL_TANDA_014.md`
- `scripts/internal/verify-ux-regression-docs.bat`
- `src/test/java/com/marcosmoreira/domainmodelstudio/productization/Tanda014UxRegressionSourceTest.java`

## Scripts ajustados

- `scripts/13-revalidacion-local-completa.bat`
- `scripts/16-release-candidate.bat`
- `scripts/internal/verify-final-smoke-docs.bat`
- `scripts/internal/verify-release-candidate.bat`

## Tests

- `Tanda014UxRegressionSourceTest`
- Se actualiza el checklist vivo `ReleaseCandidateReadinessChecklist`.

## Criterio de aceptación

1. `mvn test` debe pasar.
2. `scripts\13-revalidacion-local-completa.bat` debe pasar.
3. `scripts\16-release-candidate.bat` debe incluir el reporte UX en el manifiesto RC.
4. `REPORTE_SMOKE_UX_VISUAL_TANDA_014.md` debe arrancar en estado `No aprobado`.
