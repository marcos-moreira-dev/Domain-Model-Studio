# Tanda 006 - Perfiles versionados y catálogo de compatibilidad

## Objetivo

Separar explícitamente:

- versión del lenguaje;
- versión del framework/biblioteca;
- versión detectada;
- versión solicitada/override;
- versión efectiva según modo del perfil;
- evidencia de detección;
- evaluación de compatibilidad.

El perfil es por `moduleId` / `sourceRootId`, no global para toda la aplicación.

## Modos

- `AUTO`: usa solo versiones detectadas.
- `MANUAL`: usa solo versiones solicitadas.
- `AUTO_WITH_OVERRIDES`: usa override manual cuando existe y detección en el resto.

Nunca se hace fallback silencioso en `MANUAL`.

## Catálogo

`CompatibilityCatalog` evalúa reglas declarativas y no depende de JavaFX, parsers ni render.
Una versión no cubierta devuelve `UNKNOWN`; no se extrapola una regla conocida a una versión distinta.

La semilla inicial incluye reglas Angular ↔ TypeScript y reglas conservadoras Spring Boot ↔ Java.
Para Spring Boot, cuando la documentación consultada describe un patch concreto, la regla queda exacta a ese patch.

## Fuentes de la semilla

- Angular: `https://angular.dev/reference/versions`
- Spring Boot: páginas oficiales `system-requirements` de las líneas incluidas y documentación histórica para patches concretos.

## Decisiones para tandas posteriores

- La autodetección desde descriptores y lockfiles fue implementada posteriormente en `tanda-007-autodeteccion-versiones.md`.
- Los parsers aún no consumen el perfil: eso se hará en la tanda version-aware.
- No se añade información pasiva a la barra de estado. Solo futuros avisos accionables/graves podrán llegar allí.
- Python queda reservado como `SourceLanguage.PYTHON` y como tecnología canónica, sin fingir que el parser ya existe.
