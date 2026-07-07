# Tandas 067–071 — Roadmap de interacción, zoom estable y layout UML v2

Estado: **067–071 aplicadas**.

Secuencia 067–071 cerrada. Continuidad recomendada: 072.

La secuencia es deliberada. No conviene optimizar el layout sobre una UI que se congela ni diseñar transiciones de zoom sobre un modelo visual que se recalcula destructivamente.

---

## Tanda 067 — Pipeline asíncrono de importación, layout y render con progreso real

Estado: **aplicada**.

### Problema confirmado

La entrada desde código mezclaba tres situaciones distintas:

- preview inicial ejecutado de forma síncrona desde el comando UI;
- generación UML pesada parcialmente movida a un `Task`;
- preparación de layout visible todavía disparada al cargar el workspace en JavaFX.

Eso permitía que un repositorio grande siguiera congelando el shell aunque existiera un diálogo de progreso parcial.

### Implementación aplicada

#### 1. Coordinador asíncrono dedicado

Se añadió `SourceCodeImportAsyncCoordinator` como frontera de orquestación.

Responsabilidades:

- ejecutar preview inicial fuera del JavaFX Application Thread;
- ejecutar parsing, enriquecimiento y mapeo UML en un worker dedicado;
- preparar el layout inicial antes de publicar la pestaña;
- impedir dos importaciones incompatibles simultáneas mediante `AtomicReference<Task<?>>`;
- publicar el resultado solo cuando existe un workspace coherente;
- cerrar sesión efímera si la publicación falla;
- conservar el estado anterior ante cancelación.

Se usa un `ExecutorService` de un solo worker daemon. No se crea un hilo crudo por clic.

#### 2. Progreso estructurado en ocho etapas

Se añadieron:

- `SourceCodeImportStage`;
- `SourceCodeImportProgress`;
- `SourceCodeImportProgressObserver`.

Etapas publicadas:

1. Descubriendo raíces y archivos.
2. Leyendo manifiesto.
3. Analizando código.
4. Enriqueciendo modelo neutral.
5. Construyendo UML.
6. Calculando layout.
7. Preparando proyección semántica.
8. Publicando render.

El progreso tiene fracción monótona estable para UI y una descripción humana separada.

#### 3. Diálogo transversal cancelable

Se añadió `OperationProgressDialog` en `presentation/dialogs`.

Características:

- reutiliza `DialogStyleSupport`;
- indicador circular + barra de progreso;
- etapa y detalle;
- botón Cancelar;
- `task.cancel(true)`;
- intercepta cierre mientras la tarea sigue activa;
- libera bindings al terminar.

No queda un `DialogProgress` privado incrustado dentro de `ImportCommandHandler`.

#### 4. Preparación de workspace fuera de JavaFX

Se añadieron:

- `SourceCodeUmlWorkspacePreparer`;
- `PreparedSourceCodeUmlWorkspace`.

El preparador:

- crea el `DiagramProject`;
- abre `SourceRepositorySession`;
- selecciona el perfil visual recomendado;
- ejecuta `VisualLayoutService.ensureVisualLayout(...)` en el worker;
- entrega proyecto + sesión como unidad coherente;
- cierra la sesión si layout/preparación falla.

#### 5. Cancelación cooperativa

`SourceCodeImportPhaseReporter` ahora comprueba interrupción antes de publicar fases o progreso y lanza `CancellationException`.

`VisualLayoutService` comprueba interrupción dentro de los bucles costosos de nodos y conectores. Esto evita que `cancel(true)` sea puramente cosmético durante layout.

#### 6. Apertura rápida con layout ya calculado

`VisualLayoutService.reconcilePreservingExisting(...)` dejó de calcular posiciones y contexto de routing para elementos que ya existen.

Consecuencia:

- el worker puede preparar el layout completo;
- al abrir la vista Resumen, JavaFX reutiliza posiciones existentes;
- no vuelve a ejecutar el generador para todos los nodos visibles si no falta ninguno;
- el render por lotes existente sigue siendo la fase final para superficies grandes.

#### 7. `ImportCommandHandler` vuelve a ser coordinador ligero

El handler conserva entradas públicas y compatibilidad del flujo síncrono usado por pruebas/integraciones, pero la interacción normal de usuario delega en `SourceCodeImportAsyncCoordinator`.

