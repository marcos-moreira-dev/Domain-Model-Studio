# Runtime ejecutable de plugins semánticos

## Objetivo

El registro semántico de DMS ya no es únicamente declarativo. La distribución vincula cada descriptor auditable con una implementación ejecutable real mediante `SemanticPluginRuntime`.

## Principios

- El descriptor conserva identidad, versión, tecnología, capacidades, señales, evidencias y degradaciones conocidas.
- El binding ejecutable declara `pluginId`, lenguaje, fase y orden.
- El runtime falla rápido si aparece un binding sin descriptor o un binding duplicado para la misma fase.
- Los extractores no construyen enrichers de frameworks directamente.
- Las fases son explícitas para no forzar todos los frameworks a una transformación artificial de proyecto completo.

## Fases iniciales

### `JAVA_AST_EXTRACTION`

Se ejecuta durante la construcción AST porque ciertas semánticas cambian miembros, metadata y multiplicidades antes de cerrar el tipo:

- Spring Core/Web
- JPA
- Lombok

El extractor consume `JavaAstSemanticPluginPipeline`.

### `TYPESCRIPT_TYPE_ENRICHMENT`

Se ejecuta cuando un tipo TypeScript ya dispone de decoradores e imports con procedencia:

- Angular Core

Tanto el fallback estructurado como el backend Compiler API consumen `TypeScriptSemanticPluginPipeline`.

### `PROJECT_POST_PROCESSING`

Se ejecuta sobre el modelo neutral completo cuando la semántica necesita herencia y relaciones de proyecto:

- Django ORM

El adapter Python consume `ParsedCodeProjectSemanticPluginPipeline`.

## Punto único de binding

`DefaultExecutableSemanticPluginRuntimeFactory` ensambla:

- `JavaSemanticPluginBindings`
- `TypeScriptSemanticPluginBindings`
- `PythonSemanticPluginBindings`

Agregar un nuevo framework requiere:

1. descriptor auditable en el registro;
2. implementación del contrato de fase apropiado;
3. binding en la familia de lenguaje;
4. pruebas de paridad y evidencia.

No se debe añadir wiring directo en extractores, mappers o adapters.

## Compatibilidad

La Tanda 043 conserva la salida semántica de la Tanda 042. La regresión focal compara Java, TypeScript, Python, full-stack neutral y proyección UML; las diferencias de ruta física del checkout se normalizan antes de comparar.

## Extensión Tanda 045: FastAPI HTTP

`PROJECT_POST_PROCESSING` incluye ahora también `fastapi-http-v1`. El plugin consume evidencia estructural genérica del worker Python —imports, llamadas constructoras, asignaciones y decoradores— y publica `API_ENDPOINTS` neutrales. La política cross-stack no conoce FastAPI: compara el contrato neutral de endpoints contra `API_CLIENT_ROUTES`, igual que con endpoints Spring ya enriquecidos.

Los contenedores sintéticos de funciones decoradas de módulo son transitorios. Solo permanecen en el proyecto cuando un plugin demuestra una semántica soportada; esto evita que decoradores ajenos, por ejemplo fixtures de tests, creen clases espurias en UML.
