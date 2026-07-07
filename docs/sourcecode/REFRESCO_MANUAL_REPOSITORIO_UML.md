# Tanda 059 — Refresco manual desde código

La pestaña UML importada desde código conserva una sesión efímera de repositorio. La acción **Refrescar código** vuelve a ejecutar el pipeline explícitamente sobre la solicitud original, compara el UML vigente con el nuevo resultado por IDs semánticos estables y aplica la actualización sin tratar las coordenadas como semántica.

## Contrato

- El refresco solo existe para UML con sesión de repositorio abierta.
- La relectura es manual; editar o mover cajas no toca el disco.
- El diff distingue módulos, clases y relaciones agregadas, eliminadas y modificadas.
- Una clase existente conserva su posición si mantiene el mismo ID semántico.
- Una clase nueva recibe layout inicial.
- Un elemento eliminado se poda del layout reconciliado.
- La sesión residente sustituye su `SourceCodeParseOutcome` solo después de completar el refresco visible.
- Si no hay cambios semánticos, el proyecto no se marca como modificado.

La Tanda 060 completa este flujo con manifiesto SHA-256 por archivo, detección de agregados/modificados/eliminados y reutilización selectiva cuando el backend declara aislamiento seguro por archivo.
