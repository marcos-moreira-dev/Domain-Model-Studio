# Tanda 011 — Backend TypeScript Compiler API real y fallback heurístico

## Objetivo

Sustituir la idea de “TypeScript = tokenizer propio” por una selección de backends honesta:

1. usar un **Compiler API real** cuando exista Node.js y un módulo `typescript` adecuado para la versión efectiva del módulo;
2. conservar el extractor léxico-semántico de Tanda 005 como **fallback explícito**;
3. no etiquetar el fallback como AST real;
4. no ejecutar una versión de compiler distinta de la solicitada fingiendo fidelidad `FULL`;
5. mantener la semántica Angular/API ya probada mientras el AST real pasa a ser la fuente estructural primaria.

La tanda no agrega información pasiva a la barra de estado.

## Flujo resultante

```text
SourceRoot + SourceLanguageVersion efectiva
        |
        v
SourceCodeParserCapabilityRequest
        +--> raíz concreta
        +--> perfil efectivo
        |
        v
SourceCodeParserRegistry
        |
        +--> TypeScript Compiler API disponible y compatible?
        |       |
        |       +--> FULL -> backend AST real
        |       |
        |       +--> UNKNOWN/UNSUPPORTED -> no desplaza al fallback
        |
        +--> extractor lexical/semantic
                |
                +--> PARTIAL
```

En ejecución:

```text
Compiler API real
    |
    +--> AST / Program TypeScript
    +--> tipos
    +--> miembros
    +--> imports
    +--> decoradores
    +--> extends / implements
    +--> dependencias por firmas
    +--> source spans
    |
    v
modelo neutral V2
    |
    +--> suplemento heurístico acotado
            +--> rutas API ya probadas
            +--> metadatos/facetas Angular existentes
```

El suplemento no reemplaza miembros ni relaciones estructurales del AST cuando ya existen.

## Nuevo contexto de capability

Se añadió `SourceCodeParserCapabilityRequest`.

El contrato conserva:

- lenguaje;
- versión solicitada;
- `SourceRoot` actual;
- `SourceCompatibilityProfile` actual.

Esto resuelve una limitación real de Tanda 009: un backend externo puede depender de la toolchain instalada junto a un módulo. Evaluar solo `(language, version)` no era suficiente.

`SourceCodeParserPort` mantiene compatibilidad hacia atrás:

- parsers antiguos siguen implementando `capabilityFor(language, version)`;
- backends contextuales pueden sobrescribir `capabilityFor(SourceCodeParserCapabilityRequest)`.

`SourceCodeProjectParserUseCase` ya pasa la raíz real al registro.

## Backend real añadido

Paquete:

```text
infrastructure/sourcecode/typescript/compilerapi
```

Componentes principales:

- `TypeScriptCompilerApiSourceCodeParserAdapter`
- `TypeScriptCompilerApiBackendCapabilities`
- `TypeScriptCompilerApiRuntimeLocator`
- `DefaultTypeScriptCompilerApiRuntimeLocator`
- `TypeScriptCompilerApiRuntime`
- `TypeScriptCompilerApiAnalyzer`
- `TypeScriptCompilerApiJsonMapper`
- `CompilerApiJsonParser`

Recurso Node.js:

```text
src/main/resources/sourcecode/typescript/dms-typescript-compiler-api.cjs
```

El proceso Node recibe por `stdin` un protocolo JSON pequeño con:

- ruta del compiler TypeScript;
- raíz fuente;
- archivos a analizar.

Devuelve JSON estructurado. No se usa stdout como log mezclado con el protocolo.

## Capacidad y selección

### `FULL`

El backend Compiler API se declara `FULL` cuando:

- existe Node.js ejecutable;
- existe un módulo `typescript` resoluble por la política de runtime;
- la línea mayor/menor del compiler real coincide con la versión efectiva solicitada;
- el backend usa ese compiler real durante el análisis.

### `PARTIAL`

Si la solicitud solo fija una línea mayor, el backend puede declararse `PARTIAL` porque la versión exacta usada sigue siendo concreta, pero la solicitud es ambigua.

### `UNKNOWN`

Una discrepancia de línea mayor/menor entre versión solicitada y compiler descubierto produce `UNKNOWN`; no se finge compatibilidad.

Como el extractor histórico es `PARTIAL` para sus líneas revisadas, el registro prefiere ese fallback antes que un Compiler API con versión no coincidente.

### Desempate

`SourceCodeParserRegistry` ahora desempata capacidades del mismo nivel favoreciendo `syntaxVersionEnforced=true`.

Esto evita que un backend heurístico y un compiler real queden empatados de forma accidental.

## Política de runtime y confianza

La implementación no descarga Node.js ni TypeScript.

Orden por defecto:

1. módulo TypeScript explícito mediante:
   - propiedad JVM `dms.typescript.module`;
   - variable `DMS_TYPESCRIPT_MODULE`;
2. TypeScript global localizado mediante `npm root -g`;
3. compiler local del proyecto **solo con opt-in explícito**:
   - `dms.typescript.allowProjectLocalCompiler=true`;
   - o `DMS_TYPESCRIPT_ALLOW_PROJECT_LOCAL_COMPILER=true`.

