# Tandas 056–060 — Código fuente, vistas multinivel, sesión de repositorio y refresco

Estado global: **implementado, con correcciones posteriores de integración y snapshots**.

Este documento consolida el bloque 056–060 porque las cinco tandas forman una cadena funcional: importar código, proyectarlo en UML a distintos niveles, conservar el modelo neutral en memoria, refrescarlo manualmente y después hacerlo incremental.

---

## Tanda 056 — Vista multinivel, colapso de módulos y semantic zoom

### Problema

El UML importado desde código se renderizaba con una única representación efectiva. En repositorios medianos o grandes, el usuario podía alejarse geométricamente, pero la densidad semántica seguía siendo excesiva. También faltaba una política explícita para colapsar módulos sin destruir el modelo.

### Objetivo

Introducir una proyección multinivel determinista que permita representar el mismo documento UML como:

- `OVERVIEW`: visión global;
- `STRUCTURE`: estructura intermedia;
- `DETAIL`: detalle de clases.

### Componentes principales

- `UmlClassSemanticZoomLevel`
- `UmlClassSemanticZoomPolicy`
- `UmlClassMultiLevelProjection`
- `UmlClassMultiLevelProjectionPolicy`
- `UmlClassMultiLevelState`

### Contratos

1. El zoom geométrico se traduce a nivel semántico mediante umbrales deterministas.
2. Los datos de dominio no se eliminan por cambiar de nivel.
3. El colapso de módulos se expresa como estado efectivo de proyección.
4. Las relaciones proyectadas conservan procedencia suficiente para reconstruir significado.

### Umbrales vigentes

`UmlClassSemanticZoomPolicy` define:

- `OVERVIEW_MAX_ZOOM = 0.36`
- `DETAIL_MIN_ZOOM = 0.64`

Entre ambos valores se usa `STRUCTURE`.

### Pruebas

- `Tanda056MultiLevelProjectionTest`
- `Tanda056MultiLevelSourceContractTest`
- `Tanda056SemanticZoomPolicyTest`

### Deuda observada después

La implementación resolvió la existencia de niveles semánticos, pero la inspección manual posterior reveló que al alejarse algunos paquetes parecían desaparecer. Esa deuda no invalida 056; indica que el cambio de representación necesitaba transparencia y estabilidad espacial adicionales, abordadas parcialmente en 062 y planificadas de forma más fuerte en 068–069.

---

## Tanda 057 — Indicadores configurables de tamaño físico de archivo fuente

### Problema

Un diagrama importado podía contener clases asociadas a archivos fuente extremadamente grandes sin ninguna señal visual. Era necesario alertar sin confundir tamaño físico con complejidad ciclomática.

### Decisión semántica

La métrica es **número físico de líneas del archivo fuente**, no complejidad.

### Flujo implementado

1. El parser ejecuta `ParsedCodeSourceMetricsEnricher`.
2. Se calcula `countPhysicalLines`.
3. La métrica se conserva en metadata neutral mediante `SOURCE_PHYSICAL_LINE_COUNT`.
4. `SourceCodeToUmlClassDiagramMapper` propaga la información al UML.
5. El render aplica clases CSS discretas.
6. La toolbar expone umbrales configurables.

### Valores por defecto

- Aviso: `500`
- Crítico: `800`

### Persistencia

`UmlClassSourceSizeIndicatorSettings` utiliza `java.util.prefs.Preferences`.

### Presentación

- aviso: borde ámbar oscuro;
- crítico: borde rojo oscuro;
- sin relleno de fondo agresivo;
- tooltip con contexto;
- etiquetas `Aviso` y `Crítico` en negro, ajuste consolidado posteriormente en 061.

### Componentes y pruebas

- `ParsedCodeSourceMetricsEnricher`
- `ParsedCodeMetadataKeys`
- `UmlClassSourceSizeIndicatorSettings`
- `UmlClassRenderKit`
- `Tanda057SourceSizeIndicatorSourceContractTest`

### Corrección de integración

Después de la primera entrega se corrigieron imports faltantes en `UmlClassDiagramViewModel` (`LinkedHashSet` y `UmlClassDiagramViewKind`).

---

## Tanda 058 — Sesión efímera de repositorio y modelo neutral residente en memoria

### Problema

La importación detallada ya producía `SourceCodeParseOutcome` con `ParsedCodeProject`, pero el flujo normal terminaba abriendo el UML y descartando el resultado pesado del parsing. Eso obligaba a reconsiderar disco y parsing para operaciones posteriores.

### Objetivo

Mantener una sesión efímera asociada al ciclo de vida real de la pestaña/proyecto importado.

### Componente central

`SourceRepositorySession`

### Responsabilidades

