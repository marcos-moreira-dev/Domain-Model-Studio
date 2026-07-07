# Tanda 038 — Corrección de exactitud Python y golden snapshots por lenguaje, versión, backend y semántica

## Objetivo

Antes de ampliar el motor o dividir extractores monolíticos, esta tanda fija un contrato de regresión reproducible para el pipeline:

```text
backend real
  → modelo neutral
  → enriquecimiento semántico
  → normalización y resolución
  → UML Clases
```

La tanda también corrige tres defectos Python detectados durante la auditoría post-Tanda 037.

## Correcciones Python

### 1. `Protocol[T]` conserva semántica de interfaz

La clasificación anterior simplificaba nombres cualificados, pero no retiraba la parametrización genérica antes de comparar bases. Una base como `Protocol[T]` podía no reconocerse como `Protocol`.

Ahora `_simple_name` normaliza decoraciones genéricas/de llamada antes de clasificar:

```text
Protocol[T] → Protocol
Generic[T]  → Generic
```

Resultado esperado:

- `Protocol[T]` se mapea como `INTERFACE`;
- conserva estereotipo `protocol`;
- conserva parámetros de tipo en metadata.

### 2. Parámetros locales PEP 695 no se convierten en tipos de dominio

Ejemplo:

```python
type ModernAlias[X] = dict[str, X]
```

`X` pertenece al alias y no representa una clase del proyecto. La inferencia de relaciones ahora añade los parámetros locales `python.typeParameters` al conjunto de nombres excluidos.

Resultado esperado:

```text
ModernAlias -X-> X
```

no se genera.

### 3. Imports relativos se canonicalizan para el resolvedor neutral

Ejemplo:

```python
# shop/services.py
from .models import User
```

El worker conserva el spelling original para auditoría:

```text
rawName = .models.User
```

pero publica una identidad resoluble:

```text
qualifiedName = shop.models.User
```

Esto evita que `ParsedCodeTypeResolver` clasifique prematuramente el import como externo y permite resolver la relación hacia `python:shop.models.User`.

## Golden snapshots v2

Se añadió un serializador de pruebas determinista:

```text
SourceCodeGoldenSnapshot
```

Normaliza:

- orden de raíces, módulos, tipos, miembros, imports, relaciones, evidencia y vistas;
- separadores de ruta;
- rutas absolutas de roots mediante tokens `<ROOT:id>`;
- metadata con paths embebidos;
- fecha documental UML: se excluye deliberadamente por ser volátil.

El snapshot conserva metadata semántica y de backend para detectar drift real.

Para cada backend certificado se separan dos fronteras:

```text
*.backend.snap  = salida del adaptador antes del normalizador transversal
*.neutral.snap  = salida después de normalización, resolución e inferencia común
```

Así una regresión puede localizar si el drift nació en el parser específico o en la infraestructura neutral compartida.

## Matriz congelada

### Java 21

```text
java-21-ast.backend.snap
java-21-ast.neutral.snap
```

Backend esperado:

```text
jdk-javac-ast
```

### TypeScript fallback estructurado

```text
typescript-lexical.backend.snap
typescript-lexical.neutral.snap
```

Backend esperado:

```text
typescript-structured-lexical-model-extractor
```

### TypeScript Compiler API 5.8.3

```text
typescript-compiler-api.backend.snap
typescript-compiler-api.neutral.snap
```

Backend esperado:

```text
typescript-compiler-api
```

La prueba se ejecuta solo cuando el runtime 5.8.3 certificado está disponible. No se pretende declarar equivalencia entre versiones distintas del compilador.

### Python 3.13

```text
python-3.13-ast.backend.snap
python-3.13-ast.neutral.snap
```

Backend esperado:

```text
python-stdlib-ast
```

El corpus cubre:

- `Protocol[T]`;
- `TypeVar`;
- import relativo;
- dataclass;
- PEP 695 `type Alias[X]`;
- resolución neutral posterior.

La prueba se ejecuta solo con runtime capaz de analizar Python 3.13.

### Full stack semántico

```text
fullstack-semantic.neutral.snap
fullstack-semantic.uml.snap
```

Congela:

- Spring;
- JPA;
- Lombok;
- Angular;
- relación HTTP inferida;
- roles semánticos;
- evidencias y políticas de visualización;
- proyección final a UML.

## Archivos principales

```text
src/main/resources/sourcecode/python/dms-python-engine-v1.py
src/test/java/.../regression/SourceCodeGoldenSnapshot.java
src/test/java/.../regression/Tanda038GoldenSnapshotsTest.java
src/test/java/.../python/Tanda038PythonCorrectnessRegressionTest.java
src/test/resources/source-import-corpus/golden-snapshots-v2/
```

## Regla de actualización

Un cambio de snapshot no se acepta como mantenimiento mecánico.

Antes de reemplazar un `.snap` debe clasificarse el drift:

1. corrección intencional;
2. nueva capacidad;
3. cambio de backend/version certificada;
4. regresión.

Solo los tres primeros justifican actualizar el golden, con revisión explícita.

## No objetivos

Esta tanda no:

- añade nuevos frameworks Python;
- convierte el registro declarativo de plugins en runtime ejecutable;
- resuelve todavía monorepos profundos;
- implementa refresco incremental;
- refactoriza los extractores monolíticos.

Esas tareas permanecen en las tandas posteriores de la hoja de ruta.
