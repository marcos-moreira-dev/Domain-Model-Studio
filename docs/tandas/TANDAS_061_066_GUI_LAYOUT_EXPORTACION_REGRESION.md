# Tandas 061–066 — GUI transversal, transparencia visual, layout, exportación y regresión

Estado global: **implementado con correcciones sucesivas; existen deudas visuales y de interacción confirmadas manualmente**.

Este documento separa claramente dos hechos:

1. las capacidades 061–066 existen y están protegidas por pruebas específicas;
2. las capturas manuales del 5 de julio de 2026 demuestran que el producto todavía necesita 067–076.

---

## Tanda 061 — Unificación visual transversal de la GUI

### Problema

La vista previa de importación usaba controles JavaFX visualmente crudos porque el diálogo no cargaba el tema global. También había etiquetas de umbral con contraste incorrecto y combos mostrando `toString()` técnicos.

### Decisiones

- introducir `DialogStyleSupport`;
- aplicar `/css/app-light.css` a diálogos;
- añadir clase `dms-dialog-pane`;
- reutilizar `dms-styled-tab-pane`;
- evitar hojas de estilo duplicadas;
- usar convertidores de presentación en combos de vista;
- forzar texto negro para `Aviso` y `Crítico`.

### Componentes

- `DialogStyleSupport`
- `SourceCodeImportPreviewDialog`
- `desktop-controls.css`
- `toolbar-contextual.css`
- `UmlClassStructurePanel`

### Prueba

`Tanda061GuiConsistencySourceContractTest`

### Alcance real

061 mejoró consistencia, pero no resuelve tareas pesadas en el hilo JavaFX. El estado `No responde` observado manualmente pertenece a 067.

---

## Tanda 062 — Transparencia de vistas UML y semantic zoom explícito

### Problema

El usuario no podía distinguir:

- clases totales del modelo;
- clases incluidas por una vista;
- clases ocultas por filtros;
- clases materializadas individualmente;
- clases agregadas por zoom.

La combinación de vista `Resumen` y colapso por zoom podía parecer pérdida de datos.

### Solución

- `UmlClassViewCoveragePolicy`
- `UmlClassViewCoverageSnapshot`
- barra de cobertura;
- resumen compacto y detallado;
- texto explícito `resumen por zoom`;
- mensaje de que las clases siguen presentes en el modelo.

### Ejemplo contractual

Para un modelo de 4 clases:

- 3 en la vista;
- 2 después de filtros;
- 1 renderizada;
- 1 agregada;
- 1 fuera de la vista;
- 1 oculta por filtro.

### Pruebas

- `Tanda062TransparencySourceContractTest`
- `Tanda062ViewCoveragePolicyTest`

### Deuda confirmada

La captura manual mostró `Vista: Resumen 120/189 clases · 120 agregadas`. Aunque ahora existe transparencia, la semántica visual sigue siendo difícil de interpretar y algunos contenedores parecen desaparecer al cambiar zoom. Esto motiva 068–069.

---

## Tanda 063 — Layout UML profesional v1

### Problema

El packing previo podía unir paquetes completos por dependencias secundarias y producir composiciones demasiado verticales.

### Principios introducidos

- herencia e implementación mandan en la jerarquía principal;
- dependencias secundarias no deben fabricar megacomponentes;
- agrupación consciente de package;
- empaquetado global adaptativo;
- relación ancho/alto limitada;
- routing después de fijar geometría;
- determinismo;
- preservación de layout manual mediante reconciliación.

### Pruebas

- `Tanda063ProfessionalUmlLayoutTest`
- `Tanda063ProfessionalUmlLayoutSourceContractTest`

### Regresión de escala posterior

066 valida 100, 250 y 500 clases con rango de aspecto aceptable y sin solapamiento de componentes.

### Deuda confirmada por captura

Aunque no hay solapamiento directo de cajas, el resultado manual sigue pareciendo un bosque de líneas y columnas, no un diagrama UML de clases ordenado. Esto demuestra que “no solapar” no equivale a “diagramar bien”. La solución de fondo se planifica en 070–072.

