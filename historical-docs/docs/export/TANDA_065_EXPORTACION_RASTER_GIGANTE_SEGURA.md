# Tanda 065 — Exportación segura de lienzos gigantes

## Objetivo

Evitar que una exportación PNG grande materialice un único bitmap completo en memoria antes de comprimirlo.
La compresión transversal de la Tanda 064 se conserva para imágenes pequeñas; los lienzos grandes cambian
a una ruta progresiva con presupuesto explícito.

## Diseño

1. `RasterExportPlanningPolicy` calcula dimensiones, escala efectiva y estrategia antes del snapshot.
2. Los raster pequeños usan `OptimizedPngWriter` y mantienen selección adaptativa de representación.
3. Los raster grandes usan `TiledJavaFxPngExporter`:
   - snapshot JavaFX por franjas;
   - altura de franja derivada del presupuesto de memoria;
   - descarte de la franja anterior antes de avanzar.
4. `StreamingPngWriter` consume filas ARGB y genera un PNG RGB lossless progresivo:
   - filtros PNG adaptativos;
   - DEFLATE máximo;
   - bloques IDAT acotados;
   - reemplazo atómico del destino.
5. Si el lienzo exigiría una reducción por debajo de la escala mínima segura, se informa explícitamente el fallback SVG.

## Presupuestos por defecto

- bitmap completo: hasta 64 MiB brutos;
- franja: hasta 32 MiB brutos;
- salida raster: hasta 360 millones de píxeles antes de reducir escala;
- dimensión máxima: 100 000 px;
- escala efectiva mínima: 0.25.

## Cobertura

La política está integrada en:

- canvas conceptual;
- canvas interactivo;
- matrices/tablas exportables.

La salida sigue siendo un único PNG. Los tiles son un detalle interno de memoria, no múltiples archivos para el usuario.
