# Tanda 027 — Alineación TypeScript y Angular: procedencia real, DI y decoradores

## Objetivo

Alinear el motor TypeScript/Angular con el contrato transversal de la Tanda 025:

1. TypeScript es la fuente primaria de estructura.
2. Angular solo enriquece cuando existe evidencia concreta de procedencia.
3. Un nombre de decorador no prueba un framework.
4. `@Injectable` prueba participación en DI, no un rol de servicio de negocio.
5. Los dos backends TypeScript deben obedecer exactamente la misma política.

## Problema previo

Existían dos rutas capaces de producir semántica Angular:

- `TypeScriptModelExtractor`, usado por el extractor estructural léxico.
- `TypeScriptCompilerApiJsonMapper`, usado por el backend Compiler API.

Ambas reconocían nombres simples como:

- `Component`
- `Injectable`
- `Directive`
- `Pipe`
- `NgModule`

sin demostrar que el símbolo proviniera de `@angular/core`.

Por tanto, un proyecto podía contener:

```ts
import { Component } from "custom-ui";

@Component()
export class CustomerCard {}
```

y DMS podía producir una faceta Angular falsa.

## Política implementada

La semántica estructural Angular de esta tanda exige procedencia demostrable desde:

```text
@angular/core
```

Se soportan estas formas:

### Import directo

```ts
import { Component } from "@angular/core";

@Component(...)
class View {}
```

### Alias

```ts
import { Component as NgComponent } from "@angular/core";

@NgComponent(...)
class View {}
```

El motor recupera el símbolo original `Component`; no compara únicamente el alias local `NgComponent`.

### Namespace import

```ts
import * as ng from "@angular/core";

@ng.Directive(...)
class TrackDirective {}
```

La procedencia se resuelve como:

```text
ng -> @angular/core
Directive -> símbolo decorador
```

### Imports multilínea

```ts
import {
    Component as NgComponent,
    Injectable as NgInjectable
} from "@angular/core";
```

El extractor léxico conserva la misma regla de procedencia.

## Caso rechazado

```ts
import { Component } from "custom-ui";

@Component(...)
class FakeView {}
```

Resultado:

```text
faceta angular: no
estereotipo component: no
frameworkHint angular: no
```

El decorador sigue preservado como anotación/decorador del código, pero DMS no inventa Angular.

## Enriquecedor común

Se añadió:

```text
TypeScriptAngularSemanticEnricher
```

Es usado por:

```text
TypeScriptModelExtractor
```

y por:

```text
TypeScriptCompilerApiJsonMapper
```

Así se elimina la divergencia donde un backend podía ser conservador y el otro reconocer Angular por nombre.

## Índice de procedencia

Se añadió:

```text
TypeScriptImportProvenanceIndex
```

Su responsabilidad es resolver, de forma conservadora:

```text
decorador usado
    ↓
símbolo local / alias / namespace
    ↓
símbolo importado original
    ↓
módulo de origen
```

No resuelve semántica Angular por popularidad, nombre de archivo o nombre de clase.

## `@Injectable` y DI

Antes se transformaba:

```text
@Injectable
    ↓
service
```

Eso era demasiado fuerte.

Ahora:

```text
@Injectable
    ↓
injectable
```

La razón es conceptual:

```text
participa en DI
!=
servicio de negocio
```

Una clase inyectable puede representar, entre otros roles:

- gateway
- adapter
- repository
- facade
- strategy
- provider
- service

El nombre o rol adicional podrá considerarse como evidencia separada y con confianza propia, pero no se deriva automáticamente de `@Injectable`.

## Dependencias de constructor

La Tanda 027 no elimina dependencias TypeScript explícitas.

Ejemplo:

```ts
constructor(private repository: ProductRepository) {}
```

sigue produciendo evidencia estructural hacia:

```text
ProductRepository
```

porque el tipo está explícito en el lenguaje.

Un decorador como:

```ts
@Inject(TOKEN)
```

no obliga por sí solo a inventar una clase objetivo si el tipo no la demuestra.

La política transversal de confianza y fuentes de relación se completa en la Tanda 028.

## Metadata semántica

Las facetas Angular confirmadas incorporan:

```text
semanticEvidenceKind = DECORATOR
semanticSupportLevel = STRUCTURAL_SEMANTICS_SUPPORTED
semanticSupportScope = angular-core-decorators
decoratorImportSource = @angular/core
```

La metadata del tipo conserva además:

```text
angular.decoratorImportSource = @angular/core
```

Esto permite auditar por qué DMS afirmó semántica Angular.

## Decoradores cubiertos en esta tanda

El alcance estructural explícito es:

- `Component`
- `Injectable`
- `Directive`
- `Pipe`
- `NgModule`

No se afirma soporte de “todo Angular”.

## Corrección arquitectónica adicional

La lógica Angular duplicada se retiró de:

```text
TypeScriptCompilerApiJsonMapper
```

El archivo pasó de aproximadamente:

```text
481 líneas
```

a:

```text
431 líneas
```

con lo cual deja de superar por sí mismo el límite base de 450 líneas.

No se elevó el límite y no se añadió una excepción.

`TypeScriptModelExtractor` continúa como deuda estructural grande y queda reservado para la refactorización deliberada posterior.

## Pruebas añadidas

### `TypeScriptAngularSemanticProvenanceTest`

Valida:

- rechazo de `Component` proveniente de `custom-ui`;
- alias desde `@angular/core`;
- namespace import desde `@angular/core`;
- import multilínea;
- `Injectable -> injectable`;
- ausencia de `Injectable -> service`;
- metadata de evidencia y soporte.

### `TypeScriptCompilerApiAngularProvenanceTest`

Valida el mapper Compiler API con protocolo JSON sintético:

- falso `Component` externo rechazado;
- alias Angular aceptado.

### `Tanda027AngularAlignmentSourceTest`

Guarda la arquitectura:

- ambos backends delegan al enriquecedor común;
- el mapper ya no contiene `angularKind(...)` local;
- `Injectable` no vuelve a codificarse como `service`.

## Validación local

Se ejecutó compilación Java 21 de:

```text
application/sourcecode
+
infrastructure/sourcecode
```

Se compilaron las pruebas nuevas y las pruebas previas modificadas contra contratos JUnit mínimos.

También se ejecutaron tres harnesses:

```text
DMS027_LEXICAL_OK checks=9
DMS027_COMPILER_OK checks=4
DMS027_REAL_COMPILER_OK checks=6
```

El último usa un proceso Compiler API real con TypeScript resoluble en el entorno.

## Fuera de alcance deliberado

Esta tanda no intenta:

- inferir NgRx;
- comprender librerías Angular externas;
- convertir rutas en clases;
- inventar servicios por sufijo;
- resolver toda la semántica de `inject()`;
- clasificar relaciones candidatas por nombres.

Esos problemas pertenecen a capacidades posteriores y deben obedecer al contrato de evidencia.
