# Tanda 013 — Proyectos TypeScript solution-style y análisis multi-`tsconfig`

## Objetivo

Evitar que Domain Model Studio interprete un monorepo o una solución TypeScript con un único `Program` y un único conjunto de `compilerOptions` cuando los proyectos referenciados tienen configuraciones distintas.

La tanda parte del backend Compiler API real de las tandas 011–012 y conserva el fallback heurístico existente.

No añade información pasiva a la barra de estado.

## Problema previo

La Tanda 012 ya respetaba:

- `tsconfig.json`;
- `compilerOptions`;
- `baseUrl` y `paths`;
- project references;
- TSX/JSX;
- resolución simbólica mediante `TypeChecker`.

Sin embargo, el flujo todavía construía conceptualmente un solo programa:

```text
config principal
    + archivos solicitados
    + referencias como contexto
    -> un único ts.createProgram(...)
```

Eso es insuficiente para una solución como:

```text
repo/
├─ tsconfig.json                  # solution-style, files: []
├─ apps/web/
│  ├─ tsconfig.json               # Bundler + ReactJSX + aliases propios
│  └─ src/
└─ libs/core/
   ├─ tsconfig.json               # Node/CommonJS + otras opciones
   └─ src/
```

Los dos proyectos pueden diferir en:

- `moduleResolution`;
- `jsx`;
- `baseUrl`;
- `paths`;
- `target`;
- `module`;
- referencias anidadas;
- inclusión real de archivos.

Usar las opciones del root para todos los archivos podía producir:

- imports internos mal resueltos;
- aliases interpretados con el mapa equivocado;
- TSX analizado con el modo JSX incorrecto;
- relaciones UML apuntando al tipo homónimo de otro paquete;
- falsa sensación de fidelidad porque el backend seguía siendo Compiler API real, pero con contexto incorrecto.

## Flujo nuevo

```text
SourceRoot + archivos solicitados
        |
        v
Descubrir config raíz
        |
        v
Leer grafo de project references
        |
        v
Construir contextos de config válidos
        |
        +--> root tsconfig
        +--> referencia A
        +--> referencia B
        +--> referencias anidadas
        |
        v
Asignar cada archivo solicitado
al tsconfig propietario más específico
        |
        +--> pertenencia exacta a parsed.fileNames
        |       prioridad alta
        |
        +--> raíz de config contenedora más profunda
                fallback conservador
        |
        v
Crear un Program por contexto activo
        |
        +--> options propias
        +--> projectReferences propias
        +--> TypeChecker propio
        |
        v
Analizar cada archivo con su Program propietario
        |
        v
Modelo neutral V2
```

## Selección del `tsconfig` propietario

Para cada archivo solicitado se evalúa:

1. **pertenencia exacta** al conjunto `fileNames` producido por `parseJsonConfigFileContent`;
2. si varios configs incluyen el archivo, gana la raíz más profunda/específica;
3. si no existe pertenencia exacta, se usa el config válido cuya raíz contenga el archivo y sea más profunda;
4. como último fallback se conserva el contexto raíz utilizable.

Esto evita que un `tsconfig.json` solution-style vacío capture archivos que en realidad pertenecen a `apps/web/tsconfig.json` o `libs/core/tsconfig.json`.

## `Program` y `TypeChecker` por contexto

Cada contexto activo crea su propio:

```js
ts.createProgram({
  rootNames,
  options,
  projectReferences,
  configFileParsingDiagnostics
})
```

Por tanto:

```text
apps/web/src/service.ts
    -> Program web
    -> moduleResolution Bundler
    -> aliases web

libs/core/src/model.ts
    -> Program core
    -> moduleResolution Node10
    -> aliases core
```

DMS no mezcla los `compilerOptions` de ambos proyectos.

## Aliases iguales con significado distinto

Se cubre explícitamente el caso:

```text
apps/a/tsconfig.json
  @model/* -> src/models/*

apps/b/tsconfig.json
  @model/* -> src/models/*
```

Aunque el texto del alias sea idéntico, cada `TypeChecker` resuelve dentro de su propio contexto.

Así:

```ts
// apps/a/src/service.ts
import { User } from '@model/user';
```

resuelve a:

```text
apps.a.src.models.User
```

mientras el mismo import en `apps/b` resuelve a:

```text
apps.b.src.models.User
```

