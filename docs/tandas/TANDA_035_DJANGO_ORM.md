# Tanda 035 — Enriquecimiento estructural Python prioritario: Django ORM

## Objetivo

Añadir semántica Django ORM estrecha y auditable sobre el AST Python genérico, sin ejecutar Django, importar módulos del proyecto ni convertir nombres parecidos en evidencia de framework.

## Flujo

```text
Python stdlib ast
  -> modelo neutral base
  -> procedencia genérica de asignaciones y llamadas
  -> PythonDjangoOrmSemanticEnricher
  -> facetas, metadatos y relaciones ORM confirmadas
```

## Procedencia obligatoria

Una clase solo se considera modelo Django cuando la base `Model` se resuelve mediante imports hacia `django.db.models.Model` o hereda de otro modelo ya confirmado.

Un campo solo recibe semántica ORM cuando la llamada se resuelve hacia `django.db.models.*`. Un `models.ForeignKey` proveniente de `custom_orm` no se trata como Django.

## Cobertura inicial

- `models.Model` y aliases importados;
- herencia entre modelos;
- `Meta.abstract = True`;
- `ForeignKey`;
- `OneToOneField`;
- `ManyToManyField`;
- campos escalares conocidos como miembros ORM;
- `null`, `blank`, `unique`, `related_name`, `through`, `on_delete`, `to_field` y `db_constraint` cuando están explícitos.

## Límites deliberados

- no se ejecutan decoradores, managers, metaclases ni AppConfig;
- no se importa Django;
- `GenericForeignKey` no se promueve a relación confirmada;
- campos de terceros no se interpretan como campos Django certificados;
- no se infiere ownership fuerte únicamente desde `on_delete=CASCADE`.
