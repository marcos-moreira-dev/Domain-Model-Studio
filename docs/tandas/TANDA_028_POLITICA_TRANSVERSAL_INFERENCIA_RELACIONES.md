# Tanda 028 — Política transversal de inferencia de relaciones

## Objetivo

Alinear Java, TypeScript/Angular y el futuro motor Python bajo una jerarquía única de evidencia para relaciones código→UML.

La regla central es:

```text
lenguaje / API estructural explícita
    ↓
relación confirmada
    ↓
UML por defecto
```

mientras que:

```text
nombre parecido / rol supuesto / carpeta
    ↓
relación candidata
    ↓
REVIEW_ONLY
    ↓
no se dibuja como conector UML normal por defecto
```

## Problema corregido

Antes podían coexistir señales muy distintas bajo una misma apariencia de relación inferida:

- `private Customer customer`;
- `constructor(repository: Repository)`;
- `@ManyToOne Customer customer`;
- `ProductoController` y `ProductoService` con stem compartido.

Las tres primeras contienen evidencia estructural explícita. La última es una convención nominal y no debe pesar igual.

## Contrato nuevo

Se agregan:

- `SourceCodeRelationInferencePolicy`;
- `SourceCodeRelationDisplayPolicy`.

Cada relación alineada puede declarar:

- `semanticAssertionStatus`;
- `relationConfidence`;
- `semanticEvidenceKind`;
- `relationDisplayPolicy`;
- `relationEvidenceScore`.

### Políticas de visualización

- `DEFAULT`: relación confirmada y visible normalmente;
- `REVIEW_ONLY`: candidata o ambigua, conservada en el modelo neutral para revisión;
- `HIDDEN`: evidencia ignorada deliberadamente.

Por compatibilidad, relaciones antiguas sin contrato semántico explícito siguen visibles.

## Jerarquía de evidencia aplicada

### Evidencia fuerte

- AST de herencia (`extends`, `implements`);
- campo o propiedad tipada;
- parámetro de constructor tipado;
- anotación ORM o de inyección explícita;
- coincidencia exacta de método y ruta HTTP estructural.

### Evidencia media

- tipo referenciado en firma de método;
- coincidencia API aproximada, por ejemplo solo por sufijo de ruta.

### Evidencia débil

- sufijos `Controller`, `Service`, `Repository`, `Component`, etc.;
- coincidencia de stem nominal;
- rol tentativo;
- carpeta o módulo por convención.

Las señales débiles quedan como `CANDIDATE / LOW / REVIEW_ONLY`.

## Corrección importante de campo tipado

Un campo como:

```java
private PaymentService paymentService;
```

tiene una referencia estructural explícita a `PaymentService`. El sufijo `Service` puede ayudar a clasificar el tipo de relación, pero ya no degrada la existencia de la referencia a una mera convención nominal.

Resultado:

```text
status      = CONFIRMED
confidence  = HIGH
evidence    = FIELD_TYPE
display     = DEFAULT
```

## Inferencia interna por capas

La política `ParsedCodeInternalRelationInferencePolicy` conserva patrones como:

```text
PedidoController → PedidoService
PedidoService    → PedidoRepository
ProductoComponent → ProductoService
```

cuando solo existen roles/nombres compatibles, pero ahora los marca:

```text
status      = CANDIDATE
confidence  = LOW
evidence    = NAMING_CONVENTION
display     = REVIEW_ONLY
```

La relación no se pierde: permanece en el modelo neutral y podrá revisarse en la preview futura. Sin embargo, `SourceCodeToUmlClassDiagramMapper` no la dibuja como hecho UML normal.

## Inferencia API

### Coincidencia exacta

```text
frontend: GET /api/productos
backend:  GET /api/productos
```

Resultado:

```text
CONFIRMED / HIGH / FRAMEWORK_API / DEFAULT
```

### Coincidencia aproximada

```text
frontend: GET /gateway/api/productos
backend:  GET /api/productos
```

Resultado:

```text
CANDIDATE / MEDIUM / FRAMEWORK_API / REVIEW_ONLY
```

Así una coincidencia por sufijo no se dibuja automáticamente como integración confirmada.

