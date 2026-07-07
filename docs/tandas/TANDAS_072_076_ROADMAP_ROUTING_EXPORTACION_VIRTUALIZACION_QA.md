# Tandas 072–076 — Roadmap de routing, exportación, virtualización y QA real

Estado: **072–075 aplicadas; 076 pendiente**.

Orden restante recomendado: 076.

---

## Tanda 072 — Enrutamiento UML avanzado y reducción de ruido relacional

### Problema

Incluso con mejor orden de nodos y puertos, un repositorio grande puede tener cientos de relaciones. Dibujarlas todas con igual peso genera ruido.

### Objetivo

Hacer el routing consciente del tipo de relación y del nivel semántico.

### Reglas por prioridad

1. herencia y realización siempre visibles cuando sus nodos están materializados;
2. composición/agregación fuerte con alta prioridad;
3. asociaciones con prioridad media;
4. dependencias débiles susceptibles de agregación o reducción por nivel.

### Capacidades

- routing ortogonal avanzado;
- separación de segmentos paralelos;
- canales alrededor de contenedores;
- trunks compartidos solo para relaciones homogéneas;
- agregación de relaciones entre módulos en overview;
- expansión de relaciones al entrar a structure/detail;
- contador de relaciones resumidas.

### Restricción

No usar edge bundling si mezcla semánticas incompatibles o impide rastrear origen/destino.

### Criterios de aceptación

- menos ruido en overview;
- trazabilidad en detail;
- tipos UML conservados;
- ninguna agregación cambia significado del modelo.

### Implementación aplicada en 072

#### 1. Red de reservas para routing por lote

Se añadió `OrthogonalRouteReservationMap` como memoria geométrica efímera del lote. Cada ruta ya aceptada registra segmentos ortogonales con:

- tipo semántico normalizado;
- claves explícitas de trunk;
- orientación y coordenadas del segmento.

El coste de los candidatos posteriores distingue tres casos:

1. solapamiento de semántica distinta: penalización alta;
2. solapamiento de igual semántica sin hub común: penalización media;
3. solapamiento homogéneo con clave de trunk compartida: bonificación acotada.

La bonificación está limitada; no puede justificar un desvío arbitrario ni convertir el routing en edge bundling general.

#### 2. Separación de paralelas y canales ocupados

`OrthogonalRouteCandidatePlanner` incorpora el estado de reservas al puntuar candidatos. Además de longitud Manhattan y codos, considera:

- solapamiento colineal;
- paralelas demasiado próximas;
- intersecciones perpendiculares con rutas previas;
- compatibilidad semántica;
- trunk homogéneo explícito.

Los segmentos ya ocupados generan candidatos laterales `± gap`, por lo que una ruta posterior puede abrir un carril paralelo en lugar de superponerse.

#### 3. Prioridad UML antes de reservar canales

`UmlClassOrthogonalRoutingService` prepara el lote completo y rutea en este orden:

1. `INHERITANCE`;
2. `IMPLEMENTATION`;
3. `COMPOSITION`;
4. `AGGREGATION`;
5. `ASSOCIATION`;
6. `DEPENDENCY`.

Así las relaciones débiles se adaptan a la red ya reservada por relaciones estructurales más importantes, y no al revés.

#### 4. Trunks solo entre relaciones homogéneas

Una clave de trunk se habilita únicamente cuando al menos dos relaciones comparten simultáneamente:

- mismo tipo UML;
- mismo nodo hub de origen o destino;
- mismo lado de puerto asignado por 071.

No se comparte trunk entre `ASSOCIATION` y `DEPENDENCY`, ni entre cualquier otra combinación semánticamente incompatible.

#### 5. Canales alrededor de contenedores

Los módulos UML siguen siendo obstáculos para relaciones externas. Sin embargo, el ruteador excluye del mapa de obstáculos los contenedores que contienen geométricamente al origen o destino de la relación.

