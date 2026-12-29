# Estado de implementación — plan «estándar documental automático»

Actualizado 2026-12-29 (última ronda). Todos los commits están en `main` (último: `d93da44`).

| Frente | Estado | Commits / evidencia |
|---|---|---|
| F0 ida y vuelta | ✅ Hecho | `7809791` idempotencia; `0cc58c3` escritura de vuelta al guardar; `a53fa3f` también para diccionario de datos |
| F1 scroll / viewport | ✅ Hecho (verificado en GUI) | `f3ff0e6` ancla al crecer workspace; `a310ac1` arregla «Ajustar»; `dfc0f60` autoscroll ya no reacciona a arrastrar las barras de scroll (causa del cruce de ejes) |
| F2 texto y contención | ✅ Hecho (verificado) | óvalos por texto; frontera por cantidad; grid de casos de uso; `559549d` tarjetas de Flujo operativo cadran su texto y rejilla con tamaños reales |
| F3 layout por familia | ⏳ Parcial | `5341662` rejilla de Despliegue técnico; `dce4106` Chen con más aire, rombos en hueco libre y conectores directos; pendiente pulido visual (quedan 3 solapes leves entre óvalos del conceptual de Óptica) |
| F4 colecciones/instancias | ✅ Hecho (verificado en GUI) | tipo en pestaña; grupo + subfila de instancias; nombres; alta placeholder tipada |
| F5 gramática | ✅ Hecho | «Participantes» → carriles; aristas `->`; secuencia ordenada |
| F6 mapa completo + trazabilidad | ⚠️ Parcial | derivación de 9 destinos existente; **faltan** secuencia, actividad, estados, clases, C4 y despliegue (ver `ESTANDAR_COBERTURA_ARTEFACTOS.md`) |
| F7 ayuda operativa | ✅ Hecho | filtrada por tipo activo (`5341662`); `d93da44` la deja en texto plano (se quitó el acordeón) y sin vocabulario de implementación; figura anotada; barra real |
| F8 guía académica / PDF | ✅ Hecho | `d93da44` figuras del PDF con CSS (color y texto), texto limpio sin marcas markdown, portada con icono, jerarquía de bloques, botón «Exportar PDF» con ancho propio |
| F9 Óptica externo | ⏳ Diferido | repo aparte, regla «no tocar código» |

## Nuevo frente formalizado: cobertura por producto/cliente

`ESTANDAR_COBERTURA_ARTEFACTOS.md` (2026-12-29). Resumen:

- **Perfil de entrega** por producto y copia por cliente: tipo → unidad → mínimo → obligatoriedad.
- **Unidades**: casos de uso (módulo), secuencia (interacción crítica), actividad (proceso),
  estados (entidad con ciclo de vida), BPMN (proceso), flujo operativo (flujo),
  flujo de pantallas (módulo), clases (módulo), wireframes (módulo, con N pantallas).
- **Corrección Wireframe**: 1 documento por módulo con N pantallas dentro (no 1 por
  pantalla). El mínimo de pantallas sale del flujo de pantallas del mismo módulo.
- Pendiente G1–G8: **Perfil documental del producto (interno, sin bloqueos)**, inventario
  de unidades (propuesto desde Levantamiento lógico y editable a mano), panel de cobertura
  informativo, avisos no bloqueantes, derivación ampliada, cobertura de pantallas de
  wireframe y versionado por artefacto + manifiesto de producto.

## Verificación

- Suite completa tras `d93da44`: **2331 tests → 14 fallas + 7 errores = 21 preexistentes**,
  34 skipped, **0 regresiones**. Detalle: `TRIAGE_FALLAS_PREEXISTENTES.md`.
- Exportes de prueba en `C:\Users\MARCOS MOREIRA\Desktop\DMS-export-prueba` (fuera del repo):
  `guia-academica-con-figuras.pdf` (244 páginas, 163 figuras), `guia-academica-sin-figuras.pdf`
  y `optica-modelo-conceptual.png` (2912×2133).

## Cierre v1 (estreno)

Formalizado en `PLAN_CIERRE_V1.md` (2026-12-29): congelar los 19 tipos; cierre = núcleo +
alinear los 19 tipos + retoques (3 solapes conceptual, label zoom) + limpieza quirúrgica.
G1–G8, derivación ampliada y Python 3.13 quedan fuera del cierre (backlog v2).

## Pendientes conocidos (por prioridad)

1. **G1–G6 cobertura** (nuevo): perfil de entrega, inventario, panel, validación, derivación
   ampliada (secuencia/actividad/estados/clases/C4/despliegue), cobertura de pantallas de wireframe.
2. **F3 pulido visual**: quedan 3 solapes leves entre óvalos de atributos del conceptual de
   Óptica; enrutamiento fino y criterios de islas por familia.
3. **Deuda menor**: el label «Zoom» de la barra de estado no se actualiza en workspaces
   especializados (sólo el canvas conceptual lo hace). Ver `HALLAZGOS_UI.md`.
4. **F9 Óptica** diferido (repo separado).
5. **21 fallas preexistentes** de la suite (Python 3.13, refactor de facades, CSS/gestos):
   no son regresiones; ver triage.
