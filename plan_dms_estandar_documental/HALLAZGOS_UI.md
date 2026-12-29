# Hallazgos de la verificación visual (DMS, Óptica)

## Corregidos

- F2: los óvalos de casos de uso medían bien el texto pero el grid del layout seguía con huecos fijos (270/128) y dos columnas → solapamiento. Corregido con `UseCaseGridPlacementSupport` (grid dinámico) en `5c2d895`.
- F1: «Ajustar» en Actividad dejaba el lienzo vacío tras el primer clic (el ScrollPane aún no había aplicado el rango del nuevo zoom). Corregido con re-centrado tras `applyLayoutPass()` en `a310ac1`.

## Deuda abierta (no corregida en esta ronda)

- **El label de zoom de la barra de estado siempre muestra 100 %** en los workspaces especializados.
  - `StatusBarViewModel.zoomProperty()` está enlazado a `DiagramCanvasViewModel.zoomTextProperty()` (`PresentationCompositionRoot`).
  - Sólo `DiagramCanvasView` (lienzo conceptual) llama a `updateZoomFactor(...)`. `BehaviorDiagramCenter`, `ArchitectureDiagramCenter`, etc. no notifican el zoom de su `ZoomableDiagramSurface`.
  - `ZoomableDiagramSurface.onZoomFactorChanged` existe; `UmlClassDiagramCenter` lo usa para zoom semántico, pero no para actualizar la barra de estado.
  - Arreglo propuesto: exponer el zoom de la superficie activa al `StatusBarViewModel` (p.ej. vía un listener del shell sobre la superficie activa) sin acoplar cada centro a la barra.

## F4 (colecciones / instancias): qué falta exactamente

- `DiagramCardinality` existe en `application.catalog`, pero no lo consume nadie.
- Para las subpestañas «tipo → instancias» hace falta llevar el `DiagramTypeId` a `EditorTabViewState`
  (hoy sólo tiene id, título, closeable, home, dirty). Hay 12 puntos de `addProjectTab`/`updateProjectTab`
  en `MainShellCommandHandler`, `ShellProjectTabOpener`, `SpecializedProjectSynchronizer`,
  `SourceRepositoryRefreshShellCommand` y `MainShellState`.
- Después: agrupar en `ScrollableEditorTabBarView` por tipo (cardinalidad MULTIPLE → colección) y
  mostrar subpestañas de instancia. No intentado en esta ronda.
