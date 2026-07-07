# Tanda 016 — UX correctiva real: secuencia y casos de uso

## Motivo

La retroalimentación visual mostró dos fallos que no quedaron corregidos en la tanda 015:

1. En UML Secuencia, el usuario solo podía mover el marco del fragmento `alt`, no cada flecha/mensaje.
2. En UML Casos de uso, al colorear un caso de uso se seguía pintando un rectángulo JavaFX auxiliar alrededor de la elipse.

## Cambios

### UML Secuencia

- Se agregó `CanvasConnectorMovePort`.
- `SequenceCanvasAdapter` ahora implementa:
  - `CanvasConnectorHitTestPort`, para que la línea del mensaje pueda recibir mouse.
  - `CanvasConnectorMovePort`, para mover manualmente mensajes.
- El desplazamiento manual vertical se guarda en el `labelOffsetY` del `ConnectorLayout` del mensaje.
- `messageY(...)` suma ese desplazamiento, por lo que la flecha y su etiqueta viajan juntas.
- El drag es vertical en la práctica: `deltaX` se ignora al mover la fila temporal.

### UML Casos de uso

- `CanvasStyleApplier` ya no aplica color al hitbox transparente `canvas-node-view-hitbox`.
- Esto evita que aparezca un rectángulo coloreado persistente detrás de la elipse.
- El color debe aplicarse a la figura real, no a la caja invisible usada para picking.

## Validación esperada

1. En UML Secuencia, seleccionar una flecha y arrastrarla verticalmente debe mover la flecha completa.
2. La etiqueta del mensaje debe moverse junto con la flecha.
3. El marco `alt` sigue moviéndose como fragmento separado.
4. En casos de uso, colorear una elipse no debe pintar un rectángulo alrededor.
5. Al deseleccionar, no debe quedar rectángulo auxiliar visible.

## Tests

- `Tanda016SequenceUseCaseUxSourceTest`
