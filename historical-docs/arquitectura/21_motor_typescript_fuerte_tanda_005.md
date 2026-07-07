# Motor TypeScript fuerte — Tanda 005

## Objetivo

Fortalecer la traducción TypeScript → modelo neutral de código sin acoplar Angular ni clientes HTTP al dominio UML.
El render y la exportación no se modifican.

## Capacidades incorporadas

- Decoradores TypeScript preservados con texto y argumentos simples auditables.
- Facetas neutrales Angular para `Component`, `Injectable`, `Directive`, `Pipe` y `NgModule`.
- Estereotipos neutrales derivados (`component`, `service`, `directive`, `pipe`, `module`).
- Metadatos Angular útiles como `selector`, `standalone`, `templateUrl` y `providedIn`.
- Parameter properties de constructor (`private`, `protected`, `public`, `readonly`) convertidas en miembros reales.
- Dependencias desde todos los parámetros tipados del constructor, con evidencia y patrón de origen.
- Decoradores de parámetros como `@Inject(...)` preservados.
- Dependencias desde parámetros y retornos de métodos.
- `type alias` objeto con miembros estructurados, incluso con múltiples `;` internos.
- `type alias` sin `;` final protegido frente a absorción de la siguiente declaración.
- Cabeceras `extends` / `implements` conscientes de genéricos para evitar falsos positivos.
- Rutas HTTP desde `HttpClient`, clientes tipo API, Axios y `fetch`.
- Resolución conservadora de rutas por constantes simples, concatenación y template strings.
- Placeholders auditables cuando una parte dinámica no puede resolverse.

## Decisiones de estabilidad

1. Angular se expresa como `ParsedCodeFrameworkFacet`; el mapper UML no depende de Angular.
2. Las inferencias de dependencia incluyen `relationSourcePattern` y `relationSourceMember` cuando aplica.
3. Los argumentos genéricos no se confunden con superclases o interfaces implementadas.
4. Los valores dinámicos de URL no se inventan: se conservan como `{expresion}`.
5. El motor sigue detrás de `SourceCodeParserPort`, por lo que un futuro adaptador basado en TypeScript Compiler API o tree-sitter puede reemplazar el extractor sin cambiar UML.

## Pruebas agregadas

- `TypeScriptSourceCodeParserStrongSemanticsTest`
- `TypeScriptApiClientRouteExtractorTest`
- `TypeScriptDecoratorExtractorTest`

La validación local de esta tanda compila con JDK 21 el paquete `application/sourcecode` y toda `infrastructure/sourcecode`, compila los tests TypeScript con stubs JUnit mínimos y ejecuta nueve casos focalizados mediante runner local.

## Limitaciones conscientes

Esta tanda no pretende ser todavía un type checker de TypeScript. Tipos condicionales extremos, resolución de símbolos del `tsconfig`, path aliases complejos y evaluación de constantes arbitrarias quedan fuera. La arquitectura conserva el punto de sustitución para un motor AST/Compiler API posterior si el corpus real lo exige.