Esto evita el falso problema de tratar el propio módulo contenedor como una pared infranqueable, a la vez que conserva otros módulos como obstáculos que inducen canales alrededor de ellos.

#### 6. Routing transitorio de relaciones proyectadas

Las relaciones agregadas de overview no existen como conectores persistidos del modelo. Se añadió `UmlClassProjectedRelationRoutingService` para:

1. convertir la proyección activa en referencias visuales;
2. reutilizar el mismo plan avanzado 072;
3. devolver `ConnectorLayout` transitorios;
4. no contaminar el documento UML ni el layout persistido con conectores sintéticos.

`UmlClassCanvasAdapter` mantiene una caché invalidada por fingerprint de:

- relaciones proyectadas;
- extremos;
- tipos UML;
- trazabilidad fuente;
- coordenadas y tamaños de nodos visibles.

Los conectores originales conservan prioridad sobre el layout transitorio para respetar ediciones manuales.

#### 7. Reducción de ruido por nivel semántico

`UmlClassRelationNoiseReductionPolicy` introduce una regla explícita:

- en `OVERVIEW`, `ASSOCIATION` y `DEPENDENCY` entre módulos distintos pueden resumirse por módulo;
- `INHERITANCE` e `IMPLEMENTATION` permanecen clase-a-clase cuando sus nodos están materializados;
- `COMPOSITION` y `AGGREGATION` no se degradan automáticamente a un resumen débil;
- en `STRUCTURE` y `DETAIL`, las relaciones débiles vuelven a sus conectores originales salvo colapso manual real de un módulo.

La agrupación continúa separada por `UmlRelationKind`; nunca se mezclan tipos para reducir cantidad de líneas.

#### 8. Contador y trazabilidad de relaciones resumidas

`UmlClassMultiLevelProjection` expone:

- `summarizedRelationCount()`;
- `sourceRelationCount()`;
- `aggregatedConnectorCount()`.

La cobertura de vista incorpora relaciones proyectadas visibles y relaciones fuente resumidas en su resumen compacto y detallado.

### Archivos principales

- `application/layout/OrthogonalRouteReservationMap.java`
- `application/layout/OrthogonalRouteCandidatePlanner.java`
- `application/layout/OrthogonalDiagramRoutingEngine.java`
- `application/visual/UmlClassOrthogonalRoutingService.java`
- `application/visual/UmlClassRoutingContext.java`
- `application/visual/UmlClassProjectedRelationRoutingService.java`
- `application/visual/UmlClassRelationNoiseReductionPolicy.java`
- `application/visual/UmlClassMultiLevelProjectionPolicy.java`
- `application/visual/UmlClassMultiLevelProjection.java`
- `presentation/umlclass/UmlClassCanvasAdapter.java`
- `presentation/umlclass/UmlClassViewCoverageSnapshot.java`
- `presentation/umlclass/UmlClassViewCoveragePolicy.java`

### Pruebas específicas

- `Tanda072RelationNoiseReductionTest`;
- `Tanda072AdvancedRoutingNetworkTest`;
- `Tanda072ProjectedRoutingTest`.

Cubren:

- resumen de dependencias intermodulares en overview;
- conservación de herencia materializada;
- expansión en structure;
- trazabilidad de IDs fuente;
- coste diferenciado entre trunk homogéneo y solapamiento incompatible;
- candidatos de carril paralelo;
- no superposición exacta entre semánticas incompatibles para el mismo par de nodos;
- routing ortogonal transitorio de conectores sintéticos de overview.

### Límite deliberado frente a 073

072 **no** define todavía:

- snapshot exportable de la vista activa;
- paridad WYSIWYG pantalla/exportación;
- preview de exportación;
- selección del alcance exportable;
- congelación de filtros, zoom semántico o estado colapsado para exportar.

El routing final y la proyección activa quedan disponibles para que 073 capture exactamente ese estado, sin recalcular otra composición a escondidas.

