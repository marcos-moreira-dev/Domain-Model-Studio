# Tanda 020 — UX real: secuencia y casos de uso

## Objetivo

Corregir dos fallos visuales reportados durante la prueba manual:

1. En UML Secuencia, los marcos grandes de fragmentos combinados impedían tomar y mover los mensajes.
2. En UML Casos de uso, al aplicar color a una elipse se pintaba el rectángulo raíz del nodo en vez de solo la figura UML real.

## Cambios

- Los fragmentos visuales se tratan como elementos de fondo en el canvas común.
- El interior de los fragmentos de secuencia deja de capturar clics de mouse.
- El detector de gestos de conectores permite iniciar drag cuando el adaptador declara conectores movibles, aunque el target inmediato sea un marco visual de fondo.
- El aplicador de estilos ya no aplica fondo/borde a `canvas-node-view-root` ni a raíces primitivas UML.
- Si un caso de uso está seleccionado, el borde de la elipse se mantiene azul aunque el usuario aplique un color de relleno.

## Prueba manual esperada

- En UML Secuencia: arrastrar verticalmente una flecha/mensaje dentro de un fragmento `alt/opt/loop` debe mover la flecha y su etiqueta.
- En UML Casos de uso: colorear un caso de uso seleccionado debe colorear la elipse, no crear un rectángulo de fondo. Al deseleccionar, desaparece el borde azul.
