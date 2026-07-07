# Tanda 040 — Compatibilidad cruzada, monorepos profundos y proyectos legacy/modernos

## Objetivo

Evitar que la importación de código dependa de una estructura superficial `raíz/hijo`. Un repositorio real puede mezclar aplicaciones, servicios y librerías varios niveles por debajo de la carpeta seleccionada, con versiones distintas del mismo lenguaje y con descriptores legacy y modernos.

## Contrato vigente

El descubrimiento de source roots ahora:

1. recorre el árbol de forma recursiva y acotada;
2. poda carpetas pesadas o generadas (`node_modules`, `target`, `build`, entornos virtuales, cachés, etc.);
3. reconoce marcadores Java, TypeScript y Python legacy y modernos;
4. genera IDs deterministas a partir de la ruta relativa completa;
5. elimina roots agregadores que solo envuelven roots más específicos del mismo lenguaje y no contienen código propio;
6. conserva roots anidados cuando el ancestro sí contiene código propio;
7. deja al escáner la asignación final del archivo al root más específico.

## Ejemplo

```text
repo/
├─ pom.xml                         # agregador, sin código propio
├─ package.json                    # workspace, sin TypeScript propio
├─ apps/admin/webapp/              # TypeScript 5.8
├─ packages/shared/contracts/      # TypeScript 4.9
├─ services/billing/legacy-api/    # Java 8
├─ services/billing/modern-api/    # Java 21
└─ services/analytics/python-api/  # Python >= 3.12
```

El resultado son cinco roots independientes. El `pom.xml` y `package.json` superiores no fuerzan mega-roots redundantes.

## Compatibilidad cruzada

La detección de perfiles sigue siendo por source root. Por ello Java 8 y Java 21, TypeScript 4.9 y 5.8, y Python moderno pueden coexistir en una misma importación sin convertir una versión detectada en una preferencia global.

## Marcadores ampliados

Además de los marcadores ya existentes, se reconocen casos como:

- Java: `settings.gradle`, `settings.gradle.kts`, `build.xml`, `ivy.xml`, `src/java`;
- TypeScript: `deno.json`, `deno.jsonc`, `typings.json`, `tslint.json`, entradas `src/main.ts` y `src/index.ts`;
- Python: `tox.ini`, `poetry.lock`, `pdm.lock`, `uv.lock`, `runtime.txt`.

La presencia de un marcador permite descubrir el root; la detección de versión continúa siendo conservadora y basada en evidencia soportada por el detector de compatibilidad.

## Pruebas de cierre

- `Tanda040DeepMonorepoCompatibilityRegressionTest`
- `Tanda040RecursiveRootDiscoverySourceTest`
- suites existentes de `FileSystemSourceRootDetector`
- suites existentes de scanner y perfiles de compatibilidad
