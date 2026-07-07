# Tanda 019 — UX real: hitbox de secuencia y selección no rectangular en casos de uso

## Motivo

La retroalimentación visual confirmó que las tandas anteriores no cambiaron el comportamiento percibido:

- en UML Secuencia, la flecha seguía siendo difícil o imposible de tomar para arrastre vertical;
- en UML Casos de uso, al seleccionar/colorear una elipse seguía apareciendo un rectángulo de selección alrededor del contenedor JavaFX.

## Cambios

### UML Secuencia

`SequenceRenderKit` ahora dibuja una línea transparente gruesa (`sequence-message-hit-line`) detrás de cada mensaje.
Esta línea no cambia la apariencia del diagrama, pero amplía el área real de mouse para que el usuario pueda tomar la flecha y arrastrarla.

### UML Casos de uso

El CSS desactiva el rectángulo de selección del contenedor para `behavior-canvas-primitive-node-use-case`.
La selección se comunica sobre la elipse UML real (`behavior-canvas-symbol-use-case`) en vez de pintar una caja rectangular.

## Prueba manual

1. Abrir un diagrama UML Secuencia.
2. Arrastrar una flecha verticalmente desde la línea o cerca de ella.
3. Abrir UML Casos de uso.
4. Seleccionar y colorear un caso de uso.
5. Verificar que no aparezca un rectángulo azul/naranja alrededor de la elipse; solo debe quedar la elipse coloreada/seleccionada.