### Guardarraíles agregados

- `Tanda067AsyncSourceImportSourceContractTest`;
- `Tanda067SourceImportProgressTest`.

Cubren:

- executor dedicado;
- exclusión de concurrencia incompatible;
- diálogo transversal;
- layout previo a publicación;
- ausencia del hilo crudo histórico;
- cancelación por interrupción;
- ocho etapas monótonas.

### Criterios de aceptación cubiertos

- preview inicial no ejecuta análisis pesado directamente en JavaFX;
- parsing/mapeo/layout se ejecutan en worker;
- el usuario ve etapa actual;
- cancelación solicita interrupción real;
- una segunda importación incompatible se rechaza mientras hay otra activa;
- error/cancelación liberan diálogo y tarea activa;
- sesión de repositorio no queda viva si la publicación falla;
- layout inicial se prepara antes de cargar el workspace.

### No objetivo conservado

067 no cambia la semántica del zoom ni intenta mejorar la calidad UML del layout. Esas responsabilidades siguen en 068–071.

---

## Tanda 068 — Semantic zoom estable con topología persistente de paquetes

### Problema observado

Al alejarse, algunos paquetes parecen desaparecer; al acercarse reaparecen. Aunque el modelo siga presente, la experiencia se interpreta como pérdida de elementos.

### Regla principal

**Alejarse puede simplificar contenido, pero no debe borrar silenciosamente la topología contenedora.**

### Estados visuales propuestos

Para una misma identidad semántica:

1. clase detallada;
2. clase compacta;
3. grupo de clases;
4. módulo resumido.

### Contratos

- módulo existente conserva representación en todos los niveles donde sea relevante;
- agregado muestra cantidad;
- clase resumida no se contabiliza simultáneamente como visible individual;
- relaciones agregadas indican cantidad/tipo;
- cambio de zoom no altera filtros ni selección lógica;
- expansión manual tiene precedencia explícita sobre auto-colapso cuando se defina.

### Revisión del indicador de cobertura

Sustituir textos ambiguos como `120/189 clases · 120 agregadas` por métricas explícitas, por ejemplo:

- `189 en el modelo`;
- `120 incluidas por Resumen`;
- `0 individuales`;
- `120 resumidas en 38 módulos`.

### Criterios de aceptación

- ningún módulo desaparece sin explicación;
- zoom out muestra agregados estables;
- zoom in expande exactamente los agregados correspondientes;
- cobertura suma correctamente;
- test de ida y vuelta entre niveles.

### Estado de implementación — aplicada

La 068 quedó aplicada sobre la base acumulada de la 067 con los siguientes cambios:

1. **Topología de contenedores persistente.** `UmlClassModuleTopologyPolicy` reconstruye la cadena de ancestros a partir de `UmlModuleGroup.path()`. Cuando una clase visible pertenece a `catalog/api/http`, la proyección conserva también `catalog` y `catalog/api` si existen como módulos del documento. No se incorporan ramas hermanas no relacionadas y se conserva el orden estable del documento.
2. **Cierre de la pérdida de ancestros por filtros.** `UmlClassDiagramFilterEngine` ya no limita módulos a los que poseen clases directas; usa las clases filtradas como semillas y retiene sus contenedores ancestro. El zoom deja de depender de que un package padre tenga una clase directa para seguir representado.
3. **Precedencia explícita de expansión manual.** El overload nuevo de `UmlClassMultiLevelProjectionPolicy.project(...)` recibe `manuallyExpandedModuleIds`. En `OVERVIEW`, esos IDs quedan fuera del auto-colapso. Un colapso manual persistido conserva prioridad; al expandirlo desde overview se retira primero ese colapso y luego se aplica el override efímero.
4. **Expansión global coherente.** `expandAllModules()` en overview crea overrides de expansión para los módulos visibles y limpia los grupos contraídos persistidos; `collapseAllVisibleModules()` limpia los overrides antes de contraer.
5. **Selección lógica preservada.** Al cambiar zoom, una clase seleccionada que temporalmente deja de materializarse como caja se recupera desde el documento semántico y reaparece seleccionable al volver a un nivel individual. No se mutan búsqueda, vista ni filtros por un cambio de nivel.
6. **Cobertura no ambigua.** La barra deja atrás formatos como `120/189 clases · 120 agregadas` y separa: clases del modelo, incluidas por la vista, tras filtros cuando aplica, cajas individuales y clases resumidas en módulos. Ejemplo: `189 en modelo · 120 incluidas por Resumen · 0 individuales · 120 resumidas en 38 módulos`.
7. **Conteos de contenedor conscientes de descendientes.** Un package padre puede mostrar cuántas clases quedan bajo su rama completa, aunque no posea clases directas. La métrica de cobertura de módulos resumidores, en cambio, cuenta solo módulos que agregan clases directas para no duplicar una misma clase por cada ancestro.
8. **Etiquetado de estado.** Un módulo auto-contraído indica `resumen por zoom`; uno abierto mediante override en overview indica `expandido manualmente`; un colapso persistido indica `contraído`.