### Revisión anti-andamio técnico

- No se creó un segundo motor UML paralelo: el routing 072 extiende el motor ortogonal existente mediante coste de red y reservas.
- No se persistieron conectores sintéticos de overview en el modelo ni en el layout canónico.
- No se mezclaron tipos UML para reducir líneas.
- No se movió a 072 la responsabilidad de elegir puertos; consume las decisiones de 071.
- No se adelantó lógica WYSIWYG de 073.
- No se añadió un Markdown de tanda separado: el detalle quedó consolidado en este roadmap vivo.

---

## Tanda 073 — Exportación WYSIWYG y paridad exacta con la vista activa

### Problema observado

El PNG exportado puede contener una composición enorme y distinta de la experiencia útil en pantalla. La exportación técnicamente correcta resulta visualmente fea.

### Regla principal

El usuario debe elegir explícitamente qué proyección exporta.

### Modos

- vista actual;
- selección;
- paquete/módulo;
- diagrama completo;
- nivel semántico fijado.

### Contratos

La exportación debe respetar:

- vista activa;
- filtros;
- paquetes colapsados;
- zoom semántico elegido;
- layout ya calculado;
- routing final;
- estilos y umbrales visuales;
- elementos ocultos de forma explícita.

### Preview

Antes de guardar, mostrar:

- dimensiones;
- escala;
- cantidad de clases materializadas;
- cantidad resumida;
- formato;
- memoria estimada;
- aviso de legibilidad.

### Criterios de aceptación

- exportar vista actual produce misma composición lógica;
- no recalcula un layout distinto a escondidas;
- snapshot visual comparable con pantalla;
- tests de paridad.

### Implementación aplicada en 073

#### 1. Snapshot visual inmutable como contrato único

Se añadió `UmlClassVisualExportSnapshot`, que congela en una sola unidad:

- modo de exportación;
- nivel semántico;
- módulos y clases materializados;
- relaciones proyectadas por 072 con trazabilidad;
- módulos efectivamente colapsados;
- hoja de estilos del proyecto;
- perfil de miembros y umbrales visuales de tamaño fuente;
- `DiagramLayout` ya decidido, incluidas rutas y puertos;
- preview de tamaño, densidad y memoria estimada.

PNG y SVG consumen el mismo snapshot. Ninguno vuelve a derivar la composición desde el documento completo.

#### 2. Cinco alcances explícitos de exportación

`UmlClassVisualExportMode` implementa:

1. `CURRENT_VIEW`;
2. `SELECTION`;
3. `MODULE`;
4. `COMPLETE_DIAGRAM`;
5. `FIXED_SEMANTIC_LEVEL`.

La vista actual captura directamente las listas materializadas y `projectedRelations()` del editor. Los modos alternativos reutilizan la política multinivel, pero solo pueden exportar nodos con layout ya calculado. Si falta geometría, se aborta con un mensaje accionable; 073 no ejecuta relayout oculto.

#### 3. Paridad con filtros, colapso y zoom semántico

El snapshot de vista actual conserva:

- resultado filtrado que ya gobierna el editor;
- nivel `OVERVIEW`, `STRUCTURE` o `DETAIL`;
- módulos colapsados efectivos;
- expansiones manuales;
- relaciones agregadas o expandidas por 072.

Por tanto, exportar la vista activa no vuelve a materializar clases que el usuario no estaba viendo.

#### 4. Layout y routing congelados

`UmlClassVisualExportSnapshotBuilder` crea un `DiagramLayout` exportable a partir de:

- posiciones visuales actuales para vista/selección;
- layout persistido ya existente para alcances alternativos;
- rutas originales cuando siguen siendo aplicables;
- rutas transitorias 072 para relaciones proyectadas.

No se llama al motor de layout durante la exportación.

#### 5. PNG fuera de pantalla con el mismo kit de render

Se extrajo `UmlClassRenderState` y se añadieron:

