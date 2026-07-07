# Tanda 029 — Exportar abiertos con modos de salida

## Objetivo

Separar la exportación por lote de proyectos abiertos en modos orientados a uso real:

- entrega rápida y limpia;
- entrega final organizada;
- paquete completo técnico;
- editables para continuar trabajo.

## Cambios

- Se agregó `ClientBatchExportMode` con cuatro modos:
  - `FINAL_DELIVERABLES_FLAT`: PNG/PDF disponibles en una sola carpeta raíz;
  - `FINAL_DELIVERABLES_BY_PROJECT`: PNG/PDF disponibles por carpeta de proyecto;
  - `COMPLETE_PACKAGE`: comportamiento técnico completo con `input/`, `editable/` y `output/`;
  - `EDITABLES_ONLY`: `.dms`, Markdown y SVG cuando apliquen.
- `ClientBatchExportRequest` ahora transporta el modo elegido, conservando constructor legacy con `COMPLETE_PACKAGE`.
- `Exportar abiertos` abre un diálogo con combo box, descripción del modo y selector de carpeta.
- `FileSystemClientBatchExporter` separa las estrategias de salida por modo.

## Criterio de cierre local

1. Abrir varios proyectos.
2. Pulsar **Exportar abiertos**.
3. Verificar que aparece el diálogo de modo/destino.
4. Probar `Solo entregables finales`: debe generar PNG/PDF en una carpeta raíz sin `input/` ni `editable/`.
5. Probar `Paquete completo`: debe conservar la estructura técnica por proyecto.
6. Probar `Solo editables`: debe generar `.dms`, Markdown/SVG cuando apliquen, sin PNG/PDF finales.
