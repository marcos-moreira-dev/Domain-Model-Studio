# Propuesta de limpieza — cierre v1

> Fecha: 2026-12-29. **Nada se borra sin aprobación.** Este documento lista candidatos
> y una recomendación.

## Resultado del barrido

### Tests
- **No hay tests `@Disabled`/`@Ignore`.**
- El único `@Deprecated` detectado está dentro de un *fixture* de texto Java en
  `JavaExternalToolchainParserIntegrationTest` (un record de ejemplo `@Deprecated`), no es
  un test obsoleto.
- Las **21 fallas preexistentes** son **huecos reales** (Python 3.13/backend, refactor de
  facades, contratos de CSS/gestos). **No son “tests sin sentido”**; borrarlas escondería
  el hueco. Recomendación: **no borrarlas**; se corrigen o se dejan triageadas.

### Documentación
- Existe historial en `docs/tandas/`, `docs/alineacion/`, `docs/diagnostico/`, etc.
- La política del repo ya dice: la bitácora histórica no se conserva por acumulación; se
  elimina lo que sólo registra una tanda pasada o una hipótesis abandonada, salvo valor de
  auditoría/diagnóstico. Aun así, propongo **archivar en vez de borrar** salvo que el
  usuario pida borrar explícitamente.

## Recomendación (lo que propongo hacer, previo OK)

1. **No tocar los 21 tests preexistentes** (sólo actualizar su triaje, ya hecho).
2. **No borrar docs por ahora.** Si quieres, archivo `docs/tandas/` (historial de tandas
   cerradas) a una carpeta `docs/archivo/tandas/` para no perder trazabilidad y dejar el
   índice limpio. Es reversible.
3. Revisar una lista corta de docs marcadas “legacy/deprecated” una a una (p. ej.
   `docs/release/RELEASE_CANDIDATE_0_0_1.md`, `LIMITACIONES_CONOCIDAS_0_0_1.md`) y decidir
   si quedan como nota de release o se archivan. No hace falta tocar código.

## Pregunta para aprobar

¿Qué prefieres?
- **(A)** Sólo archivar el historial de `docs/tandas/` (reversible, sin borrar).
- **(B)** Además revisar/archivar las notas de release viejas (`docs/release/`).
- **(C)** Dejar la documentación como está y cerrar sin tocar docs.
- **(D)** Me señalas tú un archivo/carpeta concreto que sabes que ya no sirve y lo revisamos.
