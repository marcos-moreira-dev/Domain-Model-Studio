# Tanda 021 — UML Secuencia: arrastre real de flechas

## Objetivo

Permitir que los mensajes de UML Secuencia se puedan tomar directamente desde la flecha y mover verticalmente sin depender de mover participantes, fragmentos o etiquetas sueltas.

## Cambios

- Se agregó una rail transparente de overlay para cada conector movible.
- La rail queda por encima de participantes y fragmentos, así que no queda tapada por marcos `alt/opt/loop`.
- El arrastre persiste el desplazamiento vertical en el layout del conector.
- Durante el gesto se mueve visualmente la flecha renderizada y las etiquetas asociadas al mismo conector.
- La selección de una flecha mantiene el conector seleccionado en el ViewModel.

## Criterio de prueba manual

1. Abrir un diagrama `uml-sequence`.
2. Colocar el cursor sobre una flecha horizontal, no sobre el participante.
3. Arrastrar verticalmente.
4. Confirmar que la flecha se mueve arriba/abajo.
5. Confirmar que su etiqueta se mueve junto con la flecha.
6. Confirmar que al soltar y refrescar/guardar, la posición se conserva.