### Archivos principales

- `application/visual/UmlClassModuleTopologyPolicy.java`
- `application/visual/UmlClassMultiLevelProjectionPolicy.java`
- `application/visual/UmlClassModuleContainerPolicy.java`
- `presentation/umlclass/UmlClassDiagramFilterEngine.java`
- `presentation/umlclass/UmlClassMultiLevelState.java`
- `presentation/umlclass/UmlClassViewCoveragePolicy.java`
- `presentation/umlclass/UmlClassViewCoverageSnapshot.java`
- `presentation/umlclass/UmlClassDiagramCenter.java`
- `presentation/umlclass/UmlClassRenderKit.java`

### Pruebas específicas

- `Tanda068StableSemanticZoomTopologyTest`
- `Tanda068PersistentModuleTopologyTest`
- `Tanda068StableSemanticZoomSourceContractTest`

### Límite deliberado

La 068 estabiliza **qué** representación existe y cómo se explica. No persiste todavía posiciones distintas por nivel ni anima transiciones entre agregado y clases. Esa responsabilidad permanece íntegramente en la 069.

---

## Tanda 069 — Modelo visual persistente por nivel y transiciones sin relayout destructivo

Estado: **aplicada**.

### Problema confirmado

La 068 estabilizó la topología y la cobertura, pero el cambio de nivel semántico todavía podía romper el contexto espacial del usuario por dos razones:

- una representación compacta y una detallada no compartían memoria explícita de geometría por nivel;
- una clase que reaparecía después de estar resumida dentro de un módulo no tenía un origen visual estable para la transición.

El layout persistido del proyecto ya era estable, pero faltaba una capa efímera que recordara cómo se había materializado cada nivel y que evitara convertir cada cruce de umbral en una recomposición visual abrupta.

### Implementación aplicada

#### 1. Memoria efímera por nivel semántico

Se añadió `UmlClassSemanticLayoutMemory`.

Mantiene caches independientes para:

- `DETAIL`;
- `STRUCTURE`;
- `OVERVIEW`.

La clave de cada entrada es el `DiagramElementId` estable ya usado por el layout UML (`uml-module:*` y `uml-class:*`). No se introducen IDs aleatorios ni proxies sin trazabilidad.

La memoria es deliberadamente de presentación: no modifica el `.dms`, no reemplaza `DiagramLayout` y no duplica la autoridad del layout persistido.

#### 2. Anclas persistentes de módulo

Cuando un módulo se representa contraído:

- conserva el centro geométrico del contenedor base;
- reduce su huella alrededor de ese centro;
- evita el desplazamiento artificial hacia la esquina superior izquierda que producía una reducción puramente por tamaño.

Esto hace que la expansión posterior tenga un origen espacial reconocible.

#### 3. Expansión desde el agregado

Cuando una clase aparece en el nuevo nivel y no existe una geometría previa de esa clase en el nivel anterior:

- se toma como origen el módulo contenedor;
- la clase nace visualmente desde el centro del agregado;
- converge hacia su layout objetivo persistido.

Así, una clase resumida no reaparece de forma desconectada en otra zona del lienzo.

#### 4. Transición interpolada sin relayout global

`UmlClassDiagramCenter` incorpora un `AnimationTimer` de vida corta.

Durante la transición:

- solo solicita repintados del canvas;
- consulta geometrías interpoladas;
- no vuelve a ejecutar `refreshLists()`;
- no llama `reorganizeLayout()`;
- no regenera el layout global por frame.

La duración objetivo es breve y efímera; al terminar, el timer se detiene solo.

