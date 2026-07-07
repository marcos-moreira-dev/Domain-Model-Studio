# Tanda 033 — Python typing y construcción estructural

## Alcance

El motor Python conserva estructura expresada por el lenguaje y `typing` sin importar ni ejecutar módulos del proyecto.

Cobertura principal:

- `Optional[T]`, `Union[...]` y uniones PEP 604 (`A | None`).
- colecciones y argumentos genéricos recursivos;
- referencias adelantadas;
- `TypeVar`, `Generic` y parámetros de tipo;
- atributos `self.*` creados en `__init__` cuando existe evidencia estructural;
- `dataclass`, `NamedTuple` y aliases de tipo.

La revisión del catálogo es evolutiva. Los guards de esta tanda verifican la familia de revisión `2026.07.04.*` en lugar de fijar una revisión exacta que pueda cambiar por tandas posteriores.
