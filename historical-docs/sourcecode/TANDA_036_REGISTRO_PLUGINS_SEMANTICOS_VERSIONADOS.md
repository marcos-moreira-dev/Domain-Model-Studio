# Tanda 036 - Registro de plugins semánticos versionados

## Objetivo

Separar tres conceptos que no deben confundirse:

1. compatibilidad de versiones entre tecnologías;
2. catálogo declarativo de lo que DMS afirma comprender;
3. registro de enriquecedores semánticos realmente ejecutables.

La Tanda 036 implementa el tercer concepto.

## Registro inicial

El registro `dms-default-semantic-plugins` declara cinco plugins ejecutables:

- `spring-core-web-v1`;
- `jpa-relations-v1`;
- `lombok-generated-members-v1`;
- `angular-core-v1`;
- `django-orm-v1`.

Los lenguajes Java, TypeScript y Python no se registran como plugins de framework: siguen siendo la base estructural primaria.

## Contrato por plugin

Cada descriptor declara:

- identidad estable y versión del plugin;
- tecnología y lenguaje;
- rango tecnológico y modo de enforcement;
- capacidades concretas;
- señales reconocidas;
- nivel de soporte;
- clases de evidencia generadas;
- degradaciones conocidas;
- metadata de implementación.

## Versiones

El registro tiene `schemaVersion = 1` y una revisión propia. Los plugins iniciales declaran de forma honesta `UNBOUNDED_UNVERIFIED` para el rango tecnológico cuando todavía no existe enforcement en el plugin. La compatibilidad de versiones permanece separada y no se simula desde este registro.

## Trazabilidad

Los enriquecedores iniciales publican en el modelo neutral:

- `semanticPluginId`;
- `semanticPluginVersion`.

Así una faceta o relación enriquecida puede explicar no solo qué framework se detectó, sino qué plugin concreto generó la semántica.

## Validación

`SemanticPluginRegistryValidator` rechaza:

- `pluginId` duplicados;
- plugins estructurales sin capacidades;
- plugins estructurales sin señales;
- plugins estructurales sin evidencia generada;
- señales duplicadas por plugin.

`SemanticPluginCatalogAlignmentValidator` exige además que:

- la tecnología exista en el catálogo semántico declarativo;
- las capacidades del plugin estén declaradas en ese perfil;
- un plugin estructural no contradiga un perfil no estructural.

## Bootstrap

`ApplicationServicesFactory` crea y valida el registro contra el catálogo semántico antes de exponer `ResolveSemanticPluginUseCase` mediante `ImportApplicationServices`.

No se añade información pasiva a la barra de estado.
