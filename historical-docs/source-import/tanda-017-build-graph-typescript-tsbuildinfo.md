# Tanda 017 — Build graph TypeScript: `.tsbuildinfo`, estado incremental y freshness avanzada

## Objetivo

Complementar la heurística temporal de la Tanda 016 con evidencia del build incremental real de TypeScript.

Un timestamp puede mentir por operaciones comunes como:

- `touch` sobre un source sin cambiar contenido;
- copia/restauración de archivos conservando fechas;
- checkout, sincronización o tooling que altera `mtime`;
- declaration outputs existentes después de cambios de source cuyo timestamp no refleja el estado lógico del build.

La Tanda 017 usa `.tsbuildinfo` cuando existe y es confiable, pero conserva fallback conservador a timestamps.

## Principio de decisión

Para cada referencia TypeScript con declaration mapping conocido:

1. localizar el `.tsbuildinfo` mediante las opciones reales del proyecto;
2. validar tamaño y formato;
3. opcionalmente exigir coincidencia exacta entre versión TypeScript del build info y runtime Compiler API;
4. buscar el source dentro de `fileNames` / `fileInfos`;
5. calcular el hash actual con `ts.sys.createHash`;
6. comparar contra la versión almacenada en el build incremental.

Resultados de source:

- `CURRENT`: el hash actual coincide con el registrado;
- `CHANGED`: el source cambió desde el estado incremental registrado;
- `UNTRACKED`: el build info no contiene ese source;
- `UNKNOWN`: no existe evidencia utilizable.

## Freshness efectiva

La precedencia en `AUTO` es:

```text
.tsbuildinfo utilizable + source CURRENT  -> FRESH
.tsbuildinfo utilizable + source CHANGED  -> STALE
sin evidencia incremental concluyente    -> timestamp fallback
```

Esto resuelve dos falsos diagnósticos importantes:

### Falso stale por timestamp

Si el source fue tocado pero su contenido sigue coincidiendo con el hash del último build incremental, DMS no marca automáticamente el `.d.ts` como stale.

### Falso fresh por timestamp

Si el source cambió respecto al hash registrado, DMS puede marcar el output como stale aunque el `.d.ts` tenga un timestamp más nuevo.

## Compatibilidad de formato

El lector soporta conservadoramente:

- formato actual con `fileNames`, `fileInfos`, `version`;
- variante histórica con esos campos dentro de `program`.

No se intenta interpretar un formato desconocido. En ese caso el build info queda como evidencia no utilizable y se activa fallback.

## Version awareness

Por defecto:

```text
requireCompilerVersionMatch = true
```

Si el `.tsbuildinfo` fue generado por otra versión de TypeScript, DMS no supone que el formato o los hashes son equivalentes. Emite warning accionable y vuelve a evidencia fallback.

## Límites

Nueva configuración neutral:

- `TypeScriptIncrementalBuildGraphSettings`

Defaults:

```text
enabled = true
maxBuildInfoBytes = 16 MiB
requireCompilerVersionMatch = true
```

Rango permitido para build info:

```text
1 KiB .. 64 MiB
```

Overrides operativos:

```text
dms.typescript.buildGraph.enabled
DMS_TYPESCRIPT_BUILD_GRAPH_ENABLED

dms.typescript.buildGraph.maxBuildInfoBytes
DMS_TYPESCRIPT_BUILD_GRAPH_MAX_BUILD_INFO_BYTES

dms.typescript.buildGraph.requireCompilerVersionMatch
DMS_TYPESCRIPT_BUILD_GRAPH_REQUIRE_COMPILER_VERSION_MATCH
```

## Metadata auditable

Se agregaron claves neutrales:

```text
typescriptBuildGraphMode
typescriptTsBuildInfoPaths
typescriptTsBuildInfoCount
typescriptUsableTsBuildInfoCount
typescriptCurrentBuildInfoSourceCount
typescriptChangedBuildInfoSourceCount
typescriptUnknownBuildInfoSourceCount
typescriptFreshnessEvidenceMode
```

Modos de build graph:

- `DISABLED`
- `NONE`
- `INCREMENTAL`
- `PARTIAL`
- `UNUSABLE`

Modos de evidencia de freshness:

- `NONE`
- `TSBUILDINFO`
- `TIMESTAMP`
- `MIXED`

## Warnings

Solo se agregan warnings cuando la evidencia incremental existente no puede utilizarse de forma segura, por ejemplo:

- versión TypeScript incompatible;
- JSON inválido;
- formato no reconocido;
- archivo por encima del límite configurado.

La ausencia normal de `.tsbuildinfo` no contamina la UX.

No se añade información pasiva a la barra de estado.

## Tests

Nuevos tests:

- `TypeScriptIncrementalBuildGraphIntegrationTest`
  - source cambiado detectado por hash aunque timestamps sugieran output fresh;
  - source actual detectado por hash aunque timestamps sugieran stale;
  - mismatch de versión con fallback temporal y warning;
  - build graph deshabilitado sin fingir evidencia incremental.
- `TypeScriptIncrementalBuildGraphSettingsTest`
  - defaults seguros;
  - límites inválidos rechazados.

Además se ejecutó un smoke real generando `.tsbuildinfo` con TypeScript 5.8.3 y comprobando que DMS consumiera el estado incremental generado por `tsc -b`.
