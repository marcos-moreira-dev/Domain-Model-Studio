# Tanda 003 - Resolvedor neutral de tipos

## Objetivo

Fortalecer la etapa código → modelo neutral → UML Clases con un resolvedor de tipos auditable, sin reescribir todavía los motores Java y TypeScript.

El cambio evita que una relación `User`, `Producto`, `Repository`, etc. se resuelva por simple coincidencia cuando existen varios tipos posibles en paquetes, módulos o raíces distintas.

## Cambios principales

- Se agregó `ParsedCodeTypeResolver` como servicio neutral de aplicación.
- Se agregaron `ParsedCodeTypeResolution` y `ParsedCodeTypeResolutionStatus` para representar resultados `resolved`, `ambiguous`, `unresolved` y `external`.
- `ParsedCodeProjectNormalizer` ahora usa el resolvedor para normalizar relaciones explícitas, inferidas y API.
- Las relaciones normalizadas ahora conservan metadatos auditables:
  - `typeResolutionStatus`
  - `typeResolutionStrategy`
  - `typeResolutionReason`
  - `typeResolutionRequestedName`
  - `typeResolutionCandidates`
  - `targetTypeId`
  - `targetQualifiedName`
  - `targetSourceRootId`
- El parser Java ahora preserva imports del AST del JDK en cada `ParsedCodeType`.
- El parser TypeScript ahora preserva imports básicos, incluyendo named imports, aliases, default imports y namespace imports.

## Orden de resolución

El resolvedor sigue una política prudente:

1. `targetTypeId` previamente resuelto por una política interna/API.
2. Nombre calificado exacto.
3. Import explícito o alias.
4. Mismo paquete Java o mismo módulo/ruta TypeScript.
5. Imports wildcard.
6. Nombre simple único dentro de la misma raíz.
7. Nombre simple único dentro del proyecto.
8. Ambiguo si hay varios candidatos igualmente válidos.
9. No resuelto si no hay candidato interno.
10. Externo si el import apunta fuera del proyecto parseado.

## Criterio importante

Cuando hay ambigüedad, el sistema no inventa una relación hacia el primer candidato. La relación queda con `resolved=false` y lista de candidatos. Esto protege diagramas de clases grandes contra errores silenciosos.

## Tests agregados/reforzados

- `ParsedCodeTypeResolverTest`
- `ParsedCodeProjectNormalizerTypeResolutionTest`
- Se reforzó `JavaSourceCodeParserAdapterTest` para comprobar preservación de imports Java.
- Se reforzó `TypeScriptSourceCodeParserAdapterTest` para comprobar preservación de imports TypeScript.

## Validación local realizada

En este entorno no hay Maven ni `mvnw`, por lo que no se ejecutó `mvn test`.

Sí se validó con JDK 21:

- Compilación de los paquetes `application/sourcecode` e `infrastructure/sourcecode`.
- Ejecución manual de `ParsedCodeTypeResolverTest` y `ParsedCodeProjectNormalizerTypeResolutionTest` mediante runner local mínimo.
- Ejecución manual de `JavaSourceCodeParserAdapterTest` y `TypeScriptSourceCodeParserAdapterTest` mediante runner local mínimo con `tempDir` inyectado.
- Smoke test manual de preservación de imports Java y TypeScript.
