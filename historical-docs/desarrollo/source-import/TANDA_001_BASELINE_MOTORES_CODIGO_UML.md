# Tanda 001 - Baseline auditable de motores código → UML Clases

## Objetivo

Blindar el flujo delicado de importación de código antes de fortalecer los parsers de Java, TypeScript y el futuro motor Python.

Esta tanda no intenta resolver todavía todos los casos avanzados. Su función es dejar un contrato ejecutable para que las próximas tandas puedan modificar internamente los motores sin romper lo que ya funciona.

## Alcance aplicado

- Se agregó un corpus de regresión para un proyecto full stack mínimo:
  - backend Java/Spring Boot;
  - anotaciones Lombok;
  - relación JPA con ciclo de vida fuerte;
  - frontend TypeScript/Angular;
  - cliente HTTP Angular contra endpoint Spring;
  - archivos de test que deben ser ignorados por defecto.
- Se agregó una prueba golden de extremo a extremo:
  - código fuente → `ParsedCodeProject`;
  - normalización de relaciones;
  - inferencia API frontend-backend;
  - mapeo a `UmlClassDiagramDocument`.
- Se agregaron metadatos neutrales para auditar parsers y relaciones:
  - `parserEngine`;
  - `parserConfidence`;
  - `declarationKind`;
  - `relationEvidence`;
  - `synthetic`;
  - `sourceLanguageVersion`.
- El motor Java ahora marca sus elementos como provenientes de `jdk-javac-ast`.
- El motor TypeScript actual queda marcado explícitamente como `typescript-lexical-model-extractor`, con confianza `lexical-heuristic`.
- El motor Java agrega `frameworkHint` inicial para Spring, JPA y Lombok cuando detecta anotaciones relevantes.

## Archivos principales modificados

- `src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/ParsedCodeMetadataKeys.java`
- `src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaAstModelExtractor.java`
- `src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptModelExtractor.java`

## Archivos principales agregados

- `src/test/java/com/marcosmoreira/domainmodelstudio/regression/SourceCodeImportGoldenBaselineTest.java`
- `src/test/resources/source-import-corpus/fullstack-spring-angular/**`

## Criterios de aceptación

La prueba `SourceCodeImportGoldenBaselineTest` debe garantizar que:

1. Se detectan tipos backend y frontend del corpus.
2. Se excluyen archivos de prueba por defecto.
3. Spring Controller conserva anotaciones y rol UML.
4. Lombok no se expande como métodos artificiales todavía, pero sí queda auditado como framework hint.
5. JPA `@OneToMany(orphanRemoval = true, cascade = CascadeType.ALL)` conserva composición.
6. Angular `@Injectable` conserva framework hint.
7. La llamada `GET /api/productos` enlaza con el controlador Spring.
8. El documento UML conserva clases, roles y relación API.

## Validación local realizada en este entorno

No hay Maven ni Maven Wrapper disponible en el entorno, así que no se pudo ejecutar `mvn test`.

Sí se compiló manualmente el subconjunto de producción relacionado con importación de código fuente usando JDK 21:

```bash
javac --release 21 -d /mnt/data/dms_compile $(find src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode -name '*.java')
```

Resultado: compilación correcta del subconjunto modificado.

Además, se compiló y ejecutó la prueba golden nueva con un runner local mínimo de validación de aserciones, limitado al subconjunto necesario del proyecto.

Resultado: `Golden baseline OK`.

## Comando recomendado en Windows/local

```bat
mvn test -Dtest=SourceCodeImportGoldenBaselineTest,JavaSourceCodeParserAdapterTest,TypeScriptSourceCodeParserAdapterTest,SourceCodeUmlImportPipelineRegressionTest
```

O, si quieres validar todo el repositorio:

```bat
mvn test
```

## Decisión técnica

La siguiente mejora no debe hacerse directamente en el render ni en exportación. Debe hacerse en el pipeline:

```text
parser/extractor por lenguaje
→ modelo neutral auditable
→ normalizador/resolvedor
→ mapper UML
```

Este baseline deja evidencia de qué motor produjo cada tipo, miembro y relación. Eso permitirá comparar Java, TypeScript y Python sin mezclar detalles propios de cada lenguaje con el modelo UML final.
