# Tanda 024 — UML Secuencia: arrastre horizontal con filtro raíz

## Problema observado

En UML Secuencia, al intentar mover flechas horizontales, el usuario podía seleccionar lifelines/participantes o ver el conector seleccionado, pero el gesto de arrastre no desplazaba la fila del mensaje.

## Corrección

Se agregó un filtro global de mouse en `InteractiveCanvasSurfaceView` para diagramas cuyo adaptador implemente movimiento de conectores y ruta de hit-testing:

- `MOUSE_PRESSED`: busca el conector horizontal movible más cercano al punto del mouse.
- `MOUSE_DRAGGED`: desplaza verticalmente el conector seleccionado.
- `MOUSE_RELEASED`: refresca el canvas preservando viewport.

La detección usa solo segmentos horizontales de la ruta para no confundir lifelines verticales con mensajes.

## Criterio de aceptación

En UML Secuencia, hacer clic sobre una flecha horizontal o cerca de su etiqueta y arrastrar arriba/abajo debe mover la flecha y su etiqueta como una unidad.
