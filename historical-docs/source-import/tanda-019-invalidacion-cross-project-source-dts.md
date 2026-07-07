# Tanda 019 — Invalidación incremental entre project references: puentes source ↔ `.d.ts`

## Objetivo

La Tanda 018 podía propagar cambios públicos dentro del grafo `referencedMap` que un mismo conjunto de `.tsbuildinfo` describía con rutas compatibles.

La frontera problemática aparecía entre proyectos referenciados:

```text
libs/core/src/a.ts
        │
        └── emite ──> libs/core/dist/a.d.ts
                            │
                            └── es lo único que conoce el .tsbuildinfo consumidor
```

Un cambio público se detectaba sobre `src/a.ts`, pero el proyecto consumidor podía depender exclusivamente de `dist/a.d.ts`. Sin un puente explícito, ambos nodos quedaban desconectados y la clausura de affected files terminaba antes de cruzar el `project reference`.

La Tanda 019 agrega ese puente sin reescribir ni falsificar el grafo raw de TypeScript.

## Principio arquitectónico

Se mantienen dos capas separadas:

1. **grafo raw incremental** leído desde `.tsbuildinfo`;
2. **grafo de puentes source/declaration** derivado de mappings inequívocos ya conocidos por DMS.

Ejemplo:

```text
core/src/a.ts
    │
    │ bridge source -> declaration consumers
    ▼
app/src/service.ts
```

El puente existe porque:

```text
core/src/a.ts <-> core/dist/a.d.ts
```

es un mapping inequívoco, y el build graph consumidor contiene:

```text
app/src/service.ts -> core/dist/a.d.ts
```

DMS construye entonces un arco sintético auditable:

```text
core/src/a.ts -> app/src/service.ts
```

El `referencedMap` original no se modifica.

## Proyecto activo dentro del build graph

La Tanda 019 también corrige una frontera importante: el análisis incremental ya no considera únicamente los proyectos *referenciados* por el contexto activo.

Cuando el proyecto activo posee un `.tsbuildinfo` real existente, este se incorpora al grafo incremental. Esto permite leer relaciones como:

```text
shell/src/screen.ts -> app/dist/service.d.ts
```

sin inflar conteos con evidencia inexistente. Si el build info calculado para el proyecto activo no existe físicamente, no se anuncia ni se contabiliza.

## Propagación a través de varias fronteras

Caso cubierto:

```text
core/src/a.ts
    │ public API changed
    ▼
core/dist/a.d.ts
    │ referenced by app build info
    ▼
app/src/service.ts
    │ source/declaration bridge
    ▼
app/dist/service.d.ts
    │ referenced by shell build info
    ▼
shell/src/screen.ts
```

Resultado:

```text
core/src/a.ts           direct changed
app/src/service.ts      cross-project affected
shell/src/screen.ts     cross-project transitively affected
```

La clausura puede atravesar más de un `project reference` mientras respete el límite global `maxAffectedFiles` de la Tanda 018.

## Cambio de implementación sin cambio público

Los puentes no convierten cualquier cambio físico en invalidación cross-project.

Si:

```text
source hash changed
current declaration signature == stored signature
```

entonces:

```text
transitiveInvalidationMode = SIGNATURE_STABLE
crossProjectInvalidationMode = NONE
```

Aunque los puentes existan, no se activan porque no hay raíz de cambio público.

## Ambigüedad

Si dos sources compiten por el mismo declaration output, el mapping ya es considerado ambiguo por el motor de project references.

La Tanda 019:

- no elige arbitrariamente una fuente;
- no crea el puente;
- conserva el análisis como parcial;
- emite warning solo si el build graph realmente intenta depender de ese declaration output ambiguo.

## Modos auditables

Nueva metadata:

```text
typescriptCrossProjectInvalidationMode
```

Valores actuales:

```text
NONE
DIRECT
TRANSITIVE
PARTIAL
TRUNCATED
```

- `NONE`: no hubo affected files que cruzaran una frontera de proyecto;
- `DIRECT`: el cambio público cruzó directamente una frontera;
- `TRANSITIVE`: la propagación cruzó después de otra afectación o atravesó varias etapas;
- `PARTIAL`: declaration outputs ambiguos impidieron construir todos los puentes de forma segura;
- `TRUNCATED`: la clausura global alcanzó el límite de seguridad.

## Metadata auditable

Se agregaron claves neutrales:

```text
typescriptCrossProjectInvalidationMode
typescriptSourceDeclarationBridgeCount
typescriptCrossProjectAffectedFileCount
typescriptCrossProjectAffectedFilePaths
```

`typescriptSourceDeclarationBridgeCount` cuenta arcos sintéticos source -> consumidor derivados de mappings source/declaration inequívocos.

`typescriptCrossProjectAffectedFilePaths` respeta el mismo límite `maxAffectedPathMetadata` usado por la invalidación transitiva general.

## Seguridad y rendimiento

- no se crea un grafo duplicado completo de todos los sources;
- los puentes solo se construyen cuando un declaration output aparece como dependencia real en el grafo inverso;
- se usan `Map`/`Set` y claves de path canónicas;
- la propagación conserva el límite de affected files existente;
- un nodo ya visitado solo se reencola si aparece nueva evidencia de que su ruta sí cruzó una frontera de proyecto;
- declaration mappings ambiguos se omiten.

## UX

No se añade información pasiva a la barra de estado.

Solo se genera aviso accionable cuando un declaration output ambiguo impide una propagación segura y el grafo incremental realmente dependía de ese output.

## Tests

Nuevo test:

- `TypeScriptCrossProjectInvalidationIntegrationTest`
  - cambio público que atraviesa dos fronteras de proyecto mediante `.d.ts`;
  - cambio solo de implementación con firma pública estable, sin invalidación cross-project.

Validación focalizada:

- 55 tests del backend TypeScript Compiler API/incremental comprobados en ejecuciones segmentadas;
- 11 regresiones del motor TypeScript heurístico fuerte;
- compilación JDK 21 del subsistema `application/sourcecode` + `infrastructure/sourcecode`;
- `node --check` del backend Compiler API;
- ejecución real con runtime TypeScript disponible en el entorno.