---

## Tanda 064 — Motor transversal de optimización y compresión de exportaciones gráficas

### Problema

Existían varias rutas PNG y una ruta SVG separada, con riesgo de optimización inconsistente.

### Objetivo

Toda exportación gráfica debe pasar por componentes comunes.

### Raster

- compresión lossless;
- selección adaptativa de estrategia;
- preservación de alpha cuando corresponda;
- reducción segura de representación cuando sea válida;
- metadata innecesaria fuera del archivo final;
- PNG optimizado por defecto.

### SVG

`SvgExportOptimizer` realiza limpieza/minificación de salida vectorial sin cambiar semántica visible.

### Prueba

`Tanda064GraphicExportOptimizationSourceContractTest`

### Observación

La compresión puede reducir muchísimo un diagrama simple, pero no corrige una composición visual mala. Ese punto quedó confirmado por la exportación manual del repositorio donamaria.

---

## Tanda 065 — Exportación segura de lienzos gigantes

### Problema

Comprimir el archivo final no evita un OOM si antes se construye un `WritableImage` gigantesco.

### Componentes

- `RasterExportPlanningPolicy`
- `RasterExportPlan`
- `RasterExportMode`
- `TiledJavaFxPngExporter`
- `StreamingPngWriter`

### Estrategia

1. calcular dimensiones solicitadas;
2. estimar memoria raster efectiva;
3. decidir camino normal o tiled/streaming;
4. reducir escala cuando excede presupuesto;
5. capturar por franjas;
6. descartar cada franja;
7. emitir PNG progresivamente.

### `StreamingPngWriter`

- escritura por filas;
- filtros PNG adaptativos 0–4;
- Deflate con compresión alta;
- IDAT por bloques;
- CRC por chunk;
- archivo temporal y reemplazo final.

### Caso de referencia

Para `6314 × 48898` solicitado a `2×`, el planning de smoke seleccionó escala segura aproximada `1.08×` y 43 franjas, evitando reservar el bitmap completo de alrededor de 1.34 GiB.

### Pruebas

- `RasterExportPlanningPolicyTest`
- `Tanda065GiantRasterExportSourceContractTest`
- `StreamingPngWriterTest`

### Correcciones posteriores

Se corrigió una `IOException` en un supplier diferido de test y se migraron contratos antiguos que exigían rutas locales incompatibles con la arquitectura centralizada 064–065.

---

## Tanda 066 — Regresión visual y de escala

### Objetivo

Proteger cuatro frentes separados:

1. zoom y cobertura;
2. layout a escala;
3. raster grande y compresión;
4. contratos visuales transversales.

### Escenarios

- 100 clases;
- 250 clases;
- 500 clases;
- fixture de zoom con 10 módulos × 50 clases;
- caso raster `6314 × 48898 × 2.0`.

### Pruebas principales

- `Tanda066SemanticZoomRegressionTest`
- `Tanda066UmlScaleRegressionTest`
- `Tanda066RasterScaleRegressionTest`
- `Tanda066CoverageRegressionTest`
- `Tanda066VisualRegressionSourceContractTest`

### Correcciones v1–v4

La tanda requirió varias rondas de corrección:

- excepción checked en test de writer;
- compatibilidad con tests 053 y 054;
- contrato 065 afectado por referencia obsoleta en comentario;
- límite de líneas de `UmlClassDiagramViewModel`;
- restauración de nota operativa 061;
- límite de documentación viva;
- migración de tests PNG antiguos a la arquitectura compartida real.

### Lección

Los tests sintéticos protegen invariantes importantes, pero no garantizan calidad visual percibida. Las capturas reales muestran:

- congelación de UI;
- paquetes que parecen aparecer y desaparecer;
- composición todavía poco UML;
- líneas excesivamente largas y densas;
- exportación visualmente fea aunque técnicamente válida;
- discrepancia entre vista útil y diagrama completo exportado.

Por eso 067–076 son trabajo nuevo y no simples “ajustes cosméticos”.