El opt-in evita que simplemente abrir un repositorio haga que DMS cargue automáticamente un paquete JavaScript arbitrario llamado `typescript` desde `node_modules`.

Overrides adicionales:

- `dms.node.executable`
- `DMS_NODE_EXECUTABLE`
- `dms.npm.executable`
- `DMS_NPM_EXECUTABLE`

La política todavía debe evolucionar hacia un runtime administrado/versionado por DMS; se añadió una tanda específica al plan.

## Extracción AST

El script Compiler API construye un `Program` y extrae, entre otros:

- `class`;
- `interface`;
- `enum`;
- `type alias`;
- aliases objeto;
- imports default, named y namespace;
- decoradores y argumentos;
- modificadores;
- propiedades;
- métodos;
- constructores;
- parameter properties;
- `extends`;
- `implements`;
- asociaciones por propiedades;
- dependencias por constructor;
- dependencias por firmas de métodos;
- líneas/columnas de origen;
- diagnósticos sintácticos.

Los parámetros genéricos simples como `T`, `K`, `V` no se convierten automáticamente en relaciones de dominio.

## Suplemento Angular/API

`TypeScriptCompilerApiSupplementMerger` ejecuta el extractor histórico únicamente como suplemento.

Conserva capacidades ya construidas en Tanda 005:

- `API_CLIENT_ROUTES`;
- facetas Angular;
- stereotypes Angular;
- metadata útil de decoradores.

Regla de autoridad:

- miembros AST: primarios;
- relaciones estructurales AST: primarias;
- rutas API heurísticas: suplemento;
- un tipo AST sin miembros puede recibir miembros del suplemento como recuperación conservadora.

Esto evita duplicar miembros del constructor o parameter properties.

## Fallback de ejecución

Hay dos niveles:

### Fallback por selección

Si Node/compiler no existen o la versión no coincide:

```text
Compiler API -> UNSUPPORTED/UNKNOWN
fallback lexical-semantic -> PARTIAL
```

El registro selecciona el fallback.

### Fallback por fallo tardío

Si el Compiler API fue seleccionado pero el proceso externo falla al arrancar o durante la ejecución:

- no se devuelve un proyecto vacío silencioso;
- se ejecuta el parser heurístico;
- se agrega warning explícito de fallback.

## Bootstrap real

`ApplicationServicesFactory` registra ahora:

1. Java AST/Javac;
2. TypeScript Compiler API;
3. TypeScript lexical-semantic fallback.

El orden no decide por sí mismo: el registro selecciona por capability.

## Tests añadidos

### `TypeScriptCompilerApiCapabilityTest`

Cubre:

- compiler coincidente -> `FULL`;
- preferencia sobre fallback;
- compiler ausente -> fallback `PARTIAL`;
- compiler de minor distinta -> no desplaza al fallback.

### `TypeScriptCompilerApiSourceCodeParserAdapterTest`

Cubre:

- integración real cuando Node + TypeScript están disponibles;
- clases/interfaces/type aliases;
- parameter properties;
- `implements`;
- dependencias;
- source spans;
- engine metadata;
- faceta Angular;
- rutas API suplementarias;
- no relación falsa hacia `T`;
- no duplicación de miembros;
- fallback tardío ante runtime roto.

### `SourceCodeParserRegistryContextCapabilityTest`

Verifica que el registro entregue el `SourceRoot` al backend.

### `SourceCodeProjectParserContextCapabilityIntegrationTest`

Verifica que el pipeline real, no solo el registro aislado, evalúe capabilities con la raíz actual.

## Validación focalizada realizada en esta tanda

En el entorno de construcción de la tanda:

- compilación JDK 21 de `application/sourcecode`;
- compilación JDK 21 de `infrastructure/sourcecode`;
- compilación sintáctica de los tests nuevos mediante stubs mínimos de JUnit;
- runner real con Node.js y TypeScript Compiler API;
- selección `FULL` del Compiler API coincidente;
- parseo AST de corpus combinado;
- conservación de ruta API Angular/TypeScript;
- verificación de fallback cuando el Compiler API no está disponible;
- verificación de fallback tardío ante ejecutable Node roto.

No se pudo ejecutar `mvn test` porque el entorno no dispone de Maven y el repositorio no contiene `mvnw`.

## Limitaciones conscientes

1. El backend todavía no consume `tsconfig.json` como autoridad completa. No resuelve aún de forma exacta:
   - `paths`;
   - `baseUrl`;
   - project references;
   - configuración JSX/TSX;
   - opciones específicas del proyecto.
2. El runtime TypeScript global/explicito todavía no es un runtime administrado por DMS.
3. El opt-in de compiler local necesita futura superficie de configuración y persistencia.
4. El proceso externo todavía merece límites configurables de memoria y aislamiento más fuerte.
5. La semántica Angular versionada seguirá migrando a plugins de framework posteriores.

Estas limitaciones justifican nuevas tandas antes de considerar cerrado el motor TypeScript.
