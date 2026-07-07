# Corpus de compatibilidad y paridad semántica

## Objetivo

La Tanda 046 convierte la cobertura de importación de código en una matriz ejecutable. El corpus no pretende afirmar soporte universal de un lenguaje o framework: certifica únicamente los contratos observables declarados por cada caso.

## Ejes

1. **LANGUAGE_VERSION**: versiones concretas o líneas declaradas de Java, TypeScript y Python.
2. **FRAMEWORK**: combinaciones versionadas de Spring Boot, Angular, Django ORM y FastAPI.
3. **SEMANTIC_PARITY**: el mismo escenario conceptual se expresa en varios lenguajes y debe conservar tipos y relaciones esenciales equivalentes.

## Arquitectura

```text
DefaultSourceCodeCompatibilityParityCorpus
        |
        +--> SourceCodeCorpusCase
                 |
                 +--> fixture relativo
                 +--> lenguaje / versión
                 +--> framework / versión
                 +--> expectativas declarativas

fixture
  -> detección de roots
  -> perfiles de compatibilidad
  -> selección de backend
  -> parser real
  -> modelo neutral normalizado
  -> SourceCodeCorpusCaseAuditor
  -> PASS / FAIL por expectativa
```

El auditor solo observa contratos públicos del `SourceCodeParseOutcome`: perfiles, trazas de backend, tipos, estereotipos, facetas, metadata, relaciones y warnings. No inspecciona detalles internos de los extractores.

## Matriz inicial

La matriz versionada vive en:

`src/test/resources/source-import-corpus/compatibility-parity-v1/`

Su proyección revisable se genera desde el mismo catálogo ejecutable:

`MATRIX.md`

La prueba `SourceCodeCompatibilityParityCorpusTest` exige que el Markdown checked-in sea idéntico al generado. Así la documentación no puede divergir silenciosamente de la matriz real.

## Paridad semántica

El escenario inicial `order-service` existe en:

- Java 21;
- TypeScript 5.8;
- Python 3.12.

Los tres deben conservar como mínimo:

- `Order`;
- `OrderRepository` como interfaz/protocolo;
- `OrderService`;
- relación `OrderService -> OrderRepository`;
- relación `OrderService -> Order`.

No se exige que los parsers produzcan exactamente la misma cantidad de relaciones auxiliares. Paridad significa preservar el núcleo semántico declarado, no fingir que los lenguajes son idénticos.

## Hallazgo de compatibilidad corregido

El corpus detectó que un worker con máximo declarado `3.13` rechazaba `3.13.5` porque la comparación trataba el máximo como `3.13.0`. La política ahora interpreta un máximo `major.minor` como toda la línea de parches `major.minor.x`; un máximo con patch explícito conserva comparación exacta.

## Criterio de extensión

Un nuevo caso oficial debe:

- usar ruta relativa y estable;
- declarar al menos una expectativa ejecutable;
- pertenecer a un eje;
- evitar afirmar soporte no demostrado;
- mantener fixtures mínimos pero semánticamente significativos;
- pasar por el pipeline real, no por mocks del parser.
