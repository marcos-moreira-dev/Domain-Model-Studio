# Estado de implementación — plan «estándar documental automático»

Actualizado al cierre de la ronda 26. Todos los commits están en `main`.

| Frente | Estado | Commits / evidencia |
|---|---|---|
| F0 ida y vuelta | ✅ Hecho | `7809791` idempotencia; `0cc58c3` escritura de vuelta al guardar; `a53fa3f` también para diccionario de datos |
| F1 scroll / viewport | ✅ Hecho (verificado en GUI) | `f3ff0e6` preserva ancla al crecer el workspace; `a310ac1` arregla «Ajustar» (re-centrado tras layout + bounds semánticos) |
| F2 texto y contención | ✅ Hecho (verificado en GUI) | `1d61839` óvalos por texto; `031a48a` frontera por cantidad; `5c2d895` grid dinámico sin solapes (8×8 para los 60 CU de Óptica) |
| F3 layout por familia | ⏳ Parcial / sin frente propio | Existen 39 políticas de autoorden de base; politizado fino (islas conceptuales, enrutamiento sin cruces) pendiente |
| F4 colecciones/instancias | ✅ Hecho (verificado en GUI) | `854fab3` cardinalidad; `a45bb61` tipo en pestaña; `1891974` política de agrupación; `318a8cf` barra tipo + subfila de instancias; `ee932dc` nombres; `1c38ec8` alta placeholder tipada |
| F5 gramática | ✅ Hecho | `745ceb8` «Participantes» → carriles; aristas `->` ya soportadas; secuencia ya ordenada |
| F6 mapa completo + trazabilidad | ✅ Ya existía | derivación de 9 destinos + trazas + validación (sin cambios de código) |
| F7 ayuda operativa | ⏳ Parcial | `1f79e7c` formateador; `c4cd5f6` + `c89c535` sección «Barra de herramientas» visible en la Ayuda (verificado en GUI con Actividad); **faltan figuras anotadas y recorrido guiado** |
| F8 guía académica | ✅ Hecho | `f95100f`, `bf8ce7d`, `f5761c9` clasificación/referencias; `7ec8c8e` bloque «Clasificación» visible; `49e15df` PDF exportable desde el diálogo |
| F9 Óptica externo | Diferido | repo aparte, regla «no tocar código» |

## Verificación

- Suite completa final: **2321 tests → 14 fallas + 7 errores = 21 preexistentes**, 34 skipped, **0 regresiones**.
- Triaje de las 21: `TRIAGE_FALLAS_PREEXISTENTES.md`.
- Hallazgos visuales y deuda abierta: `HALLAZGOS_UI.md` (label de zoom de la barra de estado
  no se actualiza en workspaces especializados — pendiente).

## Pendientes conocidos

1. F7: figuras anotadas dentro de la Ayuda operativa y recorrido guiado.
2. F3: islas/enrutamiento visual por familia (requiere iterar con GUI).
3. Deuda menor: label «Zoom» de la barra de estado (sólo el canvas conceptual lo actualiza).
