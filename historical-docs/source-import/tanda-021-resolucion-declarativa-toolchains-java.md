# Tanda 021 — Resolución declarativa de toolchains Java

## Objetivo

La Tanda 020 hizo que DMS descubriera JDKs completos y pudiera usar un JDK externo como backend AST real. Quedaba una diferencia crítica:

```text
JDK disponible en la máquina
!=
JDK solicitado por el proyecto
```

Un proyecto puede exigir:

- un rango de versión Maven;
- un vendor concreto;
- una implementación JVM;
- un runtime name/version exacto;
- una procedencia por variable de entorno;
- tokens opacos de `toolchains.xml`;
- una política de preferencia entre varios JDK válidos.

La Tanda 021 introduce una resolución declarativa separada del descubrimiento físico y de la release de sintaxis.

## Separación arquitectónica

El flujo queda en tres etapas:

```text
1. Discovery
   ¿Qué JDKs completos existen y pueden ejecutarse?

2. Requirement resolution + matching
   ¿Qué JDK pide realmente el proyecto?

3. Parser capability
   ¿Qué backend puede imponer la release solicitada y producir AST con fidelidad?
```

Esto evita confundir:

```text
JDK 21 solicitado como toolchain
con
--release 17 solicitado como sintaxis/bytecode de compilación
```

Ambas decisiones pueden coexistir.

## Nuevo modelo de requirement

`JavaToolchainRequirement` conserva:

```text
versionConstraint
vendorConstraint
implementationConstraint
runtimeNameConstraint
runtimeVersionConstraint
environmentConstraint
exactTokens
selectionComparators
currentRuntimeMode
origin
evidence
```

Orígenes actuales:

```text
MAVEN_STANDARD_TOOLCHAIN
MAVEN_SELECT_JDK_TOOLCHAIN
GRADLE_JAVA_TOOLCHAIN
UNKNOWN
```

`JavaToolchainRequirementResolution` transporta requirement opcional y warnings. Un warning no se borra para conseguir una selección aparentemente limpia.

## Maven: goal estándar `toolchain`

DMS interpreta configuración activa del `maven-toolchains-plugin` bajo `build/plugins` y sus ejecuciones.

Ejemplo:

```xml
<toolchains>
  <jdk>
    <version>[17,21]</version>
    <vendor>temurin</vendor>
    <purpose>analysis</purpose>
  </jdk>
</toolchains>
```

Semántica aplicada:

- `version` admite matching de versión/rango;
- el resto de los tokens se conserva y compara exactamente;
- tokens desconocidos no se descartan;
- propiedades `${...}` se resuelven a través de la cadena local de parents;
- el POM más cercano gana sobre un parent local;
- una ejecución explícita gana sobre configuración general del mismo plugin.

No se promueve `pluginManagement` a requirement activo.

## Maven: goal `select-jdk-toolchain`

DMS interpreta:

```text
version / toolchain.jdk.version
vendor / toolchain.jdk.vendor
runtimeName / toolchain.jdk.runtime.name
runtimeVersion / toolchain.jdk.runtime.version
env / toolchain.jdk.env
comparator / toolchain.jdk.comparator
useJdk / toolchain.jdk.mode
```

La política distingue:

```text
IfMatch
IfSame
Never
```

`IfMatch` puede conservar el runtime que ejecuta DMS únicamente cuando satisface los constraints. `Never` no recibe esa preferencia especial. `IfSame` conserva la semántica de no favorecer el runtime por anticipado; un home idéntico sigue deduplicado por discovery.

Comparadores soportados, en el orden declarado:

```text
lts
current
env
version
vendor
```

Si no se declara comparator, se conserva el orden Maven:

```text
lts,current,env,version,vendor
```

Detalles de matching:

- `version` admite rango;
- `vendor` es exacto contra identidad observada;
- `runtime.name` es exacto;
- `runtime.version` es exacto, no rango;
- `env` exige pertenencia real de la variable al JDK;
- `vendor` como comparator ordena alfabéticamente;
- `version` como comparator considera componentes numéricos, no solo la feature principal.

## Gradle Java Toolchains

DMS reconoce declaraciones estáticas de:

```text
JavaLanguageVersion.of(N)
jvmToolchain(N)
JvmVendorSpec.<KNOWN_VENDOR>
JvmVendorSpec.matching("...")
JvmVendorSpec.of("...")
JvmImplementation.J9
JvmImplementation.VENDOR_SPECIFIC
```

Semántica aplicada:

- `languageVersion` es exacta;
- vendors conocidos se comparan con aliases compatibles con la identidad observada;
- `matching/of` usa matching textual normalizado;
- `J9` exige una implementación J9/OpenJ9;
- `VENDOR_SPECIFIC` no restringe la implementación;
- vendor/implementation sin languageVersion no se aplican como spec válida.

Antes del reconocimiento se eliminan comentarios Gradle con un lexer pequeño que conserva strings. Una declaración comentada no se convierte en requirement.

## Identidad configurada frente a identidad observada

La Tanda 021 separa dos clases de evidencia en `JavaToolchain`:

```text
providedTokens
observedTokens
```

`providedTokens` representa aliases/tokens declarados, por ejemplo:

```xml
<provides>
  <version>21</version>
  <vendor>temurin</vendor>
</provides>
```

`observedTokens` representa metadatos reales del JDK:

```text
java.version
java.vendor
java.vendor.version
java.runtime.name
java.runtime.version
current
```

Esto evita un error sutil:

```text
provided vendor = temurin
observed vendor = Eclipse Adoptium
```

El goal Maven estándar puede necesitar el token `temurin`; `select-jdk-toolchain` debe contrastar la identidad observada. DMS ya no mezcla ambos espacios.

## Descubrimiento enriquecido

`DefaultJavaToolchainLocator` amplía la Tanda 020:

### Maven

Lee `~/.m2/toolchains.xml` y conserva:

```text
jdkHome
<provides>...</provides>
```

Solo consume toolchains de tipo `jdk`.

### Gradle

Lee de `gradle.properties`:

```text
org.gradle.java.home
org.gradle.java.installations.paths
org.gradle.java.installations.fromEnv
```

Las rutas relativas se resuelven respecto al archivo de properties. `~` se expande contra el home del usuario.

### Entorno

Las variables que realmente apuntan a un JDK se conservan por nombre:

```text
JAVA_HOME
JDK_HOME
JAVA_17_HOME
JDK_21_HOME
TEAM_JDK
...
```

`environmentNames` está separado de tokens Maven opacos. Un `<provides><env>...</env></provides>` no se finge como evidencia de descubrimiento por variable de entorno.

## Metadatos reales del JDK

El probe prefiere el archivo `release` y conserva, cuando existe:

```text
JAVA_VERSION
JAVA_RUNTIME_VERSION
IMPLEMENTOR
IMPLEMENTOR_VERSION
JAVA_RUNTIME_NAME
JVM_VARIANT / JVM_NAME
```

Si la metadata no está disponible, se usa:

```text
java -XshowSettings:properties -version
```

con timeout y entorno saneado.

Se mantienen separadas:

```text
version
runtime.version
vendor
vendor.version
runtime.name
implementation
```

## Matching conservador

`JavaToolchainMatcher` produce:

```text
matches
findings
```

No existe fallback silencioso al JDK “más parecido”.

Casos:

```text
requirement [17,21]
JDK 21
=> match
```

```text
runtimeVersion requerido [21,22)
runtimeVersion observado 21.0.2+13
=> no match
```

El segundo caso es intencional: `runtimeVersion` se trata como token exacto en `select-jdk-toolchain`.

```text
env requerido TEAM_JDK
JDK observado desde JAVA_HOME, no TEAM_JDK
=> no match
```

```text
Gradle languageVersion 21
JDK 17
=> no match
```

## Integración con la capability del parser

`JavaToolchainParserBackendCapabilities` ahora:

1. resuelve el requirement del source root;
2. descubre JDKs completos;
3. contrasta cada JDK contra el requirement;
4. marca mismatches como `UNSUPPORTED` para esa candidatura;
5. evalúa `javac --release N` solo sobre candidaturas válidas;
6. aplica la política de selección declarada;
7. conserva findings y evidence en la capability final.

La prioridad base sigue siendo la fidelidad del backend:

```text
FULL > PARTIAL > UNKNOWN > UNSUPPORTED
```

A igual fidelidad se aplica la política del proyecto.

