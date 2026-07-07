# Tanda 042 — Refactorización de extractores, detectores y workers monolíticos

## Objetivo

Reducir la deuda de revisabilidad humana acumulada por el crecimiento del motor código→UML sin cambiar su contrato observable. La tanda toma como referencia las guardas arquitectónicas que señalaban tres focos principales:

- `FileSystemSourceCompatibilityProfileDetector.java` — 1411 líneas.
- `JavaAstModelExtractor.java` — 760 líneas.
- `TypeScriptModelExtractor.java` — 989 líneas.

El worker Python desplegable también superaba las mil líneas, aunque no estuviera cubierto por la guarda Java.

## Refactor del detector de compatibilidad

La fachada `FileSystemSourceCompatibilityProfileDetector` queda reducida a orquestación por lenguaje. La extracción de evidencia se separa en colaboradores por ecosistema:

- `JavaCompatibilityEvidenceDetector` — Maven, Gradle, catálogos y toolchains.
- `TypeScriptCompatibilityEvidenceDetector` — package manifests, workspaces y lockfiles.
- `PythonCompatibilityEvidenceDetector` — runtime pinning, pyproject, requirements, Pipfile y Poetry.
- `CompatibilityDetectionSupport` — I/O conservador, JSON/XML y normalizaciones compartidas.
- `CompatibilityDetectionAccumulator` — precedencia de evidencias, resolución conservadora de conflictos y construcción final del perfil.

La política previa de conflicto se conserva: una evidencia de igual autoridad no inventa versión y una evidencia exacta de mayor confianza puede reemplazar un rango.

## Refactor del extractor Java AST

`JavaAstModelExtractor` conserva la orquestación del recorrido de `CompilationUnitTree`, tipos, miembros y relaciones primarias. Las responsabilidades auxiliares se separan en:

- `JavaAstModelExtractorBase` — estado de extracción, metadata, enriquecedores Spring/JPA/Lombok y emisión de relaciones.
- `JavaAstSyntaxSupport` — firmas, nombres, parsing de argumentos de anotaciones y utilidades sintácticas.

El backend sigue siendo `jdk-javac-ast`; no cambia la fuente de verdad ni la semántica del modelo neutral.

## Refactor del fallback TypeScript

`TypeScriptModelExtractor` conserva el bucle principal de declaraciones y miembros. Se separan:

- `TypeScriptModelExtractorSemantics` — dependencias, imports, aliases y semántica estructural.
- `TypeScriptModelExtractorState` — estado acotado, módulos, relaciones y records internos.
- `TypeScriptTokenCursorSupport` — navegación balanceada, límites de miembros y renderizado de tokens.

El parser sigue declarando `typescript-structured-lexical-model-extractor`; no se convierte el fallback en un falso Compiler API.

## Worker Python

El artefacto ejecutable continúa siendo un único `dms-python-engine-v1.py` para preservar el lanzamiento aislado `python -I -S -B` y evitar imports del proyecto analizado.

La fuente mantenible se divide en fragmentos deterministas bajo:

`src/main/resources/sourcecode/python/worker-src/`

- `00_protocol.pyfrag`
- `10_types.pyfrag`
- `20_relations.pyfrag`
- `30_members.pyfrag`
- `40_extraction.pyfrag`
- `50_runtime.pyfrag`

`scripts/dev/compose-python-worker.py` recompone el bundle. `Tanda042PythonWorkerBundleParityTest` exige igualdad exacta entre fragmentos y artefacto desplegado y limita cada fragmento a 450 líneas.

## Guardas añadidas

- `Tanda042SourceCodeMonolithRefactorTest`
  - exige <= 450 líneas para los paquetes del detector y extractores refactorizados;
  - verifica que la fachada de compatibilidad delegue por ecosistema.
- `Tanda042PythonWorkerBundleParityTest`
  - verifica reproducibilidad exacta del bundle Python;
  - evita que un fragmento vuelva a crecer sin control.

## Validación de paridad

Se verificó:

- compilación Java 21 de los paquetes de compatibilidad, extractor Java y fallback TypeScript;
- corpus golden Java 21, TypeScript fallback, TypeScript Compiler API 5.8.3 y Python 3.13;
- tests de compatibilidad Maven, Gradle catalog, npm/workspaces, pnpm y Python packaging;
- regresión full stack de la Tanda 039;
- paridad normalizada 041→042 del snapshot full stack neutral + UML.

El golden full-stack histórico de la Tanda 038 ya presentaba drift en la Tanda 041; no se reescribió durante este refactor. La paridad 041→042 fue comprobada por separado para no ocultar ese drift previo.
