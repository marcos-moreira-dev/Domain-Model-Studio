# Auditoría de alineación de los 19 tipos (cierre v1)

> Fecha: 2026-12-29. Evidencia: mapeos de código + `AutomaticRenderSmokeTest`
> (`target/smoke-render`) + `DmsProjectJsonAvailableTypesRoundTripTest`.

## Conclusión

Los 19 tipos están **cableados de punta a punta** (importar → dibujar → editar → validar →
guardar → exportar → ayuda → guía). No falta ningún tipo. Lo que queda para el estreno son
**2 retoques visuales** y la **limpieza** de deuda, no piezas del núcleo sin hacer.

## Tabla por tipo

| Tipo | Import | Export MD | Editor/workspace | Ayuda | Guía | Layout/auto | SVG smoke |
|---|---|---|---|---|---|---|---|
| conceptual-model | ✅ | ✅ | ✅ conceptual canvas | ✅ | ✅ | ✅ Chen | ✅ OK |
| data-dictionary | ✅ | ✅ (exporter propio) | ✅ documental | ✅ | ✅ | n/a (lista) | ⏭ documental |
| c4-context | ✅ | ✅ | ✅ arquitectura | ✅ | ✅ | ✅ C4 | ✅ OK |
| c4-containers | ✅ | ✅ | ✅ arquitectura | ✅ | ✅ (tema compartido) | ✅ C4 | ✅ OK |
| technical-deployment | ✅ | ✅ | ✅ arquitectura | ✅ | ✅ | ✅ rejilla 2026-12-29 | ✅ OK |
| admin-module-map | ✅ | ✅ | ✅ mapa módulos | ✅ | ✅ | ✅ | ✅ OK |
| roles-permissions-map | ✅ | ✅ | ✅ matriz | ✅ | ✅ | ✅ | ✅ OK |
| logical-business-intake | ✅ | ✅ | ✅ documental | ✅ | ✅ | n/a | ⏭ documental |
| logical-business-graph | ✅ | ✅ | ✅ grafo lógico | ✅ | ✅ | ✅ | ✅ OK |
| free-graph | ✅ | ✅ | ✅ grafo libre | ✅ | ✅ | ✅ | ✅ OK |
| uml-use-case | ✅ | ✅ | ✅ comportamiento | ✅ | ✅ | ✅ | ✅ OK |
| uml-activity | ✅ | ✅ | ✅ comportamiento | ✅ | ✅ | ✅ | ✅ OK |
| uml-sequence | ✅ | ✅ | ✅ comportamiento | ✅ | ✅ | ✅ | ✅ OK |
| uml-state | ✅ | ✅ | ✅ comportamiento | ✅ | ✅ | ✅ | ✅ OK |
| uml-class | ✅ | ✅ | ✅ UML clases | ✅ | ✅ | ✅ | ✅ OK |
| bpmn-basic | ✅ | ✅ | ✅ comportamiento | ✅ | ✅ | ✅ | ✅ OK |
| operational-flow | ✅ | ✅ | ✅ comportamiento | ✅ | ✅ | ✅ rejilla 2026-12-29 | ✅ OK |
| screen-flow | ✅ | ✅ | ✅ flujo pantallas | ✅ | ✅ | ✅ | ✅ OK |
| admin-wireframes | ✅ | ✅ | ✅ wireframes | ✅ | ✅ | ✅ | ✅ OK |

## Huecos reales encontrados (no de tipo, sino visuales)

1. **Modelo conceptual (Óptica):** 3 solapes leves entre óvalos de atributos. Corregir en el
   layout Chen (espaciado del anillo de atributos).
2. **Label «Zoom» de la barra de estado:** no se actualiza en workspaces especializados
   (sólo el canvas conceptual lo hace). Exponer el zoom de la superficie activa.

## Cobertura de pruebas (respaldo)

- `AutomaticRenderSmokeTest`: 17 tipos visuales renderizan SVG sin violaciones; 2 tipos
  documentales se omiten correctamente (no declaran `EXPORT_SVG`).
- `DmsProjectJsonAvailableTypesRoundTripTest`: `.dms` + Markdown ida y vuelta sobre todos
  los ejemplos importables.
- Suite completa: 2331 tests, 21 preexistentes, 0 regresiones.

## Próximos pasos

1. Corregir los 2 retoques.
2. Proponer lista de limpieza (tests/documentación obsoleta) para aprobar.
3. Puerta de estreno: suite + estado de cierre + notas de release.
