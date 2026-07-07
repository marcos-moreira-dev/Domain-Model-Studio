# Tanda 008 - Resolución de versiones indirectas, catálogos de build y workspaces

## Objetivo

Evitar que la autodetección de la Tanda 007 dependa únicamente de versiones escritas de forma literal en el descriptor del módulo.

La detección sigue siendo conservadora: una referencia indirecta solo se convierte en versión cuando existe una cadena de evidencia resoluble. Si la cadena no puede cerrarse, DMS conserva evidencia de presencia pero no inventa una versión.

## Gradle Version Catalogs

Se incorporó resolución del catálogo convencional:

```text
gradle/libs.versions.toml
```

El detector resuelve:

- `[versions]`;
- `[plugins]` con `version` o `version.ref`;
- `[libraries]` con `module`, `group` + `name`, `version` o `version.ref`;
- formas shorthand habituales `group:name:version`.

La versión solo se aplica cuando el alias aparece realmente en el `build.gradle` o `build.gradle.kts` del módulo, por ejemplo:

```kotlin
plugins {
    alias(libs.plugins.spring.boot)
}

dependencies {
    compileOnly(libs.lombok)
    implementation(libs.jakarta.persistence)
}
```

También se resuelve un alias de versión Java usado dentro de `JavaLanguageVersion.of(...)`.

### Evidencia

- `BUILD_CATALOG`: origen de la versión en `libs.versions.toml`.
- `BUILD_DESCRIPTOR`: uso concreto del alias en el build del módulo.

Esto impide que una entrada no usada del catálogo contamine el perfil del módulo.

## Maven heredado

La detección Maven ahora recorre la cadena local de parents mediante:

- `<relativePath>...` explícito;
- `../pom.xml` por defecto cuando `relativePath` no está declarado.

La cadena nunca sale de `projectRoot` y tiene protección contra ciclos.

Se resuelven propiedades heredadas para casos como:

```xml
<version>${lombok.version}</version>
```

cuando `lombok.version` vive en un parent local.

La evidencia heredada usa `INHERITED_DESCRIPTOR` y menor autoridad que una declaración local. Un override local esperado puede reemplazarla sin generar un warning innecesario.

## npm workspaces

Para un módulo anidado, el detector reconoce membresía mediante:

- `package.json > workspaces: [...]`;
- `package.json > workspaces.packages`;
- patrones simples con `*`, `**`, `?` y exclusiones `!`.

Una vez confirmada la membresía, puede usar:

- dependencias compartidas del `package.json` ancestro como `WORKSPACE_DESCRIPTOR`;
- versiones exactas del `package-lock.json` / `npm-shrinkwrap.json` ancestro;
- `yarn.lock` ancestro.

En `package-lock.json` se prioriza primero una instalación específica del workspace y luego la versión hoisted de `node_modules`.

## pnpm workspaces

Se reconoce membresía desde:

```text
pnpm-workspace.yaml
```

Para el lockfile se inspecciona específicamente el importer del módulo dentro de:

```yaml
importers:
  apps/web:
```

De esta forma no se toma accidentalmente la versión de otro workspace cuando existen múltiples aplicaciones en el mismo monorepo.

## Protocolos no versionables

Especificadores como:

```text
workspace:*
file:...
link:...
git:...
https:...
```

se conservan como evidencia observada, pero no se publican como una versión concreta.

## Política de warnings

La barra de estado no recibe información pasiva.

Además, un override local esperado sobre evidencia heredada no produce warning. Los warnings se reservan para conflictos reales, formatos ilegibles o detección parcial.

## Fronteras conscientes

Esta tanda no promete resolver todavía:

- catálogos Gradle personalizados creados dinámicamente desde `settings.gradle(.kts)`;
- convention plugins que oculten por completo la configuración del módulo;
- resolución remota de parents Maven fuera del repositorio;
- todas las variantes del formato Yarn Berry/PnP;
- todos los constructos YAML/TOML posibles.

Esas formas deben permanecer `UNKNOWN` o parciales hasta que exista un backend explícito para ellas. No se extrapolan.
