# Tanda 010 — Integración de perfiles detectados con el pipeline real de parsing

## Objetivo

Cerrar la separación que existía entre la autodetección de versiones (Tandas 006–008) y la selección version-aware de backends (Tanda 009). A partir de esta tanda, el pipeline real de importación puede usar el perfil efectivo de cada `source root` para decidir qué versión pedir al parser.

La regla principal es conservadora:

1. Si existe un perfil compatible con la raíz y el lenguaje, se usa su versión efectiva.
2. Si no existe perfil, no hay versión efectiva o falla la autodetección, se conserva la versión declarada en `SourceRoot`.
3. Si un backend no puede atender la solicitud, la decisión queda trazada; no se simula éxito.
4. La autodetección no debe bloquear por sí sola una importación que todavía pueda ejecutarse con el contrato legado.

## Flujo integrado

```text
SourceCodeImportRequest
        |
        v
DetectSourceCompatibilityProfilesUseCase
        |
        +--> perfiles AUTO / MANUAL / AUTO_WITH_OVERRIDES
        +--> versiones efectivas
        +--> evidencias
        +--> warnings de detección
        |
        v
SourceDirectoryScannerPort
        |
        v
por SourceRoot + SourceLanguage
        |
        +--> perfil exacto de la raíz/lenguaje, si existe
        +--> SourceLanguageVersion efectiva
        |
        v
SourceCodeParserRegistry.selectionFor(...)
        |
        +--> backend + SourceCodeParserCapability
        |
        v
SourceCodeParseRequest
        +--> compatibilityProfile
        +--> parserCapability
        |
        v
ParsedCodeProject
        |
        v
SourceCodeParseOutcome
        +--> perfiles
        +--> trazas de ejecución/rechazo
        +--> warnings de compatibilidad
```

## Nuevos contratos

### `SourceCodeParseOutcome`

Conserva:

- `ParsedCodeProject` normalizado;
- perfiles de compatibilidad usados/detectados;
- decisiones de backend por raíz y lenguaje;
- warnings propios de autodetección.

El método legado `parse(...)` sigue devolviendo `ParsedCodeProject`; internamente delega en `parseDetailed(...)`.

### `SourceCodeParserExecutionTrace`

Registra, sin depender de JavaFX:

- raíz fuente;
- perfil aplicado;
- modo del perfil;
- lenguaje;
- versión solicitada;
- versión efectiva del perfil;
- backend;
- nivel `FULL/PARTIAL/UNKNOWN/UNSUPPORTED`;
- versión efectiva del parser;
- si la sintaxis fue realmente impuesta;
- findings;
- evidencia de detección/override.

Estados posibles:

- `EXECUTED`;
- `REJECTED`;
- `UNAVAILABLE`.

### `SourceCodeParseRequest`

El adaptador concreto recibe ahora, además del contrato anterior:

- `SourceCompatibilityProfile` efectivo, cuando existe;
- `SourceCodeParserCapability` que justificó su selección.

Se conservaron los constructores de 3 y 4 argumentos para no romper parsers/tests existentes.

## Integración hasta el UML final

`GenerateUmlClassDiagramFromSourceCodeUseCase` incorpora `generateDetailed(...)`, que devuelve `SourceCodeUmlGenerationOutcome`:

- documento `UmlClassDiagramDocument`;
- `SourceCodeParseOutcome` que lo originó.

Esto evita perder la trazabilidad justo al terminar el mapeo a UML. El método `generate(...)` existente se mantiene compatible.

## Bootstrap real

`ApplicationServicesFactory` ahora comparte un `FileSystemSourceRootDetector` entre:

- `FileSystemSourceDirectoryScanner`;
- `DetectSourceCompatibilityProfilesUseCase`.

El parser real de importación UML queda compuesto con:

- detector de raíces;
- `FileSystemSourceCompatibilityProfileDetector`;
- registro Java/TypeScript;
- normalizador.

Por tanto, la autodetección ya no es una utilidad aislada: participa en la importación real.

## Política de fallos

Una excepción inesperada durante autodetección:

- no mata automáticamente el parsing;
- produce warning accionable;
- deja perfiles vacíos;
- vuelve a las versiones de las raíces detectadas.

Esto protege proyectos con descriptores corruptos o configuraciones no contempladas.

## UI y barra de estado

Esta tanda no agrega controles ni texto pasivo a la barra de estado. La trazabilidad queda disponible para las tandas de configuración/preview. Solo degradaciones realmente accionables deberían terminar notificándose al usuario.

## Tests añadidos

`SourceCodeProjectParserProfileIntegrationTest` cubre:

1. versión TypeScript detectada usada por selección real de backend;
2. override del usuario por encima de la versión detectada;
3. propagación de perfil y capability hasta el adaptador;
4. fallback ante fallo de autodetección;
5. compatibilidad del constructor legado;
6. rechazo estricto trazado para backend no suficientemente fiable.

`GenerateUmlClassDiagramFromSourceCodeDetailedTest` verifica que la traza sobreviva hasta el documento UML final.

## Limitaciones conscientes

- La correlación perfil ↔ root usa el `sourceRootId` estable generado por el detector compartido. No se implementa todavía un reconciliador fuzzy entre detectores distintos.
- El backend TypeScript sigue siendo parcial; esta integración no lo convierte mágicamente en Compiler API.
- La persistencia de perfiles y el editor gráfico de overrides pertenecen a tandas posteriores.
- La selección de toolchains Java externos pertenece a la tanda específica de backends por JDK disponible.