- `UmlClassViewModelRenderState`;
- `UmlClassSnapshotRenderState`;
- `UmlClassSnapshotCanvasAdapter`.

`UmlClassRenderKit` sirve tanto al editor vivo como al snapshot. El adaptador de snapshot es inmutable y permite rasterizar la proyección congelada sin mutar zoom, selección ni colapso del editor activo.

#### 6. SVG exacto sobre la misma proyección

`UmlClassVisualSnapshotSvgExporter` construye el SVG desde:

- nodos del snapshot;
- relaciones proyectadas del snapshot;
- extremos clase/módulo ya resueltos;
- `snapshot.layout()` con los codos 072 congelados.

También inyecta estilos explícitos por elemento desde la hoja congelada. Las etiquetas de conectores se agrupan con la misma clase semántica para que sus estilos no se pierdan.

#### 7. Preview antes de elegir destino

`UmlClassVisualExportDialog` permite elegir alcance y muestra antes de guardar:

- dimensiones estimadas;
- clases materializadas;
- módulos;
- conectores visibles;
- relaciones fuente resumidas;
- memoria raster cruda estimada a 1×;
- aviso de legibilidad.

Los casos extremos quedan deliberadamente remitidos a 074, que decidirá presets, vector-first y salida profesional de diagramas gigantes.

#### 8. Cableado de salida sin romper exportadores generales

`ExportableOutput` incorpora un proveedor UML opcional. Solo UML Clases activa el flujo de snapshot 073; los demás diagramas conservan sus rutas previas.

`ExportApplicationServices` expone el caso de uso SVG específico del snapshot y `ExportCommandHandler` mantiene el flujo anterior como fallback no UML.

### Archivos principales

- `application/export/UmlClassVisualExportSnapshot.java`
- `application/export/UmlClassVisualExportRequest.java`
- `application/export/UmlClassVisualExportPreview.java`
- `application/export/ExportUmlClassVisualSnapshotSvgUseCase.java`
- `infrastructure/svg/specialized/UmlClassVisualSnapshotSvgExporter.java`
- `presentation/dialogs/UmlClassVisualExportDialog.java`
- `presentation/umlclass/UmlClassVisualExportSnapshotBuilder.java`
- `presentation/umlclass/UmlClassSnapshotCanvasAdapter.java`
- `presentation/umlclass/UmlClassSnapshotRenderState.java`
- `presentation/umlclass/UmlClassRenderState.java`
- `presentation/shell/commands/ExportCommandHandler.java`

### Pruebas específicas

- `Tanda073VisualExportSnapshotTest`;
- `Tanda073UmlSnapshotSvgParityTest`;
- `Tanda073WysiwygExportSourceContractTest`.

Cubren:

- inmutabilidad de colecciones del snapshot;
- conservación de dos codos ortogonales y su distancia exacta;
- conservación de estilos explícitos congelados;
- ausencia de relayout oculto;
- uso del mismo snapshot en PNG y SVG;
- captura directa de `projectedRelations()` para vista activa.

### Límite deliberado frente a 074

073 no introduce todavía:

- presets Pantalla/Presentación/Impresión;
- recomendación vector-first automática;
- multipágina;
- mosaicos;
- escalado por tamaño mínimo legible de texto.

073 decide **qué realidad visual se exporta**. 074 decidirá **cómo entregar profesionalmente esa realidad cuando sus dimensiones sean gigantes**.

### Revisión anti-andamio técnico

- No se creó un segundo layout UML para exportación.
- No se reconstruye el documento completo para fingir WYSIWYG.
- PNG reutiliza el mismo kit de render mediante un estado inmutable, no una copia divergente.
- SVG consume el layout congelado y no inventa rutas nuevas.
- Los estilos, el perfil de miembros y los umbrales visuales forman parte del snapshot; la exportación no consulta tardíamente un proyecto o preferencias que pudieron cambiar.
- El proveedor especial vive solo en UML Clases y no contamina todos los diagramas.
- No se añadió un Markdown separado: 073 quedó consolidada en este roadmap vivo.

