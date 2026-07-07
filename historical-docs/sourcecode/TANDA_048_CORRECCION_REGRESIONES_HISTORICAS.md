# Tanda 048 — Corrección nominal del bloque residual de regresiones históricas

## Objetivo

Cerrar explícitamente el bloque histórico pendiente antes de entrar en determinismo/reproducibilidad global.
La tanda **no añade capacidades nuevas** al motor: corrige deuda residual, estabiliza contratos y deja cada regresión crítica con identidad nominal y prueba testigo.

## Correcciones residuales cerradas

### REG-GOLDEN-001 — Drift del golden full-stack

El golden de Tanda 038 seguía representando `sourceRootPath` con la forma histórica relativa, mientras el pipeline vigente normaliza roots reales y el serializador neutral los estabiliza como:

```text
<ROOT:source-root-id>
```

Se regeneraron únicamente los snapshots full-stack afectados contra el pipeline actual y se verificó paridad exacta posterior.

### REG-SNAPSHOT-002 — Fuga de rutas absolutas en snapshots UML

`SourceCodeGoldenSnapshot` ya ocultaba:

```text
ruta absoluta: ...
absolute path: ...
```

pero no cubría un path absoluto incluido en:

```text
Source root path: ...
```

La normalización ahora:

- cubre rutas Unix;
- cubre rutas Windows con unidad;
- conserva rutas relativas estables;
- no depende de la ruta física del checkout.

Ejemplos:

```text
ruta absoluta: /home/marcos/repo/A.java
→ ruta absoluta: <ABS>

Source root path: C:/repo/backend
→ Source root path: <ABS>

Source root path: src/backend
→ Source root path: src/backend
```

## Catálogo nominal cerrado

La tanda introduce un registro finito de nueve regresiones críticas cerradas:

| ID | Regresión | Cerrada en |
|---|---|---:|
| REG-GOLDEN-001 | Drift del golden full-stack | 048 |
| REG-SNAPSHOT-002 | Fuga de rutas absolutas en snapshots UML | 048 |
| REG-PY-003 | Import relativo Python clasificado como externo | 038 |
| REG-PY-004 | `Protocol[T]` clasificado como clase concreta | 038 |
| REG-PY-005 | Parámetro local PEP 695 convertido en relación fantasma | 038 |
| REG-ROOT-006 | Roots profundos absorbidos por agregadores de monorepo | 040 |
| REG-RENDER-007 | Vista persistida vacía abre lienzo blanco | 041 |
| REG-HTTP-008 | Falso match entre rutas parametrizadas distintas | 045 |
| REG-PY-009 | Python `3.13.x` rechazado por máximo `3.13` | 046 |

Cada entrada apunta a una prueba fuente testigo existente. El catálogo no representa un backlog abierto ni telemetría productiva.

## Contratos añadidos

### `Tanda048HistoricalRegressionClosureTest`

Protege:

- conjunto oficial exacto de IDs;
- unicidad;
- existencia física de cada prueba testigo;
- redacción Unix/Windows;
- preservación de rutas relativas.

### `Tanda048HistoricalRegressionSourceContractTest`

Protege:

- ausencia de rutas de checkout en goldens full-stack;
- tokens estables `<ROOT:...>` en neutral;
- `<ABS>` en proyección UML;
- cobertura explícita de `Source root path` en el serializador.

## Golden full-stack vigente

Los dos contratos afectados quedan alineados con el pipeline actual:

```text
fullstack-semantic.neutral.snap
fullstack-semantic.uml.snap
```

La actualización no oculta drift semántico arbitrario: el cambio observado se limitó a la representación estable de `sourceRootPath`.

## Validación ejecutada

Se verificó:

- compilación Java 21 del serializador y catálogo nominal;
- generación real del corpus `fullstack-spring-angular`;
- comparación byte a byte del neutral actual contra su golden;
- comparación byte a byte del UML actual contra su golden;
- ausencia de path físico del checkout en snapshots esperados;
- probe directo Unix/Windows/relativo;
- nueve casos nominales únicos y nueve pruebas testigo existentes;
- presencia de los escenarios históricos en sus pruebas testigo.

## Límite deliberado

Esta tanda no intenta resolver nuevas regresiones futuras mediante una lista creciente sin criterio. Cierra el bloque histórico conocido a la fecha de la Tanda 048. Nuevas incidencias deberán entrar con un ID nuevo, evidencia reproducible y prueba testigo propia.
