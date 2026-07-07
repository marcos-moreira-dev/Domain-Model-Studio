# Tanda 018 — Invalidación incremental transitiva TypeScript: `referencedMap`, firmas y affected files

## Objetivo

La Tanda 017 podía responder una pregunta local:

> ¿Este source cambió respecto al último estado incremental conocido?

Eso todavía no basta para un proyecto TypeScript real. Un cambio en `a.ts` puede afectar a `b.ts`, y a su vez a `c.ts`, aunque `b.ts` y `c.ts` no hayan cambiado físicamente. La Tanda 018 agrega una segunda capa de evidencia:

1. comparar la **firma pública de declaración** del source cambiado;
2. leer el grafo `referencedMap` del `.tsbuildinfo`;
3. calcular la clausura inversa de dependientes;
4. marcar como afectados los archivos transitivamente dependientes;
5. usar esa evidencia al decidir si un `.d.ts` puede seguir considerándose coherente.

La política es conservadora: si la evidencia no es concluyente, DMS no inventa una clausura ni declara una firma estable.

## Distinción crítica: cambio de implementación vs. cambio público

Un hash de source distinto no implica necesariamente que el contrato público haya cambiado.

Ejemplo:

```ts
export function value(): number { return 1; }
```

cambia a:

```ts
export function value(): number { return 2; }
```

El source cambió, pero la declaración emitida sigue siendo:

```ts
export declare function value(): number;
```

La Tanda 018 compara:

- `fileInfos[].version` del `.tsbuildinfo` contra el source actual;
- `fileInfos[].signature` contra la firma de declaración emitida en memoria por el Compiler API;
- el hash del `.d.ts` existente contra la firma registrada.

Resultado:

```text
source hash changed
public declaration signature stable
existing .d.ts matches stored signature
=> declaration semantically fresh
=> no invalidación transitiva
```

Esto evita propagar falsos stale por cambios puramente internos.

## Cambio de API pública

Si la firma emitida actualmente ya no coincide con `fileInfos[].signature`:

```text
source CHANGED
current declaration signature != stored signature
=> PUBLIC_SIGNATURE_CHANGED
```

Ese source se convierte en raíz de invalidación.

## `referencedMap`

El lector amplía el soporte de `.tsbuildinfo` con:

- `fileIdsList`;
- `referencedMap`;
- IDs 1-based del formato actual;
- forma array moderna;
- forma objeto conservadora cuando aparece en variantes compatibles.

El grafo se interpreta como:

```text
archivo consumidor -> archivos referenciados
```

Para invalidación se construye el grafo inverso:

```text
archivo cambiado -> dependientes directos -> dependientes transitivos
```

Ejemplo:

```text
c.ts -> b.ts -> a.ts
```

Si cambia públicamente `a.ts`:

```text
a.ts  direct changed
b.ts  transitively affected
c.ts  transitively affected
```

## Política de affected files

Los archivos transitivamente afectados no se tratan como si su contenido hubiera cambiado. La metadata distingue:

- raíz con firma pública cambiada;
- affected file;
- transitively affected file;
- declaration output marcado stale por dependencia transitiva.

En `AUTO`, un declaration mapping afectado transitivamente puede priorizar source para evitar que el TypeChecker trabaje sobre una cadena de outputs antiguos.

## Límites de seguridad

Nueva configuración:

- `TypeScriptTransitiveInvalidationSettings`

Defaults:

```text
enabled = true
maxAffectedFiles = 50000
maxAffectedPathMetadata = 100
```

Rangos:

```text
maxAffectedFiles: 1 .. 1000000
maxAffectedPathMetadata: 0 .. 2000
```

Overrides:

```text
dms.typescript.transitiveInvalidation.enabled
DMS_TYPESCRIPT_TRANSITIVE_INVALIDATION_ENABLED

dms.typescript.transitiveInvalidation.maxAffectedFiles
DMS_TYPESCRIPT_TRANSITIVE_INVALIDATION_MAX_AFFECTED_FILES

dms.typescript.transitiveInvalidation.maxAffectedPathMetadata
DMS_TYPESCRIPT_TRANSITIVE_INVALIDATION_MAX_AFFECTED_PATH_METADATA
```

Si la clausura alcanza el límite:

```text
transitiveInvalidationMode = TRUNCATED
```

DMS emite warning accionable y no afirma completitud.

## Modos auditables

```text
DISABLED
NONE
SIGNATURE_STABLE
DIRECT
TRANSITIVE
PARTIAL
UNKNOWN
TRUNCATED
```

Significado resumido:

- `SIGNATURE_STABLE`: hubo source cambiado, pero su firma pública sigue estable;
- `DIRECT`: existe cambio público sin dependientes transitivos conocidos;
- `TRANSITIVE`: el cambio público alcanzó dependientes mediante `referencedMap`;
- `PARTIAL`: mezcla de firmas estables y firmas no evaluables;
- `UNKNOWN`: hubo cambios cuya firma pública no pudo determinarse;
- `TRUNCATED`: la clausura alcanzó el límite configurado.

## Metadata auditable

Se agregaron claves neutrales:

```text
typescriptTransitiveInvalidationMode
typescriptReferencedMapEdgeCount
typescriptPublicSignatureChangedCount
typescriptPublicSignatureStableCount
typescriptPublicSignatureUnknownCount
typescriptAffectedFileCount
typescriptTransitivelyAffectedFileCount
typescriptTransitiveStaleDeclarationCount
typescriptAffectedFilePaths
```

`typescriptAffectedFilePaths` está limitado por configuración para no convertir metadata en una copia gigante del grafo.

## Integración con freshness previa

Precedencia simplificada:

```text
firma pública estable + output coincide con firma almacenada
    -> FRESH por TSBUILDINFO_SIGNATURE

firma pública cambiada
    -> STALE por TSBUILDINFO_SIGNATURE

dependiente transitivamente afectado
    -> STALE por TSBUILDINFO_TRANSITIVE

sin evidencia de firma concluyente
    -> comportamiento previo de Tanda 017 / timestamps
```

No se elimina el fallback anterior.

## Rendimiento

La emisión de firma pública no se ejecuta para todos los archivos:

- solo se considera un source que el `.tsbuildinfo` marca `CHANGED`;
- solo si existe `fileInfos[].signature` utilizable;
- se reutiliza un `Program` de firma por proyecto/config;
- la clausura usa sets y grafo inverso indexado;
- existe límite explícito de affected files.

## UX

No se añade información pasiva a la barra de estado.

Solo hay warning cuando existe una condición accionable, por ejemplo:

- clausura transitiva truncada;
- outputs stale conservados por política previa;
- evidencia incremental existente pero no utilizable, según reglas de la Tanda 017.

## Tests

Nuevos tests:

- `TypeScriptTransitiveInvalidationIntegrationTest`
  - cambio solo de implementación con firma pública estable;
  - cambio de API pública con invalidación transitiva `a -> b -> c`;
  - clausura truncada al alcanzar el límite configurado;
  - invalidación transitiva deshabilitada, conservando únicamente freshness directo.
- `TypeScriptTransitiveInvalidationSettingsTest`
  - defaults conservadores;
  - límites inválidos rechazados.

Validación adicional:

- smoke real con TypeScript 5.8.3;
- `.tsbuildinfo` generado por `tsc -b`;
- caso implementation-only verificado como `SIGNATURE_STABLE`;
- caso public API change verificado como `TRANSITIVE`;
- integración Java -> proceso Node -> JSON -> modelo neutral comprobada con runner focalizado.