---

## Tanda 074 — Exportación profesional de diagramas gigantes

Estado: **074 aplicada**.

### Problema cerrado

La 073 garantizó que PNG y SVG exporten la misma realidad visual congelada. Quedaba un problema distinto: una realidad visual puede tener decenas de miles de píxeles y seguir siendo inútil como entrega profesional si se fuerza un raster enorme, ilegible o difícil de imprimir.

### Implementación

Se agregó una política de preflight profesional:

- `ProfessionalExportPreset`;
- `ProfessionalExportFormat`;
- `ProfessionalGiantDiagramExportPlan`;
- `ProfessionalGiantDiagramExportPlanner`.

La política no decide nuevamente qué nodos o relaciones existen. Consume el snapshot WYSIWYG de la 073 y solo decide cómo entregar esa geometría ya congelada.

### Estrategia vector-first

Para diagramas grandes o poco legibles se recomienda SVG automáticamente. PNG sigue disponible cuando el destino lo requiere, pero el plan explica el riesgo y conserva el streaming raster existente.

La recomendación SVG se activa por:

- presupuesto útil de píxeles del preset;
- ajuste automático de escala raster;
- tamaño mínimo de texto estimado;
- salida gigante que conviene como documento vectorial.

### Presets disponibles

- Pantalla.
- Presentación.
- Impresión.
- Máxima resolución.
- Personalizado.

Cada preset aporta escala base, mínimo de texto legible, tamaño útil de página y presupuesto blando de raster.

### Multipágina y mosaicos

El plan calcula de forma reproducible:

- columnas y filas de páginas;
- cantidad total de páginas;
- columnas y filas de mosaicos;
- cantidad total de tiles;
- modo raster `SINGLE_IMAGE` o `TILED_STREAMING`;
- advertencias de legibilidad y memoria.

La 074 no reemplaza un futuro exportador PDF visual multipágina completo ni la validación E2E de 076. Deja la decisión profesional materializada como contrato y preview para que las salidas gigantes no se generen a ciegas.

### Integración UI

El diálogo de exportación UML Clases muestra ahora un bloque `Plan profesional 074` junto al preview congelado de la 073. El usuario ve antes de guardar si se recomienda SVG, si habrá multipágina, si habrá mosaicos y si el texto estimado quedará legible.

### Revisión anti-andamio técnico

La 074 no introduce otro pipeline visual. No recalcula layout, no vuelve a inferir relaciones, no toca la reducción relacional 072 y no altera el snapshot 073. Solo añade una política de entrega profesional sobre la misma realidad visual ya congelada.

### Criterios de aceptación

- no generar por defecto un raster ilegible de tamaño absurdo;
- warning basado en legibilidad y no solo RAM;
- SVG recomendado cuando corresponde;
- salida multipágina reproducible;
- mosaicos reproducibles;
- integración con preview WYSIWYG.

---

## Tanda 075 — Render progresivo y virtualización de diagramas grandes

### Problema

Un repositorio dentro del alcance práctico moderado de DMS puede saturar JavaFX cuando una vista concentra muchas clases, relaciones y miembros. La 075 mejora esa experiencia, pero no convierte el producto en un visor de escala ilimitada.

### Objetivo

Renderizar prioritariamente lo que el usuario puede ver.

### Diseño

- viewport + margen de precarga;
- pool/reutilización de nodos;
- materialización diferida;
- LOD por zoom;
- prioridad de render por distancia al viewport;
- invalidación selectiva;
- colas de trabajo;
- límites de trabajo por pulse.

### Reglas

- el modelo completo permanece disponible;
- virtualizar no equivale a filtrar;
- selección fuera de viewport sigue existiendo;
- exportación completa usa pipeline específico, no depende de nodos actualmente materializados.

