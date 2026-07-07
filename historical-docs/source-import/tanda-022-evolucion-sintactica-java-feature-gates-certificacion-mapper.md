# Tanda 022 — Evolución sintáctica Java: feature gates y certificación del mapper por versión

## Objetivo

Las Tandas 020 y 021 resolvieron dos problemas distintos:

```text
020 -> qué JDKs completos existen y cuál puede ejecutar AST real
021 -> qué JDK solicita declarativamente el proyecto
```

Quedaba un tercer problema:

```text
un javac puede aceptar una release
!=
el mapper neutral está certificado para toda su evolución sintáctica
```

Hasta esta tanda la decisión se apoyaba en un corte global:

```text
MAX_REVIEWED_MODEL_RELEASE = 21
```

Ese corte era conservador, pero demasiado tosco. Java no evoluciona como un bloque indivisible: una release puede introducir features finales, previews, features retiradas o constructs que no cambian el modelo neutral que DMS extrae.

La Tanda 022 sustituye el número mágico por:

1. catálogo explícito de familias sintácticas;
2. lifecycle por release (`FINAL` / `PREVIEW`);
3. certificación del mapper por feature;
4. detección declarativa de `--enable-preview`;
5. enforcement real del flag en JavacTask local y worker externo;
6. findings concretos cuando una capability queda `PARTIAL`.

## Catálogo de evolución sintáctica

`JavaSyntaxFeatureCatalog` registra gates para:

```text
switch expressions
text blocks
records
pattern matching para instanceof
sealed types
record patterns
pattern matching para switch
unnamed patterns and variables
string templates
compact source files e instance main methods
flexible constructor bodies
module import declarations
primitive types in patterns, instanceof y switch
```

Cada `JavaSyntaxFeatureGate` conserva:

```text
feature
finalSinceRelease
previewReleases
reference
```

Ejemplos:

```text
COMPACT_SOURCE_FILES
preview: 21, 22, 23, 24
final:   25
```

```text
MODULE_IMPORT_DECLARATIONS
preview: 23, 24
final:   25
```

```text
STRING_TEMPLATES
preview: 21, 22
final:   ninguno
```

El último caso es importante: una preview retirada no queda habilitada accidentalmente en releases posteriores.

## Fuentes primarias

El catálogo se alinea con JEPs y páginas de release de OpenJDK, entre ellas:

- https://openjdk.org/jeps/12
- https://openjdk.org/jeps/361
- https://openjdk.org/jeps/378
- https://openjdk.org/jeps/395
- https://openjdk.org/jeps/394
- https://openjdk.org/jeps/409
- https://openjdk.org/jeps/440
- https://openjdk.org/jeps/441
- https://openjdk.org/jeps/456
- https://openjdk.org/jeps/459
- https://openjdk.org/jeps/511
- https://openjdk.org/jeps/512
- https://openjdk.org/jeps/513
- https://openjdk.org/jeps/530
- https://openjdk.org/projects/jdk/25/
- https://openjdk.org/projects/jdk/26/

## Certificación del mapper neutral

`JavaMapperCertificationCatalog` separa cuatro estados por feature:

```text
CERTIFIED
TRANSPARENT_TO_NEUTRAL_MODEL
PARTIAL
UNMAPPED
```

### CERTIFIED

La feature afecta el modelo que DMS conserva y existe soporte explícito.

Ejemplos:

```text
records
sealed types
```

### TRANSPARENT_TO_NEUTRAL_MODEL

La sintaxis puede aparecer, pero no altera el contrato declarado del mapper actual, centrado en:

```text
tipos
miembros
imports
herencia
relaciones
anotaciones
framework facets
metadata
```

Ejemplos:

```text
switch expressions
text blocks
pattern matching para instanceof
record patterns
pattern matching para switch
primitive patterns
```

DMS no finge modelar cuerpos de métodos que nunca formaron parte del contrato neutral.

### PARTIAL

La feature se parsea mediante javac real, pero la neutralización puede perder semántica relevante.

Ejemplo actual:

```text
module import declarations
```

### UNMAPPED

Existe una forma sintáctica que puede impedir incluso materializar el tipo neutral esperado.

Ejemplo actual:

```text
compact source files e instance main methods
```

## Resultado por release

La capability ya no depende de `release <= 21`.

Ejemplos del catálogo actual:

```text
Java 21 sin preview -> FULL
Java 21 con preview -> PARTIAL
Java 22 sin preview -> FULL
Java 23 sin preview -> FULL
Java 23 con preview -> PARTIAL
Java 25 sin preview -> PARTIAL
Java 26 sin preview -> PARTIAL
release posterior al catálogo conocido -> UNKNOWN
```

La razón de Java 25/26 no es “son mayores que 21”. Es concreta:

```text
compact source files -> UNMAPPED
module import declarations -> PARTIAL
```

## Preview declarativo

`JavaPreviewFeaturePolicyResolver` detecta, sin ejecutar builds:

### Maven

