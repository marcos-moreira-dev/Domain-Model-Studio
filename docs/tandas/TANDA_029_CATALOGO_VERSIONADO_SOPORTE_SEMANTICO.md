# Tanda 029 — Catálogo versionado de soporte semántico

## Objetivo

Separar formalmente dos preguntas distintas del motor código→UML:

- **Compatibilidad de versiones**: si dos tecnologías/versiones pueden convivir.
- **Soporte semántico DMS**: qué estructuras comprende realmente DMS, con qué evidencia y con qué limitaciones.

El catálogo semántico no afirma soporte total de un framework. Cada tecnología declara capacidades concretas y limitaciones explícitas.

## Contrato

El catálogo embebido vive en:

`src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json`

Metadatos:

- `schemaVersion`
- `id`
- `revision`
- `verifiedOn`
- `description`

Cada perfil declara:

- `technologyId`
- `displayName`
- `language`
- `supportLevel`
- `aliases`
- `capabilities`
- `cautionMessage`
- `metadata`

Cada capacidad declara:

- `id`
- `displayName`
- `supportLevel`: `SUPPORTED`, `PARTIAL`, `DETECT_ONLY`, `NOT_SUPPORTED`
- `supportedSemantics`
- `evidenceKinds`
- `limitations`

## Cobertura inicial

La semilla refleja capacidades ya implementadas, no popularidad:

- Java core
- Spring Framework core/web
- JPA / Jakarta Persistence
- Lombok
- TypeScript core
- Angular Core

Ejemplos de honestidad de alcance:

- Spring declara estereotipos y endpoints web, no «todo Spring».
- JPA declara relaciones y ownership parcial, no extensiones de proveedores ORM.
- Lombok declara miembros sintéticos parciales y no ejecuta annotation processors.
- Angular exige procedencia desde `@angular/core`; NgRx y librerías externas quedan fuera.
- TypeScript distingue Compiler API de fallback léxico.

## Resolución

`ResolveSemanticTechnologySupportUseCase` resuelve por `technologyId` o alias y devuelve:

- soporte normalizado;
- perfil exacto cuando existe;
- revisión del catálogo;
- número de capacidades;
- cautelas.

Una dependencia desconocida con señales de DSL estructural puede resolverse como:

`UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT`

sin inventar semántica.

## Arquitectura

El JSON se decodifica con `SemanticSupportCatalogJsonCodec` y se carga mediante `EmbeddedSemanticSupportCatalogLoader`.

El parser JSON mínimo previamente encerrado en compatibilidad se extrajo a:

`infrastructure/sourcecode/json/MinimalJsonParser`

La clase de compatibilidad conserva un wrapper delegado para no romper consumidores existentes.

## Wiring

`ApplicationServicesFactory` carga la semilla embebida y expone `ResolveSemanticTechnologySupportUseCase` desde `ImportApplicationServices`.

Esto prepara la Tanda 030 para mostrar tecnologías detectadas, cobertura semántica y riesgo sin instanciar infraestructura desde JavaFX.

## Política de barra de estado

No se añade revisión del catálogo, listado de frameworks ni resúmenes pasivos a la barra de estado. La revisión detallada pertenece al diálogo de importación de la Tanda 030; la barra queda reservada para problemas accionables.

## Corrección heredada de la Tanda 028

Antes de iniciar esta tanda se corrigieron dos fixtures desalineados detectados por Maven completo en Windows:

1. un caso «solo por nombre» que suministraba un tipo explícito;
2. un guard que ignoraba los colaboradores `JavaRelationSemanticSupport` y `TypeScriptRelationSemanticSupport` extraídos para no engordar monolitos.

No se alteró la política productiva: `FIELD_TYPE` explícito continúa `CONFIRMED`, y convención nominal aislada continúa `CANDIDATE / REVIEW_ONLY`.