Esto impide colisiones por simple name durante la normalización posterior.

## Nombres cualificados en solution-style

En modo multi-`tsconfig`, los nombres internos incorporan un prefijo estable derivado de la raíz del proyecto respecto al config solution:

```text
apps/web/src/service.ts
    -> apps.web.src.WebService

libs/core/src/model.ts
    -> libs.core.src.CoreModel
```

La resolución simbólica de imports usa la misma política:

```text
@core/model
    -> libs.core.src.CoreModel
```

Por tanto, el `ParsedCodeProjectNormalizer` puede enlazar la relación al tipo correcto sin depender solo de `CoreModel`.

Fuera de solution-style se conserva la política anterior para no romper proyectos simples ni tests existentes.

## Referencias anidadas

El grafo continúa recorriendo referencias anidadas con:

- identidad canónica de config;
- control de ciclos;
- límite conservador existente de 128 configs.

Un archivo bajo:

```text
packages/shell/features/orders/
```

puede ser asignado a:

```text
packages/shell/features/orders/tsconfig.json
```

aunque el root solo referencie directamente a `packages/shell` y la referencia a `orders` sea anidada.

## Configs referenciados defectuosos

Un `tsconfig` referenciado malformado:

- produce warning explícito;
- no elimina los contextos válidos;
- no debe convertir los archivos solicitados en un proyecto vacío;
- permite fallback conservador para el archivo afectado cuando otro contexto utilizable puede analizar su sintaxis.

La política es deliberadamente anti-silencio:

```text
config roto
    !=
retornar cero tipos sin explicación
```

## Trazabilidad añadida

Nuevas claves neutrales:

- `TYPESCRIPT_SOLUTION_CONFIG_PATH`
- `TYPESCRIPT_PROGRAM_CONTEXT_ID`
- `TYPESCRIPT_PROGRAM_CONTEXT_COUNT`

Además, las claves ya existentes ahora pueden variar correctamente por tipo y relación:

- `TYPESCRIPT_PROJECT_CONFIG_MODE`
- `TYPESCRIPT_CONFIG_PATH`
- `TYPESCRIPT_BASE_URL`
- `TYPESCRIPT_PATH_ALIASES`
- `TYPESCRIPT_PROJECT_REFERENCES`
- `TYPESCRIPT_JSX_MODE`
- `TYPESCRIPT_MODULE_RESOLUTION`
- `TYPESCRIPT_CONTEXT_FILE_COUNT`

### Modo nuevo

```text
MULTI_TSCONFIG
```

Un tipo materializado registra el config que realmente gobernó su análisis, no solo el config raíz descubierto.

## Mapper Java

El protocolo Node ahora puede adjuntar `projectContext` a cada:

- tipo;
- relación.

`TypeScriptCompilerApiJsonMapper` usa ese contexto local y solo recurre al contexto global como fallback de compatibilidad.

Esto es necesario porque en un mismo resultado pueden coexistir tipos analizados con opciones distintas.

## Compatibilidad preservada

Los modos previos siguen vigentes:

```text
TSCONFIG
STANDALONE
STANDALONE_FALLBACK
```

Los proyectos simples continúan usando un solo contexto y mantienen la semántica de la Tanda 012.

## Tests de la tanda

`TypeScriptCompilerApiSolutionStyleIntegrationTest` cubre:

1. opciones distintas por referencia y trazabilidad del config propietario;
2. aliases idénticos que resuelven a tipos distintos según el contexto;
3. selección del config anidado más específico;
4. config referenciado malformado sin salida vacía;
5. solución con un solo hijo solicitado usando el config hijo, no el root vacío;
6. ciclos de project references acotados por identidad.

También se reejecutaron regresiones focalizadas de:

- Tanda 012 (`tsconfig`, references, aliases y TSX);
- Tanda 011 (Compiler API + fallback);
- Tanda 005 (semántica TypeScript fuerte).

## Límites conscientes

Esta tanda no pretende todavía:

- administrar o descargar automáticamente runtimes TypeScript;
- ejecutar builds de referencias;
- producir `.d.ts` faltantes;
- resolver políticas de confianza de paquetes locales;
- imponer límites finos de CPU/memoria al proceso Node;
- reemplazar la futura configuración GUI de perfiles.

Esos puntos permanecen separados para no mezclar análisis semántico con administración del runtime.
