# Tanda 008 — Shell multiproyecto: cerrar todos, guardar todo y estado activo

## Objetivo

Fortalecer el shell multiproyecto para que la ventana principal se comporte como una herramienta profesional cuando hay varias pestañas abiertas.

Esta tanda no cambia la semántica de diagramas. Se concentra en el ciclo de vida de sesión:

- proyecto activo;
- pestañas abiertas;
- guardado individual;
- guardado masivo;
- cierre individual;
- cierre masivo;
- salida de la aplicación con cambios pendientes.

## Cambios funcionales

### Guardar todos

Se agregó el comando global **Guardar todos los proyectos**.

El comando guarda todos los proyectos abiertos que tienen cambios pendientes. Si una sesión no tiene ruta `.dms`, se activa esa pestaña y se solicita ubicación mediante el flujo normal de guardado.

Puntos de control:

- no intenta guardar vistas de planificación como si fueran proyectos editables;
- conserva la sesión activa original al terminar, salvo cuando el guardado forma parte de cerrar/salir;
- actualiza pestañas y estado de guardado por sesión.

### Cerrar todos profesional

El comando **Cerrar todos los proyectos** ya no solo ofrece descartar cambios. Ahora, si hay pestañas sucias, ofrece tres decisiones:

- guardar todos y cerrar;
- cerrar todos sin guardar;
- cancelar.

Si el guardado múltiple se cancela o falla, el cierre masivo se cancela.

### Salida de la aplicación

La salida de la aplicación usa la misma política profesional:

- guardar todos y salir;
- salir sin guardar;
- cancelar.

## Cambios de UI

### Menú Archivo

Se agregó:

```text
Guardar todos los proyectos
```

con atajo:

```text
Shortcut+Alt+S
```

### Toolbar global

Se agregó el botón:

```text
Guardar todo
```

junto a Guardar, Cerrar y Cerrar todos.

## Criterios de aceptación manual

1. Abrir dos proyectos `.dms`.
2. Modificar ambos.
3. Usar **Guardar todo**.
4. Verificar que ambos quedan sin asterisco en sus pestañas.
5. Modificar ambos otra vez.
6. Usar **Cerrar todos**.
7. Seleccionar **Guardar todos y cerrar**.
8. Verificar que vuelve a la pantalla de inicio y no quedan pestañas de proyecto abiertas.
9. Repetir el cierre eligiendo **Cancelar** y verificar que no se pierde ninguna pestaña.
10. Repetir la salida de la aplicación con cambios pendientes y verificar las tres rutas: guardar, descartar y cancelar.

## Archivos principales tocados

- `MainShellCommandHandler.java`
- `MainShellViewModel.java`
- `MainShellView.java`
- `MainToolbarViewModel.java`
- `GlobalToolbarView.java`

## Tests agregados

- `Tanda008ShellMultiprojectSourceTest`
- `ProjectSessionCoordinatorProfessionalTest`

## Notas

No se reestructuró el formato `.dms`, ni se cambió el sistema de pestañas. La tanda es deliberadamente quirúrgica para evitar romper los workspaces especializados.