#### 5. Invalidación selectiva

La memoria observa el layout base real.

Si cambia la geometría de un elemento:

- se invalidan únicamente las entradas de ese `DiagramElementId` en los niveles semánticos;
- los demás elementos conservan su memoria espacial.

Los movimientos manuales de clase y módulo invalidan explícitamente sus entradas afectadas. Un movimiento de módulo invalida también las clases contenidas porque el coordinador mueve ese conjunto como unidad.

#### 6. Preservación ante cambios de modelo

`retainSemanticIds(...)` conserva memoria para IDs que siguen existiendo y elimina solo:

- módulos borrados;
- clases borradas.

Los filtros y cambios de vista no limpian indiscriminadamente la memoria, por lo que un elemento puede volver a una vista y recuperar una zona previsible.

#### 7. Compatibilidad con 059

La tanda no sustituye la reconciliación semántica del refresco manual.

El principio queda así:

- 059 conserva y reconcilia el layout persistido;
- 069 observa ese layout base;
- si la geometría reconciliada cambia, invalida solo el elemento afectado;
- si el ID semántico sobrevive, no se pierde identidad.

### Pruebas añadidas

- `Tanda069PersistentSemanticLayoutMemoryTest`
- `Tanda069PersistentSemanticLayoutSourceContractTest`

Cubren:

- ida y vuelta entre niveles con retorno a geometría previsible;
- expansión de clase desde ancla de módulo;
- invalidación selectiva por cambio del layout base;
- cambio manual expandido/contraído dentro del mismo nivel;
- wiring del timer de transición sin relayout destructivo.

### Criterios de aceptación alcanzados

- zoom out/in conserva zonas previsibles;
- clases agregadas reaparecen desde su módulo;
- no hay layout global por frame de transición;
- posiciones manuales actualizan solo la memoria afectada;
- filtros no destruyen la memoria de elementos todavía existentes;
- selección sigue usando los IDs semánticos existentes y el mecanismo previo de preservación.

---

## Tanda 070 — Layout UML profesional v2 orientado realmente a clases

Estado: **aplicada**.

### Problema observado

El layout actual evita parte de los solapamientos y mejora aspecto global, pero la captura real sigue pareciendo una malla de nodos y líneas, no un diagrama UML de clases legible.

### Objetivo

Construir el layout desde semántica UML, no desde un grafo genérico con packing posterior.

### Fases propuestas

#### 1. Segmentación semántica

Clasificar nodos por:

- entidad/dominio;
- servicio;
- repositorio;
- controlador;
- DTO/command/query;
- mapper;
- infraestructura;
- interfaz;
- clase base.

La clasificación puede usar metadata disponible; nunca debe falsear certeza.

#### 2. Esqueleto estructural

Prioridad:

1. herencia;
2. realización;
3. composición/agregación fuerte;
4. asociación;
5. dependencia.

#### 3. Layout local por package

- árboles de generalización;
- interfaces próximas a implementaciones;
- servicios próximos a contratos y repositorios relevantes;
- evitar filas arbitrarias por ID.

#### 4. Layout global

- módulos por dependencias estructurales;
- límites de aspecto;
- packing compacto;
- separación uniforme;
- preservación de fronteras.

### Implementación aplicada

#### 1. Clasificación semántica conservadora

Se añadieron `UmlClassSemanticRole` y `UmlClassSemanticRoleClassifier`.

La clasificación:

- prioriza `UmlClassKind` cuando el modelo ya expresa controller, service, repository, DTO, interface o componente;
- usa sufijos y segmentos de package solo como evidencia secundaria;
- reconoce controller, application/service, DTO, mapper, dominio, repository e infraestructura;
- devuelve `UNKNOWN` cuando la evidencia no es suficiente;
- no modifica el dominio ni escribe una supuesta arquitectura en el modelo importado.

#### 2. Selección explícita de columna vertebral UML

`UmlClassProfessionalRelationPolicy` dejó de limitarse a herencia/implementación y ahora selecciona el tier más fuerte disponible:

1. `HIERARCHY`: herencia e implementación;
2. `OWNERSHIP`: composición y agregación;
3. `ASSOCIATION`;
4. `DEPENDENCY` solo como fallback;
5. `NONE` cuando no existe relación utilizable.