```xml
<enablePreview>true</enablePreview>
```

```xml
<maven.compiler.enablePreview>true</maven.compiler.enablePreview>
```

```text
--enable-preview
```

### Gradle

Busca `--enable-preview` en:

```text
build.gradle
build.gradle.kts
```

### Configuración explícita DMS

```text
DMS_JAVA_ENABLE_PREVIEW=true
```

La evidencia se conserva en findings.

## Regla exacta para preview

Preview no es una compatibilidad retrospectiva genérica.

Si un proyecto pide:

```text
Java 21 + preview
```

un JDK 23 no puede fingir que reactiva las previews de Java 21.

Por eso la Tanda 022 exige:

```text
previewEnabled
=> requestedRelease == selectedJdkFeature
```

Si no se cumple:

```text
UNSUPPORTED
```

con finding explícito.

## Enforcement real

Cuando preview está habilitado, DMS añade realmente:

```text
--enable-preview
```

al:

```text
JavacTask in-process
```

y al:

```text
worker externo ejecutado por la toolchain seleccionada
```

El probe de `javac --release N` también incorpora el flag, por lo que una capability no se declara utilizable basándose en una combinación que el compilador rechaza.

## Worker externo

`JavaExternalToolchainWorker.WorkerRequest` incorpora:

```text
previewEnabled
```

El bridge completo queda:

```text
DMS
 -> selección de toolchain
 -> feature gates
 -> política preview
 -> request JSON
 -> java del JDK externo
 -> JavaCompiler propio
 -> JavacTask propio
 -> Tree API propia
 -> JavaAstModelExtractor
 -> JSON
 -> ParsedCodeProject
```

## Mejora real del mapper: sealed types

La certificación no se declaró sin implementar.

`JavaAstModelExtractor` ahora conserva:

```text
ParsedCodeModifier.SEALED
metadata.sealedType=true
metadata.nonSealedType=true
metadata.permitsTypes=A,B,C
```

Así una declaración como:

```java
public sealed interface Pago permits PagoTarjeta, PagoEfectivo
```

no pierde la semántica principal del cierre jerárquico.

## Findings accionables

Una degradación ya puede explicar la causa exacta:

```text
Feature gate compact source files e instance main methods (final):
construct no mapeado de forma neutral
```

```text
Feature gate module import declarations (final):
certificación parcial
```

```text
Preview habilitado para Java 23:
compact source files..., flexible constructor bodies,
module import declarations, primitive types in patterns...
```

No se añade información pasiva a la barra de estado.

## Tests añadidos

### `JavaSyntaxFeatureCatalogTest`

Verifica:

- Java 21 final sin previews accidentales;
- previews exactas por release;
- promoción a final en Java 25;
- no filtración de string templates a Java 23.

### `JavaMapperCertificationCatalogTest`

Verifica:

- Java 21 final `FULL`;
- Java 21 preview `PARTIAL`;
- Java 23 sin preview `FULL`;
- Java 25 `PARTIAL` con razones concretas;
- release posterior al catálogo `UNKNOWN`.

### `JavaPreviewFeaturePolicyResolverTest`

Verifica:

- Maven `enablePreview`;
- Gradle compiler args;
- evidencia del descriptor;
- proyecto sin preview.

### `JavaPreviewCapabilityIntegrationTest`

Verifica:

- capability degradada por gates preview reales;
- `--enable-preview` en opciones de javac;
- rechazo de preview perteneciente a una release anterior.

### `JavaSourceCodeParserFeatureGateTest`

Verifica parsing real de:

```text
sealed
permits
```

hacia el modelo neutral.

## Validación ejecutada en el entorno de construcción

Se ejecutó:

```text
javac --release 21
```

sobre toda la superficie productiva modificada.

Resultado:

```text
OK
```

También se compilaron los cinco tests nuevos contra stubs mínimos de JUnit para validar firmas y contratos:

```text
OK
```

Harness funcional:

```text
20/20 checks
```

Cubre:

- gates 21/22/23/25/26/27;
- preview exacto;
- preview retirado;
- detección Maven;
- findings de capability;
- `--enable-preview`;
- `sealed`;
- `permits`.

Finalmente se ejecutó un worker externo real:

```text
java externo
 -> JavaCompiler
 -> JavacTask
 -> AST
 -> JSON
 -> ParsedCodeProject
```

Resultado:

```text
EXTERNAL_OK=RECORD
```

## Deuda conocida y refactor posterior

Esta tanda no oculta la deuda arquitectónica global ya visible en los tests existentes.

En particular siguen existiendo archivos grandes previos, entre ellos:

```text
JavaAstModelExtractor
FileSystemSourceCompatibilityProfileDetector
TypeScriptModelExtractor
InteractiveCanvasSurfaceView
```

La Tanda 022 no sube límites ni crea allowlists para silenciarlos.

La refactorización final debe dividir responsabilidades reales después de cerrar la evolución funcional de importadores, tal como se ha previsto en la ruta de trabajo.
