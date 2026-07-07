# Tanda 025 - Contrato transversal del motor codigo -> UML

Esta tanda fija una regla comun para Java, TypeScript/Angular y el futuro motor Python:

```text
lenguaje primero
  -> estructura explicita
  -> evidencia real
  -> enriquecedor opcional de framework
  -> confianza
  -> UML
```

## Principios

1. Una clase o relacion se confirma con evidencia estructural explicita: AST del lenguaje,
   declaracion de tipo, firma de metodo, parametro de constructor, anotacion/decorador de un
   framework con soporte certificado o API estructural reconocida.
2. Una convencion de nombres o carpeta es evidencia debil. Puede sugerir una relacion candidata,
   pero no debe aparecer como relacion UML normal por defecto.
3. Detectar una tecnologia no significa comprender su semantica estructural.
4. Compatibilidad de version no equivale a soporte semantico.
5. Un framework puede enriquecer; no debe inventar estructura sin senal concreta en el codigo.

## Vocabulario nuevo

- `SourceCodeSemanticEvidenceKind`: clasifica la procedencia de la evidencia.
- `SourceCodeSemanticAssertionStatus`: `CONFIRMED`, `CANDIDATE`, `UNRESOLVED`, `IGNORED`.
- `SourceCodeSemanticConfidence`: confianza transversal, convertible a `ParsedCodeConfidence`.
- `SourceCodeSemanticSupportLevel`: soporte estructural declarado para tecnologias detectadas.
- `SourceCodeSemanticContractPolicy`: reglas comunes de confirmacion y degradacion.

## Tecnologias detectadas

Una dependencia puede quedar en uno de estos estados:

- `STRUCTURAL_SEMANTICS_SUPPORTED`: existe soporte para enriquecer clases/relaciones.
- `DETECTED_GENERIC_ONLY`: se detecta, pero se analiza con semantica estandar del lenguaje.
- `STRUCTURAL_IMPACT_NOT_EXPECTED`: conocida, pero sin impacto estructural esperado para clases.
- `UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT`: hay posible DSL estructural sin soporte certificado.

## Impacto sobre relaciones

Ejemplos:

```text
campo cliente: Cliente
-> CONFIRMED / HIGH / FIELD_TYPE
```

```text
@ManyToOne Cliente cliente
-> CONFIRMED / HIGH / ANNOTATION
```

```text
ClienteService -> ClienteRepository por nombre
-> CANDIDATE / LOW / NAMING_CONVENTION
```

