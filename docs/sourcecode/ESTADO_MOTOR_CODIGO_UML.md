# Estado vivo del motor código → UML Clases

Estado: **vigente después de Tanda 050**.

Este documento reemplaza la lectura fragmentada de bitácoras para conocer el estado actual del motor. Los detalles históricos permanecen fuera de la superficie documental viva.

## Pipeline vigente

```text
carpeta o monorepo
→ detección de roots y perfiles
→ scanner
→ selección de backend por lenguaje y versión
→ modelo neutral
→ resolución e inferencia
→ plugins semánticos
→ trazabilidad reproducible
→ proyección UML Clases
```

## Java

- AST real basado en `javac`/Tree API.
- selección de JDK y toolchain;
- perfiles Maven/Gradle y release Java;
- Spring, JPA y Lombok mediante runtime de plugins semánticos;
- relaciones y evidencia normalizadas.

## TypeScript

- Compiler API cuando existe runtime confiable;
- fallback estructurado explícito;
- `tsconfig`, aliases, project references y escenarios solution-style;
- soporte incremental, invalidación y caché particionada;
- Angular mediante plugin semántico ejecutable.

## Python

- worker externo aislado basado en `ast`;
- typing, dataclasses, Protocol, aliases y PEP 695 dentro del rango certificado;
- imports relativos, layouts `src/`, namespace packages y múltiples roots;
- Django ORM y FastAPI mediante plugins semánticos;
- enlaces HTTP cross-stack con clientes TypeScript cuando existe evidencia suficiente.

## Contratos transversales

- golden snapshots deterministas;
- corpus de compatibilidad y paridad;
- roots profundos y monorepos;
- caché LRU particionada por lenguaje/backend/perfil;
- manifiesto reproducible SHA-256 sin reloj ni ruta absoluta del checkout;
- auditoría de pipeline hasta mapper/layout/canvas.

## Evidencia viva

- Matriz ejecutable: `src/test/resources/source-import-corpus/compatibility-parity-v1/MATRIX.md`
- Goldens: `src/test/resources/source-import-corpus/golden-snapshots-v2/expected/`
- Smoke focal: `scripts\17-smoke-motor-codigo-uml.bat`
- Guía: `docs/sourcecode/SMOKE_RELEASE_MOTOR_CODIGO_UML.md`

## Límites vigentes

El motor no declara soporte universal para toda versión, framework o metaprogramación dinámica. Un análisis degradado debe seguir siendo explícito. El smoke focal no sustituye la suite completa ni los gates manuales del release candidate.