Esto evita que una dependencia secundaria desplace una jerarquía o composición ya conocida.

#### 3. Layout local profesional por componente/package

Se añadió `UmlClassProfessionalLocalLayoutPolicy` y se integró en `UmlClassSubgraphPackingPolicy`.

Comportamiento:

- el esqueleto fuerte genera los niveles principales;
- participantes secundarios conocidos se organizan por familia semántica;
- nodos sin evidencia conservan tratamiento neutral;
- clases desconectadas del mismo package se empaquetan por familia técnica y no por ID arbitrario;
- ninguna clase puede perderse aunque las relaciones o metadata sean parciales.

Compatibilidad preservada:

- cadenas puras de dependencia siguen produciendo lectura vertical sucesiva;
- la regresión 063 donde `utility` no debe deformar la herencia mantiene su nivel lateral;
- packages conectados solo por dependencias transversales continúan separados.

#### 4. Packing consciente de package y familia

Los drafts de componente conservan:

- `packageKey`;
- rango semántico mínimo;
- tamaño real.

El packing conserva altura decreciente como criterio primario para mantener el aspecto equilibrado validado en 055/066. A igualdad de footprint, package/familia sustituyen el antiguo desempate arbitrario por ID. Además, una shelf ya creada no puede crecer en altura, evitando solapamientos tardíos.

#### 5. Orden global de módulos por estructura fuerte

`UmlClassModuleGroupingPolicy` usa `moduleOrderingRelations(...)`:

- si existen relaciones no débiles, las dependencias simples no gobiernan el orden global;
- si el documento solo contiene dependencias, se conserva el fallback previo para no perder lectura.

#### 6. Orden de clases unificado

`UmlClassNodeOrderingPolicy` reutiliza el clasificador semántico 070 en vez de mantener una heurística paralela. Así el orden de referencias y el packing local comparten el mismo vocabulario visual.

### Pruebas añadidas

- `Tanda070ProfessionalUmlV2LayoutTest`;
- `Tanda070ProfessionalUmlV2LayoutSourceContractTest`.

Cubren:

- evidencia explícita frente a `UNKNOWN`;
- prioridad de herencia sobre dependencia;
- jerarquía estable con familias secundarias;
- orden semántico de clases desconectadas;
- wiring real del layout local y del orden estructural de módulos.

### Validación focalizada realizada

- compilación Java 21 del núcleo 070 y sus dependencias: PASS;
- smoke de clasificación, selección de backbone y jerarquía: PASS;
- smoke de regresión 053/063: PASS;
- separación de packages por dependencias transversales: PASS;
- cadena pura de dependencias en niveles sucesivos: PASS;
- orden aislado controller → service → repository: PASS;
- escala 100/250/500 clases sin solapamiento y con aspecto dentro del contrato 066: PASS.

### Criterios de aceptación alcanzados

- jerarquías y realizaciones dominan el esqueleto;
- composición/agregación preceden asociaciones y dependencias;
- dependencias débiles dejan de dominar cuando existe estructura más fuerte;
- clases con metadata suficiente se agrupan por familias legibles;
- metadata incierta permanece neutral;
- packages siguen siendo fronteras locales explícitas;
- el pipeline deja preparado el orden de capas para la minimización global de cruces de la 071.

### Deuda deliberadamente no absorbida

La 070 no intenta cerrar la asignación de puertos ni la minimización global de cruces entre módulos. Esas responsabilidades permanecen en la 071 para evitar mezclar:

- semántica y esqueleto de clases;
- optimización global de aristas y congestión.

---

## Tanda 071 — Minimización global de cruces y asignación inteligente de puertos

Estado: **aplicada**.

### Problema confirmado

La 070 dejó un layout semántico y profesionalmente ordenado, pero un orden local correcto no garantiza una lectura global limpia. En repositorios reales persistían:

- cruces entre relaciones de capas distintas;
- haces densos saliendo del mismo lado de una clase;
- jerarquías conectadas por lados geométricamente incoherentes;
- puertos `AUTO` que delegaban demasiado tarde una decisión que debe tomarse antes del routing;
- rutas ortogonales obligadas a corregir una mala elección de entrada/salida.

La responsabilidad se fijó deliberadamente entre el layout semántico 070 y el routing avanzado 072:

`layout semántico -> orden global -> asignación de puertos -> routing geométrico`.

