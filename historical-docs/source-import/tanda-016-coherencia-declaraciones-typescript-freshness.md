# Tanda 016 — Coherencia de declaraciones TypeScript: outputs stale, freshness y política source/output

## Objetivo

Evitar que el motor código → UML construya relaciones o imports a partir de un `*.d.ts` existente pero desactualizado respecto a su source TypeScript.

La Tanda 015 distinguía correctamente entre:

- output de declaración existente;
- output faltante con source redirect posible;
- redirects deshabilitados;
- soluciones mixtas.

Quedaba un hueco: **existir no implica estar actualizado**.

## Política implementada

El backend Compiler API recibe una política explícita:

- `AUTO`
  - usa un `.d.ts` existente cuando no parece stale;
  - si el source es inequívocamente más nuevo que el output, redirige a source;
  - si el output falta, conserva el source redirect de la Tanda 015.
- `SOURCE_FIRST`
  - prefiere source siempre que exista y el `tsconfig` permita redirects;
  - mantiene la declaración como evidencia de build, pero no obliga al checker a consumirla.
- `DECLARATION_FIRST`
  - conserva un output existente aunque parezca stale;
  - expone el riesgo mediante metadata y warning accionable;
  - sigue redirigiendo outputs faltantes si la configuración TypeScript lo permite.

No se contradice `disableSourceOfProjectReferenceRedirect`.

## Freshness

La comparación usa `mtime` de source y output con una tolerancia configurable.

Estados:

- `FRESH`: el output no es más viejo que el source fuera de tolerancia.
- `STALE`: el source es inequívocamente más nuevo.
- `UNKNOWN`: no existe evidencia temporal suficiente.
- `MISSING`: el output esperado no existe.

La política por defecto es conservadora:

```text
AUTO + tolerance 1000 ms
```

La tolerancia evita marcar como stale diferencias triviales de timestamp producidas por filesystems o herramientas de build.

## Configuración desacoplada

Núcleo Java:

- `TypeScriptDeclarationCoherencePolicy`
- `TypeScriptDeclarationCoherenceSettings`

Overrides operativos disponibles:

```text
dms.typescript.declarations.policy
DMS_TYPESCRIPT_DECLARATIONS_POLICY

dms.typescript.declarations.freshnessToleranceMillis
DMS_TYPESCRIPT_DECLARATIONS_FRESHNESS_TOLERANCE_MILLIS
```

La GUI futura podrá editar el mismo concepto sin acoplarse al proceso Node.

## Metadata auditable

Se agregaron claves neutrales:

```text
typescriptDeclarationCoherencePolicy
typescriptDeclarationFreshnessMode
typescriptFreshDeclarationCount
typescriptStaleDeclarationCount
typescriptUnknownDeclarationFreshnessCount
typescriptStaleSourceRedirectCount
```

`typescriptReferenceResolutionMode` se conserva para no romper contratos previos.

Modos de freshness:

- `NONE`
- `NO_OUTPUT`
- `FRESH`
- `UNKNOWN`
- `STALE_REDIRECTED`
- `STALE_ACCEPTED`
- `STALE_PARTIAL_REDIRECT`
- `MIXED`

## Decisión importante

DMS **no compara texto source vs `.d.ts` como si fueran equivalentes**. Un `.d.ts` es una proyección de API, no una copia del `.ts`.

Por eso la Tanda 016 usa evidencia temporal como señal conservadora y no pretende demostrar equivalencia semántica exacta del build.

Una futura tanda de build graph puede complementar esta señal con `.tsbuildinfo`, hashes o información del pipeline de compilación, pero no se inventa esa certeza ahora.

## Warnings

Solo se emiten cuando hay algo accionable:

- se detectó output stale y DMS priorizó source;
- se detectó output stale pero la política efectiva mantuvo declaration output;
- redirects están deshabilitados y faltan outputs.

No se añade información pasiva a la barra de estado.

## Tests

Nuevos tests:

- `TypeScriptDeclarationCoherenceIntegrationTest`
  - `AUTO` redirige output stale;
  - `DECLARATION_FIRST` conserva stale y expone riesgo;
  - `AUTO` conserva output fresh;
  - `SOURCE_FIRST` redirige incluso output fresh.
- `TypeScriptDeclarationCoherenceSettingsTest`
  - parser de policy;
  - fallback seguro;
  - límites de tolerancia.

Además se reejecutaron las regresiones focalizadas del backend Compiler API, solution-style, project references composite, `tsconfig`, runtime y límites externos.
