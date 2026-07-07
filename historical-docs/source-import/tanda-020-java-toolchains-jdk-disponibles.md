# Tanda 020 — Backends Java por toolchain y JDK disponible

## Objetivo

Hasta la Tanda 019 el backend Java dependía del `javac` de la JVM que ejecutaba DMS. El contrato era version-aware mediante `--release`, pero existía una frontera real:

```text
DMS ejecutándose con JDK 21
proyecto objetivo Java 23/24/25
JDK más nuevo instalado localmente
```

Aunque el equipo tuviera una toolchain válida, DMS no podía seleccionarla y terminaba tratando el JDK del proceso como único backend posible.

La Tanda 020 separa:

1. versión Java detectada/solicitada del proyecto;
2. JDKs realmente disponibles en la máquina;
3. backend AST concreto que ejecutará el análisis.

## Descubrimiento de toolchains

`DefaultJavaToolchainLocator` descubre JDKs completos —requiere `bin/java` y `bin/javac`— desde fuentes declarativas:

```text
java.home del proceso DMS
DMS_JAVA_TOOLCHAIN_HOMES
dms.java.toolchain.homes
JAVA_HOME / JDK_HOME / JAVA_<N>_HOME / JDK_<N>_HOME
~/.m2/toolchains.xml
org.gradle.java.home
PATH
```

No se ejecutan:

- Gradle Wrapper;
- Maven Wrapper;
- scripts del repositorio;
- plugins del proyecto;
- código de build.

La versión del JDK se obtiene preferentemente del archivo `release`; solo si falta se usa `java -version` con timeout.

## Identidad auditable

Cada toolchain conserva:

```text
id
home
java executable
javac executable
feature version
runtime version
origin
evidence
currentRuntime
```

Orígenes actuales:

```text
CURRENT_RUNTIME
EXPLICIT_CONFIGURATION
MAVEN_TOOLCHAINS
GRADLE_CONFIGURATION
ENVIRONMENT
PATH
UNKNOWN
```

La ruta no se introduce en el dominio UML ni en la barra de estado. Permanece como evidencia del backend.

## Selección del backend

`JavaToolchainParserBackendCapabilities` evalúa cada JDK contra la release solicitada.

Para prometer `FULL` se exige:

```text
JDK completo descubierto
+ javac acepta realmente --release N
+ existe un Tree API ejecutable
+ la release está dentro del rango revisado por el mapper neutral
```

En esta tanda el mapper Java se declara revisado hasta Java 21. Una toolchain más nueva sigue siendo útil —usa gramática real—, pero queda `PARTIAL` hasta que sus constructs nuevos sean auditados explícitamente.

No se extrapola soporte por número de versión.

Ejemplo:

```text
solicitud Java 17
JDK 21 actual acepta --release 17
=> FULL, in-process
```

```text
solicitud Java 23
DMS corre en JDK 21
JDK 23 externo descubierto
javac externo acepta --release 23
worker AST externo ejecutable
=> gramática real de Java 23
=> PARTIAL mientras el mapper neutral siga certificado hasta Java 21
```

```text
javac externo acepta la release
pero el worker AST no puede ejecutarse
=> PARTIAL
=> DMS no finge extracción completa
```

Cuando dos backends son `FULL`, se prioriza el JDK actual para evitar procesos externos innecesarios. Una toolchain externa se usa cuando aporta una capacidad real que el runtime actual no tiene.

## Worker AST externo

La Tanda 020 agrega `JavaExternalToolchainWorker`.

El flujo es:

```text
DMS
  │
  ├─ selecciona JDK externo
  ├─ crea request temporal
  └─ ejecuta:
       <jdk>/bin/java
       --add-modules jdk.compiler
       -cp <classpath DMS>
       JavaExternalToolchainWorker
             │
             ├─ ToolProvider.getSystemJavaCompiler()
             ├─ JavacTask.parse()
             ├─ JavaAstModelExtractor existente
             └─ ParsedCodeProject completo
```

Por tanto, el JDK externo usa **su propio `javac` y su propio Tree API**. No es una mera validación previa seguida de un parser viejo.

## Conservación del modelo rico

El worker reutiliza `JavaAstModelExtractor`, por lo que conserva el comportamiento construido en tandas anteriores:

- clases;
- interfaces;
- enums;
- records;
- miembros;
- relaciones;
- anotaciones;
- Spring;
- Lombok;
- JPA;
- spans;
- metadata;
- evidencias.

El puente entre procesos usa `JavaToolchainJsonCodec`, un codec JSON autocontenido capaz de reconstruir recursivamente los records del modelo neutral. Esto evita reducir el worker externo a un DTO pobre.

## Límites del proceso externo

`JavaToolchainExecutionPolicy` establece:

```text
timeout
maxStdoutBytes
maxStderrBytes
```

El proceso y sus descendientes se destruyen al superar el timeout.

Una capability externa solo puede ser utilizable si un probe real del worker arranca con esa toolchain. También se verifica que el JDK externo pueda ejecutar el bytecode del worker de DMS. Para releases posteriores al rango revisado, el resultado es `PARTIAL`, no `FULL`, aunque el JDK externo imponga la gramática correcta.

## Compatibilidad con el pipeline

`JavaSourceCodeParserAdapter` ahora sobrescribe:

```text
capabilityFor(SourceCodeParserCapabilityRequest)
```

Así la selección recibe:

- source root real;
- versión efectiva;
- perfil de compatibilidad;
- contexto del módulo.

El `SourceCodeParserRegistry` no necesita conocer detalles de JDKs.

## UX

No se añade información pasiva a la barra de estado.

Solo deben aparecer avisos cuando exista un problema accionable, por ejemplo:

- no hay JDK capaz de analizar la release;
- worker externo falla;
- toolchain queda `PARTIAL`;
- release no puede imponerse realmente.

## Tests añadidos

- `DefaultJavaToolchainLocatorTest`
  - descubre el JDK actual;
  - consume Maven toolchains y Gradle properties sin ejecutar build code.

- `JavaToolchainParserBackendCapabilitiesTest`
  - toolchain externa real como backend `FULL`;
  - preferencia por runtime actual cuando ambos son equivalentes.

- `JavaExternalToolchainParserIntegrationTest`
  - proceso externo real;
  - AST real;
  - round-trip del modelo rico.

- `JavaSourceCodeParserToolchainSelectionTest`
  - selección externa end-to-end desde el adaptador público.

También se revalidan los tests Java existentes de:

- version-awareness;
- AST general;
- ownership/composición;
- Spring;
- Lombok;
- JPA;
- records.