Sin política Maven `select-jdk-toolchain`, se conserva la regla de la Tanda 020:

```text
a igual fidelidad, preferir runtime actual
```

## Ambigüedad Maven + Gradle

Si el mismo directorio declara requirements incompatibles:

```text
pom.xml -> JDK 17
build.gradle.kts -> Java 21
```

DMS no elige arbitrariamente.

Resultado:

```text
requirement no resuelto
warning explícito
capability FULL degradada a PARTIAL
```

La gramática puede seguir ejecutándose, pero la selección declarativa no se presenta como cierta.

## Seguridad y límites

La resolución es deliberadamente declarativa.

No se ejecutan:

- Maven;
- Gradle;
- wrappers;
- scripts;
- plugins;
- convention plugins;
- código del repositorio.

Los XML se leen con DTD y entidades externas deshabilitados.

Límites honestos actuales:

- parents Maven: solo cadena local por `relativePath`, sin descargar parents remotos;
- perfiles Maven: no se activan ni se promueven a requirement activo;
- Gradle: se reconocen formas estáticas soportadas, no valores calculados dinámicamente;
- convention plugins/version catalogs que construyan la toolchain por código no se ejecutan;
- el catálogo LTS permanece local a esta tanda y se desacoplará en la Tanda 023.

Cuando un descriptor no puede interpretarse con certeza, el sistema conserva warnings y evita inventar una selección exacta.

## Hotfix de regresión de tests

La ejecución Maven del usuario reveló un test antiguo que implementaba `InteractiveCanvasAdapter` con un contrato desactualizado.

Se actualizó únicamente el delegado de test:

```text
layoutForConnector(String)
selectNodesInside(CanvasBounds, boolean)
```

No se alteró producción del canvas ni se mezcló esta corrección con la lógica funcional de toolchains.

La regresión del lienzo en blanco continúa reservada para la Tanda 033.

## UX

No se añade información pasiva a la barra de estado.

Los detalles de requirement, JDK, matching y selección quedan como evidence/findings técnicos. La interfaz solo debería elevar avisos accionables, por ejemplo:

- ningún JDK satisface el requirement;
- conflicto Maven/Gradle;
- requirement ilegible;
- backend degradado;
- worker externo no utilizable.

## Tests

Cobertura focalizada actual:

### `DefaultJavaToolchainRequirementResolverTest`

- Maven estándar con property heredada y tokens opacos;
- `select-jdk-toolchain` explícito sobre fallback de properties;
- comparator y `useJdk`;
- Gradle language/vendor/implementation;
- `pluginManagement` no activo;
- declaraciones Gradle comentadas;
- conflicto Maven/Gradle sin elección arbitraria.

### `JavaToolchainMatcherTest`

- rangos Maven;
- tokens opacos exactos;
- vendor Gradle conocido;
- J9;
- `VENDOR_SPECIFIC`;
- separación provided/observed;
- `runtimeVersion` exacto;
- pertenencia `env`.

### `DefaultJavaToolchainLocatorTest`

- JDK actual;
- Maven toolchains;
- conservación de `<provides>`;
- Gradle installations paths;
- Gradle fromEnv.

### `JavaToolchainParserBackendCapabilitiesTest`

- backend externo real;
- preferencia histórica por runtime actual;
- requirement que excluye el runtime actual;
- no-match exacto;
- ambigüedad a `PARTIAL`;
- `IfMatch` antes del comparator;
- `Never` con comparator declarado.

Además se mantiene el test de delegación del canvas actualizado al contrato actual.

## Corrección post-validación externa del ZIP 021

La primera exportación del ZIP 021 quedó inválida por una mezcla accidental de dos iteraciones incompatibles del mismo diseño:

```text
JavaToolchainRequirementResolver
- una iteración lo definía como clase final simplificada
- la iteración canónica lo define como interfaz

JavaToolchainRequirement
- una iteración usaba 5 campos opcionales
- la iteración canónica conserva constraints, tokens, comparators, modo, origen y evidence

JavaToolchain
- una iteración no exponía selectionToken/observedToken/environmentNames
- el matcher canónico depende explícitamente de esa separación
```

El resultado era un fallo masivo de compilación, no 65 defectos independientes.

