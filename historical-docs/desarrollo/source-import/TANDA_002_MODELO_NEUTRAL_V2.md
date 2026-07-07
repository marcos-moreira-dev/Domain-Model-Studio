# Tanda 002 - Modelo neutral V2

## Objetivo

Fortalecer el contrato interno `ParsedCodeProject` sin tocar el renderizado ni la exportación del diagrama de clases. La tanda deja preparado el terreno para parsers más potentes de Java, TypeScript y Python.

## Cambios principales

- Se agregó ubicación auditable de origen mediante `ParsedCodeSourceSpan`.
- Se agregó confianza neutral con `ParsedCodeConfidence`.
- Se agregaron modificadores comunes con `ParsedCodeModifier`.
- Se agregaron imports/aliases con `ParsedCodeImport`.
- Se agregaron anotaciones/decoradores estructurados con `ParsedCodeAnnotation`.
- Se agregaron referencias de tipo estructuradas con `ParsedCodeTypeRef`.
- Se agregó evidencia auditable de relaciones con `ParsedCodeRelationEvidence`.
- Se agregó multiplicidad neutral con `ParsedCodeMultiplicity`.
- Se agregaron rasgos de framework con `ParsedCodeFrameworkFacet`.

## Compatibilidad

Los constructores V1 de `ParsedCodeType`, `ParsedCodeMember` y `ParsedCodeRelation` se mantienen. Los parsers Java y TypeScript existentes pueden seguir creando el modelo como antes, pero el modelo ahora completa campos V2 seguros por defecto.

## Criterio de diseño

Esta tanda evita meter semántica específica de Spring, Lombok, Angular o Python dentro del dominio UML. Los parsers y plugins futuros deberán producir datos ricos en el modelo neutral; luego el mapper UML podrá decidir qué mostrar.

## Validación agregada

Se agregó `ParsedCodeNeutralModelV2Test` para cubrir:

- Compatibilidad de constructores V1.
- Conversión de anotaciones simples a `ParsedCodeAnnotation`.
- Inferencia básica de `ParsedCodeTypeRef` desde strings antiguos.
- Conservación de imports, modificadores, estereotipos, facets y source spans.
- Evidencia y multiplicidad en relaciones.
- Conservación de campos V2 al pasar por `ParsedCodeProjectNormalizer`.

## Validación local realizada

En este entorno no existe Maven ni `mvnw`. Se compiló con `javac --release 21` el paquete `application/sourcecode`, los adaptadores `infrastructure/sourcecode`, el dominio `domain/umlclass` y `application/umlclass`. También se ejecutó un runner smoke local para comprobar el contrato V2 básico.
