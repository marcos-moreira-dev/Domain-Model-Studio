# Tanda 032 — Python AST genérico

## Objetivo

Activar extracción estructural Python real sobre el protocolo versionado de la Tanda 031 sin ejecutar ni importar módulos del proyecto.

## Flujo

```text
.py
  ↓
worker aislado (-I -S -B)
  ↓
stdlib ast.parse
  ↓
payload estructural v1
  ↓
PythonAstPayloadMapper
  ↓
ParsedCodeProject
  ↓
UML existente
```

## Cobertura actual

- clases top-level y anidadas;
- herencia simple y múltiple;
- `Protocol` como interfaz neutral;
- `ABC` y `abstractmethod` como abstracción;
- enums reconocibles por bases `Enum`, `IntEnum`, `StrEnum`, `Flag`, `IntFlag`;
- atributos de clase;
- métodos, `__init__`, `property`, `staticmethod`, `classmethod`, `async`;
- decoradores preservados como evidencia;
- imports, aliases e imports relativos;
- source spans de tipos, miembros, imports y relaciones;
- errores sintácticos por archivo con resultado parcial.

## Límites deliberados

Esta tanda no completa todavía:

- atributos `self.*` descubiertos dentro de `__init__`;
- normalización avanzada de `typing`, `Union`, `Optional`, genéricos y forward refs;
- inferencia Python completa de asociaciones/composición/dependencias;
- semántica Django ORM.

Esas superficies permanecen para las tandas 033–035.

## Seguridad

El worker:

- no ejecuta código del proyecto;
- no importa módulos del proyecto;
- no activa `.venv`, Poetry, pipenv ni uv;
- valida contención real bajo el source root;
- usa límites de archivos, bytes, stdout, stderr y timeout;
- conserva el protocolo `schemaVersion=1` / `protocolVersion=1.0`.

## Evolución vigente — Tanda 033: typing y construcción estructural

El backend AST conserva ahora:

- referencias adelantadas (`"Customer"`);
- `Optional[T]`, `Union[A, B]` y uniones PEP 604 (`A | None`);
- colecciones y mappings genéricos con argumentos de tipo recursivos;
- `TypeVar`, `Generic[...]` y parámetros PEP 695 cuando el runtime los expone;
- atributos `self.*` construidos en `__init__`;
- transferencia de tipo desde parámetros anotados (`self.repo = repo`);
- atributos anotados e inferencia conservadora desde llamada constructora;
- `@dataclass`, `NamedTuple` y aliases de tipo.

Esta evolución sigue sin ejecutar decoradores, imports ni código del proyecto. La inferencia de relaciones UML desde estas referencias permanece reservada para la Tanda 034. El catálogo semántico vigente declara `python-typing-structure` y `python-structural-builders`.


## Evolución vigente — Tanda 034: relaciones basadas en evidencia

La extracción Python convierte referencias estructurales explícitas en relaciones neutrales auditables:

- herencia declarada en el AST → `LANGUAGE_AST`, confianza alta;
- atributos anotados, dataclass fields, NamedTuple fields y `self.*` cuyo tipo proviene de una anotación → `FIELD_TYPE`, confianza alta;
- parámetros tipados de `__init__` → `CONSTRUCTOR_PARAMETER`, confianza alta;
- parámetros y retornos tipados de métodos → `METHOD_SIGNATURE`, confianza media;
- referencias dentro de type aliases → `LANGUAGE_AST`, confianza alta.

Las colecciones tipadas conservan multiplicidad `0..*` y los tipos opcionales `0..1`. Los wrappers de `typing`, builtins, `None` y `TypeVar` no generan conectores por sí solos. Un sufijo como `Service` o `Repository` no crea relaciones: una relación sin patrón estructural certificado queda `UNRESOLVED` / `REVIEW_ONLY` en el contrato transversal.

El worker emite patrones neutrales y `PythonRelationSemanticSupport` los traduce mediante `SourceCodeRelationInferencePolicy`; así Python comparte la misma jerarquía de evidencia que Java y TypeScript. El proyecto analizado continúa sin ejecutarse ni importarse.
