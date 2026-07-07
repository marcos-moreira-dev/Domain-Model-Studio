# Tanda 030 — Exportar abiertos: opciones y asincronía

## Objetivo

Mejorar el flujo de **Exportar abiertos** para que sirva tanto como entrega rápida como paquete técnico, sin congelar innecesariamente la ventana principal durante exportaciones grandes.

## Cambios

- El diálogo de exportación agrega checkboxes para:
  - incluir SVG editable cuando aplique;
  - incluir Markdown editable/actualizado cuando aplique;
  - generar README/índice de exportación;
  - abrir la carpeta resultante al terminar.
- La exportación pesada de archivos se ejecuta en un `Task` de JavaFX sobre un hilo de fondo.
- La exportación de PNG se procesa gradualmente en la UI, porque depende de la vista visual activa.
- Se agregó un diálogo de progreso para evitar que el usuario interprete la operación como bloqueo real de la app.

## Alcance

Esta tanda corrige el flujo de exportación por lote. La importación de carpetas Markdown ya usaba `Task` y apertura gradual de pestañas; si todavía se observa `No responde` durante apertura masiva, la siguiente mejora sería reducir más el tamaño del lote de apertura o preparar layouts visuales fuera del hilo JavaFX cuando sea viable.