### Implementación aplicada

#### 1. Optimización global de cruces sin cambiar capas semánticas

Se añadieron:

- `UmlClassGlobalCrossingMinimizationPolicy`;
- `UmlClassCrossingOptimizationPlan`.

La política recibe las capas ya construidas por 070 y **no mueve clases entre capas**. En la arquitectura actual se ejecuta sobre cada subgrafo estratificado que materializa el packing profesional; dentro de ese subgrafo el coste se evalúa globalmente sobre todos sus pares de capas. No reordena contenedores/módulos completos. Solo optimiza el orden interno mediante:

- barridos top-down;
- barridos bottom-up;
- barycenter ponderado;
- mediana ponderada;
- mezcla determinista de ambos criterios;
- transposición local de vecinos;
- conservación del mejor estado observado.

La función objetivo minimiza primero el número bruto de cruces y usa el coste semántico ponderado como desempate estable. Los cruces se ponderan según semántica UML:

1. herencia;
2. implementación;
3. composición;
4. agregación;
5. asociación;
6. dependencia.

El conteo de inversiones usa árboles Fenwick para evitar comparar cada par de aristas: el coste de evaluación por par de capas es aproximadamente `O(E log V)`.

El resultado registra automáticamente:

- cruces antes;
- cruces después;
- coste ponderado antes;
- coste ponderado después.

`UmlClassProfessionalLocalLayoutPolicy` ejecuta esta fase después de construir las capas semánticas/profesionales. Así, 071 mejora 070 sin reemplazarla.

#### 2. Metadata semántica mínima para decisiones geométricas

`VisualConnectorReference` conserva compatibilidad con su constructor histórico de tres argumentos y añade `semanticKind` opcional.

`VisualLayoutSpecificationFactory` publica `relation.kind().name()` únicamente para relaciones UML Clases. La semántica no se infiere desde el ID visual.

#### 3. Asignación inteligente y global de puertos N/S/E/O

Se añadieron:

- `UmlClassPortAssignmentPolicy`;
- `UmlClassPortAssignment`.

Para cada relación UML se evalúan combinaciones explícitas entre:

- norte (`TOP`);
- sur (`BOTTOM`);
- este (`RIGHT`);
- oeste (`LEFT`).

La función de coste considera:

- distancia Manhattan;
- lado naturalmente orientado hacia el otro nodo;
- semántica UML;
- congestión acumulada por nodo y lado;
- obstáculos inmediatos al salir o entrar;
- dos doglegs ortogonales mínimos como aproximación de atravesamiento;
- vecinos inmediatos;
- retroceso contra la orientación jerárquica.

Las relaciones estructurales fuertes se procesan antes que las débiles. La asignación es determinista y global para el lote de conectores visible.

#### 4. Jerarquía con orientación de puertos coherente

Herencia e implementación reciben una penalización específica si contradicen la dirección vertical real del layout.

Ejemplo esperado cuando la superclase está arriba:

- subclase sale por `TOP`;
- superclase recibe por `BOTTOM`.

No se fuerza una orientación abstracta ignorando la geometría existente: la regla lee la posición real de ambos nodos.

#### 5. Routing consume puertos explícitos

`UmlClassOrthogonalRoutingService` ya no envía siempre `AnchorSide.AUTO` al motor ortogonal.

Ahora:

1. prepara índices de nodos y obstáculos;
2. calcula asignaciones globales de puertos para el lote;
3. conserva las decisiones en `UmlClassRoutingContext`;
4. entrega los lados explícitos al `OrthogonalDiagramRoutingEngine`;
5. persiste esos lados en `ConnectorLayout`.

`VisualLayoutService` prepara el contexto con el lote completo de conectores tanto en regeneración como al crear conectores faltantes. Un conector aislado conserva fallback compatible.

### Archivos principales

- `application/visual/UmlClassGlobalCrossingMinimizationPolicy.java`
- `application/visual/UmlClassCrossingOptimizationPlan.java`
- `application/visual/UmlClassProfessionalLocalLayoutPolicy.java`
- `application/visual/UmlClassPortAssignmentPolicy.java`
- `application/visual/UmlClassPortAssignment.java`
- `application/visual/UmlClassRoutingContext.java`
- `application/visual/UmlClassOrthogonalRoutingService.java`
- `application/visual/VisualConnectorReference.java`
- `application/visual/VisualLayoutSpecificationFactory.java`
- `application/visual/VisualLayoutService.java`