### Criterios de aceptación

- pan/zoom fluido en un repositorio exigente dentro del alcance práctico moderado;
- número de nodos JavaFX acotado;
- sin `No responde` por render completo síncrono;
- métricas de frame/pulse.

### Implementación aplicada en 075

#### 1. Ventana lógica y margen de precarga

`ZoomableDiagramSurface` expone `visibleWorkspaceBounds()` y notifica cambios reales de pan, zoom y tamaño de viewport. `InteractiveCanvasSurfaceView` transforma esa ventana a coordenadas semánticas del canvas y coalesce los eventos antes de pedir una nueva materialización.

La actualización de viewport usa `refreshViewportOnly()`: reutiliza el último `InteractiveCanvasModel` completo y no vuelve a consultar listas, layouts ni routing del `ViewModel`. Un pan puro cambia la ventana materializada, no reconstruye el modelo.

#### 2. Planificador independiente de JavaFX

`CanvasViewportVirtualizationPlanner` recibe:

- snapshot completo;
- viewport visible;
- zoom;
- `CanvasVirtualizationSettings`.

Produce un `CanvasVirtualizationPlan` inmutable. Los candidatos deben intersectar el viewport o su margen de precarga y se ordenan de forma determinista:

1. elementos dentro del viewport;
2. elementos en precarga;
3. menor distancia al centro visible;
4. identificador estable como desempate.

Los conectores se conservan si ambos extremos están materializados o si su ruta atraviesa la ventana de precarga. El plan limita por separado nodos y relaciones.

#### 3. LOD operativo por zoom

La 075 no duplica el semantic zoom 068. Usa tres presupuestos de materialización complementarios:

- `OVERVIEW`: presupuesto reducido;
- `BALANCED`: presupuesto intermedio;
- `DETAIL`: presupuesto ampliado y mayor precarga.

El modelo UML y su proyección semántica siguen siendo responsabilidad de 068/072. El LOD 075 decide cuántos objetos JavaFX conviene mantener vivos para el zoom actual.

#### 4. Pool y invalidación selectiva

`CanvasMaterializedNodePool` reutiliza tarjetas JavaFX entre desplazamientos del viewport. Cada entrada usa una huella de render que incluye:

- contenido semántico provisto por `CanvasNodeRenderFingerprintPort`;
- posición y tamaño;
- visibilidad;
- selección;
- conectores seleccionados que afectan feedback;
- estilo explícito.

`UmlClassCanvasAdapter` incorpora en la huella la clase completa —incluidos miembros—, nivel semántico y estado efectivo/manual de módulos. Un cambio puntual invalida esa tarjeta; un pan puro conserva instancias. El pool permanece acotado.

#### 5. Render progresivo por pulsos JavaFX

`InteractiveCanvasRenderCoordinator` usa `AnimationTimer`. Cada pulso procesa como máximo el presupuesto separado de nodos o conectores definido por `InteractiveCanvasRenderBatchPolicy`.

El orden es deliberado:

1. tarjetas priorizadas cerca del viewport;
2. relaciones priorizadas;
3. overlays y handles finales.

Una nueva secuencia invalida la sesión progresiva anterior. No quedan `runLater` encadenados materializando un diagrama obsoleto.

#### 6. Métricas observables

`CanvasRenderMetricsSnapshot` registra:

- pulsos;
- duración del último pulso;
- máximo observado;
- nodos/relaciones totales;
- nodos/relaciones materializados;
- trabajo pendiente;
- nodos reutilizados;
- LOD activo.

UML Clases muestra un resumen vivo en la barra de cobertura. Las métricas son diagnósticas y no forman parte del dominio.

#### 7. Contrato de modelo completo y exportación

Virtualizar no equivale a filtrar. `InteractiveCanvasModel` completo permanece en memoria y `materializedView(...)` conserva la selección aunque el elemento seleccionado esté fuera del viewport.

