# Tanda 044 — Resolución avanzada de imports, packaging y source roots Python

## Objetivo

Hacer que el motor Python distinga correctamente entre **raíz física del proyecto** y **raíz importable**, sin ejecutar código del repositorio ni depender de que los paquetes tengan `__init__.py`.

La tanda cierra casos donde un proyecto con layout `src/` podía producir módulos contaminados como `src.acme.models`, y donde aliases de módulo podían degradarse prematuramente a nombres simples ambiguos.

## Contrato de raíces importables

`PythonSourceLayoutDetector` deriva raíces importables de forma conservadora a partir de:

- convención `src/` cuando contiene fuentes Python;
- `pyproject.toml` con `package-dir`;
- entradas Poetry `packages = [{ ..., from = "..." }]`;
- `setup.cfg` con `package_dir`;
- `setup.py` con `package_dir={"": "..."}` sin ejecutar el script.

Solo se aceptan directorios existentes, contenidos dentro del proyecto y con al menos una fuente `.py`. La búsqueda de contenido aplica la política común de directorios ignorados y una profundidad acotada.

### PEP 420

No se exige `__init__.py`. Un árbol de namespace packages como:

```text
repo/
  pyproject.toml
  src/
    acme/
      orders/
        models.py
```

se importa desde `src/` y produce `acme.orders.models`.

## Compatibilidad desde el descriptor padre

Cuando la raíz importable es `repo/src`, los perfiles de compatibilidad siguen leyendo la evidencia del descriptor de packaging más cercano dentro del límite del proyecto:

- `pyproject.toml`;
- `setup.cfg`;
- `setup.py`;
- `requirements.txt`;
- `Pipfile`;
- `poetry.lock`.

Los overrides locales de runtime, como `.python-version` y `runtime.txt`, continúan pudiendo vivir en la raíz efectiva.

## Imports y bindings de módulo

El worker 1.6 publica bindings que representan el nombre realmente visible en el módulo:

```python
from ..orders import models
import acme.orders.models as model_types
```

produce bindings locales `models` y `model_types` asociados a sus nombres calificados.

El resolvedor neutral expande después referencias como:

```text
models.Order
model_types.User
```

contra esos bindings antes de recurrir a unicidad por nombre simple. La estrategia registrada es `qualified-import-alias`.

Esto evita falsos positivos cuando existen, por ejemplo, `acme.orders.models.Order` y `other.models.Order` en el mismo proyecto.

## Estabilidad y no duplicación

Para el caso común de un único import root derivado (`project/src`), el path efectivo cambia a `src/` pero la identidad histórica del módulo se conserva desde el proyecto descriptor. Esto evita invalidar IDs existentes por introducir soporte correcto de layout `src/`.

Cuando un descriptor declara varias raíces importables independientes, cada una recibe identidad propia y el pruner elimina roots agregadores redundantes.

## Seguridad

La detección:

- no importa módulos del proyecto;
- no ejecuta `setup.py`;
- no evalúa `sys.path` dinámico;
- no ejecuta hooks de packaging;
- solo inspecciona descriptores como texto y valida rutas locales existentes.

## Regresiones protegidas

La tanda cubre:

- `src/` moderno con PEP 420;
- múltiples raíces Poetry;
- `setup.cfg` legacy;
- `setup.py package_dir` legacy sin ejecución;
- herencia de compatibilidad desde descriptor padre;
- aliases de módulo con nombres simples duplicados;
- coexistencia full stack Java + TypeScript + Python;
- roots históricos de la Tanda 040;
- resolvedor neutral previo;
- correcciones Python de la Tanda 038;
- reproducibilidad exacta del bundle Python por fragmentos.

## Límites deliberados

No se intenta resolver en esta tanda:

- mutaciones dinámicas arbitrarias de `sys.path`;
- import hooks personalizados;
- meta path finders;
- ejecución de `setup.py`;
- resolución de entornos instalados externos;
- semántica HTTP Python, reservada para la Tanda 045.
