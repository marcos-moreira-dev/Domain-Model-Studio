# Smoke UX visual post Tanda 014 — Domain Model Studio

## Objetivo

Validar manualmente que la alineación profesional 001–014 no rompió la experiencia visual real del producto.

Este smoke no declara el release como aprobado automáticamente. Sirve para comprobar, con ojos humanos, que los cambios de UML Secuencia, sidebars, exportaciones y shell se comportan de forma coherente en la aplicación JavaFX.

## Precondiciones

- Ejecutar `mvn test`.
- Ejecutar `mvn javafx:run`.
- Tener una carpeta Markdown real o de ejemplo con:
  - UML Secuencia;
  - UML Casos de uso;
  - UML Estados;
  - C4 Contexto;
  - C4 Contenedores;
  - Despliegue técnico;
  - Mapa de módulos;
  - Modelo conceptual;
  - Roles y permisos.

## Recorrido mínimo

### 1. Importación y apertura

1. Abrir la aplicación.
2. Importar carpeta Markdown.
3. Confirmar que los Markdown importables abren como pestañas.
4. Confirmar que notas, observaciones, limitaciones y catálogos humanos no aparecen como nodos falsos.

Resultado esperado: los diagramas abren sin excepciones y sin participantes/nodos inventados por secciones textuales.

### 2. UML Secuencia

1. Abrir una secuencia con varios mensajes.
2. Verificar que cada mensaje ocupa una fila temporal distinta.
3. Verificar que una etiqueta larga reserva espacio y no se monta visualmente sobre el siguiente mensaje.
4. Verificar que los fragmentos `alt`, `opt` o `loop` aparecen como marco temporal, no como participante.
5. Exportar SVG.
6. Exportar PNG.

Resultado esperado: el orden temporal se lee de arriba hacia abajo; los textos no quedan pegados en una sola franja horizontal.

### 3. Sidebars de apariencia

1. Abrir un diagrama con varios elementos de la misma categoría.
2. Seleccionar un solo elemento.
3. Cambiar el color/grosor de la fila correspondiente.
4. Confirmar que cambia solo la selección activa.
5. Seleccionar un elemento de otra categoría.
6. Cambiar una fila de categoría distinta.
7. Confirmar que no pinta toda la categoría por accidente y muestra aviso.
8. Limpiar selección.
9. Cambiar una fila de categoría.
10. Confirmar que ahora sí cambia toda la categoría.

Resultado esperado: selección activa tiene prioridad; sin selección se aplica estilo por categoría.

### 4. Casos de uso y estados

1. Abrir casos de uso.
2. Confirmar que existe límite del sistema y los actores quedan fuera.
3. Abrir estados.
4. Confirmar que hay estado inicial/final cuando el Markdown lo declara.
5. Exportar SVG.
6. Exportar PNG.

Resultado esperado: la notación profesional básica no se degrada después del ajuste de sidebars.

### 5. C4, despliegue y módulos

1. Abrir C4 Contenedores.
2. Confirmar que Docker Compose y detalles internos no se presentan como contenedores si son notas/infraestructura.
3. Abrir despliegue técnico.
4. Confirmar que ambientes, nodos, servicios, bases, redes y notas se distinguen visualmente.
5. Abrir mapa de módulos.
6. Confirmar que la leyenda de dependencia es visible.

Resultado esperado: los diagramas mantienen semántica profesional y legibilidad exportable.

### 6. Shell multiproyecto

1. Abrir varios proyectos.
2. Modificar al menos dos.
3. Probar `Guardar todo`.
4. Probar `Cerrar todos`.
5. Confirmar que la app pregunta antes de perder cambios.

Resultado esperado: no se pierden cambios y la pestaña activa no queda desincronizada.

## Evidencia esperada

Completar:

- `docs\tandas\REPORTE_SMOKE_UX_VISUAL_TANDA_014.md`
- Exportaciones manuales PNG/SVG si se desean conservar como evidencia externa.

## Decisión

La decisión queda manual. Este smoke arranca en estado seguro:

**No aprobado hasta completar smoke UX manual.**