La exportación 073/074 no consume las capas JavaFX vivas: `UmlClassVisualExportSnapshotBuilder` congela su propia proyección, layout, routing y estilos. Por eso una exportación completa no depende de qué tarjetas estén materializadas durante un pan.

#### 8. Corrección de compilación detectada al iniciar 075

Se corrigió `UmlClassVisualExportSnapshotBuilder`: `ConnectorLayout.bendPoints()` devuelve `BendPoint`; el bucle de preview usaba erróneamente `DiagramPoint`. La corrección usa el tipo real sin adaptadores ni casts artificiales.

#### 9. Alcance práctico explícito del producto

DMS está orientado a repositorios de tamaño moderado. No existe un número público mágico de archivos ni una promesa de escala ilimitada. La importación comunica esta realidad sin esconderla: si una raíz deja de resultar práctica, la operación debe poder cancelarse y puede elegirse una raíz más específica.

Este contrato evita dos extremos: imponer un límite arbitrario que no representa hardware, lenguajes ni densidad semántica, y vender una capacidad infinita que el producto no pretende ofrecer.

#### 10. Correcciones de interacción posteriores a la virtualización

- los umbrales `Aviso` y `Crítico` se aplican al escribir un valor válido, al pulsar Enter y al perder foco;
- la huella de tarjetas UML incluye ambos umbrales para que el pool 075 no reutilice bordes coloreados con una configuración vieja;
- el semantic zoom conserva `DETAIL` hasta un alejamiento mayor (`DETAIL_MIN_ZOOM = 0.64`) y retrasa `OVERVIEW` (`OVERVIEW_MAX_ZOOM = 0.36`);
- la barra de estado usa desplazamiento horizontal real y mantiene a la derecha el toggle transversal `Modo concentración`;
- el modo concentración fuerza pantalla completa y oculta menú y toolbars sin depender del tipo de proyecto.

### Revisión anti-andamio técnico

La 075 no crea un segundo modelo UML, no filtra el documento, no reimplementa semantic zoom, no toca routing 072 y no hace depender exportación de nodos JavaFX vivos. El canvas común solo incorpora puertos opcionales de virtualización y huella de render; las demás familias conservan su comportamiento previo.

### Estado de cierre

**075 aplicada.** La evidencia de repositorios reales, fluidez sostenida y regresión visual completa queda deliberadamente para 076.

---

## Tanda 076 — Regresión visual end-to-end con repositorios reales

### Problema

066 protege fixtures sintéticos, pero las capturas manuales demostraron que una suite sintética puede pasar mientras el producto real se ve mal.

### Objetivo

Agregar evidencia reproducible con repositorios representativos.

### Corpus mínimo

1. Java backend representativo y suficientemente denso para estrés visual.
2. Proyecto por capas con controladores, servicios, repositorios y dominio.
3. Herencia e interfaces.
4. Paquetes anidados.
5. Relaciones cruzadas suficientes para estrés.

### Escenarios

- importar;
- esperar pipeline completo;
- zoom out;
- zoom in;
- expandir paquete;
- contraer paquete;
- cambiar vista;
- filtrar;
- refrescar código;
- exportar vista actual;
- exportar completo;
- cerrar y liberar sesión.

### Métricas

- cruces;
- longitud total de aristas;
- aspecto del lienzo;
- ocupación;
- densidad;
- aristas atravesando nodos;
- tiempo de importación;
- tiempo de layout;
- tiempo hasta primer render útil;
- pico de memoria;
- tamaño de exportación.

### Goldens

Capturas en:

- overview;
- structure;
- detail;
- paquete expandido;
- exportación WYSIWYG.

### Criterio de cierre

076 debe impedir que una futura mejora “pase tests” y vuelva a producir:

- paquetes que desaparecen sin explicación;
- megacolumnas;
- bosques de líneas;
- exportaciones visualmente distintas;
- bloqueo de UI prolongado.
