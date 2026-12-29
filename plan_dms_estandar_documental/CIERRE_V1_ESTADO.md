# Puerta de estreno v1 — Domain Model Studio

> Fecha: 2026-12-29. Estado: **a un paso del cierre** (falta decidir la limpieza).

## Checklist

- [x] Auditar los 19 tipos (todo cableado; ver `AUDITORIA_ALINEACION_19_TIPOS.md`).
- [x] Corregir el label «Zoom» de la barra de estado en superficies especializadas (`0a42f64`).
- [x] Corregir los solapes de óvalos del Modelo conceptual de Óptica (`0a42f64`): **0 solapes**.
- [x] Limpieza de tests/documentación: **evaluada**. No hay tests obsoletos (las 21 fallas
  son huecos reales). La documentación histórica (`docs/tandas`, `docs/calidad`, etc.)
  está referenciada por ~63 source tests de QA; retirarla exige una tanda dedicada.
  Decisión de cierre: se mantiene y se deja como deuda/proyecto aparte en
  `PROPUESTA_LIMPIEZA_CIERRE_V1.md`.
- [x] Notas de release actualizadas (`docs/release/RELEASE_NOTES.md`, sección «estreno»).

## Evidencia de calidad

- Suite completa: **2334 tests → 21 preexistentes, 0 regresiones** (34 skipped).
- `AutomaticRenderSmokeTest`: 17 tipos visuales renderizan SVG sin violaciones; 2 tipos
  documentales (diccionario, levantamiento lógico) omitidos correctamente.
- Round-trip `.dms` + Markdown cubierto por `DmsProjectJsonAvailableTypesRoundTripTest`.

## Candidatos de archivo (si eliges A o B)

- `docs/tandas/`: **92 archivos** de tandas históricas (cerradas). Propuesta: archivar
  (mover a `docs/archivo/tandas/`) sin borrar.
- `docs/release/`: `LIMITACIONES_CONOCIDAS_0_0_1.md` y `RELEASE_CANDIDATE_0_0_1.md`
  (históricas); `RELEASE_NOTES.md` se conserva y actualiza.

## Borrador de notas de release (v1 estreno)

- **Núcleo:** importar, dibujar, editar, validar, guardar y exportar los 19 tipos de
  proyecto (Markdown de ida y vuelta, `.dms`, SVG/PNG/Markdown, PDF donde aplica).
- **Ayuda:** ayuda operativa por tipo activo y guía académica con clasificación,
  figuras y PDF exportable.
- **Layout automático** por tipo, con retoques de cierre: rejillas de casos de uso,
  despliegue técnico, Flujo operativo y Modelo conceptual (sin solapes).
- **Interfaz:** pestañas tipo + instancias, barra de estado con zoom correcto.
- **Fuera de alcance (backlog v2):** cobertura documental/inventario/panel, derivación
  ampliada, versionado por artefacto, importador Python 3.13.
