# Optimización transversal de exportaciones gráficas — Tanda 064

## Objetivo

Toda exportación gráfica persistida por Domain Model Studio pasa por una política común de optimización. Los exportadores de diagramas no deciden por su cuenta cómo comprimir el archivo final.

## PNG raster

`OptimizedPngWriter` aplica una ruta lossless adaptativa:

1. elimina el canal alpha cuando todos los píxeles son opacos;
2. detecta hasta 256 colores exactos y, cuando es posible, construye una paleta indexada de 1, 2, 4 u 8 bits;
3. conserva alpha exacto dentro de la paleta cuando existe transparencia real;
4. solicita la máxima compresión DEFLATE disponible al codec PNG;
5. genera candidatos temporales y conserva el archivo más pequeño;
6. reemplaza el destino al final, evitando dejar un archivo parcial.

La política se usa en los tres caminos PNG actuales: canvas interactivo, canvas conceptual y matrices documentales.

## SVG vectorial

`SvgExportOptimizer` elimina comentarios prescindibles, indentación entre elementos y whitespace redundante dentro de tags, preservando texto visible y valores entre comillas.

La optimización se aplica tanto a la exportación SVG normal como a la exportación por lote.

## Límite deliberado

La tanda 064 optimiza el archivo final. No intenta resolver todavía el coste de construir un raster gigantesco en memoria. Tiles, streaming y escalado seguro pertenecen a la tanda 065.
