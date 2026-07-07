# Tanda 003 — UML Secuencia: render legible, fragmentos y exportación visual

## Objetivo

Alinear el SVG especializado de UML Secuencia con la teoría mínima del diagrama:
participantes horizontales, mensajes en filas temporales separadas, retornos distinguibles,
etiquetas legibles y fragmentos combinados como marcos temporales, no como notas genéricas.

## Cambios aplicados

- El SVG de UML Secuencia usa un `SEQUENCE_MESSAGE_ROW_GAP` de 108 px, coherente con el canvas especializado.
- Se agregó `SpecializedSvgSequenceGeometry` como contrato de geometría exportable:
  - calcula filas temporales;
  - calcula el offset entre canvas y SVG documental;
  - detecta retornos y mensajes asíncronos en español/inglés;
  - parte etiquetas largas en varias líneas;
  - calcula marco temporal de fragmentos combinados.
- Los fragmentos `alt/opt/loop/...` exportados ahora se colocan alrededor de su rango de mensajes.
- Los fragmentos exportados se expanden horizontalmente sobre las lifelines de los participantes, en vez de quedar como caja suelta del layout genérico.
- Los retornos y mensajes asíncronos usan flecha abierta en el SVG especializado.
- Las etiquetas largas del SVG usan `<tspan>` para conservar texto legible sin truncarlo agresivamente.

## Tests agregados o reforzados

- `SpecializedSvgSequenceGeometryTest`
  - protege el espaciado temporal profesional;
  - protege el offset correcto de fragmentos;
  - protege el wrapping de etiquetas largas;
  - protege la detección de retornos/asíncronos en español.
- `SequenceVisualSvgDiagramExporterTest`
  - protege que los mensajes exportados caigan en filas separadas `230`, `338`, `446`;
  - protege que las etiquetas puedan renderizarse con `<tspan>`;
  - protege que el fragmento combinado se exporte como marco temporal y no como nota genérica.

## Criterios de revisión manual

1. Abrir un diagrama UML Secuencia con al menos tres mensajes.
2. Exportar SVG.
3. Confirmar que las flechas no aparecen apretadas en una sola franja.
4. Confirmar que retornos se ven con línea discontinua y flecha abierta.
5. Confirmar que un `alt` con rango `2..3` rodea visualmente los mensajes 2 y 3.
6. Confirmar que etiquetas largas no desaparecen ni quedan ilegibles.

## Alcance no tocado

- No se reescribió el canvas JavaFX completo.
- No se cambió el formato `.dms`.
- No se modificó la importación Markdown de la Tanda 002.
- No se corrigieron todavía C4, despliegue, casos de uso ni estados.
