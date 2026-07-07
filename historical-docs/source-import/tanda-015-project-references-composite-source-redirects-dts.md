# Tanda 015 — Project references composite: source redirects, `.d.ts` y soluciones no construidas

## Objetivo

Fortalecer el backend TypeScript Compiler API para proyectos con `project references` y configuraciones `composite`, especialmente cuando una solución todavía no ha generado sus outputs de declaración.

La tanda evita dos fallos opuestos:

1. exigir que todos los proyectos referenciados hayan sido compilados antes de poder producir un diagrama útil;
2. ignorar un `.d.ts` existente y sustituirlo agresivamente por código fuente.

La política implementada es conservadora y auditable.

No añade información pasiva a la barra de estado.

## Problema previo

Un proyecto consumidor puede referenciar una librería composite:

```text
apps/web/tsconfig.json
  -> references ../../libs/shared

libs/shared/tsconfig.json
  composite = true
  rootDir    = src
  outDir     = dist
  declaration = true
```

Y resolver un alias hacia el output esperado:

```json
{
  "paths": {
    "@shared/*": ["../../libs/shared/dist/*"]
  }
}
```

Antes de construir la librería, este archivo puede no existir:

```text
libs/shared/dist/model.d.ts
```

Aunque sí exista:

```text
libs/shared/src/model.ts
```

El resultado anterior podía ser:

```text
import no resuelto
-> símbolo interno perdido
-> relación UML ambigua o ausente
```

## Mapa fuente -> declaración esperada

Para cada `tsconfig` referenciado se construye un descriptor con:

- `configPath`;
- archivos fuente TypeScript;
- `rootDir` efectivo;
- `outDir` o `declarationDir`;
- estado `composite`;
- estado `declaration`;
- mapping fuente -> output de declaración esperado.

Ejemplo:

```text
libs/shared/src/model.ts
    -> libs/shared/dist/model.d.ts
```

También se contemplan extensiones de módulos modernos:

```text
foo.mts -> foo.d.mts
foo.cts -> foo.d.cts
foo.tsx -> foo.d.ts
```

## Política de resolución

### Caso A — `.d.ts` existente

Si el output existe, se respeta la resolución normal del compilador:

```text
DECLARATION_OUTPUT
```

DMS no fuerza el source redirect.

Aun así, cuando el mapping es inequívoco y el source project sigue disponible, la identidad interna se canoniza hacia el archivo fuente. Esto evita que una clase importada termine con un qualified name artificial basado en `dist/`.

Ejemplo:

```text
libs/shared/dist/model.d.ts
```

se conserva semánticamente como:

```text
libs.shared.src.SharedModel
```

cuando existe un mapping inequívoco hacia:

```text
libs/shared/src/model.ts
```

### Caso B — `.d.ts` faltante y source disponible

El host del Compiler API expone virtualmente el output esperado durante resolución de módulos y, cuando TypeScript lo selecciona, redirige el módulo al source real:

```text
libs/shared/dist/model.d.ts   [faltante]
              |
              v
libs/shared/src/model.ts      [existente]
```

Modo:

```text
SOURCE_REDIRECT
```

La redirección ocurre solo para outputs esperados derivados del grafo de project references. No es una búsqueda global de archivos con nombres parecidos.

## Directorios virtuales conservadores

TypeScript puede descartar una ruta antes de preguntar por el archivo si el directorio de output todavía no existe.

Por eso el host también considera existente un directorio virtual únicamente cuando:

```text
algún output de declaración conocido
está debajo de ese directorio
```

Ejemplo:

```text
dist/                   [no existe físicamente]
  model.d.ts             [output esperado conocido]
```

Esto permite que `resolveModuleName` alcance el output virtual sin declarar arbitrariamente como existentes otros directorios.

## `disableSourceOfProjectReferenceRedirect`

La opción del proyecto se respeta.

Si el consumidor configura:

```json
{
  "compilerOptions": {
    "disableSourceOfProjectReferenceRedirect": true
  }
}
```

DMS no contradice esa decisión.

Modo:

```text
SOURCE_REDIRECT_DISABLED
```

Si además faltan outputs esperados, se añade warning accionable al resultado del análisis.

## Soluciones mixtas

Una solución puede tener simultáneamente:

- una librería ya construida con `.d.ts`;
- otra librería composite aún no construida.

Modo:

```text
MIXED
```

Ejemplo:

```text
libs/built/dist/model.d.ts   -> usado
libs/live/dist/model.d.ts    -> faltante
libs/live/src/model.ts       -> source redirect
```

## Colisiones de outputs

Si dos fuentes distintas calculan el mismo output de declaración, el mapping se considera ambiguo.

DMS:

- no aplica source redirect sobre esa ruta;
- conserva el análisis restante;
- emite warning;
- no elige una fuente arbitrariamente.

## Host Compiler API

La Tanda 015 crea un host específico por contexto de programa.

Responsabilidades:

- delegar lectura normal al `CompilerHost` oficial;
- exponer únicamente outputs virtuales conocidos;
- resolver módulos con las `compilerOptions` reales del contexto;
- redirigir outputs faltantes hacia source;
- conservar outputs `.d.ts` existentes;
- respetar `disableSourceOfProjectReferenceRedirect`.

No se introduce un parser TypeScript paralelo.

## Trazabilidad neutral

Se añaden metadatos:

```text
typescriptReferenceResolutionMode
typescriptSourceRedirectCount
typescriptDeclarationOutputCount
typescriptUnbuiltReferenceCount
typescriptCompositeReferenceCount
```

Modos actuales:

```text
NONE
SOURCE_REDIRECT
DECLARATION_OUTPUT
MIXED
SOURCE_REDIRECT_DISABLED
```

Estos metadatos llegan a tipos y relaciones producidos por el backend Compiler API.

## Identidad fuente estable

Los símbolos resueltos desde outputs de declaración se canonizan hacia source únicamente cuando:

```text
.d.ts esperado -> source conocido
```

y el mapping no es ambiguo.

Esto mantiene estables:

- imports internos;
- qualified names;
- resolución posterior de relaciones;
- normalización UML.

## Complejidad y escalabilidad

El mapping declaración -> source se indexa por path canónico en un `Map`.

Se evita recorrer linealmente todos los mappings para cada símbolo importado.

```text
lookup esperado: O(1)
```

El grafo de referencias conserva el límite defensivo ya existente de 128 configs referenciados.

## Tests añadidos

`TypeScriptCompilerApiCompositeReferenceIntegrationTest` cubre:

1. composite no construido -> source redirect;
2. `.d.ts` existente -> declaration output;
3. `disableSourceOfProjectReferenceRedirect` -> no redirección;
4. solución mixta -> `MIXED`.

Los tests comprueban también:

- imports internos cualificados;
- metadatos de trazabilidad;
- resolución posterior del normalizador;
- ausencia de elección arbitraria.

## Limitaciones conscientes

Esta tanda no intenta:

- ejecutar `tsc --build`;
- generar `.d.ts` temporalmente;
- descargar TypeScript;
- emular incremental build info;
- resolver automáticamente package managers/workspaces como si fueran el build system;
- decidir freshness de un `.d.ts` existente comparando timestamps o hashes.

Si un `.d.ts` existe, se respeta. La detección de outputs stale podría ser una mejora separada, porque requiere una política explícita y no debe inferirse silenciosamente.
