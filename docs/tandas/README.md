# Carpeta canónica de tandas

Estado: **vigente desde la consolidación documental del 5 de julio de 2026**.

## Propósito

`docs/tandas/` es la única carpeta viva del repositorio destinada a documentación cuyo eje sea una tanda, un plan de tandas, un smoke ligado a una tanda o un reporte de cierre ligado a una tanda.

La decisión elimina la dispersión histórica entre `docs/desarrollo`, `docs/sourcecode`, `docs/raiz`, `docs/testeo`, `docs/implementacion`, `docs/alineacion` y otras familias. Esas carpetas siguen existiendo para documentación temática vigente, pero **no deben recibir nuevos documentos cuyo nombre o propósito principal sea registrar una tanda**.

## Regla operativa

Toda tanda nueva debe:

1. documentarse aquí;
2. indicar estado: `Pendiente`, `En progreso`, `Implementada`, `Corregida`, `Cerrada` o `Sustituida`;
3. explicar problema, alcance, contratos, decisiones, clases implicadas, pruebas y criterios de aceptación;
4. separar con claridad lo implementado de lo pendiente;
5. registrar deuda abierta y evidencia manual relevante;
6. evitar prometer resultados no verificados;
7. actualizar este índice.

No se debe crear una nueva carpeta `docs/.../tanda-*` ni un Markdown de tanda fuera de `docs/tandas/`.

## Estado maestro 056–076

| Tanda | Estado | Tema |
|---|---|---|
| 056 | Implementada | Vista multinivel, colapso de módulos y semantic zoom |
| 057 | Implementada | Indicadores configurables de tamaño físico de fuente |
| 058 | Implementada | Sesión efímera de repositorio y modelo neutral residente |
| 059 | Implementada | Refresco manual, diff semántico y preservación de layout |
| 060 | Implementada/corregida | Refresco incremental por manifiesto y caché selectiva |
| 060-C | Cerrada | Estabilización de snapshots y cierre técnico de 060 |
| 061 | Implementada | Consistencia visual transversal de GUI |
| 062 | Implementada | Cobertura explícita y semantic zoom transparente |
| 063 | Implementada | Layout UML profesional v1 |
| 064 | Implementada | Optimización transversal de exportaciones gráficas |
| 065 | Implementada | Exportación raster gigante por planning y streaming |
| 066 | Implementada/corregida | Regresión visual y de escala |
| 067 | Aplicada | Pipeline asíncrono con progreso y cancelación |
| 068 | Aplicada | Semantic zoom estable con topología persistente |
| 069 | Aplicada | Modelo visual persistente entre niveles de zoom |
| 070 | Aplicada | Layout UML profesional v2 orientado a clases |
| 071 | Aplicada | Minimización global de cruces y puertos inteligentes |
| 072 | Aplicada | Routing avanzado y reducción de ruido relacional |
| 073 | Aplicada | Exportación WYSIWYG y paridad con vista activa |
| 074 | Aplicada | Exportación profesional de diagramas gigantes |
| 075 | Aplicada | Render progresivo y virtualización |
| 076 | Pendiente | Regresión visual end-to-end con repositorios reales |

## Lectura recomendada

1. `TANDAS_056_060_CODIGO_UML_SESIONES_REFRESCO.md`
2. `TANDAS_061_066_GUI_LAYOUT_EXPORTACION_REGRESION.md`
3. `CONTRATOS_TRANSVERSALES_Y_DEUDA_ABIERTA.md`
4. `TANDAS_067_071_ROADMAP_INTERACCION_ZOOM_LAYOUT.md`
5. `TANDAS_072_076_ROADMAP_ROUTING_EXPORTACION_VIRTUALIZACION_QA.md`

## Relación con documentación temática

Esta carpeta no reemplaza contratos temáticos vivos como:

- `docs/sourcecode/ESTADO_MOTOR_CODIGO_UML.md`;
- `docs/sourcecode/LAYOUT_UML_SEMANTICO.md`;
- `docs/sourcecode/REFRESCO_MANUAL_REPOSITORIO_UML.md`;
- `docs/arquitectura/MAPA_ARQUITECTURA.md`;
- `docs/documentacion/POLITICA_DOCUMENTAL_REPOSITORIO.md`.

La diferencia es de responsabilidad: los documentos temáticos explican el sistema vigente; los documentos de esta carpeta explican una unidad de cambio concreta y su trazabilidad.

## Compatibilidad legacy

Durante la consolidación se movieron documentos de tanda existentes a esta carpeta y se actualizaron referencias internas y tests documentales. No deben reintroducirse rutas antiguas por comodidad.

Algunos documentos históricos sin valor operativo inmediato se retiraron de `docs/` y se conservaron bajo `historical-docs/consolidacion-documental-2026-07-05/` por valor de auditoría.
