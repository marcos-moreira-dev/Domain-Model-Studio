# Tanda 009 — Parsers version-aware y matriz de capacidades del backend

## Objetivo

Evitar que Domain Model Studio trate `supports(language, version)` como un booleano opaco. A partir de esta tanda, el pipeline puede distinguir entre:

- `FULL`: el backend puede honrar la solicitud con fidelidad declarada.
- `PARTIAL`: el backend extrae información útil, pero no equivale a una gramática/compilador exacto de esa versión.
- `UNKNOWN`: la versión no ha sido evaluada con suficiente certeza.
- `UNSUPPORTED`: el backend no debe ejecutar esa solicitud.

La capacidad describe **el backend de análisis de DMS**, no la compatibilidad general del proyecto ni la compatibilidad entre frameworks.

## Núcleo neutral añadido

Paquete `application/sourcecode/capability`:

- `SourceCodeParserCapabilityLevel`
- `SourceCodeParserBackendDescriptor`
- `SourceCodeParserCapability`
- `SourceCodeParserSelection`
- `SourceCodeParserCapabilityMatrix`

`SourceCodeParserPort` conserva compatibilidad con parsers existentes. Un parser legado que solo implementa el booleano `supports(...)` se degrada conservadoramente a `PARTIAL`; no se le concede fidelidad `FULL` por accidente.

## Selección de backend

`SourceCodeParserRegistry` ahora:

1. evalúa todos los backends registrados;
2. elige el backend usable de mayor fidelidad;
3. permite consultar la mejor evaluación aunque una solicitud no sea ejecutable;
4. expone una matriz neutral para diagnóstico/configuración futura;
5. no inventa una fila Python si todavía no existe un backend Python.

Un modo estricto rechaza `UNKNOWN`. Un `PARTIAL` explícito sigue siendo ejecutable porque su limitación es conocida y auditable.

## Backend Java

`JavaSourceCodeParserAdapter` declara el backend `java-javac-tree-api`.

Para una versión Java explícita:

1. normaliza formatos como `1.8 -> 8`;
2. comprueba que la release no sea futura respecto del JDK activo;
3. **sondea realmente** si el `javac` disponible acepta `--release N` mediante un `JavacTask` mínimo;
4. solo entonces declara `FULL`;
5. aplica `--release N` al `JavacTask` real del importador.

Esto evita extrapolar soporte a partir del número del JDK. Si el backend no acepta una release, DMS devuelve `UNSUPPORTED`.

Sin versión explícita, Java usa la gramática del JDK que ejecuta DMS y no afirma haber detectado una versión de proyecto.

## Backend TypeScript

`TypeScriptSourceCodeParserAdapter` declara el backend `typescript-lexical-semantic`.

El extractor actual sigue siendo propio y no usa todavía TypeScript Compiler API. Por honestidad:

- versiones revisadas del rango mayor 4–6: `PARTIAL`;
- la versión se conserva como contexto, pero no se impone una gramática exacta;
- versiones fuera del rango revisado: `UNKNOWN`;
- una solicitud estricta `UNKNOWN` no se ejecuta.

El límite mayor 6 es una fotografía deliberada de esta tanda, no una promesa eterna. Debe revisarse al actualizar el backend. Referencia oficial consultada para la fotografía: documentación de releases de TypeScript y página oficial de descarga.

## Pipeline

`SourceCodeProjectParserUseCase` usa `selectionFor(...)` en lugar de escoger el primer parser que responde `true`.

Comportamiento:

- `FULL`: parsea sin aviso de degradación;
- `PARTIAL`: parsea y deja un warning accionable/auditable;
- `UNKNOWN` no estricto: puede parsear con advertencia;
- `UNKNOWN` estricto: no ejecuta;
- `UNSUPPORTED`: no ejecuta y explica qué backend rechazó la solicitud;
- sin backend: conserva el warning histórico de parser ausente.

No se añadió información pasiva a la barra de estado.

## Python

La matriz no finge soporte Python. `SourceLanguage.PYTHON` sigue reservado para el motor futuro, pero sin backend registrado no hay selección ni capacidad inventada.

## Tests añadidos

- contrato de modo estricto frente a `UNKNOWN` y `PARTIAL`;
- preferencia `FULL` sobre `PARTIAL`;
- matriz sin soporte Python ficticio;
- normalización Java `1.8 -> 8`;
- rechazo de release Java futura;
- aplicación real de `--release` y diagnóstico de sintaxis incompatible;
- TypeScript 6 como `PARTIAL`;
- versión TypeScript futura/no revisada como `UNKNOWN`;
- pipeline parcial con warning auditable;
- rechazo estricto de versión desconocida.

## Limitaciones conscientes y siguientes pasos

1. La autodetección de Tandas 007–008 todavía debe conectarse de forma directa con la selección del parser del flujo principal; hoy existen los contratos, pero esa integración merece una tanda propia.
2. TypeScript seguirá siendo `PARTIAL` hasta disponer de un backend AST/compiler real o equivalente.
3. Un proyecto Java más nuevo que el JDK que ejecuta DMS necesita una estrategia de toolchain/backend externo en vez de fingir soporte.
4. La interfaz de configuración debe consumir la matriz sin llenar la barra de estado con datos pasivos.