La corrección adopta una única línea arquitectónica:

```text
JavaToolchainRequirementResolver           -> interfaz
DefaultJavaToolchainRequirementResolver    -> implementación declarativa
JavaToolchainRequirement                   -> modelo rico canónico
JavaToolchain                              -> identidad observada + tokens provistos + env real
JavaToolchainMatcher                       -> matching conservador
JavaToolchainParserBackendCapabilities     -> integración y selección
```

Se eliminaron del artefacto final las variantes simplificadas incompatibles. No se parchearon errores individualmente.

### Validación de la corrección en el entorno de construcción de la tanda

Se ejecutó:

```text
javac --release 21
```

sobre el bloque de producción modificado, incluyendo resolver, matcher, requirement, locator y capability integrada.

Resultado:

```text
compilación correcta
```

También se ejecutaron harnesses reales, sin mocks del parser declarativo:

```text
25 checks de:
- Maven parent/property/tokens opacos
- select-jdk-toolchain
- Gradle language/vendor/implementation
- pluginManagement no activo
- comentarios Gradle ignorados
- conflicto Maven/Gradle
- matcher de rangos/tokens/vendor/J9/env/runtime
- selección por vendor
- ambigüedad a PARTIAL
- IfMatch
- comparator vendor

7 checks de locator:
- runtime actual
- evidence Maven
- <provides>
- org.gradle.java.home
- installations.paths
- installations.fromEnv
- token env
```

Los tests focalizados de toolchains modificados se verificaron además a nivel de compilación contra Java 21 con stubs mínimos de JUnit, para detectar incompatibilidades de firma sin fingir una ejecución JUnit real.

Se ejecutó también:

```text
git diff --check
```

sin errores de whitespace.

No se declara una ejecución Maven completa en este entorno: Maven no está instalado aquí y el repositorio no incluye wrapper. La validación Maven integral debe seguir haciéndose con los scripts Windows del repositorio, que fue precisamente el mecanismo que detectó la mezcla inválida de la primera exportación.

## Corrección post-validación Maven completa en Windows

La ejecución real de `02-ejecutar-tests.bat` confirmó que la reconstrucción canónica ya compilaba producción y tests, y permitió llegar a Surefire. Esa validación expuso una segunda capa distinta de problemas.

Correcciones aplicadas a la superficie 020/021:

- `ParsedCodeSourceSpan.compactLabel()` normaliza separadores a `/`, de modo que el modelo neutral no cambie entre Windows y Linux.
- La ambigüedad declarativa Maven/Gradle siempre deja finding explícito aunque el backend ya fuese `PARTIAL` por otra razón.
- Los tests del worker externo seleccionan una release certificada por el mapper (`min(runtime, 21)`), evitando contradecir la política honesta para Java futuro.
- Los guards fuente del parser se alinean con la arquitectura actual: el adaptador selecciona capacidades y `JavaJavacBatchParser` conserva el `JavacTask` real.
- El guard de wiring acepta la construcción actual del adaptador Java sin exigir un constructor vacío literal.

No se relajaron límites arquitectónicos. Al contrario, la lógica 021 que había hecho crecer tres archivos se extrajo a colaboradores:

```text
JavaToolchainParserBackendCapabilities          411 líneas
JavaToolchainSelectionOrdering                 105 líneas
DefaultJavaToolchainLocator                    346 líneas
JavaRuntimeMetadataProbe                       139 líneas
DefaultJavaToolchainRequirementResolver        412 líneas
JavaToolchainDescriptorSupport                 111 líneas
```

Por tanto, ningún archivo de producción modificado por la Tanda 021 supera 450 líneas.

Validación focalizada adicional:

```text
javac --release 21 del bloque productivo corregido: OK
25 checks de resolución/matching/selección: OK
7 checks de locator: OK
4 checks post-Windows (path neutral, FULL certificado externo, worker externo, finding de ambigüedad): OK
compilación de tests focalizados contra contratos Java 21: OK
```

La misma ejecución Maven mostró además fallos ajenos a 021 (UX de secuencia, hitboxes, CSS, documentación, packaging, recursos IA, baseline TypeScript y limpieza de procesos temporales). No se maquillan ni se atribuyen a toolchains; deben tratarse en su tanda o auditoría correspondiente.
