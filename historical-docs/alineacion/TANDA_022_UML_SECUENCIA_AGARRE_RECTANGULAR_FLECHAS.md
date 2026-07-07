# Tanda 022 — UML Secuencia: agarre rectangular real de flechas

## Motivo

La interacción anterior agregaba rails sobre las flechas, pero en la práctica el usuario seguía seleccionando lifelines/participantes. El problema visible era que la zona operable de las flechas seguía siendo demasiado frágil frente a las capas superiores del canvas.

## Cambio

El overlay de movimiento de conectores de UML Secuencia ahora usa un `Rectangle` invisible por fila temporal, no una `Polyline` transparente. El rectángulo:

- vive en `overlayLayer`, por encima de lifelines, participantes y fragmentos;
- cubre la flecha y su etiqueta;
- selecciona el conector/mensaje;
- permite arrastrar verticalmente la flecha;
- mueve la etiqueta junto con la flecha porque el desplazamiento se guarda en el layout del conector.

## Criterio de prueba manual

1. Abrir un diagrama UML Secuencia.
2. Hacer click sobre una flecha horizontal o su etiqueta.
3. Arrastrar arriba/abajo.
4. La flecha y su texto se mueven juntos.
5. No se debe seleccionar la lifeline vertical salvo cuando se haga click claramente sobre el participante/lifeline fuera de la fila del mensaje.