- conservar `SourceCodeImportRequest`;
- identificar el repositorio mediante `SourceRepositoryIdentity`;
- retener `SourceCodeParseOutcome`;
- exponer `ParsedCodeProject` neutral residente;
- exponer raíces y archivos detectados;
- exponer manifiesto de workspace;
- sustituir atómicamente el outcome tras refresco;
- liberar la referencia pesada en `close()`.

### Invariante de memoria

Cerrar la pestaña debe cerrar la sesión y soltar el modelo neutral. La sesión no es persistencia; es estado temporal de trabajo.

### Integración

La tanda conectó la sesión al ciclo de vida del shell/proyecto, evitando inventar un segundo sistema de pestañas.

### Pruebas

- `Tanda058ParseOutcomeScanRetentionTest`
- `Tanda058RepositorySessionSourceContractTest`
- `Tanda058SourceRepositorySessionLifecycleTest`
- `SourceRepositorySessionTest`

---

## Tanda 059 — Refresco manual desde código, diff semántico y actualización preservando layout

### Problema

Una vez importado un repositorio, el usuario necesitaba releer explícitamente el código y actualizar el UML sin perder posiciones manuales.

### Caso de uso

`RefreshSourceRepositoryFromCodeUseCase`

### Flujo

1. Validar proyecto UML activo y sesión abierta.
2. Leer manifiesto previo de la sesión.
3. Regenerar desde el request original.
4. Comparar workspace previo y actual.
5. Calcular diff UML semántico con `SourceCodeUmlSemanticDiffer`.
6. Si hay cambios, sustituir el documento UML.
7. Reconciliar layout mediante `VisualLayoutService`, preservando IDs existentes.
8. Actualizar la sesión con el nuevo `SourceCodeParseOutcome`.
9. Devolver resultado de refresco y cambios detectados.

### Decisión crítica

No usar regeneración destructiva de layout como camino normal. `VisualLayoutService.reconcile()` conserva posiciones existentes por IDs estables y genera únicamente elementos nuevos.

### Identidad

La preservación depende de IDs semánticos estables producidos por el mapper, basados en raíz y nombre cualificado cuando corresponde.

### Pruebas

- `RefreshSourceRepositoryFromCodeUseCaseTest`
- `SourceCodeUmlSemanticDifferTest`
- `Tanda059ManualRefreshSourceContractTest`

---

## Tanda 060 — Refresco incremental por archivos modificados, manifiesto y caché selectiva

### Problema

La caché previa de 047 era principalmente por partición. Un cambio pequeño en un archivo Java podía invalidar una partición Java completa. Faltaba un manifiesto vivo del workspace y una estrategia segura por archivo.

### Componentes

- `SourceWorkspaceManifest`
- `SourceWorkspaceManifestDiffer`
- `SourceWorkspaceChangeSet`
- `Sha256SourceWorkspaceManifestFactory`
- `SourceCodeIncrementalParseCachePort`
- `InMemorySourceCodeIncrementalParseCache`

### Clasificación de cambios

El diff distingue:

- añadidos;
- modificados;
- eliminados;
- sin cambios.

### Fingerprint

Se utiliza SHA-256 para el manifiesto de archivos.

### Política de reutilización

- reutilización fina por archivo cuando el backend puede aislar el análisis de forma segura;
- fallback por partición para parsers dependientes de contexto global;
- eliminación de entradas cacheadas correspondientes a archivos borrados;
- compatibilidad con el mecanismo 047 en lugar de reemplazo ciego.

### Integración 058–060

La sesión residente aporta outcome y manifiesto previos; el refresco compara; el pipeline incremental decide reutilización; la sesión se actualiza únicamente después de un resultado válido.

### Pruebas

- `SourceWorkspaceManifestDifferTest`
- `Tanda060IncrementalRefreshSourceContractTest`
- `Tanda060SelectiveFileCacheTest`

---

## Tanda 060-C — Cierre técnico y estabilización de snapshots

### Motivo

La incorporación de `sourcePhysicalLineCount` alteró snapshots golden legítimamente. Varias correcciones posteriores expusieron también diferencias de salto de línea y caracteres dañados durante reconstrucciones manuales.

### Principio aplicado

Los snapshots se actualizan solo cuando el cambio semántico es intencional. No se deben editar a ojo desde salida de consola que pueda degradar caracteres Unicode.

### Correcciones acumuladas

- cierre de violaciones de tamaño de clases;
- restauración de orden de publicación de memoria y coste visual;
- preservación del contrato de tooltip de metadata completa;
- actualización del snapshot neutral por nueva metadata;
- corrección de newline final;
- corrección de carácter Unicode de relación;
- actualización del snapshot UML correspondiente.

### Resultado

060 se considera funcionalmente cerrada, aunque la validación posterior de 061–066 reveló deudas nuevas en UX, zoom, layout y exportación que pertenecen a otro bloque de trabajo.
