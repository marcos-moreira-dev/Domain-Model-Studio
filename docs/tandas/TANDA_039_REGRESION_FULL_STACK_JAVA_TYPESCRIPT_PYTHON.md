# Tanda 039 — Regresión full stack Java + TypeScript + Python

## Objetivo

Congelar un contrato end-to-end para repositorios que contienen simultáneamente Java, TypeScript y Python, sin confundir coexistencia de archivos con integración semántica real.

La regresión cubre:

- autodetección de una raíz por lenguaje;
- selección y traza de backend por raíz;
- exclusión homogénea de tests con `includeTests=false`;
- tipos neutralizados de los tres lenguajes;
- relaciones internas Java, TypeScript y Python;
- colisiones deliberadas de nombres simples entre lenguajes;
- enlace HTTP ya soportado TypeScript → Spring;
- proyección UML que conserva tipos de los tres lenguajes;
- fallback TypeScript con imports relativos;
- snapshots UML sin rutas absolutas del checkout.

## Corpus tri-lenguaje

```text
fullstack-java-typescript-python/
├─ backend-java/
│  ├─ pom.xml
│  ├─ src/main/java/...
│  └─ src/test/java/...
├─ frontend/
│  ├─ package.json
│  ├─ tsconfig.json
│  └─ src/app/...
└─ python-service/
   ├─ pyproject.toml
   ├─ billing/...
   └─ tests/...
```

El corpus incluye una colisión intencional `OrderService` en Java y Python. La relación Java `OrderController → OrderService` debe seguir resolviéndose dentro de la raíz Java.

## Corrección de resolución TypeScript fallback

El resolvedor neutral ya no marca inmediatamente como externo un import explícito que proviene de un especificador de módulo relativo TypeScript/JavaScript cuando el nombre calificado producido por el fallback no coincide literalmente con un tipo interno.

En ese caso continúa con evidencia neutral más fuerte:

```text
same-package
→ same-module
→ wildcard
→ same-root
→ unique-project
```

Esto permite resolver, por ejemplo:

```typescript
import { OrderApiService } from './order-api.service';
```

hacia el tipo interno `OrderApiService` del mismo paquete/módulo.

Los imports explícitos no relativos que no existen en el proyecto siguen clasificándose como externos.

## Relación cross-stack certificada en esta tanda

La Tanda 039 protege la semántica ya existente:

```text
TypeScript API client
        ↓ GET /api/orders
Java/Spring controller
```

No inventa endpoints Python. La semántica HTTP Python corresponde a la Tanda 045.

## Determinismo de snapshots UML

La regresión descubrió que la proyección UML golden aún podía conservar `ruta absoluta:` dentro de descripciones de nodos. El serializador de pruebas ahora estabiliza esos valores como:

```text
ruta absoluta: <ABS>
```

por lo que el snapshot no depende de la carpeta donde se extraiga o clone el proyecto.

## Pruebas principales

```text
Tanda039FullStackJavaTypeScriptPythonRegressionTest
Tanda039FullStackRegressionSourceTest
```

La primera ejecuta el pipeline real cuando existe runtime Python soportado. La segunda protege wiring y corpus para impedir que la regresión quede reducida a fixtures decorativos.

## No objetivos

Esta tanda no:

- añade semántica HTTP Python;
- resuelve monorepos profundos más allá del detector actual;
- implementa caché incremental;
- refactoriza extractores monolíticos;
- crea un runtime real de plugins semánticos.
