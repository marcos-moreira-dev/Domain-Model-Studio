# Plan de cierre v1 (estreno) — Domain Model Studio

> Documento de trabajo. **Fecha: 2026-12-29.** Decide qué entra antes de “estrenar”.

## Supuesto de cierre

- **Se congelan los 19 tipos de proyecto actuales.** No se planifica agregar un tipo nuevo.
- Cierre v1 = **núcleo funcionando + alinear los 19 tipos + retoques visuales menores +
  limpieza quirúrgica**. Nada de funciones nuevas grandes.
- Lo nuevo (cobertura/inventario/versionado/derivación ampliada) queda **fuera del cierre**:
  backlog v2 o diferido.

## Qué entra en el cierre v1

### Fase 1 — Alinear los 19 tipos
Para cada tipo confirmar el ciclo completo:
1. Importa su Markdown.
2. Dibuja (layout automático sin solapes graves).
3. Edita (nodos, conectores, propiedades).
4. Valida.
5. Guarda `.dms` y reescribe Markdown (ida y vuelta estable).
6. Exporta (SVG/PNG/Markdown; PDF donde aplique).
7. Tiene ayuda operativa (sólo su tipo) y capítulo en la guía académica.

Objetivo: tabla `tipo → listo / falta` con el hueco concreto, y cerrar cada hueco.

### Fase 2 — Retoques visuales menores (lista A)
1. Modelo conceptual: resolver los **3 solapes leves** entre óvalos de atributos de Óptica.
2. Label «Zoom» de la barra de estado en workspaces especializados (que refleje el zoom real).

### Fase 3 — Limpieza quirúrgica (sin borrar a ciegas)
- **Documentación:** identificar “lata” obsoleta (tandas pasadas, hipótesis abandonadas,
  planes sustituidos). Se propone una **lista**; sólo se borra/archiva lo que Marcos apruebe.
- **Tests:** separar las 21 fallas preexistentes en (a) hueco real a implementar, (b)
  contrato de refactor pendiente, (c) obsoleto. Borrar sólo lo que sea **obsoleto**; los
  huecos reales se implementan o quedan explícitos en triaje, no se esconden.
- **Código/duplicados:** sólo lo evidentemente muerto y reversible; no refactor libre.

### Fase 4 — Puerta de estreno
- Suite completa sin regresiones nuevas (preexistentes triageadas y documentadas).
- Sin `TODO` bloqueante en el flujo principal.
- Estado de cierre y notas de release escritos.

## Fuera del cierre v1 (backlog / externo)

- G1–G8 del estándar de cobertura (perfil documental, inventario, panel, avisos,
  derivación ampliada, versionado, cobertura de pantallas de wireframe).
- Importador de código **Python 3.13** (parte de las 21 preexistentes).
- Subir `docs/dms` de Óptica al repo de Óptica (MMDevCo) — cuando los diagramas estén OK.
- Nuevo tipo de proyecto (no aplica por el supuesto de congelación).

## Criterio de “estreno”

“Estrenar” = los 19 tipos se pueden importar, dibujar, editar, validar, guardar y exportar
sin sorpresas que bloqueen; los retoques de la lista A están resueltos; y no queda
documentación/tests que induzcan a error. No exige las funciones nuevas del backlog.