### Pruebas específicas

- `Tanda071GlobalCrossingMinimizationTest`;
- `Tanda071IntelligentPortAssignmentTest`;
- `Tanda071CrossingPortsSourceContractTest`.

Cubren:

- reducción medible de un cruce conocido;
- garantía de no devolver un coste ponderado peor;
- conservación de membresía por capas;
- puertos verticales coherentes para herencia;
- reacción ante obstáculo inmediato;
- persistencia de anclas explícitas distintas de `AUTO`;
- wiring de metadata semántica, optimizador, puertos y roadmap.

### Corrección adicional de compilación de tests

Durante el cierre de 071 se corrigieron literales de rutas Windows que contenían barras inversas sin escapar en:

- `Tanda014UxRegressionSourceTest`;
- `Tanda39MsiPackagingSourceTest`.

Las rutas ahora usan `\\` dentro del literal Java para representar una barra inversa real y dejan de producir `illegal escape character` durante `testCompile`.

### Límite deliberado frente a 072

071 **no** implementa todavía:

- trunks compartidos;
- separación avanzada de segmentos paralelos;
- canales alrededor de contenedores;
- agregación de relaciones por nivel semántico;
- reducción de ruido relacional en overview.

Esas responsabilidades permanecen en 072. La 071 decide orden y puertos; la 072 decidirá el routing relacional avanzado y la política de materialización de relaciones.

### Criterios de aceptación cubiertos

- reducción medible de cruces en un caso cruzado;
- comparación automática antes/después;
- ninguna optimización aceptada empeora el coste ponderado;
- herencia mantiene orientación de puertos coherente;
- congestión y obstáculos participan explícitamente en la función de coste;
- puertos quedan persistidos en el layout generado;
- compatibilidad con constructores históricos de conectores;
- frontera 071/072 documentada y sin solapamiento de responsabilidades.


### Revalidación posterior con suite Maven completa

La primera ejecución completa en Windows después de integrar 071 compiló producción y tests, pero expuso cinco fallos de contrato y dos errores documentales adicionales. Se corrigieron sin maquillar producción para satisfacer búsquedas textuales frágiles:

- `ApplicationServicesFamilyFacadeSourceTest`: el guardarraíl ahora normaliza whitespace antes de comprobar rutas de familias; la producción ya usaba `importServices()` correctamente y el fallo era sensible a un salto de línea de formato.
- `Tanda055ScalabilitySourceContractTest`: se actualizó al contexto de routing por lote introducido en 071 (`prepare(nodes, references)`), manteniendo la comprobación de reutilización del contexto.
- `Tanda067AsyncSourceImportSourceContractTest`: `VisualLayoutService` recupera un hook explícito `checkInterrupted()` que delega en `VisualLayoutCancellation`; además, las fases pesadas nuevas de cruces y puertos comprueban cancelación cooperativa.
- `CanonicalTandaDocumentationSourceTest` y `LivingDocumentationCleanupSourceTest`: la documentación detallada de 071 se consolidó dentro de este roadmap vivo y se eliminó el Markdown redundante, devolviendo la superficie a 260 archivos.
- `LogicalBusinessContextualHelpSourceTest` y `LogicalBusinessScopeLanguageSourceTest`: dejaron de depender de un log histórico de Tanda 015 ya eliminado por la política documental; ahora validan los contratos vivos `docs/arquitectura/16_levantamiento_logico_negocio.md` y `docs/tecnico/CONTRATO_MARKDOWN_LEVANTAMIENTO_LOGICO.md`.

Validación dirigida posterior: 29 pruebas ejecutadas, 29 correctas, incluyendo los siete casos que aparecían en rojo y las pruebas funcionales específicas de 071.

### Revisión anti-andamio posterior a la corrección

- No se restauró documentación histórica eliminada solo para satisfacer tests antiguos.
- No se reintrodujo un overload o una llamada artificial de routing únicamente para hacer coincidir una cadena.
- No se reformateó producción para complacer un test sensible a whitespace.
- La cancelación se reforzó en las fases realmente costosas añadidas por 071.
- La documentación detallada permanece consolidada en la única carpeta viva de tandas.