## Java

`JavaAstModelExtractor` aplica la política transversal a:

- `extends` / `implements` → `LANGUAGE_AST`;
- parámetro de constructor → `CONSTRUCTOR_PARAMETER`;
- firma de método → `METHOD_SIGNATURE`;
- campos → contrato de `ParsedCodeRelationSemanticPolicy`;
- anotaciones ORM/inyección → `ANNOTATION`.

## TypeScript

`TypeScriptModelExtractor` aplica la misma política a:

- `extends` / `implements`;
- propiedades tipadas;
- constructor parameters;
- method signatures;
- type aliases.

## TypeScript Compiler API

`TypeScriptCompilerApiJsonMapper` traduce los patrones emitidos por el proceso Node:

- `property-type` → `FIELD_TYPE`;
- `constructor-parameter` → `CONSTRUCTOR_PARAMETER`;
- `constructor-parameter-property` → `CONSTRUCTOR_PARAMETER`;
- `method-signature` → `METHOD_SIGNATURE`;
- `type-alias` → `LANGUAGE_AST`;
- `extends` / `implements` → `LANGUAGE_AST`.

Un patrón desconocido se degrada de manera conservadora.

## Efecto sobre UML

La preview futura podrá mostrar relaciones candidatas. El diagrama UML normal, en cambio, usa `SourceCodeRelationInferencePolicy.visibleByDefault(...)` y omite `REVIEW_ONLY`.

Esto implementa la política de producto:

> No perder evidencia incierta, pero tampoco convertir una sospecha en un hecho visual.

## Compatibilidad

Relaciones antiguas sin `semanticAssertionStatus` ni `relationDisplayPolicy` siguen visibles. La migración es gradual y no invalida snapshots históricos por ausencia del nuevo metadata.

## Validación focalizada

Se verificó:

- compilación Java 21 de `application/sourcecode`, `application/umlclass`, `domain/umlclass` e `infrastructure/sourcecode`;
- compilación de tests nuevos y tests focales previos;
- campo `PaymentService` confirmado por `FIELD_TYPE`;
- inferencia nominal conservada como candidata;
- candidata retenida en modelo neutral;
- candidata no dibujada en UML por defecto;
- relación de constructor confirmada sí dibujada;
- API exacta confirmada;
- API por sufijo candidata;
- parsers reales Java y TypeScript conservan evidencia transversal.

Resultados de harness local:

```text
DMS028_OK checks=9
DMS028_API_OK checks=4
DMS028_PARSER_OK checks=4
```

## Fuera de alcance

Esta tanda no implementa todavía:

- UI de revisión de candidatas;
- filtros de confianza;
- catálogo versionado de soporte semántico;
- plugins Python;
- refactorización completa de extractores monolíticos.

Esos puntos permanecen en las tandas posteriores.

## Corrección post-validación Maven completa en Windows

La ejecución integral posterior detectó dos desalineaciones de pruebas, no dos defectos de la política productiva:

1. Un test heredado de la Tanda 025 llamaba `assertionForField("clienteRepository", "ClienteRepository", ...)` y lo describía como evidencia «solo por nombre». Desde la Tanda 028 ese caso contiene un **tipo de campo explícito**, por lo que `FIELD_TYPE -> CONFIRMED` es la conducta deliberada. El fixture se corrigió para usar tipo vacío cuando realmente se quiere probar una convención nominal aislada.
2. El guard fuente de la Tanda 028 seguía exigiendo una referencia directa a `SourceCodeRelationInferencePolicy` dentro de los tres extractores. La implementación final había extraído la traducción transversal a `JavaRelationSemanticSupport` y `TypeScriptRelationSemanticSupport` para evitar volver a engordar monolitos y mantener `TypeScriptCompilerApiJsonMapper` bajo 450 líneas. El guard se alineó con esa arquitectura y ahora verifica la cadena de delegación real.

No se cambió la semántica productiva para satisfacer fixtures obsoletos: un campo tipado explícito sigue siendo evidencia estructural fuerte y las inferencias puramente nominales siguen siendo `CANDIDATE / REVIEW_ONLY`.
