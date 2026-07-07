# Tanda 018 — UX real: arrastre de mensajes y deselección en casos de uso

## Objetivo

Corregir dos regresiones reportadas en prueba manual:

1. En UML Secuencia, el usuario no podía mover verticalmente los mensajes/flechas aunque la Tanda 016 declaraba soporte.
2. En UML Casos de uso, el rectángulo auxiliar de selección seguía visible o el área blanca del límite del sistema impedía deseleccionar.

## Cambios

- El gesto transversal de conectores ahora también soporta arrastre por cercanía a la línea cuando el adapter implementa `CanvasConnectorMovePort`.
- UML Secuencia puede mover mensajes desde el detector raíz, no solo desde el nodo JavaFX exacto de la flecha.
- Los hitboxes transparentes ya no reciben estilos visuales de selección.
- Las elipses/actores de casos de uso ya no capturan todo su rectángulo invisible como si fuera figura real.
- El límite del sistema en casos de uso se trata como fondo para poder limpiar la selección al hacer clic dentro del área blanca.
