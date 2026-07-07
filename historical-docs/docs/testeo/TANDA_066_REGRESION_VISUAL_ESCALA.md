# Tanda 066 — Regresión visual y pruebas de escala reales

## Objetivo

Cerrar la ruta 056–065 con guardarraíles capaces de detectar degradaciones que una prueba funcional aislada no ve:
clases que parecen desaparecer por zoom, layouts patológicos, pérdida de cobertura explicable y exportaciones raster gigantes.

## Cobertura automatizada

### 1. Semantic zoom

- mismo modelo grande a `DETAIL`, `STRUCTURE` y `OVERVIEW`;
- 500 clases como población de referencia;
- el modelo neutral no se muta al cambiar zoom;
- la vista lejana agrega módulos de forma explícita;
- orden de entrada invertido produce la misma agregación;
- fronteras numéricas de zoom quedan congeladas.

### 2. Cobertura visible

- total del modelo;
- clases incluidas por la vista;
- clases restantes tras filtros;
- cajas realmente dibujadas;
- clases agregadas por zoom;
- clases fuera de la vista y ocultas por filtros.

El caso de regresión grande usa 500 clases para impedir desapariciones silenciosas.

### 3. Layout UML a escala

Se prueban repositorios sintéticos de:

- 100 clases;
- 250 clases;
- 500 clases.

Los guardarraíles comprueban:

- ninguna clase perdida;
- componentes sin solapamiento;
- relación ancho/alto no patológica;
- dependencias secundarias entre packages no fabrican una megacomponente.

### 4. Exportación raster

Se congela el caso real de referencia `6314 × 48898` a escala solicitada `2×`:

- debe elegir streaming por tiles/franjas;
- debe ajustar escala antes de materializar;
- la memoria bruta pico por tile queda dentro del presupuesto.

Además se genera un diagrama simple grande de `3000 × 1800`:

- PNG lossless;
- verificación de píxeles muestreados tras decodificar;
- compresión fuerte obligatoria respecto al RGB bruto.

### 5. Contratos visuales transversales

La suite conserva explícitamente:

- hoja de estilos global transversal;
- tema aplicado a la vista previa de importación desde código;
- controles `Aviso` y `Crítico` bajo la clase estilizada transversal;
- existencia de las regresiones de zoom, layout y raster.

## Criterio de cierre

Una futura optimización no puede considerarse correcta solo porque compile. Debe conservar cobertura semántica explicable,
geometría razonable a escala y exportación segura/comprimida.
