# Tanda 007 - Autodetección de versiones por módulo y evidencias de build

## Objetivo

Convertir los perfiles versionados de la Tanda 006 en perfiles `AUTO` construidos desde evidencia real del repositorio, sin acoplar la detección a JavaFX, al render UML ni a los parsers concretos.

La unidad de trabajo sigue siendo el `SourceRoot`: un monorepo puede producir perfiles distintos para backend Java, frontend TypeScript/Angular y módulos Python.

## Contrato

- `SourceCompatibilityProfileDetectorPort`: puerto neutral de autodetección.
- `SourceCompatibilityDetectionRequest`: raíz del proyecto, roots lógicos y modo.
- `SourceCompatibilityDetectionResult`: perfiles y warnings auditables.
- `DetectSourceCompatibilityProfilesUseCase`: combina detección de roots, versiones y overrides de lenguaje ya presentes en `SourceCodeImportRequest`.
- `FileSystemSourceCompatibilityProfileDetector`: adaptador local que inspecciona descriptores.

## Evidencias soportadas

### Java

- `pom.xml`
  - `maven.compiler.release`
  - `java.version`
  - `maven.compiler.source`
  - `maven.compiler.target`
  - `maven-compiler-plugin`
  - parent/plugin/BOM de Spring Boot
  - dependencia Lombok
  - JPA/Jakarta Persistence y starter data JPA
- `build.gradle`
- `build.gradle.kts`
  - toolchains / `JavaLanguageVersion.of(...)`
  - `jvmToolchain(...)`
  - `sourceCompatibility`
  - plugin Spring Boot
  - coordenadas explícitas de Lombok/JPA

Java `1.8` se normaliza a `8` para comparación, pero la evidencia conserva el valor observado.

### TypeScript / Angular

- `package-lock.json`
- `npm-shrinkwrap.json`
- `pnpm-lock.yaml`
- `yarn.lock`
- `package.json`
- `angular.json` como evidencia de presencia cuando no existe versión resoluble

Se detectan inicialmente:

- TypeScript
- `@angular/core`
- RxJS

Los lockfiles exactos tienen mayor autoridad que rangos declarados en `package.json`. El rango no se pierde: permanece en `evidence`.

### Python

- `.python-version`
- `runtime.txt`
- `pyproject.toml`
  - `project.requires-python`
  - dependencias PEP 621
  - `tool.poetry.dependencies`
- `poetry.lock`
- `requirements.txt`
- `Pipfile`

Se detectan inicialmente:

- Python
- FastAPI
- Pydantic
- Django
- SQLAlchemy

Un pin exacto de runtime gana frente a una restricción amplia. Un `==5.0.6` puede normalizarse a `5.0.6` como versión efectiva, mientras la evidencia conserva el especificador observado.

## Política conservadora de conflictos

1. Una fuente de mayor confianza puede desplazar una inferior.
2. Un lockfile exacto puede concretar un rango declarativo sin generar conflicto espurio.
3. Dos versiones concretas diferentes con igual autoridad no se resuelven por azar:
   - `detectedVersion` queda vacío;
   - la confianza baja;
   - todas las evidencias se conservan;
   - se emite warning.
4. Un formato ilegible produce warning y detección parcial; no aborta todo el proyecto.

## Seguridad y escalabilidad

- El XML Maven se analiza con entidades externas deshabilitadas y DOCTYPE bloqueado cuando la implementación JDK lo permite.
- JSON se analiza con un parser mínimo interno para evitar introducir una dependencia solo por autodetección.
- Se ignoran carpetas pesadas de JavaScript y Python (`node_modules`, `.venv`, `venv`, `.tox`, `__pycache__`, caches, etc.).
- La barra de estado no recibe información pasiva de versiones. Esta tanda no añade UI.

## Fronteras conscientes

- Los parsers Java/TypeScript todavía no consumen automáticamente el perfil detectado; eso corresponde a la tanda version-aware.
- Los catálogos Gradle convencionales, parents Maven locales y workspaces npm/pnpm fueron ampliados posteriormente en `tanda-008-versiones-indirectas-catalogos-workspaces.md`.
- Python queda detectable como módulo y lenguaje, pero su parser AST todavía no existe.
- Una restricción no numérica se conserva como tal; no se convierte artificialmente en una versión concreta.
